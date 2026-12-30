package com.afrozkhan.gemfreeze.core

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

enum class BatchMode {
    FREEZE,
    UNFREEZE,
    CACHE_CLEAN
}

data class CacheCleanResult(
    val freedKb: Long,
    val availableAfterKb: Long?,
    val summary: String
)

data class BatchLogEntry(
    val packageName: String,
    val label: String,
    val mode: BatchMode,
    val status: String,
    val succeeded: Boolean
)

data class BatchProgress(
    val running: Boolean = false,
    val mode: BatchMode = BatchMode.FREEZE,
    val total: Int = 0,
    val completed: Int = 0,
    val succeeded: Int = 0,
    val protectedSkipped: Int = 0,
    val failed: Int = 0,
    val currentLabel: String = ""
)

class TvFreezeController(
    private val adb: TvAdbEngine
) {
    private val executionMutex = Mutex()

    @Volatile
    private var activeBatchJob: Job? = null

    private val _apps = MutableStateFlow<List<TvAppItem>>(emptyList())
    val apps: StateFlow<List<TvAppItem>> = _apps.asStateFlow()

    private val _progress = MutableStateFlow(BatchProgress())
    val progress: StateFlow<BatchProgress> = _progress.asStateFlow()

    private val _logs = MutableStateFlow<List<BatchLogEntry>>(emptyList())
    val logs: StateFlow<List<BatchLogEntry>> = _logs.asStateFlow()

    fun cancelBatch() {
        activeBatchJob?.cancel()
    }

    fun clearLogs() {
        _logs.value = emptyList()
    }

    fun clearApps() {
        _apps.value = emptyList()
    }

    suspend fun refreshPackages(): Result<List<TvAppItem>> = withContext(Dispatchers.IO) {
        val enabledRes = adb.runShell("pm list packages -e")
        if (!enabledRes.isSuccess) {
            return@withContext Result.failure(
                IllegalStateException(enabledRes.stderr.ifBlank { "Failed to list enabled packages" })
            )
        }
        val disabledRes = adb.runShell("pm list packages -d")
        val systemRes = adb.runShell("pm list packages -s")
        val allRes = adb.runShell("pm list packages -u")

        val list = TvPackageParser.buildAppList(
            enabledRaw = enabledRes.stdout,
            disabledRaw = disabledRes.stdout,
            systemRaw = systemRes.stdout,
            allIncludingUninstalledRaw = allRes.stdout
        )
        _apps.value = list
        Result.success(list)
    }

    suspend fun runBatch(
        targets: List<TvAppItem>,
        mode: BatchMode
    ): BatchProgress = executionMutex.withLock {
        val job = currentCoroutineContext()[Job]
        activeBatchJob = job

        // Never allow CRITICAL_PROTECTED packages to be frozen even if passed programmatically
        val filtered = targets.filter { item ->
            TvPackageParser.isValidPackageName(item.packageName) &&
                !(mode == BatchMode.FREEZE && TvPackageCatalog.isProtected(item.packageName))
        }

        if (filtered.isEmpty()) {
            val empty = BatchProgress(running = false, mode = mode)
            _progress.value = empty
            return@withLock empty
        }

        var completed = 0
        var succeeded = 0
        var protectedSkipped = 0
        var failed = 0
        val newLogs = ArrayList<BatchLogEntry>(filtered.size)

        _progress.value = BatchProgress(
            running = true,
            mode = mode,
            total = filtered.size,
            currentLabel = filtered.first().label
        )

        try {
            withContext(Dispatchers.IO) {
                for (item in filtered) {
                    currentCoroutineContext().ensureActive()
                    _progress.value = BatchProgress(
                        running = true,
                        mode = mode,
                        total = filtered.size,
                        completed = completed,
                        succeeded = succeeded,
                        protectedSkipped = protectedSkipped,
                        failed = failed,
                        currentLabel = item.label
                    )

                    val outcome = when (mode) {
                        BatchMode.FREEZE -> freezeOne(item.packageName)
                        BatchMode.UNFREEZE -> unfreezeOne(item)
                        BatchMode.CACHE_CLEAN -> PmActionOutcome.Failed("Use cleanAllCaches()")
                    }

                    when (outcome) {
                        is PmActionOutcome.Success -> {
                            succeeded += 1
                            newLogs.add(BatchLogEntry(item.packageName, item.label, mode, outcome.detail, true))
                        }
                        is PmActionOutcome.OemProtected -> {
                            protectedSkipped += 1
                            newLogs.add(BatchLogEntry(item.packageName, item.label, mode, "OEM Protected: ${outcome.detail}", false))
                        }
                        is PmActionOutcome.Failed -> {
                            failed += 1
                            newLogs.add(BatchLogEntry(item.packageName, item.label, mode, outcome.detail, false))
                        }
                    }

                    completed += 1
                    _progress.value = BatchProgress(
                        running = true,
                        mode = mode,
                        total = filtered.size,
                        completed = completed,
                        succeeded = succeeded,
                        protectedSkipped = protectedSkipped,
                        failed = failed,
                        currentLabel = item.label
                    )
                }
            }
        } catch (ce: CancellationException) {
            newLogs.add(
                BatchLogEntry(
                    packageName = "batch",
                    label = "Batch cancelled",
                    mode = mode,
                    status = "Stopped at $completed/${filtered.size}",
                    succeeded = false
                )
            )
            throw ce
        } finally {
            activeBatchJob = null
            _logs.value = (newLogs.reversed() + _logs.value).take(200)
            val finalState = BatchProgress(
                running = false,
                mode = mode,
                total = filtered.size,
                completed = completed,
                succeeded = succeeded,
                protectedSkipped = protectedSkipped,
                failed = failed,
                currentLabel = ""
            )
            _progress.value = finalState
            // Re-sync ground truth from the TV after batch completion
            runCatching { refreshPackages() }
        }
        _progress.value
    }

    private suspend fun freezeOne(pkg: String): PmActionOutcome {
        val res = adb.runShell("pm disable-user --user 0 $pkg")
        val outcome = TvPackageParser.classifyPmResult(
            exitCode = res.exitCode,
            stdout = res.stdout,
            stderr = res.stderr,
            expectingDisable = true
        )
        if (outcome is PmActionOutcome.OemProtected) {
            val uninstallRes = adb.runShell("pm uninstall -k --user 0 $pkg")
            val fallbackOutcome = TvPackageParser.classifyPmResult(
                exitCode = uninstallRes.exitCode,
                stdout = uninstallRes.stdout,
                stderr = uninstallRes.stderr,
                expectingDisable = true
            )
            if (fallbackOutcome is PmActionOutcome.Success) {
                return PmActionOutcome.Success("Removed for user 0 (reversible)")
            }
            return fallbackOutcome
        }
        return outcome
    }

    private suspend fun unfreezeOne(item: TvAppItem): PmActionOutcome {
        val pkg = item.packageName
        if (item.isUninstalledForUser) {
            val installRes = adb.runShell("cmd package install-existing --user 0 $pkg")
            if (!installRes.isSuccess) {
                val fallback = adb.runShell("cmd package install-existing $pkg")
                if (!fallback.isSuccess) {
                    return TvPackageParser.classifyPmResult(
                        exitCode = fallback.exitCode,
                        stdout = fallback.stdout,
                        stderr = fallback.stderr,
                        expectingDisable = false
                    )
                }
            }
        }
        val enableRes = adb.runShell("pm enable $pkg")
        return TvPackageParser.classifyPmResult(
            exitCode = enableRes.exitCode,
            stdout = enableRes.stdout,
            stderr = enableRes.stderr,
            expectingDisable = false
        )
    }

    suspend fun cleanAllCaches(): Result<CacheCleanResult> = executionMutex.withLock {
        withContext(Dispatchers.IO) {
            val beforeKb = TvPackageParser.parseDfAvailableKb(adb.runShell("df -k /data").stdout)

            var trimRes = adb.runShell("pm trim-caches 999G")
            if (!trimRes.isSuccess) {
                trimRes = adb.runShell("pm trim-caches 999999999999")
            }

            if (!trimRes.isSuccess) {
                val err = trimRes.stderr.ifBlank { trimRes.stdout }.ifBlank { "pm trim-caches failed (code ${trimRes.exitCode})" }
                _logs.value = (listOf(
                    BatchLogEntry("system.cache", "TV Cache Cleaner", BatchMode.CACHE_CLEAN, err, false)
                ) + _logs.value).take(200)
                return@withContext Result.failure(IllegalStateException(err))
            }

            val afterKb = TvPackageParser.parseDfAvailableKb(adb.runShell("df -k /data").stdout)
            val freedKb = if (beforeKb != null && afterKb != null) {
                (afterKb - beforeKb).coerceAtLeast(0L)
            } else {
                0L
            }

            val freeSuffix = afterKb?.let { " • ${TvPackageParser.formatStorageKb(it)} free on TV" }.orEmpty()
            val summary = if (freedKb > 0L) {
                "Freed ${TvPackageParser.formatStorageKb(freedKb)} cache$freeSuffix"
            } else {
                "All TV app caches trimmed$freeSuffix"
            }

            _logs.value = (listOf(
                BatchLogEntry("system.cache", "TV Cache Cleaner", BatchMode.CACHE_CLEAN, summary, true)
            ) + _logs.value).take(200)

            Result.success(CacheCleanResult(freedKb = freedKb, availableAfterKb = afterKb, summary = summary))
        }
    }
}
