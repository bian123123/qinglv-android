package com.qinglv.health.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

data class AvatarPreset(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val bgStart: Color,
    val bgEnd: Color,
    val iconTint: Color
)

object AvatarPresets {
    val all: List<AvatarPreset> = listOf(
        AvatarPreset(
            id = "sprout",
            label = "嫩芽",
            icon = Icons.Rounded.Spa,
            bgStart = Color(0xFF2D2742),
            bgEnd = Color(0xFF4A3F6D),
            iconTint = Color(0xFFC8EE6D)
        ),
        AvatarPreset(
            id = "sun",
            label = "晨光",
            icon = Icons.Rounded.WbSunny,
            bgStart = Color(0xFFFFEFE0),
            bgEnd = Color(0xFFFFDFC2),
            iconTint = Color(0xFFD97224)
        ),
        AvatarPreset(
            id = "moon",
            label = "星月",
            icon = Icons.Rounded.Bedtime,
            bgStart = Color(0xFF312A54),
            bgEnd = Color(0xFF5A4E99),
            iconTint = Color(0xFFE5DEFF)
        ),
        AvatarPreset(
            id = "runner",
            label = "轻跑",
            icon = Icons.AutoMirrored.Rounded.DirectionsRun,
            bgStart = Color(0xFFE3F5D5),
            bgEnd = Color(0xFFC9EBAD),
            iconTint = Color(0xFF3E6A18)
        ),
        AvatarPreset(
            id = "heart",
            label = "活力",
            icon = Icons.Rounded.Favorite,
            bgStart = Color(0xFFFFE6EC),
            bgEnd = Color(0xFFFFCEDB),
            iconTint = Color(0xFFD94C73)
        ),
        AvatarPreset(
            id = "bolt",
            label = "能量",
            icon = Icons.Rounded.Bolt,
            bgStart = Color(0xFFFFF4D6),
            bgEnd = Color(0xFFFFE59E),
            iconTint = Color(0xFFC47F0E)
        ),
        AvatarPreset(
            id = "zen",
            label = "舒展",
            icon = Icons.Rounded.SelfImprovement,
            bgStart = Color(0xFFECE7FF),
            bgEnd = Color(0xFFD8CEFF),
            iconTint = Color(0xFF6B55EB)
        ),
        AvatarPreset(
            id = "pet",
            label = "萌宠",
            icon = Icons.Rounded.Pets,
            bgStart = Color(0xFFE3F2FD),
            bgEnd = Color(0xFFC2E1FA),
            iconTint = Color(0xFF2574B5)
        )
    )

    fun byId(id: String): AvatarPreset = all.find { it.id == id } ?: all.first()
}

@Composable
fun AvatarBadge(
    avatarId: String,
    size: Dp = 46.dp,
    selected: Boolean = false,
    borderColor: Color = Color.Transparent,
    modifier: Modifier = Modifier
) {
    val preset = AvatarPresets.byId(avatarId)
    val ringModifier = if (selected) {
        Modifier.border(2.5.dp, borderColor, CircleShape)
    } else if (borderColor != Color.Transparent) {
        Modifier.border(1.dp, borderColor, CircleShape)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(preset.bgStart, preset.bgEnd)))
            .then(ringModifier),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = preset.icon,
            contentDescription = preset.label,
            tint = preset.iconTint,
            modifier = Modifier.size(size * 0.50f)
        )
    }
}
