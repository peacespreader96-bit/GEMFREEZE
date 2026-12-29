# GEMFREEZE

Focused phone-to-TV batch app freezer built for **Indian Redmi Smart TVs (2021-2022 X43/X50/X55/X65 & Redmi Smart TV 32/43)** over Wi-Fi Network ADB (`IP:5555`).

## Features
- **LAN Auto-Discovery + Direct TCP Connect (`kadb 2.2.0`):** Scans your Wi-Fi `/24` subnet for port `5555` or connects directly by IP, with a 45-second first-connect window for the TV's RSA prompt.
- **Verified Indian Redmi TV Safety Tiers:**
  - **SAFE BLOAT (1-Tap Select):** 50+ verified telemetry, PatchWall promo, Sensara EPG, and preinstalled OTT packages.
  - **CAUTION:** Launchers (`com.mitv.tvhome.atv`, `com.google.android.tvlauncher`) and `setupwraith` (warns about saved Wi-Fi ownership) require explicit confirmation.
  - **LOCKED (`CRITICAL_PROTECTED`):** Hard-locks HDMI inputs (`com.mediatek.tvinput`, `com.droidlogic.tvinput`), Bluetooth remote pairing (`com.xiaomi.android.tvsetup.partnercustomizer`, `com.mi.bluetooth`), Settings, SystemUI, and ADB Shell so batch select can never brick the TV.
- **Safe Reversible Batch Engine:** Runs `pm disable-user --user 0` to freeze and `pm enable` / `cmd package install-existing` to restore, detects OEM `SecurityException` gracefully, and re-syncs ground-truth package state after every run.

## Redmi TV Setup (One-Time)
1. On your Redmi TV: **Settings -> Device Preferences -> About -> Build** (press OK 7 times).
2. Go to **Developer Options -> USB Debugging -> ON**.
3. Open **GEMFREEZE** on your phone (same Wi-Fi), tap **Scan Wi-Fi** (or enter the TV IP), and tap **Connect TV**.
4. Tap **Always allow** on the TV screen when the RSA prompt appears.
5. Tap **1-Tap Safe Bloat -> Freeze**.

## Build
```bash
./gradlew testDebugUnitTest assembleDebug --no-daemon
```
