# Frostgate (FreezeDrop)

Per-app "selective offline" controller. Local VpnService, no servers, event-driven.

## Build
1. Open this folder in Android Studio (Ladybug or newer), let Gradle sync. Bump plugin/library versions if prompted.
2. Run on a real device with Android 12+ (VPN behaviour is unreliable on emulators).

## Use
Freeze an app on Home, approve the one-time VPN dialog, done. Release from Home or the Vault.
Optional: Settings > VPN > Frostgate > gear > Always-on VPN (leave "Block connections without VPN" OFF)
restores freeze mode after reboot without any boot receiver.
