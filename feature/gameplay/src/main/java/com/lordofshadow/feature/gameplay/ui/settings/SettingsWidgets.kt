package com.lordofshadow.feature.gameplay.ui.settings

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lordofshadow.core.common.GameLanguage
import com.lordofshadow.feature.gameplay.R
import com.lordofshadow.feature.gameplay.ui.theme.GameColors
import com.lordofshadow.game.gameplay.GameSettings
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun SettingsCard(
    modifier: Modifier = Modifier,
    borderColor: Color = GameColors.SettingsGold.copy(alpha = 0.28f),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        color = GameColors.SettingsCardBg.copy(alpha = 0.94f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
fun SettingsSectionHeader(
    @DrawableRes iconRes: Int,
    title: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = GameColors.SettingsGoldBright,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = GameColors.SettingsGoldBright
        )
    }
}

@Composable
fun SettingsToggleRow(
    @DrawableRes iconRes: Int,
    label: String,
    description: String? = null,
    checked: Boolean,
    enabled: Boolean = true,
    badge: String? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    val iconTint by animateColorAsState(
        targetValue = when {
            !enabled -> GameColors.SettingsTextSecondary.copy(alpha = 0.45f)
            checked -> GameColors.SettingsGoldBright
            else -> GameColors.SettingsTextSecondary
        },
        animationSpec = tween(180),
        label = "toggle_tint"
    )
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(GameColors.SettingsSecondaryBg)
                    .border(
                        1.dp,
                        if (checked && enabled) GameColors.SettingsGold.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.08f),
                        RoundedCornerShape(9.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (enabled) GameColors.SettingsText else GameColors.SettingsTextSecondary.copy(alpha = 0.6f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (badge != null) {
                        Surface(
                            color = GameColors.SettingsDanger.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, GameColors.SettingsDanger.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = badge,
                                fontSize = 9.sp,
                                color = GameColors.SettingsDanger,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                if (description != null) {
                    Text(
                        text = description,
                        fontSize = 11.sp,
                        color = GameColors.SettingsTextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = GameColors.SettingsText,
                checkedTrackColor = GameColors.SettingsPurple,
                checkedBorderColor = GameColors.SettingsPurpleLight,
                uncheckedThumbColor = GameColors.SettingsTextSecondary,
                uncheckedTrackColor = GameColors.SettingsSecondaryBg,
                uncheckedBorderColor = GameColors.SettingsGold.copy(alpha = 0.30f),
                disabledCheckedTrackColor = GameColors.SettingsSecondaryBg,
                disabledUncheckedTrackColor = GameColors.SettingsSecondaryBg
            )
        )
    }
}

@Composable
fun SettingsSliderRow(
    @DrawableRes iconRes: Int,
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    valueText: String,
    description: String? = null,
    enabled: Boolean = true,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    tint = if (enabled) GameColors.SettingsGoldBright else GameColors.SettingsTextSecondary.copy(alpha = 0.5f),
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (enabled) GameColors.SettingsText else GameColors.SettingsTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (description != null) {
                        Text(
                            text = description,
                            fontSize = 10.5.sp,
                            color = GameColors.SettingsTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Text(
                text = valueText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (enabled) GameColors.SettingsGoldBright else GameColors.SettingsTextSecondary
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = GameColors.SettingsGoldBright,
                activeTrackColor = GameColors.SettingsPurple,
                inactiveTrackColor = GameColors.SettingsSecondaryBg,
                disabledThumbColor = GameColors.SettingsTextSecondary,
                disabledActiveTrackColor = GameColors.SettingsTextSecondary.copy(alpha = 0.4f)
            )
        )
    }
}

@Composable
fun SettingsAudioChannelRow(
    @DrawableRes iconRes: Int,
    label: String,
    enabled: Boolean,
    mutedGlobally: Boolean,
    volume: Float,
    previewLabel: String? = null,
    note: String? = null,
    onToggle: (Boolean) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onPreview: (() -> Unit)? = null
) {
    val active = enabled && !mutedGlobally
    Surface(
        color = GameColors.SettingsCardBg,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            1.dp,
            if (active) GameColors.SettingsGold.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.08f)
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        painter = painterResource(id = if (active) iconRes else R.drawable.ic_set_mute),
                        contentDescription = null,
                        tint = if (active) GameColors.SettingsGoldBright else GameColors.SettingsTextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = label,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (active) GameColors.SettingsText else GameColors.SettingsTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (note != null) {
                            Text(note, fontSize = 9.5.sp, color = GameColors.SettingsTextSecondary)
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (onPreview != null && previewLabel != null) {
                        Surface(
                            color = GameColors.SettingsPurple.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, GameColors.SettingsPurpleLight.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(36.dp)
                                .clickable(enabled = active) { onPreview() }
                                .padding(horizontal = 8.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = previewLabel,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) GameColors.SettingsText else GameColors.SettingsTextSecondary
                                )
                            }
                        }
                    }
                    Text(
                        text = "${(volume * 100f).roundToInt()}%",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) GameColors.SettingsGoldBright else GameColors.SettingsTextSecondary
                    )
                    Switch(
                        checked = enabled,
                        enabled = !mutedGlobally,
                        onCheckedChange = onToggle,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = GameColors.SettingsText,
                            checkedTrackColor = GameColors.SettingsPurple,
                            uncheckedTrackColor = GameColors.SettingsSecondaryBg
                        )
                    )
                }
            }
            Slider(
                value = volume.coerceIn(0f, 1f),
                onValueChange = onVolumeChange,
                enabled = active,
                colors = SliderDefaults.colors(
                    thumbColor = GameColors.SettingsGoldBright,
                    activeTrackColor = GameColors.SettingsPurple,
                    inactiveTrackColor = GameColors.SettingsSecondaryBg
                )
            )
        }
    }
}

