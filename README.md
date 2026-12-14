# Eclipsion: Chronicles of the Fallen
An original offline party RPG for Android, built with Java and native Canvas artwork. No external assets, API keys, or game engine required.

## Build with GitHub Actions
1. Create a new GitHub repository named `Eclipsion`.
2. Extract the ZIP. Upload the contents of its Eclipsion directory into the root of the repository, including the hidden `.github` directory. On GitHub mobile, creating `.github/workflows/main.yml` separately may be easier.
3. Commit to `main`. Open Actions > Build Eclipsion APK. If necessary select Run workflow.
4. Open a successful run, scroll to Artifacts, download Eclipsion-Android-APK, extract the APK and install it on Android. Allow installation from your file manager if prompted. This is a debug-signed APK for testing, not a Play Store release.

## Local build
Requires JDK 17, Gradle 8.9, Android SDK platform 35 and build-tools 35.0.0. Run `gradle :app:assembleDebug` from the project root. No Gradle wrapper is bundled; CI installs the pinned version. APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## Playing
- Hold the directional arrows to move. Walk east along the road to the next zone; west to return.
- At Aster Vale use Interact near the village to buy supplies, rest and upgrade equipment.
- In Whisperwood, move toward the glowing shrine near the upper-right corner. Interact to face the Thorn Revenant. Recover its shard to unlock the Citadel.
- Defeat the Eclipse Warden at the Citadel shrine to complete the first campaign.
- Attack or use each hero's special skill. Potions and ethers automatically target the living ally with the lowest relative HP or MP. Each living hero gets one action before the enemy responds.
- Use the Party screen to inspect HP, MP and equipment. Progress is automatically saved outside combat; interrupted encounters resume from their pre-battle checkpoint. New Adventure replaces the previous save after confirmation.

## Scope
Version 1.0: three explorable maps, three heroes, six regular enemy variants, two bosses, a short quest chain, shared XP and equipment, merchants and offline saves. Procedural 2D graphics; no multiplayer, audio, cinematic cutscenes, or 3D models yet. No APK is included in this source archive.
