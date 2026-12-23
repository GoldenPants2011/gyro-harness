// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.dsh.gyroharness.android.DiagLog
import com.dsh.gyroharness.ui.StarPosApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        DiagLog.init(this)
        runCatching { com.dsh.gyroharness.android.EphemerisAvailability.ensureInstalled(this) }
        DiagLog.i("App", "MainActivity.onCreate")
        com.dsh.gyroharness.android.DeviceParams.ensureInitialized(this)
        com.dsh.gyroharness.android.AccelBiasStore.loadAndApply(this)
        setContent { StarPosApp() }
    }
}
