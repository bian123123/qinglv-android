package com.qinglv.health.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.PresetWorkout
import com.qinglv.health.ui.components.CleanCard
import com.qinglv.health.ui.components.bounceClickable
import com.qinglv.health.ui.theme.QingLvColors
import java.util.Locale

private fun formatElapsed(totalSeconds: Int): String {
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    else String.format(Locale.US, "%02d:%02d", m, s)
}

/** Dark stopwatch stage card for free-timing mode. */
@Composable
internal fun FreeTimerCard(
    preset: PresetWorkout,
    elapsedSeconds: Int,
    isRunning: Boolean,
    hasSession: Boolean,
    controlsEnabled: Boolean,
    isTodaySelected: Boolean,
    onToggleTimer: () -> Unit,
    onFinish: () -> Unit,
    onRequestReset: () -> Unit
) {
    val visuals = workoutCategoryVisuals(preset.category)
    val estimatedKcal = (elapsedSeconds / 60.0 * preset.category.kcalPerMin).toInt()

    WorkoutStageSurface {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color.White.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = visuals.icon,
                        contentDescription = null,
                        tint = QingLvColors.LimeAccent,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = preset.title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = preset.subtitle,
                        fontSize = 12.sp,
                        color = QingLvColors.HeroSubtext,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (hasSession) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        StatusDot(color = if (isRunning) QingLvColors.LimeAccent else QingLvColors.HeroSubtext)
                        Text(
                            text = if (isRunning) "计时中" else "已暂停",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isRunning) QingLvColors.LimeAccent else QingLvColors.HeroSubtext
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = formatElapsed(elapsedSeconds),
                style = TextStyle(
                    fontSize = 56.sp,
                    lineHeight = 60.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (hasSession) QingLvColors.LimeAccent else Color.White,
                    fontFeatureSettings = "tnum"
                ),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Text(
                text = if (hasSession) "已消耗约 $estimatedKcal 千卡" else "建议时长 ${preset.defaultMinutes} 分钟 · 约 ${preset.estimatedCalories} 千卡",
                style = TextStyle(
                    fontSize = 12.sp,
                    color = QingLvColors.HeroSubtext,
                    fontFeatureSettings = "tnum"
                ),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            Spacer(modifier = Modifier.height(20.dp))

            AnimatedContent(
                targetState = hasSession,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                label = "freeTimerControls"
            ) { active ->
                if (!active) {
                    StagePrimaryButton(
                        icon = Icons.Rounded.PlayArrow,
                        text = "开始计时",
                        enabled = controlsEnabled,
                        onClick = onToggleTimer,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StageRoundButton(
                            icon = Icons.Rounded.RestartAlt,
                            contentDescription = "放弃本次计时",
                            enabled = controlsEnabled,
                            onClick = onRequestReset
                        )
                        StagePrimaryButton(
                            icon = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            text = if (isRunning) "暂停" else "继续",
                            enabled = controlsEnabled,
                            onClick = onToggleTimer,
                            modifier = Modifier.weight(1f)
                        )
                        StageRoundButton(
                            icon = Icons.Rounded.Check,
                            contentDescription = "完成并记录",
                            enabled = controlsEnabled,
                            onClick = onFinish
                        )
                    }
                }
            }

            if (!isTodaySelected && !hasSession) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "当前浏览历史日期，实时计时将计入今天",
                    fontSize = 11.sp,
                    color = QingLvColors.HeroSubtext,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        }
    }
}

/** Two-column grid of preset workouts; tap to pick for timer, "+" to quick-log. */
@Composable
internal fun PresetWorkoutGrid(
    presets: List<PresetWorkout>,
    activePreset: PresetWorkout,
    selectionEnabled: Boolean,
    onSelect: (PresetWorkout) -> Unit,
    onQuickLog: (PresetWorkout) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        presets.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { preset ->
                    PresetWorkoutTile(
                        preset = preset,
                        selected = preset == activePreset,
                        selectionEnabled = selectionEnabled,
                        onSelect = { onSelect(preset) },
                        onQuickLog = { onQuickLog(preset) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun PresetWorkoutTile(
    preset: PresetWorkout,
    selected: Boolean,
    selectionEnabled: Boolean,
    onSelect: () -> Unit,
    onQuickLog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visuals = workoutCategoryVisuals(preset.category)
    val border by animateColorAsState(
        targetValue = if (selected) QingLvColors.VioletPrimary.copy(alpha = 0.55f) else QingLvColors.CardHairline,
        animationSpec = tween(180),
        label = "presetTileBorder"
    )
    val iconBg by animateColorAsState(
        targetValue = if (selected) QingLvColors.VioletPrimary else visuals.soft,
        animationSpec = tween(180),
        label = "presetTileIconBg"
    )
    val iconTint by animateColorAsState(
        targetValue = if (selected) QingLvColors.OnVioletPrimary else visuals.ink,
        animationSpec = tween(180),
        label = "presetTileIconTint"
    )

    CleanCard(
        cornerRadius = 20.dp,
        borderColor = border,
        modifier = modifier
            .semantics { this.selected = selected; role = Role.RadioButton }
            .bounceClickable(enabled = selectionEnabled, pressedScale = 0.97f, onClick = onSelect)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = visuals.icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(QingLvColors.InputSurface)
                        .bounceClickable(pressedScale = 0.86f, onClick = onQuickLog),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "直接记录${preset.title}",
                        tint = QingLvColors.VioletPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = preset.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = QingLvColors.InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${preset.defaultMinutes} 分钟 · ${preset.estimatedCalories} 千卡",
                style = TextStyle(
                    fontSize = 11.sp,
                    color = QingLvColors.InkMuted,
                    fontFeatureSettings = "tnum"
                ),
                maxLines = 1
            )
        }
    }
}
