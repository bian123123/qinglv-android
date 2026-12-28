package com.qinglv.health.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import android.os.SystemClock
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.qinglv.health.data.GuidedExercise
import com.qinglv.health.ui.GuidedPhase
import com.qinglv.health.ui.GuidedSessionState
import com.qinglv.health.ui.HealthUiState
import com.qinglv.health.ui.components.ExercisePoseBadge
import com.qinglv.health.ui.components.QingLvDialog
import com.qinglv.health.ui.components.bounceClickable
import com.qinglv.health.ui.theme.QingLvColors
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

private fun formatElapsed(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    return String.format(Locale.US, "%02d:%02d", safe / 60, safe % 60)
}

internal data class GuidedCountdownProgress(
    val fraction: Float,
    val seconds: Int
)

/**
 * Smooth per-frame countdown derived from the runtime's latest millisecond snapshot.
 * The runtime emits every 500ms for battery reasons, so the UI extrapolates between
 * snapshots instead of tweening/jumping once per second.
 */
@Composable
internal fun rememberGuidedCountdownProgress(session: GuidedSessionState): GuidedCountdownProgress {
    val baseMillis = session.remainingMillis
    val smoothMillis by produceState(
        initialValue = baseMillis,
        key1 = baseMillis,
        key2 = session.isPaused,
        key3 = session.currentIndex to session.phase
    ) {
        value = baseMillis.coerceAtLeast(0L)
        if (!session.isPaused) {
            val anchor = SystemClock.elapsedRealtime()
            while (true) {
                withFrameMillis { }
                val elapsed = SystemClock.elapsedRealtime() - anchor
                value = (baseMillis - elapsed).coerceAtLeast(0L)
            }
        }
    }
    val totalMillis = session.phaseTotalSeconds.coerceAtLeast(1) * 1000f
    return GuidedCountdownProgress(
        fraction = (smoothMillis / totalMillis).coerceIn(0f, 1f),
        seconds = ((smoothMillis + 999L) / 1000L).toInt().coerceAtLeast(0)
    )
}

private fun remainingMinutes(session: GuidedSessionState, isWork: Boolean): Int? {
    val queue = session.queue
    if (queue.isEmpty()) return null
    var total = session.remainingSeconds
    val i = session.currentIndex.coerceIn(0, queue.lastIndex)
    if (isWork) {
        if (i < queue.lastIndex) total += queue[i].restSeconds
        for (j in (i + 1)..queue.lastIndex) {
            total += queue[j].workSeconds
            if (j < queue.lastIndex) total += queue[j].restSeconds
        }
    } else {
        for (j in (i + 1)..queue.lastIndex) {
            total += queue[j].workSeconds
            if (j < queue.lastIndex) total += queue[j].restSeconds
        }
    }
    return ((total + 59) / 60).coerceAtLeast(1)
}

/**
 * Full-screen immersive guided workout player.
 * Hides system bars + keeps the screen awake while composed; state is restored on dispose.
 */
