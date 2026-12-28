package com.qinglv.health

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import com.qinglv.health.data.PrivacySettings
import androidx.fragment.app.FragmentActivity
import androidx.activity.viewModels
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.qinglv.health.widget.QingLvWidgetProvider
import com.qinglv.health.ui.HealthViewModel

class MainActivity : FragmentActivity() {
    private val healthViewModel: HealthViewModel by viewModels()
    private var widgetAction by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (PrivacySettings.isEnabled(this)) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        widgetAction = intent.getStringExtra(QingLvWidgetProvider.EXTRA_ACTION)
            ?.takeIf { it == QingLvWidgetProvider.ACTION_QUICK_ADD || it == QingLvWidgetProvider.ACTION_WEIGHT }
        intent.removeExtra(QingLvWidgetProvider.EXTRA_ACTION)
        enableEdgeToEdge()
        setContent {
            QingLvRoot(activity = this, viewModel = healthViewModel, widgetAction = widgetAction,
                onWidgetActionConsumed = { widgetAction = null })
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        widgetAction = intent.getStringExtra(QingLvWidgetProvider.EXTRA_ACTION)
            ?.takeIf { it == QingLvWidgetProvider.ACTION_QUICK_ADD || it == QingLvWidgetProvider.ACTION_WEIGHT }
        intent.removeExtra(QingLvWidgetProvider.EXTRA_ACTION)
        healthViewModel.refreshCurrentData()
    }

    override fun onResume() {
        super.onResume()
        healthViewModel.refreshCurrentData()
    }
}
