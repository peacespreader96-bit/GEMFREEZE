package com.afrozkhan.gemfreeze.ui.state

import com.afrozkhan.gemfreeze.core.BatchLogEntry
import com.afrozkhan.gemfreeze.core.BatchMode
import com.afrozkhan.gemfreeze.core.BatchProgress
import com.afrozkhan.gemfreeze.core.TvAppItem
import com.afrozkhan.gemfreeze.core.TvConnectionState

enum class AppFilter(val label: String) {
    SAFE_BLOAT("Safe Bloat"),
    CAUTION("Caution"),
    ALL("All"),
    ACTIVE("Active"),
    FROZEN("Frozen"),
    SYSTEM("System")
}

data class GemFreezeUiState(
    val hostInput: String = "",
    val portInput: String = "5555",
    val connectionState: TvConnectionState = TvConnectionState.Disconnected,
    val isScanningLan: Boolean = false,
    val discoveredHosts: List<String> = emptyList(),
    val isRefreshingApps: Boolean = false,
    val isCleaningCache: Boolean = false,
    val apps: List<TvAppItem> = emptyList(),
    val selectedPackages: Set<String> = emptySet(),
    val searchQuery: String = "",
    val activeFilter: AppFilter = AppFilter.SAFE_BLOAT,
    val batchProgress: BatchProgress = BatchProgress(),
    val logs: List<BatchLogEntry> = emptyList(),
    val pendingConfirmMode: BatchMode? = null,
    val showLogsSheet: Boolean = false,
    val statusBanner: String? = null
) {
    val filteredApps: List<TvAppItem>
        get() {
            val q = searchQuery.trim().lowercase()
            return apps.filter { item ->
                val matchesFilter = when (activeFilter) {
                    AppFilter.SAFE_BLOAT -> item.tier == com.afrozkhan.gemfreeze.core.SafetyTier.SAFE_BLOAT
                    AppFilter.CAUTION -> item.tier == com.afrozkhan.gemfreeze.core.SafetyTier.CAUTION
                    AppFilter.ALL -> true
                    AppFilter.ACTIVE -> !item.isFrozen
                    AppFilter.FROZEN -> item.isFrozen
                    AppFilter.SYSTEM -> item.isSystem
                }
                val matchesQuery = q.isEmpty() ||
                    item.label.lowercase().contains(q) ||
                    item.packageName.lowercase().contains(q) ||
                    item.note.lowercase().contains(q)
                matchesFilter && matchesQuery
            }
        }
}
