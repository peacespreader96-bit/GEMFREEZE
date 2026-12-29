package com.afrozkhan.gemfreeze.core

import android.content.Context
import com.flyfishxu.kadb.Kadb
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.IOException
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket

sealed interface TvConnectionState {
    data object Disconnected : TvConnectionState
    data class Connecting(val host: String, val port: Int) : TvConnectionState
    data class Connected(
        val host: String,
        val port: Int,
        val model: String,
        val androidVersion: String
    ) : TvConnectionState
    data class Error(val message: String) : TvConnectionState
}

data class ShellResult(
    val exitCode: Int,
    val stdout: String,
    val stderr: String
) {
    val isSuccess: Boolean get() = exitCode == 0
}

class TvAdbEngine(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val connectionMutex = Mutex()
    private val commandMutex = Mutex()

    @Volatile
    private var kadb: Kadb? = null

    private val _connectionState = MutableStateFlow<TvConnectionState>(TvConnectionState.Disconnected)
    val connectionState: StateFlow<TvConnectionState> = _connectionState.asStateFlow()

    fun getLastHost(): String = prefs.getString(KEY_LAST_HOST, "") ?: ""
    fun getLastPort(): Int = prefs.getInt(KEY_LAST_PORT, DEFAULT_ADB_PORT)

    suspend fun connect(hostInput: String, port: Int = DEFAULT_ADB_PORT): Result<TvConnectionState.Connected> =
        connectionMutex.withLock {
            withContext(Dispatchers.IO) {
                val host = hostInput.trim()
                if (host.isEmpty()) {
                    val msg = "Enter your Redmi TV's IP address"
                    _connectionState.value = TvConnectionState.Error(msg)
                    return@withContext Result.failure(IllegalArgumentException(msg))
                }
                if (port !in 1..65535) {
                    val msg = "Invalid ADB port: $port"
                    _connectionState.value = TvConnectionState.Error(msg)
                    return@withContext Result.failure(IllegalArgumentException(msg))
                }

                _connectionState.value = TvConnectionState.Connecting(host, port)
                closeInternal()

                try {
                    // 45s timeout gives the user time to tap "Always allow" on the TV RSA prompt
                    val client = withTimeout(FIRST_CONNECT_TIMEOUT_MS) {
                        Kadb.create(host, port)
                    }

                    val idRes = runShellDirect(client, "id", timeoutMs = 8_000L)
                    if (!idRes.stdout.contains("uid=2000") && !idRes.stdout.contains("uid=0")) {
                        runCatching { client.close() }
                        val msg = "Connected to $host:$port but shell auth failed. Accept the prompt on TV and retry."
                        _connectionState.value = TvConnectionState.Error(msg)
                        return@withContext Result.failure(IllegalStateException(msg))
                    }

                    val model = runShellDirect(client, "getprop ro.product.model", 5_000L)
                        .stdout.trim().ifBlank { "Android TV" }
                    val version = runShellDirect(client, "getprop ro.build.version.release", 5_000L)
                        .stdout.trim().ifBlank { "?" }

                    kadb = client
                    prefs.edit()
                        .putString(KEY_LAST_HOST, host)
                        .putInt(KEY_LAST_PORT, port)
                        .apply()

                    val connected = TvConnectionState.Connected(
                        host = host,
                        port = port,
                        model = model,
                        androidVersion = version
                    )
                    _connectionState.value = connected
                    Result.success(connected)
                } catch (ce: CancellationException) {
                    if (ce is TimeoutCancellationException) {
                        val msg = "Timed out connecting to $host:$port. Check USB Debugging on TV and make sure no other PC/phone is holding port $port."
                        _connectionState.value = TvConnectionState.Error(msg)
                        return@withContext Result.failure(IOException(msg))
                    }
                    throw ce
                } catch (t: Throwable) {
                    val msg = t.message?.takeIf { it.isNotBlank() } ?: "Could not connect to $host:$port"
                    _connectionState.value = TvConnectionState.Error(msg)
                    Result.failure(t)
                }
            }
        }

    suspend fun disconnect() = connectionMutex.withLock {
        withContext(Dispatchers.IO) {
            closeInternal()
            _connectionState.value = TvConnectionState.Disconnected
        }
    }

    suspend fun runShell(command: String, timeoutMs: Long = DEFAULT_SHELL_TIMEOUT_MS): ShellResult =
        commandMutex.withLock {
            withContext(Dispatchers.IO) {
                val client = kadb ?: return@withContext ShellResult(-1, "", "Not connected to TV")
                val res = runShellDirect(client, command, timeoutMs)
                if (res.exitCode == -3 || res.exitCode == -2) {
                    if (kadb === client) {
                        kadb = null
                    }
                    runCatching { client.close() }
                    _connectionState.value = TvConnectionState.Error(res.stderr.ifBlank { "TV connection dropped" })
                }
                res
            }
        }

    /**
     * Scans the active Wi-Fi /24 subnet for devices with TCP port 5555 open.
     */
    suspend fun scanLanForAdbTvs(port: Int = DEFAULT_ADB_PORT): List<String> = withContext(Dispatchers.IO) {
        val localIp = findLocalWifiIpv4() ?: return@withContext emptyList()
        val parts = localIp.split('.')
        if (parts.size != 4) return@withContext emptyList()
        val prefix = "${parts[0]}.${parts[1]}.${parts[2]}"
        val semaphore = Semaphore(32)

        coroutineScope {
            (1..254).map { hostOctet ->
                val candidate = "$prefix.$hostOctet"
                async {
                    if (candidate == localIp) return@async null
                    semaphore.withPermit {
                        if (isTcpPortOpen(candidate, port, timeoutMs = 350)) candidate else null
                    }
                }
            }.awaitAll().filterNotNull().sorted()
        }
    }

    private suspend fun runShellDirect(client: Kadb, command: String, timeoutMs: Long): ShellResult {
        return try {
            withTimeout(timeoutMs) {
                val resp = client.shell(command)
                ShellResult(resp.exitCode, resp.output, resp.errorOutput)
            }
        } catch (ce: CancellationException) {
            if (ce is TimeoutCancellationException) {
                runCatching { client.close() }
                return ShellResult(-3, "", "ADB command timed out after ${timeoutMs}ms")
            }
            throw ce
        } catch (t: Throwable) {
            ShellResult(-2, "", t.message ?: "ADB transport error")
        }
    }

    private fun closeInternal() {
        val prev = kadb
        kadb = null
        runCatching { prev?.close() }
    }

    private fun findLocalWifiIpv4(): String? {
        val interfaces = runCatching { NetworkInterface.getNetworkInterfaces()?.toList().orEmpty() }
            .getOrDefault(emptyList())
        val candidates = mutableListOf<Pair<Int, String>>()
        for (iface in interfaces) {
            if (!iface.isUp || iface.isLoopback) continue
            val name = iface.name.lowercase()
            val priority = when {
                name.startsWith("wlan") -> 0
                name.startsWith("eth") -> 1
                else -> 2
            }
            val addrs = iface.inetAddresses?.toList().orEmpty()
            for (addr in addrs) {
                if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                    val host = addr.hostAddress ?: continue
                    candidates.add(priority to host)
                }
            }
        }
        return candidates.minByOrNull { it.first }?.second
    }

    private fun isTcpPortOpen(host: String, port: Int, timeoutMs: Int): Boolean {
        return runCatching {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, port), timeoutMs)
                true
            }
        }.getOrDefault(false)
    }

    companion object {
        const val DEFAULT_ADB_PORT = 5555
        private const val FIRST_CONNECT_TIMEOUT_MS = 45_000L
        private const val DEFAULT_SHELL_TIMEOUT_MS = 15_000L
        private const val PREFS_NAME = "gemfreeze_adb"
        private const val KEY_LAST_HOST = "last_host"
        private const val KEY_LAST_PORT = "last_port"
    }
}
