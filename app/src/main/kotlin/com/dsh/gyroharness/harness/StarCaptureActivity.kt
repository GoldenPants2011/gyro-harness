// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness.harness

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dsh.gyroharness.android.AccelBiasStore
import com.dsh.gyroharness.android.DiagLog
import com.dsh.gyroharness.android.DeviceParams
import com.dsh.gyroharness.ui.FieldScreen
import com.dsh.gyroharness.ui.HarnessMaterialTheme
import com.dsh.gyroharness.ui.applyTheme

/**
 * **完整采集页**：只挂采集页本身（[FieldScreen]），不再打开原版 App 的整套界面。
 *
 * 之前这里 `setContent { StarPosApp() }`，等于把原版 App 的五个 Tab（首页/采集/会话/结果/设置）
 * 全搬进来——"移植性验证"就成了"整包搬家"。现在只复用采集页，并在左上角加返回。
 */
class StarCaptureActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        DiagLog.init(this)
        runCatching { com.dsh.gyroharness.android.EphemerisAvailability.ensureInstalled(this) }
        DiagLog.i("Capture", "StarCaptureActivity.onCreate")
        // 只补缺失文件，不覆盖已有标定（本机标定在外部目录里，会被 existsAny 认出来）
        DeviceParams.ensureInitialized(this)
        runCatching { AccelBiasStore.loadAndApply(this) }
        setContent {
            HarnessMaterialTheme {
            Box(Modifier.fillMaxSize().statusBarsPadding()) {
                FieldScreen(
                    onOpenCleanup = null,
                    autoExtrinsicCalib = intent.getBooleanExtra("auto_extrinsic", false),
                    autoPlumbCalib = intent.getBooleanExtra("auto_plumb", false),
                    autoIntrinsicCalib = intent.getBooleanExtra("auto_intrinsic", false),
                )
                // 采集页原本挂在原版 App 的 Scaffold 里，独立挂载后自己补状态栏留白；
                // 返回按钮放底部中间，避免压住采集页自己的标题行。
                BackChip(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 14.dp),
                ) { finish() }
            }
            }
        }
    }
}

@Composable
private fun BackChip(modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .background(Color(0xCC0B1220), RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text("← 返回台架", color = Color(0xFFB9C6DA), fontSize = 11.sp)
    }
}