@Composable
internal fun GuidedWorkoutPlayer(
    uiState: HealthUiState,
    onMinimize: () -> Unit,
    onTogglePause: () -> Unit,
    onSkip: () -> Unit,
    onStop: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = remember(context) { context.findHostActivity() }
    val isDarkTheme = QingLvColors.isDark

    DisposableEffect(activity, view) {
        val window = activity?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        controller?.apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
            hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            controller?.apply {
                show(WindowInsetsCompat.Type.systemBars())
                isAppearanceLightStatusBars = !isDarkTheme
                isAppearanceLightNavigationBars = !isDarkTheme
            }
        }
    }

    BackHandler(onBack = onMinimize)

    val session = uiState.guidedSession
    val isWork = session.phase == GuidedPhase.WORK
    val paused = session.isPaused
    val hasQueue = session.queue.isNotEmpty()

    val workAccent = QingLvColors.LimeAccent
    val restAccent = Color(0xFF86D3FF)
    val accent by animateColorAsState(
        targetValue = if (isWork) workAccent else restAccent,
        animationSpec = tween(420),
        label = "guidedPlayerAccent"
    )
    val bgTop by animateColorAsState(
        targetValue = if (isWork) QingLvColors.PlumHeroStart else Color(0xFF142338),
        animationSpec = tween(520),
        label = "guidedPlayerBgTop"
    )
    val bgBottom by animateColorAsState(
        targetValue = if (isWork) Color(0xFF1A152B) else Color(0xFF0C1624),
        animationSpec = tween(520),
        label = "guidedPlayerBgBottom"
    )

    val breathTransition = rememberInfiniteTransition(label = "guidedPlayerBreath")
    val breath by breathTransition.animateFloat(
        initialValue = 0.86f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "guidedPlayerBreathScale"
    )
    // Freeze the breathing glow while paused so the paused state feels calm and clear.
    val effectiveBreath = if (paused) 0.94f else breath
    val scrimAlpha by animateFloatAsState(
        targetValue = if (paused) 0.20f else 0f,
        animationSpec = tween(240),
        label = "guidedPlayerPauseScrim"
    )

    val countdown = rememberGuidedCountdownProgress(session)

    var showStopConfirm by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(bgTop, bgBottom)))
    ) {
        // Ambient breathing glow + decorative rings
        Canvas(modifier = Modifier.fillMaxSize()) {
            val glowCenter = Offset(size.width * 0.5f, size.height * 0.48f)
            val glowRadius = size.width * 0.72f * effectiveBreath
            val glowStrong = if (paused) 0.10f else 0.22f
            val glowSoft = if (paused) 0.03f else 0.06f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = glowStrong),
                        accent.copy(alpha = glowSoft),
                        Color.Transparent
                    ),
                    center = glowCenter,
                    radius = glowRadius
                ),
                radius = glowRadius,
                center = glowCenter
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.05f),
                radius = size.width * 0.44f * effectiveBreath,
                center = glowCenter,
                style = Stroke(width = 1.2.dp.toPx())
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.035f),
                radius = size.width * 0.56f * (1.86f - effectiveBreath),
                center = glowCenter,
                style = Stroke(width = 22.dp.toPx())
            )
        }

        // Paused dim scrim
        if (scrimAlpha > 0.001f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = scrimAlpha))
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
        ) {
            val availableWidth = maxWidth
            val availableHeight = maxHeight
            val landscape = availableWidth > availableHeight
            val compactPortrait = availableHeight < 720.dp
            val compactLandscape = availableHeight < 560.dp
            val maxContentWidth = if (landscape) 760.dp else 520.dp
            val minutesLeft = remainingMinutes(session, isWork)

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                if (landscape) {
                    val ringSize = (availableHeight * 0.46f).coerceIn(150.dp, 220.dp)
                    val poseSize = if (compactLandscape) 42.dp else 54.dp
                    val timerFontSize = if (compactLandscape) 38.sp else 50.sp
                    val title = if (isWork) session.currentExercise?.title ?: "跟练完成" else "调整呼吸"
                    val subtitle = if (isWork) {
                        session.currentExercise?.posture.orEmpty()
                    } else {
                        "放松肩颈，准备下一项"
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .widthIn(max = maxContentWidth)
                            .fillMaxWidth()
                            .padding(horizontal = 28.dp, vertical = 10.dp)
                    ) {
                        GuidedPlayerTopBar(
                            session = session,
                            isWork = isWork,
                            hasQueue = hasQueue,
                            accent = accent,
                            compact = true,
                            onMinimize = onMinimize
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        GuidedProgressSection(
                            session = session,
                            isWork = isWork,
                            accent = accent,
                            minutesLeft = minutesLeft,
                            compact = true
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(32.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                GuidedTimerRing(
                                    session = session,
                                    isWork = isWork,
                                    accent = accent,
                                    sweep = countdown.fraction,
                                    displaySeconds = countdown.seconds,
                                    ringSize = ringSize,
                                    poseSize = poseSize,
                                    timerFontSize = timerFontSize,
                                    compact = compactLandscape
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                GuidedPlayerControls(
                                    session = session,
                                    accent = accent,
                                    compact = true,
                                    onTogglePause = onTogglePause,
                                    onSkip = onSkip,
                                    onRequestStop = { showStopConfirm = true }
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = title,
                                    fontSize = if (compactLandscape) 24.sp else 28.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = subtitle,
                                    fontSize = 13.sp,
                                    color = QingLvColors.HeroSubtext,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                GuidedNextPreviewCard(
                                    isWork = isWork,
                                    hasQueue = hasQueue,
                                    next = session.nextExercise,
                                    accent = accent,
                                    compact = compactLandscape
                                )
                            }
                        }
                    }
                } else {
                    val ringSize = (availableHeight * 0.29f).coerceIn(160.dp, 232.dp)
                    val poseSize = if (compactPortrait) 48.dp else 66.dp
                    val timerFontSize = if (compactPortrait) 42.sp else 56.sp
                    val title = if (isWork) session.currentExercise?.title ?: "跟练完成" else "调整呼吸"
                    val subtitle = if (isWork) {
                        session.currentExercise?.posture.orEmpty()
                    } else {
                        "放松肩颈，准备下一项"
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .widthIn(max = maxContentWidth)
                            .fillMaxWidth()
                            .padding(
                                horizontal = if (compactPortrait) 16.dp else 22.dp,
                                vertical = if (compactPortrait) 8.dp else 10.dp
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        GuidedPlayerTopBar(
                            session = session,
                            isWork = isWork,
                            hasQueue = hasQueue,
                            accent = accent,
                            compact = compactPortrait,
                            onMinimize = onMinimize
                        )
                        Spacer(modifier = Modifier.height(if (compactPortrait) 8.dp else 10.dp))
                        GuidedProgressSection(
                            session = session,
                            isWork = isWork,
                            accent = accent,
                            minutesLeft = minutesLeft,
                            compact = compactPortrait
                        )
                        Spacer(modifier = Modifier.height(if (compactPortrait) 6.dp else 10.dp))

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = title,
                                fontSize = if (compactPortrait) 22.sp else 28.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(if (compactPortrait) 4.dp else 6.dp))
                            Text(
                                text = subtitle,
                                fontSize = 13.sp,
                                color = QingLvColors.HeroSubtext,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                            Spacer(modifier = Modifier.height(if (compactPortrait) 10.dp else 16.dp))
                            GuidedTimerRing(
                                session = session,
                                isWork = isWork,
                                accent = accent,
                                sweep = countdown.fraction,
                                displaySeconds = countdown.seconds,
                                ringSize = ringSize,
                                poseSize = poseSize,
                                timerFontSize = timerFontSize,
                                compact = compactPortrait
                            )
                        }

                        GuidedNextPreviewCard(
                            isWork = isWork,
                            hasQueue = hasQueue,
                            next = session.nextExercise,
                            accent = accent,
                            compact = compactPortrait
                        )
                        Spacer(modifier = Modifier.height(if (compactPortrait) 8.dp else 12.dp))
                        GuidedPlayerControls(
                            session = session,
                            accent = accent,
                            compact = compactPortrait,
                            onTogglePause = onTogglePause,
                            onSkip = onSkip,
                            onRequestStop = { showStopConfirm = true }
                        )
                    }
                }
            }
        }
    }

    if (showStopConfirm) {
        QingLvDialog(
            onDismissRequest = { showStopConfirm = false },
            title = "结束本次跟练？",
            confirmText = "结束并记录",
            onConfirm = {
                showStopConfirm = false
                onStop()
            },
            confirmDestructive = true,
            dismissText = "继续训练"
        ) {
            Text(
                text = "已完成的动作会自动记录到运动日志；不足 15 秒则不会计入记录。",
                fontSize = 13.sp,
                lineHeight = 20.sp,
                color = QingLvColors.InkSecondary
            )
        }
    }
}

