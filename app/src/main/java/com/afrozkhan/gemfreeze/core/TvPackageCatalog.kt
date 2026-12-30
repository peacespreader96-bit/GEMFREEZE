package com.afrozkhan.gemfreeze.core

enum class SafetyTier {
    SAFE_BLOAT,
    CAUTION,
    CRITICAL_PROTECTED,
    UNKNOWN
}

data class PackageMetadata(
    val packageName: String,
    val label: String,
    val tier: SafetyTier,
    val note: String
)

/**
 * Verified package classification catalog for 2021-2022 Indian Redmi Smart TVs
 * (X43, X50, X55, X65, Redmi Smart TV 32/43 on Android TV 10/11 + PatchWall 4).
 */
object TvPackageCatalog {

    private val exactEntries: Map<String, PackageMetadata> = listOf(
        // --- TIER 1: SAFE_BLOAT (Verified safe to freeze via pm disable-user --user 0) ---
        PackageMetadata("com.miui.tv.analytics", "MIUI TV Analytics", SafetyTier.SAFE_BLOAT, "Xiaomi background telemetry tracker."),
        PackageMetadata("com.xiaomi.statistic", "Xiaomi Statistics", SafetyTier.SAFE_BLOAT, "Xiaomi usage statistics uploader."),
        PackageMetadata("com.google.android.feedback", "Google Feedback", SafetyTier.SAFE_BLOAT, "Google crash/feedback sender."),
        PackageMetadata("com.google.android.tv.bugreportsender", "TV Bug Report Sender", SafetyTier.SAFE_BLOAT, "Background diagnostic log uploader."),
        PackageMetadata("com.android.tv.feedbackconsent", "TV Feedback Consent", SafetyTier.SAFE_BLOAT, "Feedback consent prompt service."),
        PackageMetadata("com.android.adservices.api", "Android Ad Services", SafetyTier.SAFE_BLOAT, "Ad-targeting framework service."),
        PackageMetadata("com.android.ondevicepersonalization.services", "On-Device Personalization", SafetyTier.SAFE_BLOAT, "Background ad personalization service."),
        PackageMetadata("com.android.federatedcompute.services", "Federated Compute", SafetyTier.SAFE_BLOAT, "On-device ML telemetry service."),
        PackageMetadata("com.mitv.tvhome.michannel", "PatchWall Mi Channel", SafetyTier.SAFE_BLOAT, "PatchWall promo rows in Android TV Home."),
        PackageMetadata("com.mitv.tvhome.mitvplus", "Xiaomi TV+ FAST", SafetyTier.SAFE_BLOAT, "Ad-supported Xiaomi FAST channels."),
        PackageMetadata("com.mitv.tvhome.oemtab", "PatchWall OEM Tab", SafetyTier.SAFE_BLOAT, "Xiaomi promotional launcher tab."),
        PackageMetadata("com.xm.webcontent", "Xiaomi Web Promo", SafetyTier.SAFE_BLOAT, "Serves Xiaomi promotional web cards."),
        PackageMetadata("com.xiaomi.floatingframe", "Xiaomi Floating Frame", SafetyTier.SAFE_BLOAT, "Floating promo overlay service."),
        PackageMetadata("android.autoinstalls.config.xiaomi.amelie", "Xiaomi Auto-Installs", SafetyTier.SAFE_BLOAT, "Partner bloat auto-installer config."),
        PackageMetadata("android.autoinstalls.config.xioami.mibox3", "Xiaomi Auto-Installs (Stub)", SafetyTier.SAFE_BLOAT, "Legacy partner auto-installer stub."),
        PackageMetadata("com.google.android.tvrecommendations", "Android TV Recommendations", SafetyTier.SAFE_BLOAT, "Sponsored/recommendation rows on Home."),
        PackageMetadata("com.google.android.leanbacklauncher.recommendations", "Leanback Recommendations", SafetyTier.SAFE_BLOAT, "Legacy recommendation provider."),
        PackageMetadata("com.google.android.partnersetup", "Google Partner Setup", SafetyTier.SAFE_BLOAT, "Post-setup partner provisioning helper."),
        PackageMetadata("com.xiaomi.mitv.tvmanager", "TV Manager Cleaner", SafetyTier.SAFE_BLOAT, "Background RAM cleaner that can cause stutter."),
        PackageMetadata("com.xiaomo.tv.milegal", "Xiaomi Legal & Privacy", SafetyTier.SAFE_BLOAT, "Static legal/privacy notice screens."),
        PackageMetadata("co.sensara.tv.mitv", "Sensara Live TV EPG", SafetyTier.SAFE_BLOAT, "Indian PatchWall Live TV guide (~13 MB RAM)."),
        PackageMetadata("co.sensara.tv.mitv.res", "Sensara EPG Resources", SafetyTier.SAFE_BLOAT, "Resource overlay for Sensara EPG."),
        PackageMetadata("fusion.android.tv.demo", "Retail Demo Mode", SafetyTier.SAFE_BLOAT, "In-store retail demo package."),
        PackageMetadata("com.mstar.android.tv.disclaimercustomization", "Vendor Disclaimer", SafetyTier.SAFE_BLOAT, "First-boot vendor disclaimer screen."),
        PackageMetadata("com.mediatek.wwtv.webview", "MediaTek TV WebView", SafetyTier.SAFE_BLOAT, "Unused vendor WebView shell (not System WebView)."),
        PackageMetadata("com.mitv.dream", "Mi Wallpaper Screensaver", SafetyTier.SAFE_BLOAT, "Xiaomi Daydream screensaver."),
        PackageMetadata("com.google.android.backdrop", "Google Ambient Mode", SafetyTier.SAFE_BLOAT, "Ambient backdrop slideshow."),
        PackageMetadata("com.android.dreams.basic", "Basic Screensavers", SafetyTier.SAFE_BLOAT, "Stock AOSP basic screensavers."),
        PackageMetadata("com.xiaomi.mimusic2", "Mi Music", SafetyTier.SAFE_BLOAT, "Preinstalled Xiaomi music player."),
        PackageMetadata("com.mitv.gallery", "Mi Gallery", SafetyTier.SAFE_BLOAT, "Preinstalled photo gallery."),
        PackageMetadata("com.mitv.videoplayer", "Mi Video Player", SafetyTier.SAFE_BLOAT, "Stock local video player (use VLC/Nova/Kodi)."),
        PackageMetadata("com.xiaomi.mitv.mediaexplorer", "Mi Media Explorer", SafetyTier.SAFE_BLOAT, "Stock USB file browser."),
        PackageMetadata("com.xiaomi.mitv.handbook", "Mi TV Handbook", SafetyTier.SAFE_BLOAT, "Built-in user manual."),
        PackageMetadata("com.xiaomi.mitv.shop", "Xiaomi TV Store", SafetyTier.SAFE_BLOAT, "Xiaomi proprietary app store (Play Store stays intact)."),
        PackageMetadata("com.mitv.tvlock", "Xiaomi Parental Lock", SafetyTier.SAFE_BLOAT, "Parental PIN lock utility."),
        PackageMetadata("com.mitv.milinkservice", "Mi Cast / MiLink", SafetyTier.SAFE_BLOAT, "Xiaomi casting receiver (Chromecast stays intact)."),
        PackageMetadata("com.xiaomi.mitv.smartshare", "Xiaomi Miracast", SafetyTier.SAFE_BLOAT, "Miracast screen mirroring receiver."),
        PackageMetadata("com.xiaomi.wfdsinkhelperservice", "Miracast Sink Helper", SafetyTier.SAFE_BLOAT, "Helper for Miracast screen mirroring."),
        PackageMetadata("com.xiaomi.mi_connect_service", "Mi Connect Service", SafetyTier.SAFE_BLOAT, "Xiaomi cross-device discovery daemon."),
        PackageMetadata("com.google.android.play.games", "Google Play Games", SafetyTier.SAFE_BLOAT, "Preinstalled gaming hub."),
        PackageMetadata("com.google.android.videos", "Play Movies & TV", SafetyTier.SAFE_BLOAT, "Deprecated Play Movies app."),
        PackageMetadata("com.google.android.music", "Google Play Music", SafetyTier.SAFE_BLOAT, "Defunct Play Music stub."),
        PackageMetadata("com.google.android.youtube.tvmusic", "YouTube Music TV", SafetyTier.SAFE_BLOAT, "Preinstalled YouTube Music client."),
        PackageMetadata("com.google.android.syncadapters.calendar", "Calendar Sync", SafetyTier.SAFE_BLOAT, "Unused calendar sync adapter."),
        PackageMetadata("com.android.printspooler", "Print Spooler", SafetyTier.SAFE_BLOAT, "Unused Android print service."),
        PackageMetadata("com.android.providers.calendar", "Calendar Provider", SafetyTier.SAFE_BLOAT, "Unused calendar storage provider."),
        PackageMetadata("com.graymatrix.did", "ZEE5", SafetyTier.SAFE_BLOAT, "Preinstalled Indian OTT app."),
        PackageMetadata("com.sonyliv", "SonyLIV", SafetyTier.SAFE_BLOAT, "Preinstalled Indian OTT app."),
        PackageMetadata("in.startv.hotstar", "JioHotstar / Hotstar", SafetyTier.SAFE_BLOAT, "Preinstalled Indian OTT app."),
        PackageMetadata("tv.airtel.xstream.tvapp", "Airtel Xstream Play", SafetyTier.SAFE_BLOAT, "Preinstalled Indian OTT app."),
        PackageMetadata("com.lionsgateplay.videoapp", "Lionsgate Play", SafetyTier.SAFE_BLOAT, "Preinstalled Indian OTT app."),
        PackageMetadata("com.amazon.amazonvideo.livingroom", "Prime Video", SafetyTier.SAFE_BLOAT, "Preinstalled OTT (disables Prime remote key)."),
        PackageMetadata("com.mstar.netflixobserver", "Netflix Prelaunch", SafetyTier.SAFE_BLOAT, "Preloads Netflix at boot (~130 MB RAM)."),

        // --- TIER 2: CAUTION (Requires explicit confirmation / replacement launcher) ---
        PackageMetadata("com.mitv.tvhome", "PatchWall Core", SafetyTier.CAUTION, "Core PatchWall launcher package (reversible via install-existing if OEM-protected)."),
        PackageMetadata("com.mitv.tvhome.launcher", "PatchWall Launcher", SafetyTier.CAUTION, "Alternate PatchWall launcher variant."),
        PackageMetadata("com.xiaomi.mitv.tvhome", "Xiaomi TV Home", SafetyTier.CAUTION, "Xiaomi Home / PatchWall wrapper package."),
        PackageMetadata("com.miui.systemAdSolution", "MIUI System Ads", SafetyTier.SAFE_BLOAT, "Xiaomi background ad-serving daemon."),
        PackageMetadata("com.xiaomi.discover", "Xiaomi System App Updater", SafetyTier.SAFE_BLOAT, "Background Xiaomi app updater."),
        PackageMetadata("com.xiaomi.mipicks", "GetApps / Mi Picks", SafetyTier.SAFE_BLOAT, "Xiaomi promotional app store."),
        PackageMetadata("com.mitv.tvhome.atv", "PatchWall Home (ATV)", SafetyTier.CAUTION, "Disables PatchWall UI & boot banner; physical PatchWall button stops working unless remapped."),
        PackageMetadata("com.google.android.tvlauncher", "Android TV Home", SafetyTier.CAUTION, "Install & set a replacement launcher (e.g. Projectivy) FIRST, or TV boots to a blank screen."),
        PackageMetadata("com.google.android.leanbacklauncher", "Legacy Leanback Home", SafetyTier.CAUTION, "Only freeze after verifying a replacement launcher owns HOME."),
        PackageMetadata("com.google.android.tungsten.setupwraith", "Android TV Setup Wizard", SafetyTier.CAUTION, "TRAP: Often owns saved Wi-Fi credentials on Redmi TV—freezing may wipe Wi-Fi!"),
        PackageMetadata("com.google.android.apps.mediashell", "Chromecast Built-in", SafetyTier.CAUTION, "Freezing disables Chromecast casting from phones."),
        PackageMetadata("com.google.android.katniss", "Google Assistant", SafetyTier.CAUTION, "Freezing disables voice search / remote mic button."),
        PackageMetadata("com.xiaomi.mitv.updateservice", "Xiaomi OTA Updater", SafetyTier.CAUTION, "Freezing stops firmware OTA updates."),

        // --- TIER 3: CRITICAL_PROTECTED (Locked — NEVER allow freezing) ---
        PackageMetadata("android", "Android System", SafetyTier.CRITICAL_PROTECTED, "Core OS framework."),
        PackageMetadata("com.android.systemui", "System UI", SafetyTier.CRITICAL_PROTECTED, "Volume overlays, dialogs, and window chrome."),
        PackageMetadata("com.android.tv.settings", "Android TV Settings", SafetyTier.CRITICAL_PROTECTED, "Settings UI & FallbackHome recovery."),
        PackageMetadata("com.android.tv", "Android Live TV", SafetyTier.CRITICAL_PROTECTED, "SelectInputActivity & Live TV surface."),
        PackageMetadata("com.android.providers.tv", "TV Content Provider", SafetyTier.CRITICAL_PROTECTED, "Core HDMI/channel input database."),
        PackageMetadata("com.android.bluetooth", "Android Bluetooth", SafetyTier.CRITICAL_PROTECTED, "Required for Bluetooth remote & audio."),
        PackageMetadata("com.mi.bluetooth", "Xiaomi Bluetooth", SafetyTier.CRITICAL_PROTECTED, "Xiaomi BT stack for voice remote."),
        PackageMetadata("com.google.android.tv.remote.service", "Android TV Remote Service", SafetyTier.CRITICAL_PROTECTED, "Handles BT remote mic & phone remote."),
        PackageMetadata("com.xiaomi.android.tvsetup.partnercustomizer", "Xiaomi Partner Customizer", SafetyTier.CRITICAL_PROTECTED, "CRITICAL: Hosts BleRcActivity (BT remote pairing) & GlobalKeyReceiver."),
        PackageMetadata("com.xiaomi.mitv.smartpanel", "Xiaomi Quick Panel", SafetyTier.CRITICAL_PROTECTED, "Menu-button source switcher & quick tiles."),
        PackageMetadata("mitv.service", "Xiaomi TV Core Service", SafetyTier.CRITICAL_PROTECTED, "Core Xiaomi hardware/TV bridge."),
        PackageMetadata("com.mitv.overseaservice", "Xiaomi Overseas Service", SafetyTier.CRITICAL_PROTECTED, "Hardware remote key dispatcher service."),
        PackageMetadata("com.xiaomi.tvqs.overseas", "Xiaomi Quick Settings", SafetyTier.CRITICAL_PROTECTED, "Quick settings overlay receivers."),
        PackageMetadata("com.mediatek.tvinput", "MediaTek TV Input", SafetyTier.CRITICAL_PROTECTED, "HDMI 1-3, AV & tuner inputs on MediaTek Redmi TVs."),
        PackageMetadata("com.mediatek.tv.service", "MediaTek TV Service", SafetyTier.CRITICAL_PROTECTED, "MediaTek hardware TV & picture daemon."),
        PackageMetadata("com.mediatek.wwtv.tvcenter", "MediaTek Live TV Center", SafetyTier.CRITICAL_PROTECTED, "HDMI/Live TV display surface."),
        PackageMetadata("com.mitv.livetv.ci_mediatek", "MediaTek CI Module", SafetyTier.CRITICAL_PROTECTED, "Tuner/CI hardware subsystem."),
        PackageMetadata("com.mediatek.hotkey.dispatcher", "MediaTek Hotkey Dispatcher", SafetyTier.CRITICAL_PROTECTED, "Global hardware remote key routing."),
        PackageMetadata("mediatek.factorymenu.ui", "MediaTek Factory Menu", SafetyTier.CRITICAL_PROTECTED, "Panel hardware calibration menu."),
        PackageMetadata("com.droidlogic.tvinput", "Droidlogic TV Input", SafetyTier.CRITICAL_PROTECTED, "HDMI 1-3 & AV inputs on Amlogic sets."),
        PackageMetadata("com.droidlogic.droidlivetv", "Droidlogic Live TV", SafetyTier.CRITICAL_PROTECTED, "Amlogic Live TV & input viewer."),
        PackageMetadata("com.droidlogic.droidlivetvsettings", "Droidlogic TV Settings", SafetyTier.CRITICAL_PROTECTED, "Amlogic TV/input settings backend."),
        PackageMetadata("com.droidlogic.tv.settings", "Droidlogic Picture/Audio", SafetyTier.CRITICAL_PROTECTED, "Amlogic display/sound calibration."),
        PackageMetadata("com.google.android.gms", "Google Play Services", SafetyTier.CAUTION, "Freezing stops Google sign-in, Play Store, Chromecast, and some DRM/OTT apps."),
        PackageMetadata("com.google.android.gsf", "Google Services Framework", SafetyTier.CAUTION, "Backend for Google Play Services; only freeze if also freezing GMS/Play Store."),
        PackageMetadata("com.android.vending", "Google Play Store", SafetyTier.CAUTION, "Freezing disables Play Store app updates/installs (sideloading APKs still works)."),
        PackageMetadata("com.google.android.webview", "Android System WebView", SafetyTier.CRITICAL_PROTECTED, "Shared web engine for streaming logins."),
        PackageMetadata("com.android.packageinstaller", "Package Installer", SafetyTier.CRITICAL_PROTECTED, "Required to install/update apps."),
        PackageMetadata("com.google.android.packageinstaller", "Google Package Installer", SafetyTier.CRITICAL_PROTECTED, "Required to install/update apps."),
        PackageMetadata("com.android.shell", "ADB Shell", SafetyTier.CRITICAL_PROTECTED, "Disabling breaks ADB access permanently until factory reset."),
        PackageMetadata("com.android.settings", "Android Settings", SafetyTier.CRITICAL_PROTECTED, "Core system settings."),
        PackageMetadata("com.android.providers.settings", "Settings Storage", SafetyTier.CRITICAL_PROTECTED, "Stores Wi-Fi, ADB, and system preferences.")
    ).associateBy { it.packageName }

