package com.afrozkhan.gemfreeze

import com.afrozkhan.gemfreeze.core.PmActionOutcome
import com.afrozkhan.gemfreeze.core.TvPackageParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TvPackageParserTest {

    @Test
    fun parsesCrlfAndRejectsShellInjection() {
        val raw = "package:com.miui.tv.analytics\r\npackage:bad;rm -rf /\npackage:co.sensara.tv.mitv\n"
        val parsed = TvPackageParser.parsePackageLines(raw)
        assertEquals(setOf("com.miui.tv.analytics", "co.sensara.tv.mitv"), parsed)
        assertFalse(TvPackageParser.isValidPackageName("com.foo;reboot"))
    }

    @Test
    fun buildsMergedActiveDisabledAndUninstalledStates() {
        val list = TvPackageParser.buildAppList(
            enabledRaw = "package:com.miui.tv.analytics\npackage:com.mediatek.tvinput\n",
            disabledRaw = "package:co.sensara.tv.mitv\n",
            systemRaw = "package:com.miui.tv.analytics\npackage:com.mediatek.tvinput\npackage:co.sensara.tv.mitv\npackage:com.xm.webcontent\n",
            allIncludingUninstalledRaw = "package:com.miui.tv.analytics\npackage:com.mediatek.tvinput\npackage:co.sensara.tv.mitv\npackage:com.xm.webcontent\n"
        )
        val byPkg = list.associateBy { it.packageName }
        assertFalse(byPkg.getValue("com.miui.tv.analytics").isFrozen)
        assertTrue(byPkg.getValue("co.sensara.tv.mitv").isFrozen)
        assertFalse(byPkg.getValue("co.sensara.tv.mitv").isUninstalledForUser)
        assertTrue(byPkg.getValue("com.xm.webcontent").isFrozen)
        assertTrue(byPkg.getValue("com.xm.webcontent").isUninstalledForUser)
    }

    @Test
    fun classifiesSecurityExceptionAsOemProtected() {
        val res = TvPackageParser.classifyPmResult(
            exitCode = 255,
            stdout = "java.lang.SecurityException: Attempt to change component state from pid=123, uid=2000",
            stderr = "",
            expectingDisable = true
        )
        assertTrue(res is PmActionOutcome.OemProtected)
    }

    @Test
    fun parsesDfAvailableKbAndFormatsStorage() {
        val dfOut = """
            Filesystem     1K-blocks    Used Available Use% Mounted on
            /dev/block/dm-2  11520000 6200000   5320000  54% /data
        """.trimIndent()
        assertEquals(5320000L, TvPackageParser.parseDfAvailableKb(dfOut))
        assertEquals("5.07 GB", TvPackageParser.formatStorageKb(5320000L))
        assertEquals("256.0 MB", TvPackageParser.formatStorageKb(262144L))
        assertEquals("512 KB", TvPackageParser.formatStorageKb(512L))
    }
}
