package com.qinglv.health

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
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
            ),
            navigationBarStyle = SystemBarStyle.light(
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
    WORKOUT("运动", Icons.AutoMirrored.Rounded.DirectionsRun, Icons.AutoMirrored.Outlined.DirectionsRun),
    DIET("饮食", Icons.Rounded.Restaurant, Icons.Outlined.Restaurant),
    TRENDS("记录", Icons.Rounded.BarChart, Icons.Outlined.BarChart)
}

@Composable
private fun QingLvApp(viewModel: HealthViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    var currentTab by remember { mutableStateOf(BottomTab.TODAY) }
    var activeSheet by remember { mutableStateOf(ActiveSheet.NONE) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(QingLvColors.Background)
    ) {
        // Full-bleed scrolling screen content (passes smoothly beneath the bottom gradient fade)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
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

        // Bottom safe-area gradient fade-out scrim + floating compact capsule tab bar
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.38f to QingLvColors.Background.copy(alpha = 0.78f),
                        0.72f to QingLvColors.Background.copy(alpha = 0.96f),
                        1.0f to QingLvColors.Background
                    )
                )
                .navigationBarsPadding()
                .padding(start = 22.dp, end = 22.dp, top = 26.dp, bottom = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            FloatingCapsuleTabBar(
                currentTab = currentTab,
                onSelectTab = { currentTab = it }
            )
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

@Composable
private fun FloatingCapsuleTabBar(
    currentTab: BottomTab,
    onSelectTab: (BottomTab) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(30.dp),
        color = QingLvColors.CardSurface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, QingLvColors.DividerLight.copy(alpha = 0.85f)),
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .shadow(
                elevation = 16.dp,
                shape = RoundedCornerShape(30.dp),
                ambientColor = Color(0x1F2D2742),
                spotColor = Color(0x262D2742)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomTab.entries.forEach { tab ->
                val selected = tab == currentTab
                val pillColor by animateColorAsState(
                    targetValue = if (selected) QingLvColors.VioletSoft else Color.Transparent,
                    label = "tabPillColor"
                )
                val contentColor by animateColorAsState(
                    targetValue = if (selected) QingLvColors.VioletPrimary else QingLvColors.InkMuted,
                    label = "tabContentColor"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(24.dp))
                        .background(pillColor)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelectTab(tab) },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label,
                            tint = contentColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = contentColor
                        )
                    }
                }
            }
        }
    }
}
