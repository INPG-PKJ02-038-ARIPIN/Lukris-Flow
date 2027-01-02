# Lukris Flow Native 2 · Preview

Separate application IDs and local projects. Keep 8.7 for legacy jobs. The new editor has no browser host. Android uses platform Views, MediaPlayer, MediaCodec, EGL and MediaMuxer. Windows uses WPF, Media Foundation and the .NET Framework 4.8 runtime. Media paths and permissions stay local. JSON and .flow2 are experimental and do not read 8.7 archives.

* Android 10+ — use Android SDK 35 with build-tools 35.0.0, JDK 17, zip, unzip and OpenSSL. Run `bash native2/android/build.sh`.
* Windows x64 — use PowerShell 7 and .NET Framework 4.8 targeting pack. Run `./native2/windows/build.ps1`.
* Outputs go to native2/out. Every push and workflow dispatch builds two downloadable artifacts in Actions. BUILD_NUMBER follows the workflow run number. No upload to app stores.
* Main branch APK signing accepts a dedicated PKCS12 keystore with a single signing entry, via the repository secrets LUKRIS_KEYSTORE_B64 and LUKRIS_KEYSTORE_PASSWORD. The key password and store password must match. Never commit keys. Without these secrets an ephemeral test key is generated, so Android cannot install one test build over another. Back up projects first. Windows builds are unsigned.
* Windows bundles the MediaFoundation.Net 3.1.0 interop assembly, LGPL 2.1, by snarfle and contributors, from [NuGet](https://www.nuget.org/packages/MediaFoundation/3.1.0). [Upstream source](https://sourceforge.net/projects/mfnet/files/) · [License](https://www.gnu.org/licenses/old-licenses/lgpl-2.1.html). Rebuild with a compatible assembly to replace this component. It is distributed without warranty.

## Scope

Multi-clip cuts, image/video import, text position and size keyframes, 21 color settings including original, fades, mute and H.264 export. Android copies compatible AAC audio. Windows requests stereo PCM conversion and AAC encoding. Codec support varies by machine. Source media must remain accessible. Hold an Android project tile for rename, favorite, duplicate and delete. Hold the selected edge then drag to trim. Windows has multiple sequences. Only the active sequence exports.

Migration still outstanding includes 8.7 project compatibility, full 3D camera and tracking, stabilization, layered animation and other keyframe targets, transitions, template and online libraries, thumbnails, captions, voiceover, audio mixing, speed ramps, motion blur and crash recovery. Native 2 is not an upgrade replacement for 8.7.
