package com.afrozkhan.gemfreeze.core

data class TvAppItem(
    val packageName: String,
    val label: String,
    val isSystem: Boolean,
    val isFrozen: Boolean,
    val isUninstalledForUser: Boolean,
    val tier: SafetyTier,
    val note: String
)

sealed interface PmActionOutcome {
    data class Success(val detail: String) : PmActionOutcome
    data class OemProtected(val detail: String) : PmActionOutcome
    data class Failed(val detail: String) : PmActionOutcome
}

object TvPackageParser {
    val VALID_PACKAGE_REGEX = Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z0-9_]+)+$")

    fun isValidPackageName(pkg: String): Boolean = VALID_PACKAGE_REGEX.matches(pkg)

    fun parsePackageLines(rawStdout: String): Set<String> {
        if (rawStdout.isBlank()) return emptySet()
        val out = LinkedHashSet<String>()
        rawStdout.lineSequence().forEach { rawLine ->
            val line = rawLine.trim().removeSuffix("\r")
            if (line.startsWith("package:")) {
                val pkg = line.removePrefix("package:").trim()
                if (isValidPackageName(pkg)) {
                    out.add(pkg)
                }
            }
        }
        return out
    }

    fun buildAppList(
        enabledRaw: String,
        disabledRaw: String,
        systemRaw: String,
        allIncludingUninstalledRaw: String
    ): List<TvAppItem> {
        val enabled = parsePackageLines(enabledRaw)
        val disabled = parsePackageLines(disabledRaw)
        val system = parsePackageLines(systemRaw)
        val allKnown = LinkedHashSet<String>().apply {
            addAll(enabled)
            addAll(disabled)
            addAll(parsePackageLines(allIncludingUninstalledRaw))
        }

        val items = allKnown.map { pkg ->
            val meta = TvPackageCatalog.classify(pkg)
            val isEnabled = pkg in enabled
            val isDisabled = pkg in disabled
            val isUninstalled = !isEnabled && !isDisabled
            TvAppItem(
                packageName = pkg,
                label = meta.label,
                isSystem = pkg in system,
                isFrozen = isDisabled || isUninstalled,
                isUninstalledForUser = isUninstalled,
                tier = meta.tier,
                note = meta.note
            )
        }

        val tierOrder = mapOf(
            SafetyTier.SAFE_BLOAT to 0,
            SafetyTier.CAUTION to 1,
            SafetyTier.UNKNOWN to 2,
            SafetyTier.CRITICAL_PROTECTED to 3
        )

        return items.sortedWith(
            compareBy<TvAppItem>(
                { tierOrder[it.tier] ?: 9 },
                { it.isFrozen },
                { it.label.lowercase() },
                { it.packageName }
            )
        )
    }

    fun classifyPmResult(exitCode: Int, stdout: String, stderr: String, expectingDisable: Boolean): PmActionOutcome {
        val combined = "$stdout\n$stderr".trim()
        val lower = combined.lowercase()

        if (lower.contains("securityexception") ||
            lower.contains("permission denial") ||
            lower.contains("cannot disable a protected package") ||
            lower.contains("delete_failed_internal_error") ||
            lower.contains("not allowed to change")
        ) {
            return PmActionOutcome.OemProtected(
                combined.lineSequence().firstOrNull { it.isNotBlank() } ?: "Protected by TV OEM"
            )
        }

        if (exitCode == 0) {
            if (expectingDisable && (lower.contains("disabled-user") || lower.contains("disabled") || lower.contains("success"))) {
                return PmActionOutcome.Success("Frozen")
            }
            if (!expectingDisable && (lower.contains("enabled") || lower.contains("installed") || lower.contains("success"))) {
                return PmActionOutcome.Success("Unfrozen")
            }
            if (combined.isBlank()) {
                return PmActionOutcome.Success(if (expectingDisable) "Frozen" else "Unfrozen")
            }
        }

        val firstErr = combined.lineSequence().firstOrNull { it.isNotBlank() }
            ?: "Command exited with code $exitCode"
        return PmActionOutcome.Failed(firstErr)
    }

    fun parseDfAvailableKb(rawStdout: String): Long? {
        if (rawStdout.isBlank()) return null
        val lines = rawStdout.lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() && !it.startsWith("Filesystem", ignoreCase = true) }
            .toList()
        val dataLine = lines.lastOrNull() ?: return null
        val cols = dataLine.split(Regex("\\s+"))
        // Standard df -k output: Filesystem 1K-blocks Used Available Use% Mounted-on
        if (cols.size >= 4) {
            cols[3].toLongOrNull()?.let { return it }
        }
        return null
    }

    fun formatStorageKb(kb: Long): String {
        val safe = kb.coerceAtLeast(0L)
        return when {
            safe >= 1024L * 1024L -> String.format(java.util.Locale.US, "%.2f GB", safe / (1024.0 * 1024.0))
            safe >= 1024L -> String.format(java.util.Locale.US, "%.1f MB", safe / 1024.0)
            else -> "$safe KB"
        }
    }
}
