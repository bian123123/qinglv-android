package com.qinglv.health.data

import java.time.LocalDate
import kotlin.math.roundToInt

/**
 * Pure body-metric calculations grounded in standard clinical formulas:
 * - BMI: weight(kg) / height(m)^2, Chinese adult cutoffs (WS/T 428)
 * - BMR: Mifflin-St Jeor equation (uses gender, age, height, weight)
 * - Waist circumference risk threshold: Chinese adult cutoffs (男 < 90cm, 女 < 85cm)
 * - Body fat reference range: general adult healthy ranges by gender
 */
object BodyMetrics {

    const val DEFAULT_ESTIMATE_AGE = 28
    const val MIN_BIRTH_YEAR = 1920

    fun maxBirthYear(currentYear: Int = LocalDate.now().year): Int = currentYear - 10

    fun ageFromBirthYear(birthYear: Int?, currentYear: Int = LocalDate.now().year): Int? {
        if (birthYear == null || birthYear < MIN_BIRTH_YEAR || birthYear > currentYear) return null
        return (currentYear - birthYear).coerceIn(10, 120)
    }

    fun bmi(weightKg: Float?, heightCm: Float): Float? {
        val hMeters = heightCm / 100f
        if (weightKg == null || !weightKg.isFinite() || weightKg <= 0f) return null
        if (!hMeters.isFinite() || hMeters <= 0f) return null
        return weightKg / (hMeters * hMeters)
    }

    fun bmiStatus(bmi: Float): String = when {
        bmi < 18.5f -> "偏轻"
        bmi < 24.0f -> "理想范围"
        bmi < 28.0f -> "偏重"
        else -> "肥胖"
    }

    fun bmiShortStatus(bmi: Float): String = when {
        bmi < 18.5f -> "偏轻"
        bmi < 24.0f -> "理想"
        bmi < 28.0f -> "偏重"
        else -> "肥胖"
    }

    fun bmrMifflinStJeor(
        weightKg: Float,
        heightCm: Float,
        gender: Gender,
        ageYears: Int
    ): Float {
        val safeAge = ageYears.coerceIn(10, 120)
        val base = 10f * weightKg + 6.25f * heightCm - 5f * safeAge
        val offset = when (gender) {
            Gender.MALE -> 5f
            Gender.FEMALE -> -161f
            Gender.UNSPECIFIED -> -78f // midpoint when gender is not provided
        }
        return (base + offset).coerceAtLeast(800f)
    }

    fun tdee(
        weightKg: Float,
        heightCm: Float,
        gender: Gender,
        ageYears: Int,
        activityLevel: ActivityLevel
    ): Float = bmrMifflinStJeor(weightKg, heightCm, gender, ageYears) * activityLevel.factor

    fun recommendedCalories(
        currentWeightKg: Float,
        targetWeightKg: Float,
        heightCm: Float,
        gender: Gender,
        ageYears: Int,
        activityLevel: ActivityLevel
    ): Int {
        val maintenance = tdee(currentWeightKg, heightCm, gender, ageYears, activityLevel)
        val delta = when {
            targetWeightKg < currentWeightKg - 0.5f -> -300f
            targetWeightKg > currentWeightKg + 0.5f -> 220f
            else -> 0f
        }
        val minSafe = when (gender) {
            Gender.MALE -> if (delta < 0f) 1400 else 1300
            Gender.FEMALE -> 1200
            Gender.UNSPECIFIED -> 1200
        }
        return (((maintenance + delta) / 50f).roundToInt() * 50).coerceIn(minSafe, 3600)
    }

    fun bodyFatReferenceText(gender: Gender): String = when (gender) {
        Gender.MALE -> "男性常见健康参考：12%–20%"
        Gender.FEMALE -> "女性常见健康参考：20%–28%"
        Gender.UNSPECIFIED -> "参考：男 12%–20% / 女 20%–28%"
    }

    fun bodyFatStatus(bodyFatPercent: Float, gender: Gender): String? = when (gender) {
        Gender.MALE -> when {
            bodyFatPercent < 10f -> "偏低"
            bodyFatPercent <= 20f -> "理想范围"
            bodyFatPercent <= 25f -> "略高"
            else -> "偏高"
        }
        Gender.FEMALE -> when {
            bodyFatPercent < 18f -> "偏低"
            bodyFatPercent <= 28f -> "理想范围"
            bodyFatPercent <= 33f -> "略高"
            else -> "偏高"
        }
        Gender.UNSPECIFIED -> null
    }

    fun waistReferenceText(gender: Gender): String = when (gender) {
        Gender.MALE -> "男性建议腰围：< 90 cm"
        Gender.FEMALE -> "女性建议腰围：< 85 cm"
        Gender.UNSPECIFIED -> "建议腰围：男 < 90 cm / 女 < 85 cm"
    }

    fun waistStatus(waistCm: Float, gender: Gender): String? = when (gender) {
        Gender.MALE -> if (waistCm < 90f) "理想范围" else "偏高"
        Gender.FEMALE -> if (waistCm < 85f) "理想范围" else "偏高"
        Gender.UNSPECIFIED -> null
    }
}