@Composable
fun <T> SettingsSegmentedRow(
    label: String,
    @DrawableRes iconRes: Int,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = GameColors.SettingsGoldBright,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = GameColors.SettingsText
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            options.forEach { (value, text) ->
                val isSelected = value == selected
                Surface(
                    color = if (isSelected) GameColors.SettingsGold.copy(alpha = 0.24f) else GameColors.SettingsSecondaryBg,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        if (isSelected) 1.5.dp else 1.dp,
                        if (isSelected) GameColors.SettingsGoldBright else GameColors.SettingsGold.copy(alpha = 0.22f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelect(value) }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                        Text(
                            text = text,
                            fontSize = 11.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) GameColors.SettingsGoldBright else GameColors.SettingsTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsGraphicsPreviewPanel(
    settings: GameSettings,
    title: String,
    previewBackground: (@Composable (Modifier) -> Unit)? = null
) {
    val fogAlpha = ((1.35f - settings.viewDistance) * 0.45f).coerceIn(0.08f, 0.42f)
    val glowAlpha = if (settings.effectsEnabled) 0.34f else 0.0f
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = GameColors.SettingsGoldBright
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
                .clip(RoundedCornerShape(12.dp))
                .border(1.2.dp, GameColors.SettingsGold.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(GameColors.SettingsSecondaryBg, Color(0xFF1E1333), GameColors.SettingsBg)
                    )
                )
        ) {
            if (previewBackground != null) {
                previewBackground(
                    Modifier
                        .fillMaxSize()
                        .alpha(0.55f + settings.renderScale * 0.45f)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                GameColors.SettingsBg.copy(alpha = fogAlpha),
                                GameColors.SettingsPurple.copy(alpha = glowAlpha),
                                GameColors.SettingsBg.copy(alpha = 0.45f)
                            )
                        )
                    )
            )
            Row(
                modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PreviewPill(settings.quality.name)
                PreviewPill("${(settings.renderScale * 100f).roundToInt()}%")
                PreviewPill("${settings.frameRateLimit} FPS")
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
                    .width((96f * settings.uiScale).dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(Color(0xFFC93844)))
                Box(Modifier.fillMaxWidth(0.76f).height(5.dp).clip(CircleShape).background(GameColors.SettingsPurpleLight))
            }
        }
    }
}

