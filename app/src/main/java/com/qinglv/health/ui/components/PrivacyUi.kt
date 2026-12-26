package com.qinglv.health.ui.components

import android.app.Activity
import android.app.Application
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.invisibleToUser
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewModelScope
import com.qinglv.health.data.EncryptedBackup
import com.qinglv.health.data.PrivacySettings
import com.qinglv.health.ui.theme.QingLvColors
import com.qinglv.health.widget.QingLvWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Main content uses this value to suppress any separate-window dialogs/sheets
 * while locked, retaining launchers and the pending dialog state. */
val LocalPrivacyScreenLocked = staticCompositionLocalOf { false }

internal enum class AuthenticationAction {
    UNLOCK, ENABLE, DISABLE
}

internal class PrivacyGateModel(application: Application) : AndroidViewModel(application) {
    var enabled by mutableStateOf(PrivacySettings.isEnabled(application))
        private set
    var unlocked by mutableStateOf(!enabled)
        private set
    // Only compose health content after the first successful unlock, but keep
    // it mounted across subsequent background locks to preserve activity result
    // launchers, pending imports and navigation.
    var contentMayExist by mutableStateOf(!enabled)
        private set
    var deviceSecure by mutableStateOf(keyguard(application).isDeviceSecure)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var action: AuthenticationAction? = null
        private set
    private var backgroundAt: Long? = null

    fun onBackground(changingConfigurations: Boolean) {
        if (!changingConfigurations) backgroundAt = SystemClock.elapsedRealtime()
    }

    fun onForeground() {
        deviceSecure = keyguard(getApplication<Application>()).isDeviceSecure
        val elapsed = backgroundAt?.let { SystemClock.elapsedRealtime() - it } ?: 0L
        backgroundAt = null
        if (enabled && elapsed >= PrivacySettings.LOCK_AFTER_MS) {
            unlocked = false
            error = null
        }
    }

    fun begin(newAction: AuthenticationAction) {
        action = newAction
        error = null
    }

    fun fail(message: String) {
        action = null
        error = message
    }

    fun authenticated() {
        val requested = action ?: return
        action = null
        error = null
        when (requested) {
            AuthenticationAction.UNLOCK -> {
                unlocked = true
                contentMayExist = true
            }
            AuthenticationAction.ENABLE -> setProtection(true)
            AuthenticationAction.DISABLE -> setProtection(false)
        }
    }

    fun resetWhenDeviceSecurityRemoved() {
        // Recovery is permitted only after Android's secure screen lock has
        // been removed, not when hardware is busy or fingerprint is locked out.
        val context = getApplication<Application>()
        if (!keyguard(context).isDeviceSecure) setProtection(false)
    }

    private fun setProtection(protect: Boolean) {
        val context = getApplication<Application>()
        try {
            PrivacySettings.setEnabled(context, protect)
            enabled = protect
            unlocked = true
            contentMayExist = true
            backgroundAt = null
            // Immediately invalidate any private values on launcher widgets.
            viewModelScope.launch(Dispatchers.IO) {
                runCatching { QingLvWidgetProvider.refreshAll(context) }
            }
        } catch (_: Exception) {
            error = "无法更改应用锁设置，请重试"
        }
    }
}

private data class PrivacyController(
    val activity: FragmentActivity,
    val model: PrivacyGateModel,
    val requestAuthentication: (AuthenticationAction, Boolean) -> Unit
)

private val LocalPrivacyController = staticCompositionLocalOf<PrivacyController?> { null }

private fun keyguard(context: Context): KeyguardManager =
    context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager

private fun allowedAuthenticators(): Int =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) BIOMETRIC_STRONG or DEVICE_CREDENTIAL
    else BIOMETRIC_WEAK or DEVICE_CREDENTIAL

private fun openDeviceSecuritySettings(context: Context) {
    runCatching { context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS)) }
}

