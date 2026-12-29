# LORD OF SHADOW — AAA Dark Fantasy Main Menu Redesign Report

## 1. Visual Identity & Key Art
- **Generated Cinematic Background (`app/src/main/res/drawable/img_main_menu_bg.jpg`)**: 16:9 text-free, UI-free 3D dark fantasy environment featuring Adam facing the glowing gothic cathedral-castle beneath a full silver moon, floating dark islands, ruined arches, atmospheric fog, and burning bridge braziers.
- **Generated Launcher Crest (`app/src/main/res/drawable/img_launcher_crest.jpg`)**: Symmetrical antique-gold shadow crown emblem with deep violet arcane core on solid `#0E0D12`.
- **Fonts (`app/src/main/res/font/`)**: Bundled `Amiri` (`R.font.amiri`, royal Arabic display), `Cairo` (`R.font.cairo`, Arabic body/UI), and `Cinzel` (`R.font.cinzel`, gothic Latin display).

## 2. Custom SVG Icon & Branding Library
- **19 Custom SVG Icons** in `assets/ui/icons/`: `ic_new_game`, `ic_campaign`, `ic_settings`, `ic_audio_on`, `ic_audio_off`, `ic_language`, `ic_shadow_logo`, `ic_continue`, `ic_back`, `ic_close`, `ic_confirm`, `ic_save`, `ic_load`, `ic_inventory`, `ic_quest`, `ic_map`, `ic_skills`, `ic_weapon`, `ic_character`.
- **19 Android Vector Drawables** in `feature/gameplay/src/main/res/drawable/` mirroring every SVG icon for crisp resolution-independent Compose rendering.
- **Branding Assets** in `assets/branding/`: `lord_of_shadow_logo.svg`, `lord_of_shadow_logo.png`, `lord_of_shadow_icon.ico` (multi-size 16–256px), `shadow_crest.svg`, `shadow_crest.png`, `splash_logo.svg`.
- **Adaptive Android Launcher Icons**: `ic_launcher_foreground.xml` (66dp safe zone), `ic_launcher_background.xml` (`#0E0D12`), `mipmap-anydpi-v26/ic_launcher{,_round}.xml`, plus square and circular RGBA PNG fallbacks across `mdpi`–`xxxhdpi`.

## 3. UI Architecture (`feature/gameplay/src/main/java/com/lordofshadow/feature/gameplay/ui/`)
- `theme/`: `GameColors.kt`, `GameDimensions.kt`, `GameTypography.kt`, `GameTheme.kt`
- `components/`: `FantasyButton.kt`, `GoldDivider.kt`, `GameLogo.kt`, `UtilityIconButton.kt`, `VersionLabel.kt`, `AnimatedBackground.kt`
- `mainmenu/`: `MainMenuState.kt`, `MainMenuAnimations.kt`, `MainMenuComponents.kt`, `MainMenuScreen.kt`, `MainMenuDialogs.kt`

## 4. Layout & Features
- **Exact Widescreen AAA Composition**:
  - Top-Left: Circular antique-gold **Sound Toggle** and **Language Picker** (6 languages).
  - Top-Right: Royal crest badge with **النسخة الاحترافية**.
  - Left: 3 ornate pointed gothic buttons (**لعبة جديدة** illuminated gold primary, **الحملة والأصوات**, **الإعدادات**).
  - Center: Animated breathing 3D castle + Adam + flickering brazier light + drifting violet/amber embers.
  - Right: Metallic-gold **سيد الظلال** (`Amiri`), `LORD OF SHADOW` subtitle, purple diamond ornate divider, and campaign synopsis.
  - Bottom-Left: Pulsing touch hand icon + **اضغط للمتابعة** (or **متابعة الرحلة** when saved).
  - Bottom-Right: **الإصدار 1.0** with gold hairline ornament.
- **Unified Secondary Screens**: New Game confirmation, quick Language Picker, tabbed Settings (Audio with live persisted volume sliders for Music / Ambience / SFX, Graphics, Language, Controls, Credits), Campaign & Soundscapes Codex (Chapters with live audio preview, Save/Load checkpoint slot, Characters, Shadow Powers), and Exit confirmation.
- **Preserved Core Systems**: Black Prison, Quiet Crypt, Warden of Chains boss fight, parry/dodge/combo combat, mini-map, DataStore checkpoints, and all 20 bundled WAV stems.