    private val protectedPrefixes = listOf(
        "com.android.providers.settings",
        "com.android.providers.media",
        "com.android.inputmethod",
        "com.google.android.inputmethod",
        "com.mediatek.tv",
        "com.droidlogic.tv",
        "com.droidlogic.hdmi"
    )

    fun classify(packageName: String): PackageMetadata {
        exactEntries[packageName]?.let { return it }

        if (protectedPrefixes.any { packageName.startsWith(it) } ||
            packageName.contains("tvinput", ignoreCase = true) ||
            packageName.contains("hdmi", ignoreCase = true)
        ) {
            return PackageMetadata(
                packageName = packageName,
                label = prettifyPackage(packageName),
                tier = SafetyTier.CRITICAL_PROTECTED,
                note = "Protected by TV input/system safety rule."
            )
        }

        return PackageMetadata(
            packageName = packageName,
            label = prettifyPackage(packageName),
            tier = SafetyTier.UNKNOWN,
            note = "Unclassified package — verify before freezing."
        )
    }

    fun isProtected(packageName: String): Boolean =
        classify(packageName).tier == SafetyTier.CRITICAL_PROTECTED

    fun prettifyPackage(packageName: String): String {
        val tail = packageName.substringAfterLast('.').ifBlank { packageName }
        return tail.replace('_', ' ')
            .replace('-', ' ')
            .split(' ')
            .filter { it.isNotBlank() }
            .joinToString(" ") { part ->
                part.replaceFirstChar { ch -> ch.uppercase() }
            }
    }

    fun allExactEntries(): Collection<PackageMetadata> = exactEntries.values
}
