package com.qinglv.health.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import com.qinglv.health.data.Gender
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** The saved profile choice. Forms can preview a different value without changing it. */
internal val LocalCharacterGender = compositionLocalOf { Gender.UNSPECIFIED }

enum class CharacterPose { Rest, Stretch, Workout, Celebrate }

/** A standalone portrait. In the app, QingLvCharacter(Modifier.size(64.dp)) follows the profile. */
@Composable
fun QingLvCharacter(
    modifier: Modifier = Modifier,
    gender: Gender = LocalCharacterGender.current,
    pose: CharacterPose = CharacterPose.Rest
) {
    val motion = remember(pose) { Animatable(0f) }
    LaunchedEffect(pose) {
        if (pose != CharacterPose.Rest) motion.animateTo(1f, tween(850))
    }
    Canvas(modifier.size(80.dp)) {
        val side = size.minDimension
        translate((size.width - side) / 2f, (size.height - side) / 2f) {
            scale(side / 192f, pivot = Offset.Zero) {
                translate(-24f, -24f) {
                    val t = motion.value
                    if (pose == CharacterPose.Rest) {
                        drawCharacterPortrait(gender)
                    } else {
                        drawActivePortrait(gender, pose, t)
                    }
                }
            }
        }
    }
}

// All paths share a 240 × 240 viewport. Parse the illustration only once.
internal fun characterPath(data: String) = PathParser().parsePathString(data).toPath()

private val portraitCenter = Offset(120f, 120f)
private val pivot = Offset(100f, 145f)
private val lips = Offset(143f, 116f)
private val skin = Color(0xFFFFC59F)
private val shadow = Color(0xFFEB8D77)
private val ink = Color(0xFF30254E)
private val lime = Color(0xFFD7F875)
private val round = Stroke(width = 2.6f, cap = StrokeCap.Round)

private val frame = Path().apply { addOval(Rect(portraitCenter, 96f)) }
private val sky = Brush.verticalGradient(listOf(Color(0xFFA3DCFF), Color(0xFFEBFAFF)), 24f, 204f)
private val hills = characterPath("M0 150 Q54 107 109 141 T240 119 V240 H0Z")
private val shirt = characterPath("M34 230 Q39 173 69 163 L84 156 L119 159 Q148 166 159 226Z")
private val neck = characterPath("M84 123 Q90 154 77 161 Q104 184 127 163 Q113 154 116 123Z")
private val neckShade = characterPath("M85 123 L116 127 L115 151 Q97 148 85 134Z")
private val collar = characterPath("M76 160 Q100 181 127 163")
private val hair = Brush.linearGradient(
    listOf(Color(0xFF594590), ink), Offset(68f, 42f), Offset(94f, 116f)
)
private val bun = characterPath("M63 54 C55 42 65 22 83 24 C104 21 114 47 97 58 Q77 71 63 54Z")
private val bunLight = characterPath("M66 45 Q67 29 86 29 Q73 33 66 45 M84 32 Q98 28 101 44 Q95 35 84 32")
private val tie = characterPath("M62 65 Q75 45 100 49")
private val hairBack = characterPath(
    "M87 141 C44 129 38 96 56 67 C70 45 102 38 128 59 Q143 69 139 92Z"
)
private val face = characterPath(
    "M74 101 Q78 52 119 62 Q140 72 136 93 C135 100 149 101 147 106 " +
        "Q146 109 141 109 L143 116 Q140 119 141 124 Q144 142 123 140 " +
        "Q96 138 80 119Z"
)
private val bangs = characterPath(
    "M121 64 Q116 82 93 92 Q89 108 99 117 Q87 114 85 100 Q79 124 69 123 " +
        "C39 92 72 39 113 51 Q142 56 145 82 Q130 79 121 64Z"
)
private val locks = characterPath(
    "M56 94 Q58 61 97 56 Q70 65 56 94 M72 82 Q84 61 110 60 Q94 65 72 82 " +
        "M119 56 Q134 58 139 73Z"
)
private val brow = characterPath("M112 87 Q120 82 127 87")
private val eyelash = characterPath("M112 96 Q120 103 128 95 M114 97 L110 97")
private val smile = characterPath("M132 115 Q136 119 142 116")
private val blush = Brush.radialGradient(
    listOf(Color(0xCFFF837B), Color(0x00FF837B)), Offset(111f, 111f), 13f
)
private val shortHair = characterPath(
    "M89 136 Q57 126 54 101 L49 105 Q43 87 54 72 L45 73 Q51 58 75 52 " +
        "L67 45 Q85 39 100 46 Q118 35 140 43 L133 49 L150 50 Q141 68 119 68 " +
        "L93 92 L85 119Z"
)
private val quiff = characterPath(
    "M56 85 Q68 52 103 52 L142 53 Q131 75 100 72 L104 80 L93 79 L89 106 " +
        "L80 104 L74 114Z"
)
private val quiffLight = characterPath("M69 72 Q85 49 120 52 Q91 57 69 72 M91 65 Q115 52 135 54 Q121 63 91 65")
private val shortBrow = characterPath("M111 86 Q119 84 128 88")
private val curls = characterPath(
    "M89 139 Q70 144 65 131 Q49 129 51 114 Q38 102 49 89 " +
        "C46 37 132 29 137 80 L95 102Z"
)
private val fringe = characterPath(
    "M54 86 L111 57 L129 64 Q134 79 115 79 Q108 90 98 88 Q101 99 90 104 L77 100 L68 116Z"
)
private val cap = characterPath("M45 93 Q43 44 83 40 Q119 33 135 66 Q88 69 45 93Z")
private val capSeam = characterPath("M85 40 Q69 53 71 80")
private val visor = characterPath("M90 76 Q122 60 157 63 Q163 66 144 71Z")

