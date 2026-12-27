package com.qinglv.health.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.TextStyle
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

    if (!enabled || status != HealthConnectClient.SDK_AVAILABLE) {
        CleanCard(cornerRadius = 20.dp, modifier = modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = "设备健康数据",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = QingLvColors.InkPrimary
                        )
                        Text(
                            text = when (status) {
                                HealthConnectClient.SDK_UNAVAILABLE -> "本机暂不支持 Health Connect"
                                HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> "需安装或更新系统 Health Connect"
                                else -> "连接 Health Connect 同步步数与睡眠"
                            },
                            fontSize = 11.sp,
                            color = QingLvColors.InkMuted
                        )
                    }
                    when (status) {
                        HealthConnectClient.SDK_UNAVAILABLE -> {
                            SoftChip(
                                label = "重检",
                                selected = false,
                                onClick = {
                                    status = HealthConnectData.sdkStatus(app)
                                    refresh++
                                }
                            )
                        }
                        HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> {
                            SoftChip(
                                label = "去设置",
                                selected = false,
                                onClick = {
                                    if (!HealthConnectData.openSettings(context)) {
                                        error = "请在系统设置或应用商店查找 Health Connect。"
                                    }
                                }
                            )
                        }
                        else -> {
                            SoftChip(
                                label = "去连接",
                                selected = true,
                                onClick = {
                                    error = null
                                    try {
                                        permissionRequest.launch(HealthConnectData.permissions)
                                    } catch (_: Exception) {
                                        error = "系统授权界面不可用，请在设置检查健康连接。"
                                    }
                                }
                            )
                        }
                    }
                }
                error?.let {
                    Text(it, fontSize = 11.sp, color = QingLvColors.PeachInk)
                }
            }
        }
        return
    }

    CleanCard(modifier = modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("设备健康数据", fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                color = QingLvColors.InkPrimary)
            Text("来源：Android Health Connect · 仅在此展示，不重复写入日常记录",
                fontSize = 12.sp, color = QingLvColors.InkSecondary)
            run {
                    if (true) {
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SoftTextAction(
                                text = "刷新",
                                enabled = !loading,
                                containerColor = QingLvColors.InputSurface,
                                contentColor = QingLvColors.InkPrimary,
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f),
                                onClick = { refresh++ }
                            )
                            SoftTextAction(
                                text = "管理授权",
                                containerColor = QingLvColors.VioletSoft,
                                contentColor = QingLvColors.VioletPrimary,
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    try {
                                        permissionRequest.launch(HealthConnectData.permissions)
                                    } catch (_: Exception) {
                                        if (!HealthConnectData.openSettings(context)) error = "无法打开权限设置。"
                                    }
                                }
                            )
                            SoftTextAction(
                                text = "断开",
                                enabled = !disconnecting,
                                containerColor = QingLvColors.PeachSoft,
                                contentColor = QingLvColors.PeachInk,
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f),
                                onClick = {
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
                                }
                            )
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
        Text(
            text = value,
            style = TextStyle(
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = QingLvColors.InkPrimary,
                fontFeatureSettings = "tnum"
            )
        )
    }
}
