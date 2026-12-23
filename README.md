# Glass Toggle

Turn on ColorOS frosted glass blur without root or a PC (Android 16-17).

Download the latest APK from [Releases](https://github.com/amitxd75/glass-toggle/releases).

## What it does
ColorOS resets `debug.*` blur properties every time you reboot. Glass Toggle turns Wireless debugging on briefly, applies the blur tweaks over local ADB, restarts SystemUI, turns Wireless debugging back off, and closes itself.

<details>
<summary>Included tweaks</summary>

- Gaussian blur (`debug.systemui.gaussblur_level = 1`)
- Live Alerts blur (`debug.systemui.anim_level = 1`)
- Material blur (`system_material_blur_enable = 1`)
- Window blurs (`disable_window_blurs = 0`)
- Wallpaper app-open blur (`animationBlurrySwitch = 1`, off by default)
- SystemUI reload (`am crash com.android.systemui`)

</details>

It also has:
- A **Glass UI** Quick Settings tile for one-tap toggle
- **Auto-apply on reboot** (on by default, optional)
- **Auto-hide Developer options** (off by default, optional)

## How to use
1. Install `GlassToggle-v*.apk` on an arm64 ColorOS phone running Android 16-17.
2. Open the app, tap **Open settings**, turn on **Wireless debugging**, and tap **Pair device with pairing code**.
3. Tap **Start pairing notification** in Glass Toggle, pull down the shade, and type the 6-digit code (or enter it in split-screen).
4. Once paired, the app grants itself `WRITE_SECURE_SETTINGS`, whitelists itself from Doze, and hides the setup card.
5. Tap **Apply blur** (or add the **Glass UI** tile to Control Center).

After a reboot, Android takes around 30 to 40 seconds after unlock to send `BOOT_COMPLETED`, so auto-apply runs right after that. If you want it instant instead, turn off **Auto-apply on reboot** and tap the Quick Settings tile.