private enum class Outfit(val shirt: Color, val sleeve: Color, val trim: Color) {
    Violet(Color(0xFF6652DE), Color(0xFF8E7CFF), Color(0xFFC7BFFF)),
    Blue(Color(0xFF28498D), Color(0xFF3971D9), lime),
    Teal(Color(0xFF157478), Color(0xFF2B9996), Color(0xFFACF3D4))
}

private val Gender.outfit: Outfit
    get() = when (this) {
        Gender.FEMALE -> Outfit.Violet
        Gender.MALE -> Outfit.Blue
        Gender.UNSPECIFIED -> Outfit.Teal
    }

private val fingers = characterPath(
    "M-9 3 Q-15 -6 -10 -22 Q-9 -26 -4 -26 L15 -24 Q21 -22 17 -17 " +
        "Q21 -13 17 -10 Q20 -5 15 -3 L9 4 Q0 12 -9 3Z"
)
private val creases = characterPath("M7 -18 L17 -17 M7 -11 L17 -10")
private val sleeve = characterPath("M0 -21 L33 -20 Q38 -20 38 -15 L38 16 Q38 21 33 21 L0 22 C-28 22 -28 -21 0 -21Z")
private val cuff = characterPath("M30 -20 L30 21")

/** Draw in the same viewport for every pose. An action can anchor a prop at the moving mouth. */
internal fun DrawScope.drawCharacterPortrait(
    gender: Gender,
    headAngle: Float = 0f,
    mouthOpen: Float = 0f,
    action: (DrawScope.(mouth: Offset) -> Unit)? = null
) {
    drawCircle(sky, 96f, portraitCenter)
    clipPath(frame) {
        drawPath(hills, Color.White.copy(alpha = 0.45f))
        scale(0.89f, pivot = Offset(125f, 172f)) {
            translate(if (action == null) 20f else 0f, 0f) {
                val outfit = gender.outfit
                drawPath(shirt, outfit.shirt)
                drawPath(neck, skin)
                drawPath(neckShade, shadow)
                drawPath(collar, outfit.trim, style = Stroke(5f))
                rotate(headAngle, pivot) { drawHead(gender, mouthOpen) }
                if (action == null) {
                    drawSleeve(outfit, 82f)
                } else {
                    action(pivot + (lips - pivot).rotated(headAngle))
                }
            }
        }
    }
}