/**
 * On-device, optional screen lock. Health data never leaves the device for
 * authentication. Authentication grants the current in-memory session only;
 * process death resets the gate. No password or biometric data is stored.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun PrivacyGate(
    activity: FragmentActivity,
    content: @Composable () -> Unit
) {
    val model: PrivacyGateModel = viewModel(key = "qinglv-privacy-gate")
    val locked = model.enabled && !model.unlocked

    // The Activity-scoped model preserves the action through rotation;
    // installing a new callback on recreation lets AndroidX return the pending
    // authentication result to the new Activity.
    val biometricPrompt = remember(activity, model) {
        BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    model.authenticated()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    model.fail(
                        if (errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                            errorCode == BiometricPrompt.ERROR_CANCELED ||
                            errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON
                        ) "验证已取消"
                        else "无法完成系统验证：$errString"
                    )
                }
            }
        )
    }

    val credentialLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) model.authenticated()
        else model.fail("验证已取消")
    }

    val requestAuthentication: (AuthenticationAction, Boolean) -> Unit = { action, credentialOnly ->
        model.begin(action)
        try {
            val secure = keyguard(activity).isDeviceSecure
            val allowed = allowedAuthenticators()
            val biometricAvailable =
                BiometricManager.from(activity).canAuthenticate(allowed) == BiometricManager.BIOMETRIC_SUCCESS
            val useCredential = credentialOnly || !biometricAvailable
            if (useCredential && !secure) {
                model.fail("请先在系统设置录入指纹或开启手机锁屏密码")
            } else if (useCredential && Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
                // Compatibility for devices where Android 10 and earlier do
                // not support the credential-only BiometricPrompt combination.
                @Suppress("DEPRECATION")
                val intent = keyguard(activity).createConfirmDeviceCredentialIntent(
                    "轻律隐私保护", "验证手机锁屏密码后继续"
                )
                if (intent == null) model.fail("系统暂不能验证锁屏密码")
                else credentialLauncher.launch(intent)
            } else {
                val promptAllowed = if (useCredential) DEVICE_CREDENTIAL else allowed
                val title = when (action) {
                    AuthenticationAction.ENABLE -> "启用应用锁"
                    AuthenticationAction.DISABLE -> "关闭应用锁"
                    AuthenticationAction.UNLOCK -> "解锁轻律"
                }
                biometricPrompt.authenticate(
                    BiometricPrompt.PromptInfo.Builder()
                        .setTitle(title)
                        .setSubtitle("使用本机系统安全验证")
                        .setAllowedAuthenticators(promptAllowed)
                        .build()
                )
            }
        } catch (_: Exception) {
            model.fail("系统验证暂不可用，请重试或使用手机锁屏密码")
        }
    }

    DisposableEffect(activity, model) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> model.onBackground(activity.isChangingConfigurations)
                Lifecycle.Event.ON_START -> model.onForeground()
                else -> Unit
            }
        }
        activity.lifecycle.addObserver(observer)
        onDispose { activity.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(activity, model.enabled) {
        if (model.enabled) activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        else activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose {}
    }

    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(locked) {
        if (locked) {
            focusManager.clearFocus(force = true)
            keyboard?.hide()
        }
    }

    CompositionLocalProvider(
        LocalPrivacyController provides PrivacyController(activity, model, requestAuthentication),
        LocalPrivacyScreenLocked provides locked
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (model.contentMayExist) {
                val concealed = if (locked) Modifier
                    .alpha(0f)
                    .onPreviewKeyEvent { true }
                    .clearAndSetSemantics { invisibleToUser() }
                else Modifier
                Box(Modifier.fillMaxSize().then(concealed)) { content() }
            }
            if (locked) {
                BackHandler { activity.moveTaskToBack(true) }
                PrivacyLockScreen(
                    activity = activity,
                    secure = model.deviceSecure,
                    error = model.error,
                    onUnlock = { requestAuthentication(AuthenticationAction.UNLOCK, false) },
                    onCredential = { requestAuthentication(AuthenticationAction.UNLOCK, true) },
                    onResetProtection = model::resetWhenDeviceSecurityRemoved
                )
            }
        }
    }
}

@Composable
private fun PrivacyLockScreen(
    activity: FragmentActivity,
    secure: Boolean,
    error: String?,
    onUnlock: () -> Unit,
    onCredential: () -> Unit,
    onResetProtection: () -> Unit
) {
    var confirmReset by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(QingLvColors.Background)
            // This full-screen pointer target blocks all taps to the hidden
            // health UI. Child lock controls receive their events first.
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent(PointerEventPass.Final)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        AmbientBlurBackground()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                Modifier.size(76.dp).clip(CircleShape).background(QingLvColors.VioletSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Lock, contentDescription = null,
                    tint = QingLvColors.VioletPrimary, modifier = Modifier.size(34.dp)
                )
            }
            Spacer(Modifier.height(20.dp))
            Text(
                "轻律已锁定", fontSize = 24.sp, fontWeight = FontWeight.Bold,
                color = QingLvColors.InkPrimary
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "你的健康记录只属于你。验证本机指纹或锁屏密码后继续。",
                color = QingLvColors.InkSecondary, textAlign = TextAlign.Center,
                fontSize = 14.sp
            )
            Spacer(Modifier.height(24.dp))
            PrimaryLimeButton(text = "解锁轻律", onClick = onUnlock)
            if (secure) {
                TextButton(onClick = onCredential) { Text("使用手机锁屏密码") }
            } else {
                TextButton(onClick = { openDeviceSecuritySettings(activity) }) {
                    Text("去系统设置恢复安全凭据")
                }
                TextButton(onClick = { confirmReset = true }) {
                    Text("本机已移除锁屏密码：仅关闭应用锁")
                }
            }
            if (!error.isNullOrBlank()) {
                Text(
                    error, color = QingLvColors.InkMuted, fontSize = 13.sp,
                    textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
    }
    if (confirmReset && !secure) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("移除本机应用锁？") },
            text = { Text("Android 已没有安全锁屏凭据，无法继续验证。关闭后健康记录可直接打开，原有记录不会被删除。也可以先去系统设置恢复锁屏密码。") },
            confirmButton = {
                TextButton(onClick = {
                    confirmReset = false
                    onResetProtection()
                }) { Text("确认关闭应用锁") }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("取消") } }
        )
    }
}

/** Place this optional settings dialog inside PrivacyGate. */
@Composable
fun PrivacySettingsDialog(onDismiss: () -> Unit) {
    val controller = LocalPrivacyController.current
    if (controller == null) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("隐私保护") },
            text = { Text("应用锁暂不可用") },
            confirmButton = { TextButton(onClick = onDismiss) { Text("知道了") } }
        )
        return
    }
    val model = controller.model
    val activity = controller.activity
    val secure = model.deviceSecure
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("隐私保护") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    if (model.enabled) "应用锁 · 已启用" else "应用锁 · 未启用",
                    fontWeight = FontWeight.SemiBold, color = QingLvColors.InkPrimary
                )
                Text(
                    "启动轻律或后台停留超过 30 秒后，通过 Android 系统指纹或手机锁屏密码验证。启用后还会隐藏最近任务截图和桌面小组件中的健康记录。",
                    color = QingLvColors.InkSecondary
                )
                Text(
                    "这是本机访问保护，不会加密数据库。导出备份时可单独设置独立的加密密码。",
                    fontSize = 12.sp, color = QingLvColors.InkMuted
                )
                if (!secure && !model.enabled) {
                    TextButton(onClick = { openDeviceSecuritySettings(activity) }) {
                        Text("先开启系统锁屏密码")
                    }
                }
                model.error?.let { Text(it, color = QingLvColors.PeachInk, fontSize = 12.sp) }
            }
        },
        confirmButton = {
            TextButton(
                enabled = secure,
                onClick = {
                    controller.requestAuthentication(
                        if (model.enabled) AuthenticationAction.DISABLE else AuthenticationAction.ENABLE,
                        false
                    )
                }
            ) { Text(if (model.enabled) "验证并关闭" else "验证并启用") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("完成") } }
    )
}

