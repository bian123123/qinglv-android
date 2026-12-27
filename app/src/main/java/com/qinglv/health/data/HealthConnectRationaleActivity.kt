package com.qinglv.health.data

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.ui.components.AmbientBlurBackground
import com.qinglv.health.ui.components.CleanCard
import com.qinglv.health.ui.components.PrimaryLimeButton
import com.qinglv.health.ui.theme.QingLvColors
import com.qinglv.health.ui.theme.QingLvTheme

/**
 * Dedicated permissions rationale for both the legacy provider and Android 14+.
 * This exported screen contains no personal health data or mutation actions.
 */
class HealthConnectRationaleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = "轻律 · 健康连接权限说明"
        enableEdgeToEdge()
        setContent {
            val useDark = isSystemInDarkTheme()
            DisposableEffect(useDark) {
                val style = if (useDark) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }

            QingLvTheme(themeMode = ThemeMode.SYSTEM) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AmbientBlurBackground()
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp, vertical = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(QingLvColors.VioletSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = QingLvColors.VioletPrimary,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "健康连接隐私说明",
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                color = QingLvColors.InkPrimary
                            )
                            Text(
                                text = "Android Health Connect · 仅本机只读展示",
                                fontSize = 13.sp,
                                color = QingLvColors.InkMuted
                            )
                        }

                        CleanCard(
                            cornerRadius = 24.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Text(
                                    text = "连接为可选功能。未授权时，仍可完整使用轻律的全部手动记录功能。",
                                    fontSize = 14.sp,
                                    lineHeight = 22.sp,
                                    color = QingLvColors.InkPrimary
                                )
                                Text(
                                    text = "轻律经你授权后，仅读取所选日期在 Health Connect 中的步数、睡眠时长和体重，并在应用内单独展示。应用不会向 Health Connect 写入记录，也不会将读取结果存入手动记录、导出文件或上传至任何服务器。",
                                    fontSize = 14.sp,
                                    lineHeight = 22.sp,
                                    color = QingLvColors.InkSecondary
                                )
                                Text(
                                    text = "你可以随时在轻律中断开连接，或在系统 Health Connect 权限管理中撤销授权。撤销后，轻律将停止读取对应数据，你的手动记录不受任何影响。",
                                    fontSize = 14.sp,
                                    lineHeight = 22.sp,
                                    color = QingLvColors.InkSecondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        PrimaryLimeButton(
                            text = "我知道了，返回",
                            onClick = { finish() }
                        )
                    }
                }
            }
        }
    }
}
