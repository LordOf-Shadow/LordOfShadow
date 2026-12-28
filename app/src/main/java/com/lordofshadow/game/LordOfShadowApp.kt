package com.lordofshadow.game

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.os.LocaleListCompat
import kotlinx.coroutines.launch

private enum class AppPage { MENU, GAME, CHAPTERS, SETTINGS, CODEX }

@Composable
fun LordOfShadowApp(audio: GameAudio, onRefreshRate: (Int) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val saveStore = remember { SaveStore(context) }
    var page by remember { mutableStateOf(AppPage.MENU) }
    var chapterId by remember { mutableIntStateOf(1) }
    var settings by remember {
        mutableStateOf(
            GameSettings(languageTag = AppCompatDelegate.getApplicationLocales().get(0)?.language ?: "ar")
        )
    }
    var savedMessage by remember { mutableStateOf(false) }
    var checkpointState by remember { mutableStateOf<String?>(null) }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(0xFFC8A66B),
            secondary = Color(0xFF8195A8),
            background = Color(0xFF080A0F),
            surface = Color(0xFF171A22),
            onPrimary = Color(0xFF100E0A),
            onBackground = Color(0xFFF1EDE5),
            onSurface = Color(0xFFF1EDE5)
        )
    ) {
        CompositionLocalProvider(
            LocalLayoutDirection provides if (settings.languageTag == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr
        ) {
        when (page) {
            AppPage.MENU -> MainMenu(
                onNew = { chapterId = 1; checkpointState = null; page = AppPage.GAME; audio.setMusicMood(GameMusicMood.PRISON); audio.playChapterAmbience(1); audio.playUi() },
                onContinue = {
                    scope.launch {
                        val saved = saveStore.load()
                        chapterId = saved.first
                        checkpointState = saved.second.takeIf { it != "start" }
                        page = AppPage.GAME
                        audio.setMusicMood(if (chapterId == 1) GameMusicMood.PRISON else GameMusicMood.EXPLORATION)
                        audio.playChapterAmbience(chapterId)
                    }
                    audio.playUi()
                },
                onChapters = { page = AppPage.CHAPTERS; audio.playUi() },
                onSettings = { page = AppPage.SETTINGS; audio.playUi() },
                onCodex = { page = AppPage.CODEX; audio.playUi() }
            )
            AppPage.GAME -> ThirdPersonGameScreen(
                chapterId = chapterId,
                settings = settings,
                audio = audio,
                initialSaveState = checkpointState,
                onBack = {
                    // The gameplay screen sends its full checkpoint before returning here.
                    page = AppPage.MENU
                    audio.stopAmbience()
                    audio.setMusicMood(GameMusicMood.MAIN_MENU)
                    audio.playUi()
                },
                onNextChapter = {
                    chapterId = (chapterId + 1).coerceAtMost(10)
                    checkpointState = null
                    audio.setMusicMood(GameMusicMood.EXPLORATION)
                    audio.playChapterAmbience(chapterId)
                    scope.launch { saveStore.save(chapterId, "start") }
                },
                onCheckpoint = { checkpoint ->
                    checkpointState = checkpoint
                    scope.launch { saveStore.save(chapterId, checkpoint) }
                    savedMessage = true
                }
            )
            AppPage.CHAPTERS -> ChaptersPage(
                current = chapterId,
                onChoose = {
                    chapterId = it
                    checkpointState = null
                    page = AppPage.GAME
                    audio.setMusicMood(if (it == 1) GameMusicMood.PRISON else GameMusicMood.EXPLORATION)
                    audio.playChapterAmbience(chapterId)
                    scope.launch { saveStore.save(chapterId, "chapter_$chapterId") }
                },
                onBack = { page = AppPage.MENU }
            )
            AppPage.SETTINGS -> SettingsPage(
                settings = settings,
                onSettings = { updated ->
                    settings = updated
                    audio.setMusicEnabled(updated.musicEnabled)
                    audio.setEffectsEnabled(updated.effectsEnabled)
                    onRefreshRate(updated.targetFps)
                },
                onBack = { page = AppPage.MENU }
            )
            AppPage.CODEX -> CodexPage(onBack = { page = AppPage.MENU })
        }
        if (savedMessage) {
            LaunchedEffect(savedMessage) {
                kotlinx.coroutines.delay(1800)
                savedMessage = false
            }
        }
        }
    }
}

@Composable
private fun MainMenu(
    onNew: () -> Unit, onContinue: () -> Unit, onChapters: () -> Unit,
    onSettings: () -> Unit, onCodex: () -> Unit
) {
    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF24212C), Color(0xFF11131B), Color(0xFF05060A)))
        ).padding(horizontal = 36.dp, vertical = 20.dp)
    ) {
        Column(
            modifier = Modifier.align(Alignment.CenterStart).widthIn(max = 410.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text("LORD OF SHADOW", color = Color(0xFFE1C48F), fontSize = 30.sp, fontWeight = FontWeight.Black)
            Text(stringResource(R.string.app_name), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.subtitle), color = Color(0xFFB7B3AE), fontSize = 13.sp)
            Spacer(Modifier.height(24.dp))
            GoldButton(stringResource(R.string.new_game), onNew)
            GoldButton(stringResource(R.string.continue_game), onContinue)
            GoldButton(stringResource(R.string.chapters), onChapters)
            GoldButton(stringResource(R.string.settings), onSettings)
            TextButton(onClick = onCodex) { Text(stringResource(R.string.codex_menu)) }
        }
        Column(Modifier.align(Alignment.BottomEnd), horizontalAlignment = Alignment.End) {
            Text(stringResource(R.string.campaign_time), color = Color(0xFFC8A66B), fontSize = 12.sp)
            Text("THIRD PERSON  •  LANDSCAPE  •  BUILD 0.2", color = Color.Gray, fontSize = 10.sp)
        }
    }
}

