package com.qinglv.health.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.qinglv.health.data.HealthConnectData
import com.qinglv.health.data.HealthConnectSnapshot
import com.qinglv.health.data.WeightConverter
import com.qinglv.health.data.WeightUnit
import com.qinglv.health.ui.theme.QingLvColors
import java.time.LocalDate
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Optional, read-only cloud-free summary, separate from manually logged values. */
@Composable
fun HealthConnectSummaryCard(
    date: LocalDate,
    weightUnit: WeightUnit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val app = context.applicationContext
    val scope = rememberCoroutineScope()
    var enabled by remember { mutableStateOf(HealthConnectData.isEnabled(app)) }
    var status by remember { mutableIntStateOf(HealthConnectData.sdkStatus(app)) }
    var refresh by remember { mutableIntStateOf(0) }
    var summary by remember(date) { mutableStateOf<HealthConnectSnapshot?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var disconnecting by remember { mutableStateOf(false) }

    val permissionRequest = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        // A declined request never silently turns integration on.
        if (granted.any { it in HealthConnectData.permissions }) {
            HealthConnectData.setEnabled(app, true)
            enabled = true
        } else if (!enabled) {
            error = "未获得权限，可继续使用手动记录。"
        }
        refresh++
    }

    DisposableEffect(context) {
        val owner = context as? LifecycleOwner
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                status = HealthConnectData.sdkStatus(app)
                enabled = HealthConnectData.isEnabled(app)
                refresh++
            }
        }
        owner?.lifecycle?.addObserver(observer)
        onDispose { owner?.lifecycle?.removeObserver(observer) }
    }

    LaunchedEffect(date, status, enabled, refresh) {
        summary = null
        loading = false
        if (enabled && status == HealthConnectClient.SDK_AVAILABLE) {
            loading = true
            error = null
            try {
                summary = HealthConnectData.readDate(app, date)
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                error = "暂时无法读取健康连接，请检查系统服务及授权。"
            } finally {
                loading = false
            }
        }
    }

    CleanCard(modifier = modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("设备健康数据", fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                color = QingLvColors.InkPrimary)
            Text("来源：Android Health Connect · 仅在此展示，不重复写入日常记录",
                fontSize = 12.sp, color = QingLvColors.InkSecondary)
            when (status) {
                HealthConnectClient.SDK_UNAVAILABLE -> {
                    Text("本机不支持健康连接，仍可手动记录运动、睡眠和体重。",
                        fontSize = 13.sp, color = QingLvColors.InkSecondary)
                    TextButton(onClick = {
                        status = HealthConnectData.sdkStatus(app)
                        refresh++
                    }) { Text("重新检查") }
                }
                HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> {
                    Text("需要安装或更新系统健康连接服务。在部分小米系统上可能暂不可用。",
                        fontSize = 13.sp, color = QingLvColors.InkSecondary)
                    TextButton(onClick = {
                        if (!HealthConnectData.openSettings(context)) {
                            error = "请在系统设置或应用商店查找 Health Connect；也可直接手动记录。"
                        }
                    }) { Text("打开系统健康连接") }
                    TextButton(onClick = {
                        status = HealthConnectData.sdkStatus(app)
                        refresh++
                    }) { Text("重新检查") }
                }
                else -> {
                    if (!enabled) {
                        Text("按需授权步数、睡眠、体重读取；你可随时撤销。",
                            fontSize = 13.sp, color = QingLvColors.InkSecondary)
                        SoftSecondaryButton(text = "连接设备健康数据", onClick = {
                            error = null
                            try {
                                permissionRequest.launch(HealthConnectData.permissions)
                            } catch (_: Exception) {
                                error = "系统授权界面不可用，请在设置检查健康连接。"
                            }
                        }, modifier = Modifier.fillMaxWidth())
                    } else {
                        if (loading) {
                            Text("正在读取…", fontSize = 13.sp, color = QingLvColors.InkSecondary)
                        }
                        val data = summary
                        if (data != null) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Metric("步数",
                                    if (HealthConnectData.stepsPermission !in data.grantedPermissions) "未授权"
                                    else data.steps?.toString() ?: "暂无数据",
                                    Modifier.weight(1f))
                                Metric("睡眠",
                                    if (HealthConnectData.sleepPermission !in data.grantedPermissions) "未授权"
                                    else data.sleepMinutes?.let {
                                        String.format(Locale.US, "%.1f 小时", it / 60.0)
                                    } ?: "暂无数据",
                                    Modifier.weight(1f))
                                Metric("体重",
                                    if (HealthConnectData.weightPermission !in data.grantedPermissions) "未授权"
                                    else data.latestWeightKg?.let { WeightConverter.formatWithUnit(it, weightUnit) }
                                        ?: "暂无数据",
                                    Modifier.weight(1f))
                            }
                            if (data.hasReadError) {
                                Text("部分数据暂时读取失败；请刷新或检查授权。", fontSize = 12.sp,
                                    color = QingLvColors.InkSecondary)
                            }
                            if (data.grantedPermissions.isEmpty()) {
                                Text("尚未授权或权限已撤销，数据不会自动读取。", fontSize = 12.sp,
                                    color = QingLvColors.InkSecondary)
                            }
                        }
                        Text("可读取的数据取决于设备支持及已同步的健康 App。",
                            fontSize = 12.sp, color = QingLvColors.InkMuted)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            TextButton(onClick = { refresh++ }, enabled = !loading) { Text("刷新") }
                            TextButton(onClick = {
                                try {
                                    permissionRequest.launch(HealthConnectData.permissions)
                                } catch (_: Exception) {
                                    if (!HealthConnectData.openSettings(context)) error = "无法打开权限设置。"
                                }
                            }) { Text("管理授权") }
                            TextButton(enabled = !disconnecting, onClick = {
                                disconnecting = true
                                HealthConnectData.setEnabled(app, false)
                                enabled = false
                                summary = null
                                scope.launch {
                                    try {
                                        HealthConnectData.disconnect(app)
                                    } catch (cancel: CancellationException) {
                                        throw cancel
                                    } catch (_: Exception) {
                                        error = "轻律已停止读取；如需撤销系统授权，请在健康连接设置完成。"
                                    } finally {
                                        disconnecting = false
                                    }
                                }
                            }) { Text("断开") }
                        }
                    }
                }
            }
            error?.let { Text(it, fontSize = 12.sp, color = QingLvColors.PeachInk) }
        }
    }
}

@Composable
private fun Metric(label: String, value: String, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, fontSize = 12.sp, color = QingLvColors.InkSecondary)
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = QingLvColors.InkPrimary)
    }
}
