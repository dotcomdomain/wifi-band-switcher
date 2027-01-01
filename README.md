# Wi-Fi Band Switcher

A small Android utility for rooted ARM64 Galaxy Note9 phones. Choose Automatic, 5 GHz only or 2.4 GHz only. The top panel shows the actual connection. A checkmark identifies the saved driver preference. Tap a mode to apply it and reassociate. Switching can briefly interrupt network access.

## Requirements

This build expects Magisk, wlan0, a supplicant control socket at `/data/vendor/wifi/wpa/sockets/wlan0` and driver support for SETBAND. It uses a live SELinux rule allowing the supplicant to reply to Magisk datagram sockets. Only grant root to a build you trust. The boot receiver attempts to restore a fixed band when Wi-Fi is enabled.

## Build in ARM64 Termux

Install OpenJDK 21, clang, aapt2 and zip. Place the Android 34 platform jar in `~/android-sdk/android-34/android.jar` and the Android 36.0.0 build tools under `~/android-sdk/build-tools/36.0.0`. Run `sh build.sh`. The signed APK is written to `build/wifi-band-switcher.apk`.

The first local build creates a development keystore with a default password. Keep it private and backed up for future upgrades. A locally generated key cannot update an installation signed with a different key.
