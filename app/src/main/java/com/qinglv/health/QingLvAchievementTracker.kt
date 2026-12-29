package com.qinglv.health

import androidx.compose.foundation.layout.size
import kotlin.math.abs
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.qinglv.health.data.WeightConverter
import com.qinglv.health.ui.HealthUiState
import com.qinglv.health.ui.components.AchievementEvent
import java.time.LocalDate

@Composable
internal fun TrackQingLvAchievements(
    uiState: HealthUiState,
    achievementQueue: MutableList<AchievementEvent>
) {
    var exerciseGoalDate by remember { mutableStateOf<LocalDate?>(null) }
    var exerciseGoalReached by remember { mutableStateOf(false) }
    LaunchedEffect(uiState.selectedDate, uiState.totalExerciseMinutes, uiState.goals.dailyExerciseMinutesTarget) {
        val date = uiState.selectedDate
        val target = uiState.goals.dailyExerciseMinutesTarget.coerceAtLeast(1)
        val minutes = uiState.totalExerciseMinutes
        val reached = minutes >= target
        if (exerciseGoalDate != date) {
            exerciseGoalDate = date
            exerciseGoalReached = reached
            return@LaunchedEffect
        }
        if (!exerciseGoalReached && reached && date == uiState.todayLogDate) {
            achievementQueue.add(
                AchievementEvent(
                    eyebrow = "今日运动目标达成",
                    title = "又完成了一次坚持",
                    message = "今天已运动 $minutes 分钟，达到 $target 分钟目标。"
                )
            )
        }
        exerciseGoalReached = reached
    }

    var observedWeightIds by remember { mutableStateOf<Set<Long>?>(null) }
    LaunchedEffect(uiState.allWeights.size) {
        val currentIds = uiState.allWeights.map { it.id }.toSet()
        val previousIds = observedWeightIds
        observedWeightIds = currentIds
        if (previousIds != null) {
            val added = uiState.allWeights.filter { it.id !in previousIds }
            val target = uiState.goals.targetWeightKg
            val entry = added.singleOrNull()
            if (entry != null && entry.date == uiState.todayLogDate.toString() &&
                target > 0f && abs(entry.weightKg - target) < 0.05f
            ) {
                achievementQueue.add(
                    AchievementEvent(
                        eyebrow = "目标体重达成",
                        title = "抵达目标体重",
                        message = "最新体重 ${WeightConverter.formatWithUnit(entry.weightKg, uiState.weightUnit)}，继续保持稳定节奏。"
                    )
                )
            }
        }
    }

    var previousStreak by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(uiState.streakDays) {
        val previous = previousStreak
        val current = uiState.streakDays
        previousStreak = current
        if (previous != null && current > previous && isStreakMilestone(current)) {
            achievementQueue.add(
                AchievementEvent(
                    eyebrow = "连续打卡里程碑",
                    title = "连续记录 $current 天",
                    message = if (current >= 100) "长久的坚持，已经成为生活的一部分。"
                    else if (current >= 30) "稳定记录正在带来看得见的变化。"
                    else "每一次认真记录，都在让习惯更牢固。"
                )
            )
        }
    }
}

private fun isStreakMilestone(days: Int): Boolean =
    days == 3 || days == 7 || days == 30 || days == 50 || days == 100 ||
        (days >= 14 && days % 7 == 0)
