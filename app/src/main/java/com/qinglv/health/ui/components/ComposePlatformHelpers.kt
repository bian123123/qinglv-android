package com.qinglv.health.ui.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.qinglv.health.data.MealDefaultMode
import com.qinglv.health.data.MealType
import java.time.LocalTime

@Composable
fun mainTabBottomPadding(): Dp {
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return 104.dp + navBottom
}

/**
 * Suggests the most natural default meal type based on the current local hour.
 */
fun defaultMealTypeForNow(mode: MealDefaultMode = MealDefaultMode.AUTO): MealType =
    mode.mealType ?: when (LocalTime.now().hour) {
        in 5..9 -> MealType.BREAKFAST
        in 10..14 -> MealType.LUNCH
        in 15..20 -> MealType.DINNER
        else -> MealType.SNACK
    }