@Composable
private fun GoldButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).height(48.dp),
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFA9834E), contentColor = Color(0xFF15110A))
    ) { Text(label, fontWeight = FontWeight.Bold) }
}

@Composable
private fun ChaptersPage(current: Int, onChoose: (Int) -> Unit, onBack: () -> Unit) {
    val language = AppCompatDelegate.getApplicationLocales().get(0)?.language ?: "ar"
    Box(Modifier.fillMaxSize().background(Color(0xFF0B0D13)).padding(22.dp)) {
        Column {
            Text(stringResource(R.string.chapters), color = Color(0xFFD6B77E), fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StoryCampaign.chapters.take(5).forEach { chapter ->
                    ChapterCard(chapter, language, current, onChoose, Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StoryCampaign.chapters.drop(5).forEach { chapter ->
                    ChapterCard(chapter, language, current, onChoose, Modifier.weight(1f))
                }
            }
        }
        TextButton(onClick = onBack, modifier = Modifier.align(Alignment.BottomEnd)) { Text(stringResource(R.string.back)) }
    }
}

@Composable
private fun ChapterCard(
    chapter: StoryChapter, language: String, current: Int, onChoose: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.height(118.dp),
        colors = CardDefaults.cardColors(containerColor = if (chapter.id == current) Color(0xFF433523) else Color(0xFF1A1E28))
    ) {
        Column(Modifier.fillMaxSize().padding(9.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Text("${chapter.id.toString().padStart(2, '0')}  ${chapter.localizedTitle(language)}", color = Color(0xFFE7D6B8), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text("${chapter.minutes} min  •  ${chapter.weather.name}", color = Color.LightGray, fontSize = 10.sp)
            TextButton(onClick = { onChoose(chapter.id) }, contentPadding = PaddingValues(0.dp)) {
                Text(stringResource(R.string.start), fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun SettingsPage(
    settings: GameSettings, onSettings: (GameSettings) -> Unit, onBack: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().background(Color(0xFF0B0D13)).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(stringResource(R.string.settings), color = Color(0xFFD6B77E), fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.language), color = Color.White)
                SupportedLanguages.all.chunked(3).forEach { group ->
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        group.forEach { (tag, name) ->
                            FilterChip(
                                selected = settings.languageTag == tag,
                                onClick = {
                                    onSettings(settings.copy(languageTag = tag))
                                    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
                                },
                                label = { Text(name) }
                            )
                        }
                    }
                }
            }
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.quality), color = Color.White)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GraphicsQuality.values().forEach { quality ->
                        FilterChip(
                            selected = settings.quality == quality,
                            onClick = { onSettings(settings.copy(quality = quality)) },
                            label = { Text(stringResource(when (quality) {
                                GraphicsQuality.LOW -> R.string.low
                                GraphicsQuality.MEDIUM -> R.string.medium
                                GraphicsQuality.HIGH -> R.string.high
                                GraphicsQuality.ULTRA -> R.string.ultra
                            })) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.frame_rate), color = Color.White)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(30, 60, 90, 120).forEach { fps ->
                        FilterChip(
                            selected = settings.targetFps == fps,
                            onClick = { onSettings(settings.copy(targetFps = fps)) },
                            label = { Text("$fps") }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.audio), color = Color.White, fontSize = 12.sp)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.music), color = Color.Gray, fontSize = 10.sp)
                    Switch(checked = settings.musicEnabled, onCheckedChange = { onSettings(settings.copy(musicEnabled = it)) })
                    Text(stringResource(R.string.sound_effects), color = Color.Gray, fontSize = 10.sp)
                    Switch(checked = settings.effectsEnabled, onCheckedChange = { onSettings(settings.copy(effectsEnabled = it)) })
                }
                Text(stringResource(R.string.settings_note), color = Color.Gray, fontSize = 10.sp)
            }
        }
        Spacer(Modifier.weight(1f))
        TextButton(onClick = onBack, modifier = Modifier.align(Alignment.End)) { Text(stringResource(R.string.back)) }
    }
}

@Composable
private fun CodexPage(onBack: () -> Unit) {
    Row(
        Modifier.fillMaxSize().background(Color(0xFF0B0D13)).padding(20.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.codex_characters), color = Color(0xFFD6B77E), fontWeight = FontWeight.Bold)
            CharacterRoster.all.forEach {
                Text("${it.name}  •  ${it.title}", color = Color.White, fontSize = 13.sp)
                Text("${it.power}  •  Power ${it.powerLevel}/10", color = Color.Gray, fontSize = 10.sp)
                Spacer(Modifier.height(3.dp))
            }
        }
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.codex_powers), color = Color(0xFFD6B77E), fontWeight = FontWeight.Bold)
            CombatCodex.powers.forEach { Text("${it.name}  •  ${it.cooldownSeconds}s", color = Color.White, fontSize = 12.sp) }
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.codex_arsenal), color = Color(0xFFD6B77E), fontWeight = FontWeight.Bold)
            CombatCodex.weapons.forEach { Text("${it.name}  •  Damage ${it.damage}", color = Color.White, fontSize = 12.sp) }
        }
        TextButton(onClick = onBack) { Text(stringResource(R.string.back)) }
    }
}
