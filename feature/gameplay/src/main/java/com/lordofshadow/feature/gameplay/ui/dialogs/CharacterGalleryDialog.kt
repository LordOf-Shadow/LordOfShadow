package com.lordofshadow.feature.gameplay.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lordofshadow.core.graphics.gl.CharacterViewer3DView
import com.lordofshadow.core.graphics.gl.CharacterViewerTelemetry
import com.lordofshadow.feature.gameplay.ui.mainmenu.GothicDialogFrame
import com.lordofshadow.feature.gameplay.ui.theme.GameColors
import kotlin.math.roundToInt

data class CharacterGalleryEntry(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val roleEn: String,
    val roleAr: String,
    val abilityEn: String,
    val abilityAr: String
)

private val GALLERY_CHARACTERS = listOf(
    CharacterGalleryEntry("blue_sorceress", "Blue Royal Sorceress", "الساحرة الملكية الزرقاء", "Arcane Mage", "ساحرة ملكية", "Azure Astral Sphere", "كرة النجوم الزرقاء"),
    CharacterGalleryEntry("shadow_sorceress", "Shadow Sorceress", "ساحرة الظلال", "Void Sorceress", "ساحرة الفراغ", "Void Eclipse Orb", "جرم كسوف الظل"),
    CharacterGalleryEntry("crimson_warrior", "Crimson Warrior", "المحارب القرمزي", "Royal Knight", "فارس ملكي", "Crimson Cleave Combo", "ضربة القرمزي"),
    CharacterGalleryEntry("shadow_king", "The Shadow King", "ملك الظلال", "Dark Sovereign", "ملك الظلام", "Sovereign Shadow Command", "أمر سيادة الظل")
)

private val GALLERY_CLIPS = listOf(
    "Idle", "Walk", "Run", "Attack_Light", "Attack_Heavy", "Block", "Dodge", "Royal_Pose", "Cast_Special"
)

/**
 * AAA Dark-Fantasy 3D Character Gallery rendering the actual exported glTF 2.0 .glb models
 * with live linear blend skinning, 360° touch orbit, zoom, LOD switcher (LOD0/LOD1/LOD2),
 * and animation clip playback.
 */