@Composable
private fun PreviewPill(text: String) {
    Surface(
        color = GameColors.SettingsBg.copy(alpha = 0.78f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, GameColors.SettingsGold.copy(alpha = 0.45f))
    ) {
        Text(
            text = text,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = GameColors.SettingsGoldBright,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun ControlLayoutEditor(
    settings: GameSettings,
    copy: SettingsCopy,
    onOffsetsChanged: (String) -> Unit
) {
    val parsedOffsets = remember(settings.hudLayoutOffsets) { parseOffsets(settings.hudLayoutOffsets) }
    val liveOffsets = remember(settings.hudLayoutOffsets) {
        mutableStateMapOf<String, Pair<Float, Float>>().apply { putAll(parsedOffsets) }
    }
    val buttons = remember(copy, settings) {
        listOf(
            Triple("joystick", R.drawable.ic_set_joystick, 0.14f to 0.72f),
            Triple("attack", R.drawable.ic_set_attack, 0.85f to 0.74f),
            Triple("shadow", R.drawable.ic_set_effects, 0.70f to 0.76f),
            Triple("dodge", R.drawable.ic_set_dodge, 0.62f to 0.50f),
            Triple("block", R.drawable.ic_set_block, 0.76f to 0.46f),
            Triple("interact", R.drawable.ic_set_interaction, 0.86f to 0.34f)
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${copy.controlPreviewTitle} — ${copy.dragHint}",
                fontSize = 11.sp,
                color = GameColors.SettingsTextSecondary,
                modifier = Modifier.weight(1f)
            )
            if (settings.hudLayoutOffsets.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = GameColors.SettingsCardBg,
                    border = BorderStroke(1.dp, GameColors.SettingsGold.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(32.dp)
                        .clickable {
                            liveOffsets.clear()
                            onOffsetsChanged("")
                        }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Text(
                            text = if (settings.language == GameLanguage.AR) "إعادة الضبط" else "Reset",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = GameColors.SettingsGoldBright
                        )
                    }
                }
            }
        }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(GameColors.SettingsBg)
                .border(1.2.dp, GameColors.SettingsGold.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
        ) {
            val density = LocalDensity.current
            val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
            val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
            val btnSizeDp = (36f * settings.hudButtonScale).dp.coerceIn(30.dp, 46.dp)
            val halfPx = with(density) { (btnSizeDp / 2).toPx() }

            buttons.forEach { (id, iconRes, basePos) ->
                val off = liveOffsets[id] ?: (0f to 0f)
                val cx = (basePos.first + off.first).coerceIn(0.08f, 0.92f)
                val cy = (basePos.second + off.second).coerceIn(0.16f, 0.88f)
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (cx * widthPx - halfPx).roundToInt(),
                                y = (cy * heightPx - halfPx).roundToInt()
                            )
                        }
                        .size(btnSizeDp)
                        .alpha(settings.hudButtonOpacity.coerceIn(0.35f, 1f))
                        .clip(CircleShape)
                        .background(
                            if (id == "attack") GameColors.SettingsPurple.copy(alpha = 0.65f)
                            else GameColors.SettingsCardBg
                        )
                        .border(
                            1.4.dp,
                            if (id == "joystick") GameColors.SettingsGoldBright else GameColors.SettingsGold.copy(alpha = 0.7f),
                            CircleShape
                        )
                        .pointerInput(id) {
                            detectDragGestures(
                                onDragEnd = { onOffsetsChanged(serializeOffsets(liveOffsets)) },
                                onDrag = { _, drag ->
                                    val cur = liveOffsets[id] ?: (0f to 0f)
                                    val nx = (cur.first + drag.x / widthPx).coerceIn(-0.38f, 0.38f)
                                    val ny = (cur.second + drag.y / heightPx).coerceIn(-0.38f, 0.38f)
                                    liveOffsets[id] = nx to ny
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = iconRes),
                        contentDescription = id,
                        tint = GameColors.SettingsGoldBright,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

private fun parseOffsets(csv: String): Map<String, Pair<Float, Float>> {
    if (csv.isBlank()) return emptyMap()
    val out = mutableMapOf<String, Pair<Float, Float>>()
    csv.split(';').forEach { entry ->
        val parts = entry.split(':')
        if (parts.size == 2) {
            val xy = parts[1].split(',')
            val x = xy.getOrNull(0)?.toFloatOrNull()
            val y = xy.getOrNull(1)?.toFloatOrNull()
            if (x != null && y != null) {
                out[parts[0]] = x.coerceIn(-0.38f, 0.38f) to y.coerceIn(-0.38f, 0.38f)
            }
        }
    }
    return out
}

private fun serializeOffsets(map: Map<String, Pair<Float, Float>>): String =
    map.entries.joinToString(";") { (k, v) ->
        "$k:${String.format(Locale.US, "%.3f", v.first)},${String.format(Locale.US, "%.3f", v.second)}"
    }

@Composable
fun LanguageFlagBadge(language: GameLanguage, modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .size(width = 34.dp, height = 22.dp)
            .clip(RoundedCornerShape(4.dp))
            .border(1.dp, GameColors.SettingsGold.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
    ) {
        val w = size.width
        val h = size.height
        when (language) {
            GameLanguage.AR -> {
                drawRect(Color(0xFF006C35))
                drawRect(Color.White, Offset(w * 0.22f, h * 0.42f), Size(w * 0.56f, h * 0.16f))
            }
            GameLanguage.EN -> {
                drawRect(Color(0xFF012169))
                drawRect(Color.White, Offset(0f, h * 0.38f), Size(w, h * 0.24f))
                drawRect(Color.White, Offset(w * 0.39f, 0f), Size(w * 0.22f, h))
                drawRect(Color(0xFFC8102E), Offset(0f, h * 0.43f), Size(w, h * 0.14f))
                drawRect(Color(0xFFC8102E), Offset(w * 0.43f, 0f), Size(w * 0.14f, h))
            }
            GameLanguage.FR -> {
                drawRect(Color(0xFF0055A4), Offset(0f, 0f), Size(w / 3f, h))
                drawRect(Color.White, Offset(w / 3f, 0f), Size(w / 3f, h))
                drawRect(Color(0xFFEF4135), Offset(2f * w / 3f, 0f), Size(w / 3f, h))
            }
            GameLanguage.DE -> {
                drawRect(Color(0xFF141414), Offset(0f, 0f), Size(w, h / 3f))
                drawRect(Color(0xFFDD0000), Offset(0f, h / 3f), Size(w, h / 3f))
                drawRect(Color(0xFFFFCE00), Offset(0f, 2f * h / 3f), Size(w, h / 3f))
            }
            GameLanguage.ES -> {
                drawRect(Color(0xFFAA151B), Offset(0f, 0f), Size(w, h * 0.25f))
                drawRect(Color(0xFFF1BF00), Offset(0f, h * 0.25f), Size(w, h * 0.50f))
                drawRect(Color(0xFFAA151B), Offset(0f, h * 0.75f), Size(w, h * 0.25f))
            }
            GameLanguage.RU -> {
                drawRect(Color.White, Offset(0f, 0f), Size(w, h / 3f))
                drawRect(Color(0xFF0039A6), Offset(0f, h / 3f), Size(w, h / 3f))
                drawRect(Color(0xFFD52B1E), Offset(0f, 2f * h / 3f), Size(w, h / 3f))
            }
            GameLanguage.TR -> {
                drawRect(Color(0xFFE30A17))
                drawCircle(Color.White, radius = h * 0.24f, center = Offset(w * 0.42f, h * 0.5f))
                drawCircle(Color(0xFFE30A17), radius = h * 0.19f, center = Offset(w * 0.47f, h * 0.5f))
            }
        }
    }
}
