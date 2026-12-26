package com.qinglv.health

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.qinglv.health.ui.HealthViewModel
import com.qinglv.health.ui.components.ActiveSheet
import com.qinglv.health.ui.components.AddMealSheet
import com.qinglv.health.ui.components.AddWeightSheet
import com.qinglv.health.ui.components.AddWorkoutSheet
import com.qinglv.health.ui.components.GoalsSettingsSheet
import com.qinglv.health.ui.components.QuickAddHubSheet
import com.qinglv.health.ui.screens.DietScreen
import com.qinglv.health.ui.screens.TodayScreen
import com.qinglv.health.ui.screens.TrendsScreen
import com.qinglv.health.ui.screens.WorkoutScreen
import com.qinglv.health.ui.theme.QingLvColors
import com.qinglv.health.ui.theme.QingLvTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        setContent {
            QingLvTheme {
                QingLvApp()
            }
        }
    }
}

private enum class BottomTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    TODAY("今日", Icons.Rounded.Home, Icons.Outlined.Home),
    WORKOUT("运动", Icons.Rounded.DirectionsRun, Icons.Outlined.DirectionsRun),
    DIET("饮食", Icons.Rounded.Restaurant, Icons.Outlined.Restaurant),
    TRENDS("记录", Icons.Rounded.BarChart, Icons.Outlined.BarChart)
}

@Composable
private fun QingLvApp(viewModel: HealthViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    var currentTab by remember { mutableStateOf(BottomTab.TODAY) }
    var activeSheet by remember { mutableStateOf(ActiveSheet.NONE) }

    Scaffold(
        containerColor = QingLvColors.Background,
        bottomBar = {
            NavigationBar(
                containerColor = QingLvColors.CardSurface,
                tonalElevation = 0.dp
            ) {
                BottomTab.entries.forEach { tab ->
                    val selected = tab == currentTab
                    NavigationBarItem(
                        selected = selected,
                        onClick = { currentTab = tab },
                        icon = {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label
                            )
                        },
                        label = {
                            Text(
                                text = tab.label,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = QingLvColors.VioletPrimary,
                            selectedTextColor = QingLvColors.VioletPrimary,
                            unselectedIconColor = QingLvColors.InkMuted,
                            unselectedTextColor = QingLvColors.InkMuted,
                            indicatorColor = Color.Transparent
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            when (currentTab) {
                BottomTab.TODAY -> TodayScreen(
                    uiState = uiState,
                    onSelectDate = viewModel::selectDate,
                    onOpenQuickAdd = { activeSheet = ActiveSheet.QUICK_HUB },
                    onOpenGoals = { activeSheet = ActiveSheet.GOALS_SETTINGS },
                    onAddWaterCup = { viewModel.adjustWater(1) },
                    onDeleteWeight = viewModel::deleteWeight,
                    onDeleteWorkout = viewModel::deleteWorkout,
                    onDeleteMeal = viewModel::deleteMeal
                )

                BottomTab.WORKOUT -> WorkoutScreen(
                    uiState = uiState,
                    onAddCustomWorkout = { activeSheet = ActiveSheet.ADD_WORKOUT },
                    onQuickLogWorkout = viewModel::addWorkout,
                    onDeleteWorkout = viewModel::deleteWorkout
                )

                BottomTab.DIET -> DietScreen(
                    uiState = uiState,
                    onAddCustomMeal = { activeSheet = ActiveSheet.ADD_MEAL },
                    onQuickAddFood = viewModel::addMeal,
                    onDeleteMeal = viewModel::deleteMeal,
                    onAdjustWater = viewModel::adjustWater
                )

                BottomTab.TRENDS -> TrendsScreen(
                    uiState = uiState,
                    onAddWeight = { activeSheet = ActiveSheet.ADD_WEIGHT },
                    onDeleteWeight = viewModel::deleteWeight
                )
            }
        }
    }

    when (activeSheet) {
        ActiveSheet.QUICK_HUB -> QuickAddHubSheet(
            onDismiss = { activeSheet = ActiveSheet.NONE },
            onSelectWeight = { activeSheet = ActiveSheet.ADD_WEIGHT },
            onSelectWorkout = { activeSheet = ActiveSheet.ADD_WORKOUT },
            onSelectMeal = { activeSheet = ActiveSheet.ADD_MEAL },
            onAddWaterCup = { viewModel.adjustWater(1) }
        )

        ActiveSheet.ADD_WEIGHT -> AddWeightSheet(
            initialWeight = uiState.latestWeightKg,
            onDismiss = { activeSheet = ActiveSheet.NONE },
            onSave = viewModel::addWeight
        )

        ActiveSheet.ADD_WORKOUT -> AddWorkoutSheet(
            onDismiss = { activeSheet = ActiveSheet.NONE },
            onSave = viewModel::addWorkout
        )

        ActiveSheet.ADD_MEAL -> AddMealSheet(
            onDismiss = { activeSheet = ActiveSheet.NONE },
            onSave = viewModel::addMeal
        )

        ActiveSheet.GOALS_SETTINGS -> GoalsSettingsSheet(
            currentGoals = uiState.goals,
            onDismiss = { activeSheet = ActiveSheet.NONE },
            onSave = viewModel::updateGoals
        )

        ActiveSheet.NONE -> Unit
    }
}