@Composable
private fun GuidedPlayerTopBar(
    session: GuidedSessionState,
    isWork: Boolean,
    hasQueue: Boolean,
    accent: Color,
    compact: Boolean,
    onMinimize: () -> Unit
) {
    val barHeight = if (compact) 40.dp else 44.dp
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(barHeight)
    ) {
        val buttonSize = if (compact) 38.dp else 42.dp
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(buttonSize)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.10f))
                .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                .bounceClickable(pressedScale = 0.90f, onClick = onMinimize),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = "最小化跟练",
                tint = Color.White,
                modifier = Modifier.size(if (compact) 22.dp else 24.dp)
            )
        }

        val pillText = when {
            !hasQueue -> "跟练完成"
            !isWork -> "组间休息 · 准备 ${minOf(session.currentIndex + 2, session.queue.size)}/${session.queue.size}"
            else -> "训练中 · ${session.currentIndex + 1}/${session.queue.size}"
        }
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.10f))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(50))
                .padding(horizontal = if (compact) 12.dp else 14.dp, vertical = if (compact) 6.dp else 7.dp)
        ) {
            Text(
                text = pillText,
                fontSize = if (compact) 11.sp else 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = accent,
                maxLines = 1
            )
        }

        Column(
            modifier = Modifier.align(Alignment.CenterEnd),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = "已练 ${formatElapsed(session.elapsedWorkSeconds)}",
                style = TextStyle(
                    fontSize = if (compact) 10.sp else 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = QingLvColors.HeroSubtext,
                    fontFeatureSettings = "tnum"
                ),
                maxLines = 1
            )
            if (session.isPaused) {
                Text(
                    text = "已暂停",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accent
                )
            }
        }
    }
}

