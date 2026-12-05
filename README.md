# AnimChanger

**AnimChanger** — early root-enabled Android animation-control app by **@whoisfadi**.

## MVP 0.1.0
- Requests root through `su` and verifies `uid=0`.
- Displays manufacturer, model and Android version.
- Applies presets to Android's three global animation duration scales:
  - `window_animation_scale`
  - `transition_animation_scale`
  - `animator_duration_scale`
- Reset button sets all three scales to `1.0`.
- Changes normally take effect without reboot.

## Important limitation
The iOS 16/17/18-labelled presets are **style-inspired duration presets only**. Android's global scale settings change timing, not animation curves, transitions, or visual effects. Genuine iOS-like or OEM-specific transitions require framework/overlay implementations and device-specific testing. They are not included in this MVP.

XOS, HiOS, ColorOS, OxygenOS, One UI, realme UI and OriginOS are planned compatibility targets, not verified implementations.

## Build
Open in Android Studio or a compatible Android Gradle environment:
```bash
gradle assembleDebug
```
APK: `app/build/outputs/apk/debug/app-debug.apk`

Termux-only Android builds require a configured Android SDK/build-tools environment. AndroidIDE may be easier.

## Safety
- Review root prompts carefully.
- Test on a spare device first.
- This MVP only writes three global animation-scale settings. It does not edit `/system`, `/vendor`, framework resources or SystemUI.
- Back up important data before root customization.
