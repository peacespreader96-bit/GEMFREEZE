package com.afrozkhan.gemfreeze.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.afrozkhan.gemfreeze.core.BatchMode
import com.afrozkhan.gemfreeze.core.SafetyTier
import com.afrozkhan.gemfreeze.core.TvAdbEngine
import com.afrozkhan.gemfreeze.core.TvAppItem
import com.afrozkhan.gemfreeze.core.TvConnectionState
import com.afrozkhan.gemfreeze.core.TvFreezeController
import com.afrozkhan.gemfreeze.core.TvPackageCatalog
import com.afrozkhan.gemfreeze.ui.state.AppFilter
import com.afrozkhan.gemfreeze.ui.state.GemFreezeUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class GemFreezeViewModel(
    private val adb: TvAdbEngine,
    private val controller: TvFreezeController
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        GemFreezeUiState(
            hostInput = adb.getLastHost(),
            portInput = adb.getLastPort().toString()
        )
    )
    val uiState: StateFlow<GemFreezeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            adb.connectionState.collect { conn ->
                _uiState.update { it.copy(connectionState = conn) }
            }
        }
        viewModelScope.launch {
            controller.apps.collect { list ->
                _uiState.update { state ->
                    val validNames = list.mapTo(HashSet()) { it.packageName }
                    state.copy(
                        apps = list,
                        selectedPackages = state.selectedPackages.intersect(validNames)
                    )
                }
            }
        }
        viewModelScope.launch {
            controller.progress.collect { prog ->
                _uiState.update { it.copy(batchProgress = prog) }
            }
        }
        viewModelScope.launch {
            controller.logs.collect { logList ->
                _uiState.update { it.copy(logs = logList) }
            }
        }
    }

    fun onHostChanged(value: String) {
        _uiState.update { it.copy(hostInput = value) }
    }

    fun onPortChanged(value: String) {
        val digits = value.filter { it.isDigit() }.take(5)
        _uiState.update { it.copy(portInput = digits) }
    }

    fun onSearchChanged(value: String) {
        _uiState.update { it.copy(searchQuery = value) }
    }

    fun onFilterSelected(filter: AppFilter) {
        _uiState.update { it.copy(activeFilter = filter) }
    }

    fun clearBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    fun setLogsSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showLogsSheet = visible) }
    }

    fun scanLan() {
        if (_uiState.value.isScanningLan) return
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningLan = true, statusBanner = "Scanning Wi-Fi for Redmi TVs on port 5555...") }
            val port = _uiState.value.portInput.toIntOrNull() ?: TvAdbEngine.DEFAULT_ADB_PORT
            val found = adb.scanLanForAdbTvs(port)
            _uiState.update { state ->
                val autoFill = if (state.hostInput.isBlank() && found.isNotEmpty()) found.first() else state.hostInput
                val msg = if (found.isEmpty()) {
                    "No TV found on port $port. Make sure USB Debugging is ON and TV is on the same Wi-Fi."
                } else {
                    "Found ${found.size} device(s) on port $port"
                }
                state.copy(
                    isScanningLan = false,
                    discoveredHosts = found,
                    hostInput = autoFill,
                    statusBanner = msg
                )
            }
        }
    }

    fun connectToTv(overrideHost: String? = null) {
        val host = (overrideHost ?: _uiState.value.hostInput).trim()
        val port = _uiState.value.portInput.toIntOrNull() ?: TvAdbEngine.DEFAULT_ADB_PORT
        if (overrideHost != null) {
            _uiState.update { it.copy(hostInput = host) }
        }
        viewModelScope.launch {
            _uiState.update { it.copy(statusBanner = "Connecting to $host:$port — check your TV screen for the ADB prompt...") }
            val res = adb.connect(host, port)
            if (res.isSuccess) {
                refreshPackages()
            } else {
                _uiState.update { it.copy(statusBanner = res.exceptionOrNull()?.message ?: "Connection failed") }
            }
        }
    }

    fun disconnect() {
        viewModelScope.launch {
            controller.cancelBatch()
            adb.disconnect()
            controller.clearApps()
            _uiState.update {
                it.copy(
                    selectedPackages = emptySet(),
                    statusBanner = "Disconnected from TV"
                )
            }
        }
    }

    fun refreshPackages() {
        if (_uiState.value.connectionState !is TvConnectionState.Connected) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingApps = true) }
            val res = controller.refreshPackages()
            _uiState.update { state ->
                val banner = if (res.isSuccess) {
                    val all = res.getOrDefault(emptyList())
                    val bloatCount = all.count { it.tier == SafetyTier.SAFE_BLOAT && !it.isFrozen }
                    "Loaded ${all.size} TV packages ($bloatCount active safe bloat)"
                } else {
                    res.exceptionOrNull()?.message ?: "Failed to load TV packages"
                }
                state.copy(isRefreshingApps = false, statusBanner = banner)
            }
        }
    }

    fun togglePackageSelection(item: TvAppItem) {
        if (TvPackageCatalog.isProtected(item.packageName)) return
        _uiState.update { state ->
            val next = state.selectedPackages.toMutableSet()
            if (!next.add(item.packageName)) {
                next.remove(item.packageName)
            }
            state.copy(selectedPackages = next)
        }
    }

    fun selectAllSafeBloat() {
        val bloat = _uiState.value.apps
            .filter { it.tier == SafetyTier.SAFE_BLOAT && !it.isFrozen }
            .mapTo(LinkedHashSet()) { it.packageName }
        _uiState.update {
            it.copy(
                activeFilter = AppFilter.SAFE_BLOAT,
                selectedPackages = bloat,
                statusBanner = if (bloat.isEmpty()) "All known safe bloat is already frozen!" else "Selected ${bloat.size} safe bloat package(s)"
            )
        }
    }

    fun selectAllVisible() {
        val visible = _uiState.value.filteredApps
            .filterNot { TvPackageCatalog.isProtected(it.packageName) }
            .mapTo(LinkedHashSet()) { it.packageName }
        _uiState.update { it.copy(selectedPackages = visible) }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selectedPackages = emptySet()) }
    }

    fun requestBatch(mode: BatchMode) {
        if (_uiState.value.selectedPackages.isEmpty()) return
        _uiState.update { it.copy(pendingConfirmMode = mode) }
    }

    fun dismissConfirmDialog() {
        _uiState.update { it.copy(pendingConfirmMode = null) }
    }

    fun confirmAndRunBatch() {
        val mode = _uiState.value.pendingConfirmMode ?: return
        val selectedNames = _uiState.value.selectedPackages
        val targets = _uiState.value.apps.filter { it.packageName in selectedNames }
        _uiState.update { it.copy(pendingConfirmMode = null) }

        viewModelScope.launch {
            try {
                val summary = controller.runBatch(targets, mode)
                val verb = if (mode == BatchMode.FREEZE) "Frozen" else "Unfrozen"
                val msg = buildString {
                    append("$verb ${summary.succeeded}/${summary.total}")
                    if (summary.protectedSkipped > 0) append(" • ${summary.protectedSkipped} OEM protected")
                    if (summary.failed > 0) append(" • ${summary.failed} failed")
                }
                _uiState.update { it.copy(selectedPackages = emptySet(), statusBanner = msg) }
            } catch (_: CancellationException) {
                _uiState.update { it.copy(statusBanner = "Batch cancelled") }
            }
        }
    }

    fun cancelActiveBatch() {
        controller.cancelBatch()
    }

    fun cleanTvCache() {
        if (_uiState.value.connectionState !is TvConnectionState.Connected) return
        if (_uiState.value.isCleaningCache || _uiState.value.batchProgress.running) return
        viewModelScope.launch {
            _uiState.update { it.copy(isCleaningCache = true, statusBanner = "Trimming all TV app caches...") }
            val res = controller.cleanAllCaches()
            _uiState.update { state ->
                val msg = res.fold(
                    onSuccess = { it.summary },
                    onFailure = { it.message ?: "Cache clean failed" }
                )
                state.copy(isCleaningCache = false, statusBanner = msg)
            }
        }
    }

    fun clearLogs() {
        controller.clearLogs()
    }

    companion object {
        fun factory(adb: TvAdbEngine, controller: TvFreezeController): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return GemFreezeViewModel(adb, controller) as T
                }
            }
    }
}
