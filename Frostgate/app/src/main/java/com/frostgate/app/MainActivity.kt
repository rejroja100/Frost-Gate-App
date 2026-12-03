package com.frostgate.app

import android.Manifest
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.frostgate.app.ui.FrostgateRoot
import com.frostgate.app.ui.MainViewModel
import com.frostgate.app.ui.theme.FrostgateTheme

class MainActivity : ComponentActivity() {

    private val vm: MainViewModel by viewModels()
    private var afterVpn: (() -> Unit)? = null

    private val vpnConsent = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val action = afterVpn; afterVpn = null
        if (res.resultCode == RESULT_OK) action?.invoke()
    }
    private val notifPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        continueVpnFlow() // proceed whether or not it was granted; the FGS works without it
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { FrostgateTheme { FrostgateRoot(vm, ::ensureVpn) } }
    }

    /** Runs [then] once notifications (13+) and the system VPN consent dialog are sorted out. */
    private fun ensureVpn(then: () -> Unit) {
        afterVpn = then
        val needsNotif = Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needsNotif) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS) else continueVpnFlow()
    }

    private fun continueVpnFlow() {
        val then = afterVpn ?: return
        val consent = VpnService.prepare(this) // null => already granted
        if (consent == null) { afterVpn = null; then() } else vpnConsent.launch(consent)
    }
}