@Composable
private fun GuidedProgressSection(
    session: GuidedSessionState,
    isWork: Boolean,
    accent: Color,
    minutesLeft: Int?,
    compact: Boolean
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        if (session.queue.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                session.queue.indices.forEach { idx ->
                    val segColor = when {
                        !isWork && idx <= session.currentIndex -> accent.copy(alpha = 0.55f)
                        !isWork -> Color.White.copy(alpha = 0.16f)
                        idx < session.currentIndex -> accent.copy(alpha = 0.55f)
                        idx == session.currentIndex -> accent
                        else -> Color.White.copy(alpha = 0.16f)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(if (compact) 3.dp else 4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(segColor)
                    )
                }
            }
        }
        if (minutesLeft != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "预计剩余 $minutesLeft 分钟",
                modifier = Modifier.fillMaxWidth(),
                fontSize = 10.sp,
                color = QingLvColors.HeroSubtext.copy(alpha = 0.85f),
                textAlign = TextAlign.End,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun GuidedTimerRing(
    session: GuidedSessionState,
    isWork: Boolean,
    accent: Color,
    sweep: Float,
    displaySeconds: Int,
    ringSize: Dp,
    poseSize: Dp,
    timerFontSize: TextUnit,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val poseId = if (isWork) session.currentExercise?.id else session.nextExercise?.id ?: session.currentExercise?.id
    Box(
        modifier = modifier.size(ringSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = (if (compact) 10.dp else 11.dp).toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawCircle(
                color = Color.White.copy(alpha = 0.04f),
                radius = (size.minDimension - stroke) / 2f
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.12f),
                radius = (size.minDimension - stroke) / 2f,
                style = Stroke(width = stroke)
            )
            if (sweep > 0.002f) {
                drawArc(
                    color = accent,
                    startAngle = -90f,
                    sweepAngle = 360f * sweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                val angleRad = Math.toRadians((-90f + 360f * sweep).toDouble())
                val radius = (size.minDimension - stroke) / 2f
                val center = Offset(size.width / 2f, size.height / 2f)
                val dot = Offset(
                    x = center.x + (cos(angleRad) * radius).toFloat(),
                    y = center.y + (sin(angleRad) * radius).toFloat()
                )
                drawCircle(
                    color = accent.copy(alpha = 0.22f),
                    radius = stroke * 1.15f,
                    center = dot
                )
                drawCircle(
                    color = accent,
                    radius = stroke * 0.42f,
                    center = dot
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (poseId != null) {
                ExercisePoseBadge(
                    exerciseId = poseId,
                    tint = accent,
                    containerColor = Color.White.copy(alpha = 0.08f),
                    size = poseSize,
                    cornerRadius = if (compact) 16.dp else 20.dp,
                    modifier = Modifier.border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(if (compact) 16.dp else 20.dp)
                    )
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(poseSize)
                        .clip(RoundedCornerShape(if (compact) 16.dp else 20.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(
                            1.dp,
                            Color.White.copy(alpha = 0.12f),
                            RoundedCornerShape(if (compact) 16.dp else 20.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(poseSize * 0.45f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(if (compact) 4.dp else 6.dp))
            Text(
                text = when {
                    session.isPaused -> "已暂停"
                    !isWork -> "下一项预览"
                    else -> "动作剩余"
                },
                fontSize = if (compact) 10.sp else 11.sp,
                color = QingLvColors.HeroSubtext
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "$displaySeconds",
                style = TextStyle(
                    fontSize = timerFontSize,
                    fontWeight = FontWeight.Bold,
                    color = if (session.isPaused) Color.White.copy(alpha = 0.55f) else accent,
                    fontFeatureSettings = "tnum"
                )
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (session.isPaused) "点击下方继续" else "秒",
                fontSize = if (compact) 11.sp else 12.sp,
                color = QingLvColors.HeroSubtext
            )
        }
    }
}

@Composable
private fun GuidedNextPreviewCard(
    isWork: Boolean,
    hasQueue: Boolean,
    next: GuidedExercise?,
    accent: Color,
    compact: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(18.dp))
            .padding(
                horizontal = 14.dp,
                vertical = if (compact) 8.dp else 10.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (next != null) {
            val badgeSize = if (compact) 32.dp else 38.dp
            ExercisePoseBadge(
                exerciseId = next.id,
                tint = accent,
                containerColor = Color.White.copy(alpha = 0.10f),
                size = badgeSize,
                cornerRadius = if (compact) 10.dp else 12.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (!isWork) "休息结束后" else "下一个",
                    fontSize = 10.sp,
                    color = QingLvColors.HeroSubtext
                )
                Text(
                    text = next.title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "${next.workSeconds} 秒",
                style = TextStyle(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accent,
                    fontFeatureSettings = "tnum"
                )
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = if (hasQueue) "最后一个动作，坚持完成它" else "跟练完成",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun GuidedPlayerControls(
    session: GuidedSessionState,
    accent: Color,
    compact: Boolean,
    onTogglePause: () -> Unit,
    onSkip: () -> Unit,
    onRequestStop: () -> Unit
) {
    val controlHeight = if (compact) 50.dp else 56.dp
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(controlHeight)
                .clip(RoundedCornerShape(50))
                .background(accent)
                .bounceClickable(pressedScale = 0.96f, onClick = onTogglePause),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (session.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                    contentDescription = null,
                    tint = QingLvColors.InkOnLime,
                    modifier = Modifier.size(if (compact) 20.dp else 22.dp)
                )
                Text(
                    text = if (session.isPaused) "继续" else "暂停",
                    fontSize = if (compact) 14.sp else 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = QingLvColors.InkOnLime,
                    maxLines = 1
                )
            }
        }

        Box(
            modifier = Modifier
                .height(controlHeight)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.12f))
                .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(50))
                .bounceClickable(pressedScale = 0.94f, onClick = onSkip)
                .padding(horizontal = if (compact) 14.dp else 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "下一项",
                    tint = Color.White,
                    modifier = Modifier.size(if (compact) 18.dp else 19.dp)
                )
                Text(
                    text = "下一项",
                    fontSize = if (compact) 12.sp else 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1
                )
            }
        }

        Box(
            modifier = Modifier
                .height(controlHeight)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.10f))
                .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(50))
                .bounceClickable(pressedScale = 0.92f, onClick = onRequestStop)
                .padding(horizontal = if (compact) 12.dp else 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Stop,
                    contentDescription = "结束跟练",
                    tint = QingLvColors.HeroSubtext,
                    modifier = Modifier.size(if (compact) 18.dp else 19.dp)
                )
                Text(
                    text = "结束",
                    fontSize = if (compact) 12.sp else 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = QingLvColors.HeroSubtext,
                    maxLines = 1
                )
            }
        }
    }
}