/**
 * Password entry for encrypted backups. Never save password state across
 * configuration changes. The parent runs the expensive crypto off-main and
 * should clear its CharArray immediately after consuming it.
 */
@Composable
fun BackupPasswordDialog(
    isExport: Boolean,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    error: String? = null,
    busy: Boolean = false
) {
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    val lengthOk = password.length in
        EncryptedBackup.MIN_PASSWORD_LENGTH..EncryptedBackup.MAX_PASSWORD_LENGTH
    val match = !isExport || password == confirmation
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(if (isExport) "设置备份加密密码" else "解锁加密备份") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    if (isExport)
                        "至少 8 个字符。请妥善保存密码，轻律无法找回；密码不会保存或上传。"
                    else
                        "输入导出时设置的独立密码。验证成功后才会预览备份，不会直接覆盖数据。",
                    fontSize = 13.sp, color = QingLvColors.InkSecondary
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it.take(EncryptedBackup.MAX_PASSWORD_LENGTH) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy,
                    label = { Text("备份密码") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )
                if (isExport) {
                    OutlinedTextField(
                        value = confirmation,
                        onValueChange = { confirmation = it.take(EncryptedBackup.MAX_PASSWORD_LENGTH) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !busy,
                        label = { Text("再次输入密码") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        isError = confirmation.isNotEmpty() && !match
                    )
                    if (confirmation.isNotEmpty() && !match) {
                        Text("两次输入的密码不一致", color = QingLvColors.PeachInk, fontSize = 12.sp)
                    }
                }
                if (busy) CircularProgressIndicator(modifier = Modifier.size(24.dp))
                error?.let { Text(it, color = QingLvColors.PeachInk, fontSize = 12.sp) }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !busy && lengthOk && match,
                onClick = {
                    val submitted = password
                    password = ""
                    confirmation = ""
                    onConfirm(submitted)
                }
            ) { Text(if (isExport) "加密并导出" else "验证密码") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("取消") } }
    )
}