private fun DrawScope.drawHead(gender: Gender, mouthOpen: Float) {
    when (gender) {
        Gender.FEMALE -> {
            drawPath(bun, hair)
            drawPath(bunLight, Color(0xFF856FC1))
            drawPath(tie, lime, style = Stroke(8f, cap = StrokeCap.Round))
            drawPath(hairBack, hair)
        }
        Gender.MALE -> drawPath(shortHair, hair)
        Gender.UNSPECIFIED -> drawPath(curls, hair)
    }
    drawPath(face, skin)
    when (gender) {
        Gender.FEMALE -> {
            drawPath(bangs, hair)
            drawPath(locks, Color(0xFF7964AF))
        }
        Gender.MALE -> {
            drawPath(quiff, hair)
            drawPath(quiffLight, Color(0xFF7964AF))
        }
        Gender.UNSPECIFIED -> {
            drawPath(fringe, hair)
            drawPath(cap, Color(0xFF58C9A9))
            drawPath(capSeam, Color(0xFF319A89), style = Stroke(2f))
            drawCircle(Color(0xFF319A89), 4f, Offset(85f, 40f))
            drawPath(visor, Color(0xFF157478))
        }
    }
    drawCircle(skin, 10f, Offset(82f, 109f))
    drawCircle(shadow, 5f, Offset(82f, 110f))
    if (gender == Gender.FEMALE) drawCircle(lime, 4f, Offset(82f, 118f))
    drawCircle(blush, 13f, Offset(111f, 111f), alpha = if (gender == Gender.FEMALE) 1f else 0.55f)
    if (gender == Gender.MALE) {
        drawPath(shortBrow, ink, style = Stroke(4f, cap = StrokeCap.Round))
    } else {
        drawPath(brow, ink, style = round)
    }
    drawPath(eyelash, ink, style = round)
    drawPath(smile, Color(0xFFAF4953), alpha = 1f - mouthOpen, style = round)
    drawCircle(Color(0xFFBE5660), 2.4f * mouthOpen, lips)
}

internal fun Offset.rotated(degrees: Float): Offset {
    val angle = degrees * (PI / 180).toFloat()
    return Offset(x * cos(angle) - y * sin(angle), x * sin(angle) + y * cos(angle))
}

private val shoulder = Offset(84f, 185f)

private fun DrawScope.drawSleeve(outfit: Outfit, angle: Float) {
    translate(shoulder.x, shoulder.y) {
        rotate(angle, Offset.Zero) {
            drawPath(sleeve, outfit.sleeve)
            drawPath(cuff, outfit.trim, style = Stroke(3f))
        }
    }
}

/** The prop is drawn between the arm and fingers, in wrist-local coordinates. */
internal fun DrawScope.drawHoldingArm(
    gender: Gender,
    wrist: Offset,
    angle: Float,
    prop: DrawScope.() -> Unit
) {
    // Solve the elbow from the two endpoints so neither arm segment stretches.
    val span = wrist - shoulder
    val length = span.getDistance().coerceAtLeast(0.001f)
    val segment = 66f
    val height = sqrt((segment * segment - length * length / 4f).coerceAtLeast(0f))
    val elbow = shoulder + span * 0.5f + Offset(-span.y, span.x) * (height / length)
    drawLine(Color(0xFFF6AC8A), shoulder, elbow, 23f, StrokeCap.Round)
    drawLine(skin, elbow, wrist, 20f, StrokeCap.Round)
    val arm = elbow - shoulder
    drawSleeve(gender.outfit, atan2(arm.y, arm.x) * (180 / PI).toFloat())
    translate(wrist.x, wrist.y) { rotate(angle, Offset.Zero) { prop() } }
    drawLine(skin, wrist + (elbow - wrist) * 0.2f, wrist, 20f, StrokeCap.Round)
    translate(wrist.x, wrist.y) {
        rotate(angle, Offset.Zero) {
            drawPath(fingers, skin)
            drawPath(creases, shadow, style = Stroke(1.6f, cap = StrokeCap.Round))
        }
    }
}

private val sparkle = characterPath("M0 -14 Q2 -2 12 0 Q2 2 0 14 Q-2 2 -12 0 Q-2 -2 0 -14Z")

private fun DrawScope.drawActivePortrait(gender: Gender, pose: CharacterPose, t: Float) {
    val workout = pose == CharacterPose.Workout
    val celebrating = pose == CharacterPose.Celebrate
    val reach = if (workout) sin(t * PI.toFloat()) else t
    drawCharacterPortrait(gender, headAngle = -10f * reach) {
        val wrist = when (pose) {
            CharacterPose.Workout -> Offset(176f - 7f * reach, 167f - 37f * reach)
            CharacterPose.Celebrate -> Offset(164f, 154f - 67f * reach)
            else -> Offset(175f + 13f * reach, 163f - 56f * reach)
        }
        drawHoldingArm(gender, wrist, -16f + 18f * reach) {
            if (workout) {
                drawLine(ink, Offset(-24f, -12f), Offset(24f, -12f), 8f)
                for (x in listOf(-22f, 22f)) {
                    drawLine(ink, Offset(x, -24f), Offset(x, 0f), 12f, StrokeCap.Round)
                }
            }
        }
    }
    if (celebrating) {
        translate(178f, 54f) { drawPath(sparkle, Color(0xFFFFB026), alpha = t) }
        translate(40f, 149f) { drawPath(sparkle, Color(0xFFFFB026), alpha = t) }
    }
}
