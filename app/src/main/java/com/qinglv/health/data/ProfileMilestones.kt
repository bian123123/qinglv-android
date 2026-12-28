package com.qinglv.health.data

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs

enum class MilestoneCategory(val label: String) {
    STREAK("坚持打卡"),
    WORKOUT("运动积累"),
    BODY("体重突破"),
    HABIT("全面记录")
}

data class MilestoneBadge(
    val id: String,
    val category: MilestoneCategory,
    val title: String,
    val subtitle: String,
    val unlocked: Boolean,
    val progressText: String,
    val progress: Float,
    val unlockedDate: String? = null
)

data class TimelineHighlight(
    val date: String,
    val title: String,
    val detail: String,
    val category: MilestoneCategory
)

data class MilestoneSnapshot(
    val badges: List<MilestoneBadge>,
    val highlights: List<TimelineHighlight>
) {
    val unlockedCount: Int get() = badges.count { it.unlocked }
    val totalCount: Int get() = badges.size
    val nextBadge: MilestoneBadge?
        get() = badges.filter { !it.unlocked }.maxByOrNull { it.progress }
}

object ProfileMilestones {

    fun compute(
        loggedDates: Set<String>,
        currentStreak: Int,
        allWeights: List<WeightEntry>,
        allWorkouts: List<WorkoutEntry>,
        mealRecordDates: Set<String>,
        allDailyStatuses: List<DailyStatus>,
        targetWeightKg: Float,
        unit: WeightUnit
    ): MilestoneSnapshot {
        val sortedDates = loggedDates.mapNotNull(::parseDateOrNull).sorted()
        val streakInfo = analyzeStreaks(sortedDates)
        val bestStreak = maxOf(streakInfo.maxStreak, currentStreak)

        val sortedWeights = allWeights.sortedWith(compareBy<WeightEntry> { it.date }.thenBy { it.createdAt })
        val sortedWorkouts = allWorkouts.sortedWith(compareBy<WorkoutEntry> { it.date }.thenBy { it.createdAt })

        val totalWorkoutMinutes = sortedWorkouts.sumOf { it.durationMinutes }
        val maxSingleWorkout = sortedWorkouts.maxByOrNull { it.durationMinutes }
        val firstWorkout = sortedWorkouts.firstOrNull()

        val firstWeight = sortedWeights.firstOrNull()
        val targetReachedWeight = if (targetWeightKg > 0f) {
            sortedWeights.firstOrNull { abs(it.weightKg - targetWeightKg) < 0.05f }
        } else null

        val bestProgressKg = if (firstWeight != null && targetWeightKg > 0f) {
            val needLoss = targetWeightKg < firstWeight.weightKg
            val needGain = targetWeightKg > firstWeight.weightKg
            sortedWeights.maxOfOrNull { entry ->
                when {
                    needLoss -> (firstWeight.weightKg - entry.weightKg).coerceAtLeast(0f)
                    needGain -> (entry.weightKg - firstWeight.weightKg).coerceAtLeast(0f)
                    else -> 0f
                }
            } ?: 0f
        } else 0f

        fun dateReachingShift(shiftKg: Float): String? {
            if (firstWeight == null || targetWeightKg <= 0f) return null
            val needLoss = targetWeightKg < firstWeight.weightKg
            val needGain = targetWeightKg > firstWeight.weightKg
            return sortedWeights.firstOrNull { entry ->
                val delta = when {
                    needLoss -> firstWeight.weightKg - entry.weightKg
                    needGain -> entry.weightKg - firstWeight.weightKg
                    else -> 0f
                }
                delta >= shiftKg - 0.05f
            }?.date
        }

        fun dateReachingWorkoutMinutes(targetMin: Int): String? {
            var acc = 0
            for (w in sortedWorkouts) {
                acc += w.durationMinutes
                if (acc >= targetMin) return w.date
            }
            return null
        }

        val weightDates = sortedWeights.map { it.date }.toSet()
        val workoutDates = sortedWorkouts.map { it.date }.toSet()
        val statusDates = allDailyStatuses.filter { !it.isEmpty }.map { it.date }.toSet()
        val allInDayDate = sortedDates
            .map { it.toString() }
            .firstOrNull { d -> d in weightDates && d in workoutDates && d in mealRecordDates && d in statusDates }

        val badges = listOf(
            // Streak
            streakBadge("streak_3", "初见节奏", "连续记录 3 天", 3, bestStreak, streakInfo.milestoneDates[3]),
            streakBadge("streak_7", "一周律动", "连续记录 7 天", 7, bestStreak, streakInfo.milestoneDates[7]),
            streakBadge("streak_30", "月度习惯", "连续记录 30 天", 30, bestStreak, streakInfo.milestoneDates[30]),
            streakBadge("streak_100", "百日同行", "连续记录 100 天", 100, bestStreak, streakInfo.milestoneDates[100]),

            // Workout
            MilestoneBadge(
                id = "workout_first",
                category = MilestoneCategory.WORKOUT,
                title = "迈出第一步",
                subtitle = "完成首次运动记录",
                unlocked = firstWorkout != null,
                progressText = if (firstWorkout != null) "已达成" else "0 / 1 次",
                progress = if (firstWorkout != null) 1f else 0f,
                unlockedDate = firstWorkout?.date
            ),
            MilestoneBadge(
                id = "workout_60m",
                category = MilestoneCategory.WORKOUT,
                title = "一小时专注",
                subtitle = "单次运动达到 60 分钟",
                unlocked = (maxSingleWorkout?.durationMinutes ?: 0) >= 60,
                progressText = if ((maxSingleWorkout?.durationMinutes ?: 0) >= 60) "已达成"
                else "${maxSingleWorkout?.durationMinutes ?: 0} / 60 分",
                progress = ((maxSingleWorkout?.durationMinutes ?: 0) / 60f).coerceIn(0f, 1f),
                unlockedDate = sortedWorkouts.firstOrNull { it.durationMinutes >= 60 }?.date
            ),
            MilestoneBadge(
                id = "workout_10h",
                category = MilestoneCategory.WORKOUT,
                title = "十小时热爱",
                subtitle = "累计运动 10 小时",
                unlocked = totalWorkoutMinutes >= 600,
                progressText = if (totalWorkoutMinutes >= 600) "已达成"
                else String.format(Locale.US, "%.1f / 10 h", totalWorkoutMinutes / 60f),
                progress = (totalWorkoutMinutes / 600f).coerceIn(0f, 1f),
                unlockedDate = dateReachingWorkoutMinutes(600)
            ),
            MilestoneBadge(
                id = "workout_50h",
                category = MilestoneCategory.WORKOUT,
                title = "五十小时蜕变",
                subtitle = "累计运动 50 小时",
                unlocked = totalWorkoutMinutes >= 3000,
                progressText = if (totalWorkoutMinutes >= 3000) "已达成"
                else String.format(Locale.US, "%.1f / 50 h", totalWorkoutMinutes / 60f),
                progress = (totalWorkoutMinutes / 3000f).coerceIn(0f, 1f),
                unlockedDate = dateReachingWorkoutMinutes(3000)
            ),

            // Body
            MilestoneBadge(
                id = "weight_first",
                category = MilestoneCategory.BODY,
                title = "记录起点",
                subtitle = "记下第一笔体重",
                unlocked = firstWeight != null,
                progressText = if (firstWeight != null) "已达成" else "0 / 1 次",
                progress = if (firstWeight != null) 1f else 0f,
                unlockedDate = firstWeight?.date
            ),
            MilestoneBadge(
                id = "weight_shift_2kg",
                category = MilestoneCategory.BODY,
                title = "初见成效",
                subtitle = "朝目标体重推进 ${WeightConverter.formatWithUnit(2f, unit)}",
                unlocked = bestProgressKg >= 1.95f,
                progressText = if (bestProgressKg >= 1.95f) "已达成"
                else "${WeightConverter.formatValue(bestProgressKg, unit)} / ${WeightConverter.formatWithUnit(2f, unit)}",
                progress = (bestProgressKg / 2f).coerceIn(0f, 1f),
                unlockedDate = dateReachingShift(2f)
            ),
            MilestoneBadge(
                id = "weight_shift_5kg",
                category = MilestoneCategory.BODY,
                title = "显著蜕变",
                subtitle = "朝目标体重推进 ${WeightConverter.formatWithUnit(5f, unit)}",
                unlocked = bestProgressKg >= 4.95f,
                progressText = if (bestProgressKg >= 4.95f) "已达成"
                else "${WeightConverter.formatValue(bestProgressKg, unit)} / ${WeightConverter.formatWithUnit(5f, unit)}",
                progress = (bestProgressKg / 5f).coerceIn(0f, 1f),
                unlockedDate = dateReachingShift(5f)
            ),
            MilestoneBadge(
                id = "weight_target",
                category = MilestoneCategory.BODY,
                title = "抵达目标",
                subtitle = "达到设定的目标体重",
                unlocked = targetReachedWeight != null,
                progressText = if (targetReachedWeight != null) "已达成" else "进行中",
                progress = if (targetReachedWeight != null) 1f else 0f,
                unlockedDate = targetReachedWeight?.date
            ),

            // Habit
            MilestoneBadge(
                id = "habit_logged_14",
                category = MilestoneCategory.HABIT,
                title = "记录达人",
                subtitle = "累计记录满 14 天",
                unlocked = sortedDates.size >= 14,
                progressText = if (sortedDates.size >= 14) "已达成" else "${sortedDates.size} / 14 天",
                progress = (sortedDates.size / 14f).coerceIn(0f, 1f),
                unlockedDate = sortedDates.getOrNull(13)?.toString()
            ),
            MilestoneBadge(
                id = "habit_all_in_day",
                category = MilestoneCategory.HABIT,
                title = "全能一天",
                subtitle = "同日记录体重、饮食、运动与状态",
                unlocked = allInDayDate != null,
                progressText = if (allInDayDate != null) "已达成" else "待解锁",
                progress = if (allInDayDate != null) 1f else 0f,
                unlockedDate = allInDayDate
            )
        )

        val highlights = buildList {
            if (firstWeight != null) {
                add(
                    TimelineHighlight(
                        date = firstWeight.date,
                        title = "记下第一笔体重",
                        detail = "起点体重 ${WeightConverter.formatWithUnit(firstWeight.weightKg, unit)}",
                        category = MilestoneCategory.BODY
                    )
                )
            }
            if (firstWorkout != null) {
                add(
                    TimelineHighlight(
                        date = firstWorkout.date,
                        title = "完成首次运动",
                        detail = "${firstWorkout.title} · ${firstWorkout.durationMinutes} 分钟",
                        category = MilestoneCategory.WORKOUT
                    )
                )
            }
            if (sortedWeights.size >= 2) {
                val lowest = sortedWeights.minByOrNull { it.weightKg }
                if (lowest != null && lowest.id != firstWeight?.id) {
                    add(
                        TimelineHighlight(
                            date = lowest.date,
                            title = "体重创阶段新低",
                            detail = "低至 ${WeightConverter.formatWithUnit(lowest.weightKg, unit)}",
                            category = MilestoneCategory.BODY
                        )
                    )
                }
            }
            if (targetReachedWeight != null) {
                add(
                    TimelineHighlight(
                        date = targetReachedWeight.date,
                        title = "抵达目标体重",
                        detail = "达成 ${WeightConverter.formatWithUnit(targetReachedWeight.weightKg, unit)}",
                        category = MilestoneCategory.BODY
                    )
                )
            }
            if (maxSingleWorkout != null && maxSingleWorkout.durationMinutes >= 20 && maxSingleWorkout.id != firstWorkout?.id) {
                add(
                    TimelineHighlight(
                        date = maxSingleWorkout.date,
                        title = "最长单次运动纪录",
                        detail = "${maxSingleWorkout.title} · ${maxSingleWorkout.durationMinutes} 分钟",
                        category = MilestoneCategory.WORKOUT
                    )
                )
            }
            if (streakInfo.maxStreak >= 3 && streakInfo.maxStreakEndDate != null) {
                add(
                    TimelineHighlight(
                        date = streakInfo.maxStreakEndDate,
                        title = "最长连续打卡 ${streakInfo.maxStreak} 天",
                        detail = "稳定的日常记录让改变悄然发生",
                        category = MilestoneCategory.STREAK
                    )
                )
            }
            if (allInDayDate != null) {
                add(
                    TimelineHighlight(
                        date = allInDayDate,
                        title = "达成首个全能记录日",
                        detail = "体重、饮食、运动与身体状态全部打卡",
                        category = MilestoneCategory.HABIT
                    )
                )
            }
        }.sortedByDescending { it.date }

        return MilestoneSnapshot(badges = badges, highlights = highlights)
    }

