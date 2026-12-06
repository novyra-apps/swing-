Fennec (swing-exp) - full Android source, experimental build swing36 (exp10: Expedition mode, API 36)

OPEN / BUILD ON WINDOWS
1. Install Android Studio (includes JDK 17 and the Android SDK; SDK Platform 36 and Build-Tools 36.0.0).
2. File > Open > select this swing-exp folder. Let Gradle sync (Gradle 8.11.1 with AGP 8.9.1; if Studio asks, use its bundled JDK 17).
3. Run on a phone/emulator: Run > Run 'app'. Or Build > Build APK(s).
   Command line: gradle assembleDebug  (APK: app/build/outputs/apk/debug/)
4. Tests: gradle testDebugUnitTest  (46 tests; a few write screenshots to /tmp, create C:\tmp or edit the paths in GameTest.java).
5. local.properties is not included: Android Studio creates it (sdk.dir=...).

SIGNING
No keys are included. Without ~/android/swing.jks and swing.pass the release build is unsigned; sign it with your own keystore (Build > Generate Signed Bundle/APK). To update an installed signed Fennec the same original key must be used.

CONTENTS
app/src/main/java/app/swing/  GameView.java (UI, drawing, input), World.java (rope physics, level generation, bot), Sfx.java, MainActivity.java
app/src/main/assets/fonts/    Tajawal (OFL license included)
app/src/main/res/             launcher icons, styles
app/src/test/                 GameTest.java (Robolectric tests)

NEW IN THIS BUILD: a caged cub hangs on a side route in about half of the levels from level 3. Reaching it needs a different release angle than the main line; it gives +500 points and is saved per level.

EXP8: new Airplane mode (PlaneWorld.java + plane block in GameView.java). Home screen button 'وضع الطائرة' opens 20 flight levels; hold to climb, release to sink; rock gates and mines; 3 hits; shield pickups. Rope mode is unchanged. Tests: PlaneTest.java (8 tests) plus the earlier 60.

EXP9: Airplane levels rebuilt as long multi-section flights (about 40-75 s): gate runs, slalom, narrow tunnel, mine fields with a weaving corridor, gust zones (vertical push), speed surges. Difficulty ramps inside each flight and across the 20 flights. Every flight is proven solvable by an exact bot, and flights 1-6 also by a slower 'human-like' pilot. Rope mode unchanged. Tests: 71.

EXP10: new run-based mode 'الرحلة الكبرى' (Expedition.java + GameView expedition screens). 5 regions, run-long hearts, safe/risky route choice, one upgrade per region, final lava chase challenge (two chase levels back to back), difficulty 0-4, saved/resumed runs. Rope, Daily, Survival, Race and Airplane modes unchanged. Tests: ExpeditionTest (11) + GameTest + PlaneTest + PowerTest.
