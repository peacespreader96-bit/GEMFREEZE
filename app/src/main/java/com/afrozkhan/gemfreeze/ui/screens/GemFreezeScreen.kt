package com.afrozkhan.gemfreeze.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.afrozkhan.gemfreeze.core.BatchLogEntry
import com.afrozkhan.gemfreeze.core.BatchMode
import com.afrozkhan.gemfreeze.core.BatchProgress
import com.afrozkhan.gemfreeze.core.SafetyTier
import com.afrozkhan.gemfreeze.core.TvAppItem
import com.afrozkhan.gemfreeze.core.TvConnectionState
import com.afrozkhan.gemfreeze.ui.state.AppFilter
import com.afrozkhan.gemfreeze.ui.state.GemFreezeUiState
import com.afrozkhan.gemfreeze.ui.theme.GemColors
import com.afrozkhan.gemfreeze.ui.viewmodel.GemFreezeViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GemFreezeScreen(viewModel: GemFreezeViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isConnected = state.connectionState is TvConnectionState.Connected

    Scaffold(
        containerColor = GemColors.Background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = GemColors.Background,
                    titleContentColor = GemColors.TextPrimary
                ),
                title = {
                    Column {
                        Text(
                            text = "GEMFREEZE",
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.5.sp,
                            fontSize = 18.sp,
                            color = GemColors.Primary
                        )
                        val subtitle = when (val conn = state.connectionState) {
                            is TvConnectionState.Connected -> "${conn.model} • Android ${conn.androidVersion} (${conn.host})"
                            is TvConnectionState.Connecting -> "Connecting to ${conn.host}:${conn.port}..."
                            is TvConnectionState.Error -> "Connection error"
                            TvConnectionState.Disconnected -> "Redmi TV Batch Freezer"
                        }
                        Text(
                            text = subtitle,
                            fontSize = 12.sp,
                            color = if (isConnected) GemColors.Emerald else GemColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    if (state.logs.isNotEmpty()) {
                        TextButton(onClick = { viewModel.setLogsSheetVisible(true) }) {
                            Text("Logs (${state.logs.size})", color = GemColors.Secondary)
                        }
                    }
                    if (isConnected) {
                        TextButton(
                            onClick = { viewModel.refreshPackages() },
                            enabled = !state.isRefreshingApps && !state.batchProgress.running
                        ) {
                            Text("Sync", color = GemColors.Primary)
                        }
                        TextButton(
                            onClick = { viewModel.disconnect() },
                            enabled = !state.batchProgress.running
                        ) {
                            Text("Unlink", color = GemColors.Rose)
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (isConnected && state.selectedPackages.isNotEmpty() && !state.batchProgress.running) {
                BatchActionBar(
                    selectedCount = state.selectedPackages.size,
                    onFreeze = { viewModel.requestBatch(BatchMode.FREEZE) },
                    onUnfreeze = { viewModel.requestBatch(BatchMode.UNFREEZE) },
                    onClear = { viewModel.clearSelection() }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 14.dp)
        ) {
            state.statusBanner?.let { banner ->
                StatusBannerCard(message = banner, onDismiss = { viewModel.clearBanner() })
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (state.batchProgress.running) {
                BatchProgressBanner(
                    progress = state.batchProgress,
                    onCancel = { viewModel.cancelActiveBatch() }
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            if (!isConnected) {
                ConnectionPanel(
                    state = state,
                    onHostChange = viewModel::onHostChanged,
                    onPortChange = viewModel::onPortChanged,
                    onScanLan = viewModel::scanLan,
                    onConnect = { viewModel.connectToTv() },
                    onConnectDiscovered = { host -> viewModel.connectToTv(host) }
                )
            } else {
                ConnectedPackageBrowser(
                    state = state,
                    onSearchChange = viewModel::onSearchChanged,
                    onFilterSelected = viewModel::onFilterSelected,
                    onSelectSafeBloat = viewModel::selectAllSafeBloat,
                    onCleanCache = viewModel::cleanTvCache,
                    onSelectAllVisible = viewModel::selectAllVisible,
                    onClearSelection = viewModel::clearSelection,
                    onTogglePackage = viewModel::togglePackageSelection
                )
            }
        }
    }

    state.pendingConfirmMode?.let { mode ->
        val selectedItems = state.apps.filter { it.packageName in state.selectedPackages }
        val cautionItems = selectedItems.filter { it.tier == SafetyTier.CAUTION }
        BatchConfirmDialog(
            mode = mode,
            totalCount = selectedItems.size,
            cautionItems = cautionItems,
            onDismiss = viewModel::dismissConfirmDialog,
            onConfirm = viewModel::confirmAndRunBatch
        )
    }

    if (state.showLogsSheet) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.setLogsSheetVisible(false) },
            containerColor = GemColors.Surface
        ) {
            LogsSheetContent(
                logs = state.logs,
                onClear = viewModel::clearLogs
            )
        }
    }
}

@Composable
private fun StatusBannerCard(message: String, onDismiss: () -> Unit) {
    Surface(
        color = GemColors.SurfaceAlt,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, GemColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = message,
                color = GemColors.TextPrimary,
                fontSize = 12.sp,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onDismiss, contentPadding = PaddingValues(horizontal = 8.dp)) {
                Text("OK", color = GemColors.Primary, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun ConnectionPanel(
    state: GemFreezeUiState,
    onHostChange: (String) -> Unit,
    onPortChange: (String) -> Unit,
    onScanLan: () -> Unit,
    onConnect: () -> Unit,
    onConnectDiscovered: (String) -> Unit
) {
    val isConnecting = state.connectionState is TvConnectionState.Connecting

    Card(
        colors = CardDefaults.cardColors(containerColor = GemColors.Surface),
        border = BorderStroke(1.dp, GemColors.Border),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Connect to Redmi TV (Network ADB)",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = GemColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "TV Settings -> Device Preferences -> About -> Build (7x) -> Developer Options -> USB Debugging ON. Both devices must be on the same Wi-Fi.",
                fontSize = 12.sp,
                color = GemColors.TextSecondary,
                lineHeight = 17.sp
            )
            Spacer(modifier = Modifier.height(14.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = state.hostInput,
                    onValueChange = onHostChange,
                    label = { Text("TV IP Address") },
                    placeholder = { Text("192.168.1.42") },
                    singleLine = true,
                    enabled = !isConnecting,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = state.portInput,
                    onValueChange = onPortChange,
                    label = { Text("Port") },
                    singleLine = true,
                    enabled = !isConnecting,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.width(96.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onScanLan,
                    enabled = !state.isScanningLan && !isConnecting,
                    modifier = Modifier.weight(1f)
                ) {
                    if (state.isScanningLan) {
                        CircularProgressIndicator(
                            modifier = Modifier.height(16.dp).width(16.dp),
                            strokeWidth = 2.dp,
                            color = GemColors.Primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Scanning...")
                    } else {
                        Text("Scan Wi-Fi")
                    }
                }
                Button(
                    onClick = onConnect,
                    enabled = state.hostInput.isNotBlank() && !isConnecting,
                    modifier = Modifier.weight(1f)
                ) {
                    if (isConnecting) {
                        CircularProgressIndicator(
                            modifier = Modifier.height(16.dp).width(16.dp),
                            strokeWidth = 2.dp,
                            color = Color(0xFF041124)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Linking...")
                    } else {
                        Text("Connect TV")
                    }
                }
            }

            if (state.discoveredHosts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Discovered ADB TVs on Wi-Fi:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = GemColors.Emerald
                )
                Spacer(modifier = Modifier.height(6.dp))
                state.discoveredHosts.forEach { host ->
                    Surface(
                        color = GemColors.SurfaceAlt,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, GemColors.Border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clickable(enabled = !isConnecting) { onConnectDiscovered(host) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "$host:${state.portInput.ifBlank { "5555" }}",
                                fontFamily = FontFamily.Monospace,
                                color = GemColors.TextPrimary,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "TAP TO CONNECT",
                                color = GemColors.Primary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConnectedPackageBrowser(
    state: GemFreezeUiState,
    onSearchChange: (String) -> Unit,
    onFilterSelected: (AppFilter) -> Unit,
    onSelectSafeBloat: () -> Unit,
    onCleanCache: () -> Unit,
    onSelectAllVisible: () -> Unit,
    onClearSelection: () -> Unit,
    onTogglePackage: (TvAppItem) -> Unit
) {
    val visible = state.filteredApps

    OutlinedTextField(
        value = state.searchQuery,
        onValueChange = onSearchChange,
        placeholder = { Text("Search package or app name...") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )

    Spacer(modifier = Modifier.height(8.dp))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        AppFilter.entries.forEach { filter ->
            FilterChip(
                selected = state.activeFilter == filter,
                onClick = { onFilterSelected(filter) },
                label = { Text(filter.label, fontSize = 12.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = GemColors.Primary.copy(alpha = 0.22f),
                    selectedLabelColor = GemColors.Primary
                )
            )
        }
    }

    Spacer(modifier = Modifier.height(6.dp))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilledTonalButton(
            onClick = onSelectSafeBloat,
            enabled = !state.batchProgress.running && !state.isCleaningCache,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text("1-Tap Safe Bloat", fontSize = 12.sp)
        }
        FilledTonalButton(
            onClick = onCleanCache,
            enabled = !state.batchProgress.running && !state.isCleaningCache,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(if (state.isCleaningCache) "Cleaning..." else "Clean TV Cache", fontSize = 12.sp)
        }
        OutlinedButton(
            onClick = onSelectAllVisible,
            enabled = !state.batchProgress.running && visible.isNotEmpty(),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text("Select Visible", fontSize = 12.sp)
        }
        if (state.selectedPackages.isNotEmpty()) {
            TextButton(onClick = onClearSelection) {
                Text("Clear (${state.selectedPackages.size})", fontSize = 12.sp, color = GemColors.TextSecondary)
            }
        }
    }

    Spacer(modifier = Modifier.height(6.dp))

    if (state.isRefreshingApps) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = GemColors.Primary)
        }
        return
    }

    if (visible.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No packages match this filter.", color = GemColors.TextSecondary, fontSize = 13.sp)
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(bottom = 84.dp)
    ) {
        items(visible, key = { it.packageName }) { item ->
            TvPackageRow(
                item = item,
                selected = item.packageName in state.selectedPackages,
                enabled = !state.batchProgress.running && item.tier != SafetyTier.CRITICAL_PROTECTED,
                onToggle = { onTogglePackage(item) }
            )
        }
    }
}

@Composable
private fun TvPackageRow(
    item: TvAppItem,
    selected: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit
) {
    val isLocked = item.tier == SafetyTier.CRITICAL_PROTECTED
    val borderColor = when {
        selected -> GemColors.Primary
        isLocked -> GemColors.Border.copy(alpha = 0.5f)
        else -> GemColors.Border
    }

    Surface(
        color = if (selected) GemColors.Primary.copy(alpha = 0.10f) else GemColors.Surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onToggle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = selected,
                onCheckedChange = if (enabled) { { onToggle() } } else null,
                enabled = enabled,
                colors = CheckboxDefaults.colors(
                    checkedColor = GemColors.Primary,
                    uncheckedColor = GemColors.TextSecondary
                )
            )
            Spacer(modifier = Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = item.label,
                        color = if (isLocked) GemColors.TextSecondary else GemColors.TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    TierBadge(tier = item.tier, isFrozen = item.isFrozen)
                }
                Text(
                    text = item.packageName,
                    fontFamily = FontFamily.Monospace,
                    color = GemColors.TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.note,
                    color = if (item.tier == SafetyTier.CAUTION) GemColors.Amber else GemColors.TextSecondary.copy(alpha = 0.8f),
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TierBadge(tier: SafetyTier, isFrozen: Boolean) {
    val (text, color) = when {
        isFrozen -> "FROZEN" to GemColors.Secondary
        tier == SafetyTier.SAFE_BLOAT -> "SAFE BLOAT" to GemColors.Emerald
        tier == SafetyTier.CAUTION -> "CAUTION" to GemColors.Amber
        tier == SafetyTier.CRITICAL_PROTECTED -> "LOCKED" to GemColors.Rose
        else -> "APP" to GemColors.TextSecondary
    }
    Box(
        modifier = Modifier
            .background(color.copy(alpha = 0.16f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun BatchProgressBanner(progress: BatchProgress, onCancel: () -> Unit) {
    val fraction = if (progress.total > 0) progress.completed.toFloat() / progress.total.toFloat() else 0f
    Card(
        colors = CardDefaults.cardColors(containerColor = GemColors.SurfaceAlt),
        border = BorderStroke(1.dp, GemColors.Primary),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val verb = if (progress.mode == BatchMode.FREEZE) "Freezing" else "Unfreezing"
                Text(
                    text = "$verb ${progress.completed}/${progress.total}: ${progress.currentLabel}",
                    color = GemColors.TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onCancel) {
                    Text("Cancel", color = GemColors.Rose, fontSize = 12.sp)
                }
            }
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier.fillMaxWidth().height(6.dp),
                color = GemColors.Primary,
                trackColor = GemColors.Border
            )
        }
    }
}

@Composable
private fun BatchActionBar(
    selectedCount: Int,
    onFreeze: () -> Unit,
    onUnfreeze: () -> Unit,
    onClear: () -> Unit
) {
    Surface(
        color = GemColors.Surface,
        border = BorderStroke(1.dp, GemColors.Border),
        modifier = Modifier.fillMaxWidth().navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onFreeze,
                colors = ButtonDefaults.buttonColors(containerColor = GemColors.Primary),
                modifier = Modifier.weight(1f)
            ) {
                Text("Freeze ($selectedCount)", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onUnfreeze,
                modifier = Modifier.weight(1f)
            ) {
                Text("Unfreeze ($selectedCount)", color = GemColors.Emerald)
            }
            TextButton(onClick = onClear) {
                Text("Clear", color = GemColors.TextSecondary)
            }
        }
    }
}

@Composable
private fun BatchConfirmDialog(
    mode: BatchMode,
    totalCount: Int,
    cautionItems: List<TvAppItem>,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val verb = if (mode == BatchMode.FREEZE) "Freeze" else "Unfreeze"
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GemColors.Surface,
        title = { Text("$verb $totalCount TV package(s)?", color = GemColors.TextPrimary) },
        text = {
            Column {
                val cmd = if (mode == BatchMode.FREEZE) {
                    "Runs `pm disable-user --user 0` on your Redmi TV. Fully reversible anytime."
                } else {
                    "Runs `pm enable` (and `cmd package install-existing` if uninstalled) on your Redmi TV."
                }
                Text(cmd, color = GemColors.TextSecondary, fontSize = 13.sp)
                if (mode == BatchMode.FREEZE && cautionItems.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "CAUTION packages selected:",
                        color = GemColors.Amber,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    cautionItems.forEach { item ->
                        Text(
                            text = "• ${item.label}: ${item.note}",
                            color = GemColors.Amber,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text("Confirm $verb")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = GemColors.TextSecondary)
            }
        }
    )
}

@Composable
private fun LogsSheetContent(logs: List<BatchLogEntry>, onClear: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Batch Activity Log", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = GemColors.TextPrimary)
            TextButton(onClick = onClear) {
                Text("Clear", color = GemColors.Rose)
            }
        }
        HorizontalDivider(color = GemColors.Border)
        Spacer(modifier = Modifier.height(8.dp))
        LazyColumn(
            modifier = Modifier.fillMaxWidth().height(340.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(logs) { entry ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(entry.label, color = GemColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text(entry.packageName, fontFamily = FontFamily.Monospace, color = GemColors.TextSecondary, fontSize = 11.sp)
                    }
                    Text(
                        text = entry.status,
                        color = if (entry.succeeded) GemColors.Emerald else GemColors.Amber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}