    private fun streakBadge(
        id: String,
        title: String,
        subtitle: String,
        targetDays: Int,
        bestStreak: Int,
        reachedDate: String?
    ): MilestoneBadge {
        val unlocked = bestStreak >= targetDays
        return MilestoneBadge(
            id = id,
            category = MilestoneCategory.STREAK,
            title = title,
            subtitle = subtitle,
            unlocked = unlocked,
            progressText = if (unlocked) "已达成" else "$bestStreak / $targetDays 天",
            progress = (bestStreak.toFloat() / targetDays).coerceIn(0f, 1f),
            unlockedDate = reachedDate
        )
    }

    private data class StreakAnalysis(
        val maxStreak: Int,
        val maxStreakEndDate: String?,
        val milestoneDates: Map<Int, String>
    )

    private fun analyzeStreaks(sortedDates: List<LocalDate>): StreakAnalysis {
        if (sortedDates.isEmpty()) return StreakAnalysis(0, null, emptyMap())
        val targets = setOf(3, 7, 30, 100)
        val milestoneDates = mutableMapOf<Int, String>()
        var run = 1
        var maxRun = 1
        var maxEnd = sortedDates.first().toString()
        for (i in 1 until sortedDates.size) {
            val prev = sortedDates[i - 1]
            val curr = sortedDates[i]
            if (ChronoUnit.DAYS.between(prev, curr) == 1L) {
                run++
            } else {
                run = 1
            }
            if (run in targets && run !in milestoneDates) {
                milestoneDates[run] = curr.toString()
            }
            if (run > maxRun) {
                maxRun = run
                maxEnd = curr.toString()
            }
        }
        return StreakAnalysis(maxRun, maxEnd, milestoneDates)
    }

    private fun parseDateOrNull(raw: String): LocalDate? =
        runCatching { LocalDate.parse(raw) }.getOrNull()
}
