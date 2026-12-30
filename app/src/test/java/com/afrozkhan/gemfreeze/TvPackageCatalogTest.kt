package com.afrozkhan.gemfreeze

import com.afrozkhan.gemfreeze.core.SafetyTier
import com.afrozkhan.gemfreeze.core.TvPackageCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TvPackageCatalogTest {

    @Test
    fun criticalRedmiHardwarePackagesAreAlwaysLocked() {
        val mustProtect = listOf(
            "android",
            "com.android.systemui",
            "com.android.tv.settings",
            "com.mediatek.tvinput",
            "com.droidlogic.tvinput",
            "com.xiaomi.android.tvsetup.partnercustomizer",
            "com.mi.bluetooth",
            "com.android.bluetooth",
            "com.google.android.tv.remote.service",
            "com.android.shell",
            "com.vendor.custom.hdmi.service",
            "com.vendor.custom.tvinput.service"
        )
        for (pkg in mustProtect) {
            assertTrue("Expected $pkg to be protected", TvPackageCatalog.isProtected(pkg))
            assertEquals(SafetyTier.CRITICAL_PROTECTED, TvPackageCatalog.classify(pkg).tier)
        }
    }

    @Test
    fun verifiedIndianRedmiBloatIsSafeToFreeze() {
        val safeBloat = listOf(
            "com.miui.tv.analytics",
            "com.xiaomi.statistic",
            "co.sensara.tv.mitv",
            "com.mitv.tvhome.michannel",
            "com.xiaomi.mitv.tvmanager",
            "com.mstar.netflixobserver"
        )
        for (pkg in safeBloat) {
            assertFalse("Expected $pkg not to be protected", TvPackageCatalog.isProtected(pkg))
            assertEquals(SafetyTier.SAFE_BLOAT, TvPackageCatalog.classify(pkg).tier)
        }
    }

    @Test
    fun launchersAndSetupWraithAreMarkedCaution() {
        assertEquals(SafetyTier.CAUTION, TvPackageCatalog.classify("com.mitv.tvhome.atv").tier)
        assertEquals(SafetyTier.CAUTION, TvPackageCatalog.classify("com.google.android.tvlauncher").tier)
        assertEquals(SafetyTier.CAUTION, TvPackageCatalog.classify("com.google.android.tungsten.setupwraith").tier)
        assertEquals(SafetyTier.CAUTION, TvPackageCatalog.classify("com.android.vending").tier)
        assertEquals(SafetyTier.CAUTION, TvPackageCatalog.classify("com.google.android.gms").tier)
        assertEquals(SafetyTier.CAUTION, TvPackageCatalog.classify("com.google.android.gsf").tier)
        assertEquals(SafetyTier.CAUTION, TvPackageCatalog.classify("com.mitv.tvhome").tier)
    }
}
