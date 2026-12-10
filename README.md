# HakuX-Advanced 5.3

An unofficial Android arm64 fork of [rfandango/hakuX](https://github.com/rfandango/hakuX).
AI was a significant factor in the development of this project.
Original authors, contributors and dependency licenses retain their attribution.

## Controls and Graphics

5.3 adds per-game controller profiles and easier access to graphics settings.
Open a game's menu in the library, or pause a running game, and choose **Controls**
or **Graphics**.

- Controls inherit global mappings until customized. Disable customization to keep
  mappings saved while using global settings; Reset to global removes only that
  game's mappings. Player assignments, hotkeys and touch layout remain global.
- Mapping edits reload when returning to gameplay. Axis inversion, deadzones,
  thresholds, face-button swap and input testing are available.
- Graphics groups display/render settings, RenderUpdate, Slang shaders, console
  video and compatibility access. Startup settings require a cold launch.
- Reset display affects the displayed graphics overrides. Shader and Advanced
  resets are separate. A selected shader does not guarantee GPU compatibility.

## Installation

Install the signed arm64 APK over the existing Advanced app. Android version is
`1.3.0-advanced5.30`, version code **50**; package is `com.rfandango.haku_x.themes`.
The release is branded 5.3; internal version 5.30 sorts after 5.21.1 for updates.
The original signing certificate is retained. Back up saves and settings first.

The native emulator and bundled compatibility assets are unchanged from 5.21.1.
Existing Halo, Jade Empire, Republic Commando and Rogue Trooper compatibility
behavior is retained. Online protection continues to block trainers.

## Validation and limits

Automated build/signature results accompany the APK in `VALIDATION-5.3.json`.
Release 5.3 was accepted by the project owner on December 10, 2026.
Device-specific results were not supplied with that acceptance.
Check two games with different mappings, persistence after restart, disable/reset,
controller reconnect, and graphics changes after returning to gameplay.
Regression-test the four compatibility titles and trainer blocking online.

No renderer speed increase or new game-compatibility fix is claimed in 5.3.

[Changelog](CHANGELOG.md) · [Release notes](docs/releases/5.3.md) ·
[Compatibility](docs/COMPATIBILITY.md) · [Mod format](mods/README.md) ·
[Rendering reference](docs/EXPERIMENTAL5.2.md)
