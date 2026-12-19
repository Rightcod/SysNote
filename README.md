# SysNote

SysNote is a KernelSU-based root management project for Android, with a dedicated
phone interface and a Wear OS companion interface.

[![Latest release](https://img.shields.io/github/v/release/Rightcod/SysNote?label=Release&logo=github)](https://github.com/Rightcod/SysNote/releases/latest)
[![Build Manager](https://github.com/Rightcod/SysNote/actions/workflows/build-manager.yml/badge.svg?branch=main)](https://github.com/Rightcod/SysNote/actions/workflows/build-manager.yml)
[![License: GPL-3.0](https://img.shields.io/badge/License-GPL-3.0-blue.svg)](LICENSE)

> SysNote modifies kernel and root-management components. Install only builds
> intended for your device and maintain a tested recovery and backup plan.

## Features

- Kernel-based `su` and root access management
- Pluggable, systemless module support through a metamodule architecture
- App Profiles for controlling an application's root access
- Mobile and Wear OS manager applications
- Superuser request and permission management
- Module management, downloads, updates, and search
- Companion-device and remote-interface support
- Android ABI builds for `arm64-v8a`, `armeabi-v7a`, `x86_64`, and `riscv64`

## Compatibility

- Android: the manager modules set a minimum SDK level of Android 8.0 (API 26).
- GKI: GKI 2.0 kernels, especially Android kernels 5.10 and newer, are the primary supported target.
- Other kernels: older or non-GKI kernels may require a manual kernel build and are not guaranteed to work.
- Architecture: `arm64-v8a`, `armeabi-v7a`, `x86_64`, and `riscv64` are included as build targets.
- SUSFS: use only a SUSFS backport compatible with the target kernel and build.

Kernel compatibility and required hook behavior depend on the device, Android
version, kernel source, ABI, and build configuration. Verify these details
before installing an APK or kernel image.

## Downloads

Get the newest stable package from the
[Releases page](https://github.com/Rightcod/SysNote/releases/latest).

GitHub Actions builds may also be available from the
[Build Manager workflow](https://github.com/Rightcod/SysNote/actions/workflows/build-manager.yml).
Development builds can differ from releases and should be used for testing only.

## Installation

1. Download the package for the target form factor and ABI.
2. Back up important data and confirm that the kernel package supports the
   device and Android version.
3. Install or flash the compatible kernel/build using the recovery or bootloader
   procedure recommended by the device maintainer.
4. Install the SysNote APK and grant the permissions required for its features.

Do not mix unrelated kernel, userspace, and manager builds unless their
compatibility is documented for the intended combination.

## Building from source

### Requirements

- Android SDK and Android NDK
- JDK 21
- Rust with Android targets
- `cross` for cross-compiling userspace components
- `just` for the convenience recipes

The Android build is rooted in `manager/`. The Gradle project includes:

- `:common` - shared code and resources
- `:mobile` - phone application
- `:wear` - Wear OS application

### Build userspace and Android apps

From the repository root:

```bash
just build_manager
```

This builds the ARM64 `ksud` binary, copies it into the Android JNI library
directory, and creates debug APKs for the mobile and Wear modules.

To build an application module directly:

```bash
cd manager
./gradlew :mobile:assembleDebug
./gradlew :wear:assembleDebug
```

Build one release application with:

```bash
cd manager
./gradlew :mobile:assembleRelease
# or
./gradlew :wear:assembleRelease
```

APK outputs are written below `manager/mobile/build/outputs/apk/` or
`manager/wear/build/outputs/apk/`. Release mappings, when generated, are
written below the corresponding `build/outputs/mapping/` directory.

### Run checks

Run the Android lint checks that match the project configuration:

```bash
cd manager
./gradlew :common:lintDebug :mobile:lintDebug :wear:lintDebug
```

Format Kotlin and Gradle Kotlin files with Spotless:

```bash
cd manager
./gradlew spotlessApply
```

## Repository layout

| Path | Purpose |
| --- | --- |
| `kernel/` | Kernel-side implementation and build configuration |
| `userspace/` | Rust userspace tools, including `ksud` and `ksuinit` |
| `uapi/` | Userspace API and system-call headers |
| `manager/` | Android phone and Wear OS applications |
| `docs/` | Project assets and project documentation |
| `scripts/` | Build and integration utilities |
| `js/` | JavaScript package and module-related definitions |

## Contributing

Bug reports, feature requests, and code changes are welcome. Read
[CONTRIBUTING.md](CONTRIBUTING.md) before submitting a contribution.

Please include device details, Android/kernel versions, build type, exact
reproduction steps, and relevant logs when reporting a problem.

## Security

Report vulnerabilities privately through
[GitHub Security Advisories](https://github.com/Rightcod/SysNote/security/advisories/new).
Read [SECURITY.md](SECURITY.md) for the upstream security-reporting policy.

## License

- `kernel/` and `uapi/` are licensed under GPL-2.0-only.
- UAPI headers also include the Linux syscall exception.
- Source code outside those directories is licensed under GPL-3.0-or-later,
  unless a more specific license applies.
- The designated artwork and visual assets are governed separately by
  [ASSETS_LICENSE.md](ASSETS_LICENSE.md).

The complete GPL-3.0 license text is available in [LICENSE](LICENSE).

## Credits

SysNote is derived from the KernelSU ecosystem and includes work from upstream
and downstream projects, including:

- [KernelSU](https://github.com/tiann/KernelSU)
- [SukiSU-Ultra](https://github.com/SukiSU-Ultra/SukiSU-Ultra)
- [BakaSU](https://github.com/Baka-SU/BakaSU)
- [Kernel Assisted Superuser](https://git.zx2c4.com/kernel-assisted-superuser/about/)
- [Magisk](https://github.com/topjohnwu/Magisk)
