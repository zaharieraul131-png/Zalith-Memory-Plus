# Zalith Memory+

A community development fork of [Zalith Launcher 2](https://github.com/ZalithLauncher/ZalithLauncher2) exploring clearer Android memory reporting and safer Minecraft Java heap allocation, with a particular test target of the HONOR 70 Lite (4 GB physical RAM + 3 GB HONOR RAM Turbo).

> **Important:** RAM Turbo / memory expansion is not equivalent to physical RAM. It may use compressed memory, storage-backed swap, or vendor-specific mechanisms. Android does not provide a universal public API that reports a vendor's advertised expansion amount as memory available to an individual app. This project will not pretend that virtual memory is physical RAM or automatically add it to Minecraft's `-Xmx`.

## Goals

- Report physical RAM using Android's `ActivityManager.MemoryInfo`.
- Report total and currently available physical RAM using Android's `ActivityManager.MemoryInfo`.
- Report total and currently used Linux swap when exposed through `/proc/meminfo`.
- Show Android's current low-memory warning state from `ActivityManager.MemoryInfo`.
- Clearly distinguish physical RAM, swap, and the JVM heap limit.
- Keep all memory diagnostics off the UI thread.
- Investigate whether HONOR devices expose RAM Turbo information through a supported system interface.
- Improve memory allocation guidance without recommending unsafe heap sizes.
- Preserve upstream Zalith Launcher functionality and make changes in isolated, reviewable commits.

## Current implementation

On the `feature/memory-diagnostics` branch:

- Added `MemoryDiagnostics.kt`, which reads total/available physical memory from Android and `SwapTotal` / `SwapFree` from `/proc/meminfo`.
- Added a diagnostics card to the Game settings screen showing total physical RAM, currently available physical RAM, Android's low-memory state, total swap, and currently used swap.
- Added localized English labels and translator context comments.
- Reads Android memory information on a background dispatcher so the settings UI is not blocked.
- Retains the upstream physical-RAM-based allocation ceiling; swap is diagnostic-only and is never added to `-Xmx`.

The diagnostics reader runs on `Dispatchers.IO`. If Android restricts access to `/proc/meminfo`, swap is shown as unavailable rather than guessed.

## Safety and limitations

- It does **not** make Android or the kernel expose HONOR RAM Turbo as additional physical RAM.
- It does **not** increase the amount of memory physically installed in the phone.
- It does **not** automatically increase Minecraft's Java heap based on swap.
- It has **not yet been verified by a successful CI build or on-device test**.

These are deliberate safety boundaries. Increasing `-Xmx` too far can make Android kill the launcher or Minecraft, and swap-backed memory is much slower than physical RAM.

## Build

The project uses the upstream Gradle wrapper and GitHub Actions workflow. Use JDK 21 and the repository's documented Android / Rust toolchain requirements.

To build the debug APK locally:

```bash
chmod +x gradlew
./gradlew ZalithLauncher:assembleDebug
```

The upstream CI workflow also builds architecture variants. Check the **Actions** tab for build status and downloadable artifacts after a workflow run completes.

## Testing plan

1. Build the debug APK successfully.
2. Install it on the HONOR 70 Lite running Android 14.
3. Open Game Settings and record physical RAM and swap values.
4. Compare the reported swap values with Android's RAM Turbo setting and available system diagnostics.
5. Repeat with RAM Turbo disabled/enabled if the device allows it, rebooting when required.
6. Verify that inaccessible or absent swap data is handled gracefully.
7. Test Minecraft with conservative heap settings and inspect Android low-memory kills / launcher logs before changing allocation policy.

## Project status

**Experimental / ready for device testing once CI produces an APK.** The branch contains physical-RAM and swap diagnostics, but it has not yet been verified by a successful CI build or on-device test. HONOR-specific RAM Turbo attribution is not implemented because the public Android interfaces do not reliably expose the vendor feature as a separate value.

## Upstream and licensing

This repository is based on Zalith Launcher 2. Preserve all upstream copyright and license notices. See [LICENSE](LICENSE) and the upstream repository for the applicable GPL terms.

- Upstream: https://github.com/ZalithLauncher/ZalithLauncher2
- Development branch: `feature/memory-diagnostics`
