package com.qinglv.health.data

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * Dedicated permissions rationale for both the legacy provider and Android 14+.
 * This exported screen contains no personal health data or mutation actions.
 */
class HealthConnectRationaleActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = "轻律 · 健康连接权限说明"
        val dp = resources.displayMetrics.density
        val pad = (24 * dp).toInt()
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }
        column.addView(TextView(this).apply {
            textSize = 24f
            text = "健康连接隐私说明"
        })
        column.addView(TextView(this).apply {
            textSize = 16f
            setPadding(0, pad, 0, pad)
            text = """
                连接为可选功能。未授权时，仍可完整使用轻律的手动记录功能。

                轻律经你授权后，只读取所选日期在 Health Connect 中的步数、睡眠时长和体重，以在应用内单独展示。应用不向 Health Connect 写入记录，也不会把这些读取结果存入轻律的手动记录、导出文件或上传到服务器。

                在轻律中可以断开连接；也可随时在系统 Health Connect 权限管理中撤销权限。撤销后，轻律将无法继续读取对应的数据，手动记录不受影响。
            """.trimIndent()
        })
        column.addView(Button(this).apply {
            text = "返回"
            setOnClickListener { finish() }
        })
        setContentView(ScrollView(this).apply { addView(column) })
    }
}