@Composable
fun CharacterGalleryDialog(
    isArabic: Boolean,
    closeContentDescription: String,
    characterPortrait: @Composable (characterId: String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedIdx by remember { mutableIntStateOf(0) }
    var selectedLod by remember { mutableIntStateOf(1) }
    var selectedClip by remember { mutableStateOf("Idle") }
    var orbitYaw by remember { mutableFloatStateOf(0.25f) }
    var zoomDist by remember { mutableFloatStateOf(3.05f) }
    var autoRotate by remember { mutableStateOf(true) }
    var playing by remember { mutableStateOf(true) }
    var telemetry by remember { mutableStateOf(CharacterViewerTelemetry()) }

    val entry = GALLERY_CHARACTERS[selectedIdx]
    val assetPath = "models/characters/${entry.id}_lod${selectedLod}.glb"

    GothicDialogFrame(
        title = if (isArabic) "معرض الشخصيات ثلاثية الأبعاد" else "3D Character Gallery",
        closeContentDescription = closeContentDescription,
        onDismiss = onDismiss,
        maxWidthDp = 760,
        fillHeightFraction = 0.94f
    ) {
        // Character selector strip with cropped reference portraits
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GALLERY_CHARACTERS.forEachIndexed { idx, ch ->
                val active = idx == selectedIdx
                Surface(
                    color = if (active) GameColors.SurfaceRaised else GameColors.SurfaceDark,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        if (active) 2.dp else 1.dp,
                        if (active) GameColors.RoyalGoldLight else GameColors.AntiqueGold.copy(alpha = 0.30f)
                    ),
                    modifier = Modifier
                        .clickable {
                            selectedIdx = idx
                            selectedClip = "Idle"
                        }
                        .testTag("gallery_char_${ch.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, if (active) GameColors.VioletBright else GameColors.AntiqueGold.copy(alpha = 0.5f), CircleShape)
                        ) {
                            characterPortrait(ch.id)
                        }
                        Column {
                            Text(
                                text = if (isArabic) ch.nameAr else ch.nameEn,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) GameColors.RoyalGoldLight else GameColors.Ivory,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isArabic) ch.roleAr else ch.roleEn,
                                fontSize = 9.5.sp,
                                color = GameColors.Muted
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Main live 3D GLB viewport
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(GameColors.DeepBlack)
                .border(1.5.dp, GameColors.AntiqueGold.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { _, drag ->
                        autoRotate = false
                        orbitYaw -= drag * 0.012f
                    }
                }
                .testTag("character_3d_viewport")
        ) {
            CharacterViewer3DView(
                assetPath = assetPath,
                activeAnimation = selectedClip,
                orbitYawRadians = orbitYaw,
                zoomDistance = zoomDist,
                autoRotate = autoRotate,
                playing = playing,
                onTelemetry = { telemetry = it },
                modifier = Modifier.fillMaxSize()
            )

            // Live GLB telemetry readout
            Surface(
                color = GameColors.Obsidian.copy(alpha = 0.72f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            ) {
                Text(
                    text = "LOD$selectedLod • ${telemetry.vertexCount}v/${telemetry.triangleCount}t • ${telemetry.boneCount}B • ${telemetry.morphTargetCount}M • ${telemetry.animationCount}C • ${telemetry.fps.roundToInt()}FPS",
                    fontSize = 10.sp,
                    color = GameColors.RoyalGoldLight,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            // Orbit / Play quick toggles
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = autoRotate,
                    onClick = { autoRotate = !autoRotate },
                    label = { Text(if (isArabic) "دوران تلقائي" else "Auto Orbit", fontSize = 10.5.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = GameColors.DeepPurple,
                        selectedLabelColor = GameColors.RoyalGoldLight
                    )
                )
                FilterChip(
                    selected = playing,
                    onClick = { playing = !playing },
                    label = { Text(if (playing) (if (isArabic) "إيقاف" else "Pause") else (if (isArabic) "تشغيل" else "Play"), fontSize = 10.5.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = GameColors.DeepPurple,
                        selectedLabelColor = GameColors.RoyalGoldLight
                    )
                )
                listOf(0, 1, 2).forEach { lod ->
                    FilterChip(
                        selected = selectedLod == lod,
                        onClick = { selectedLod = lod },
                        label = { Text("LOD$lod", fontSize = 10.5.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GameColors.AntiqueGold,
                            selectedLabelColor = GameColors.DeepBlack
                        ),
                        modifier = Modifier.testTag("gallery_lod_$lod")
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Zoom slider
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (isArabic) "التقريب" else "Zoom",
                fontSize = 11.sp,
                color = GameColors.Silver
            )
            Slider(
                value = zoomDist,
                onValueChange = { zoomDist = it },
                valueRange = 1.6f..4.6f,
                modifier = Modifier.weight(1f),
                colors = SliderDefaults.colors(
                    thumbColor = GameColors.RoyalGoldLight,
                    activeTrackColor = GameColors.AntiqueGold,
                    inactiveTrackColor = GameColors.SurfaceRaised
                )
            )
            Text(
                text = if (isArabic) entry.abilityAr else entry.abilityEn,
                fontSize = 11.sp,
                color = GameColors.VioletBright,
                maxLines = 1
            )
        }

        // Animation clip selector chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            GALLERY_CLIPS.forEach { clip ->
                val sel = selectedClip == clip
                FilterChip(
                    selected = sel,
                    onClick = { selectedClip = clip },
                    label = { Text(clip.replace('_', ' '), fontSize = 10.5.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = GameColors.ArcaneViolet.copy(alpha = 0.45f),
                        selectedLabelColor = GameColors.RoyalGoldLight
                    )
                )
            }
        }
    }
}
