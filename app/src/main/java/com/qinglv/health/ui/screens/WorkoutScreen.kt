package com.qinglv.health.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.HealthPresets
import com.qinglv.health.data.PresetWorkout
import com.qinglv.health.data.WorkoutCategory
import com.qinglv.health.ui.HealthUiState
import com.qinglv.health.ui.theme.QingLvColors
import kotlinx.coroutines.delay

@Composable
fun WorkoutScreen(
    uiState: HealthUiState,
    onAddCustomWorkout: () -> Unit,
    onQuickLogWorkout: (String, WorkoutCategory, Int, Int, String) -> Unit,
    onDeleteWorkout: (Long) -> Unit
) {
    var activePreset by remember { mutableStateOf(HealthPresets.workouts.first()) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var isRunning by remember { mutableStateOf(false) }

    LaunchedEffect(isRunning) {
        while (isRunning) {
            delay(1000L)
            elapsedSeconds += 1
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(QingLvColors.Background),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "EXERCISE · 轻律运动",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp,
                        color = QingLvColors.VioletPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "运动与计时",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = QingLvColors.InkPrimary
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(QingLvColors.VioletSoft)
                        .clickable(onClick = onAddCustomWorkout)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = QingLvColors.VioletPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "自定义",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = QingLvColors.VioletPrimary
                        )
                    }
                }
            }
        }

        // Live Workout Timer Hero Card
        item {
            val mins = elapsedSeconds / 60
            val secs = elapsedSeconds % 60
            val timeFormatted = String.format("%02d:%02d", mins, secs)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(QingLvColors.PlumHeroStart, QingLvColors.PlumHeroEnd)
                        )
                    )
                    .padding(22.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "跟练计时 · ${activePreset.category.label}",
                            fontSize = 12.sp,
                            color = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = activePreset.title,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = activePreset.subtitle,
                        fontSize = 13.sp,
                        color = QingLvColors.HeroSubtext
                    )

                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = timeFormatted,
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Bold,
                        color = QingLvColors.LimeAccent
                    )
                    Text(
                        text = "今日已累计运动 ${uiState.totalExerciseMinutes} 分钟 · 消耗 ${uiState.totalCaloriesBurned} kcal",
                        fontSize = 12.sp,
                        color = QingLvColors.HeroSubtext
                    )

                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { isRunning = !isRunning },
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = QingLvColors.LimeAccent,
                                contentColor = QingLvColors.InkOnLime
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(
                                imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isRunning) "暂停" else if (elapsedSeconds > 0) "继续" else "开始计时",
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        if (elapsedSeconds > 0) {
                            OutlinedButton(
                                onClick = {
                                    isRunning = false
                                    val loggedMins = (elapsedSeconds / 60).coerceAtLeast(1)
                                    val kcal = loggedMins * activePreset.category.kcalPerMin
                                    onQuickLogWorkout(
                                        activePreset.title,
                                        activePreset.category,
                                        loggedMins,
                                        kcal,
                                        "计时跟练完成"
                                    )
                                    elapsedSeconds = 0
                                },
                                shape = RoundedCornerShape(24.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "完成并记录",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("完成")
                            }

                            OutlinedButton(
                                onClick = {
                                    isRunning = false
                                    elapsedSeconds = 0
                                },
                                shape = RoundedCornerShape(24.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = QingLvColors.HeroSubtext),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = "重置",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Preset Workouts Section
        item {
            Text(
                text = "推荐训练动作",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = QingLvColors.InkPrimary,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(HealthPresets.workouts) { preset ->
            PresetWorkoutCard(
                preset = preset,
                isSelected = preset == activePreset,
                onSelectForTimer = {
                    activePreset = preset
                    isRunning = false
                    elapsedSeconds = 0
                },
                onQuickLog = {
                    onQuickLogWorkout(
                        preset.title,
                        preset.category,
                        preset.defaultMinutes,
                        preset.estimatedCalories,
                        preset.subtitle
                    )
                }
            )
        }

        if (uiState.dayWorkouts.isNotEmpty()) {
            item {
                Text(
                    text = "今日已完成运动",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = QingLvColors.InkPrimary,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            items(uiState.dayWorkouts, key = { "wk_${it.id}" }) { workout ->
                RecordItemCard(
                    icon = Icons.Rounded.DirectionsRun,
                    iconBg = QingLvColors.MintSoft,
                    iconTint = QingLvColors.MintInk,
                    title = workout.title,
                    subtitle = "${workout.category.label} · ${workout.durationMinutes} 分钟 · 消耗 ${workout.caloriesBurned} kcal",
                    onDelete = { onDeleteWorkout(workout.id) }
                )
            }
        }
    }
}

@Composable
private fun PresetWorkoutCard(
    preset: PresetWorkout,
    isSelected: Boolean,
    onSelectForTimer: () -> Unit,
    onQuickLog: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = QingLvColors.CardSurface,
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(22.dp), ambientColor = Color(0x10000000))
            .clickable(onClick = onSelectForTimer)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isSelected) QingLvColors.VioletPrimary else QingLvColors.MintSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.DirectionsRun,
                    contentDescription = null,
                    tint = if (isSelected) Color.White else QingLvColors.MintInk,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = preset.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = QingLvColors.InkPrimary
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${preset.subtitle} · ${preset.defaultMinutes}分钟 / ${preset.estimatedCalories}kcal",
                    fontSize = 12.sp,
                    color = QingLvColors.InkMuted
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(QingLvColors.VioletSoft)
                    .clickable(onClick = onQuickLog)
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "+ 记录",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = QingLvColors.VioletPrimary
                )
            }
        }
    }
}
