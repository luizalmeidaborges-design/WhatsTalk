package com.senembi.whatstalk

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.senembi.whatstalk.ui.ChatScreen
import com.senembi.whatstalk.ui.WtTheme

class MainActivity : ComponentActivity() {

    private val vm: ChatViewModel by viewModels()
    private var micGranted by mutableStateOf(false)
    private var afterGrant: (() -> Unit)? = null

    private val askMic = registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        micGranted = ok
        if (ok) afterGrant?.invoke()
        afterGrant = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        micGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        setContent {
            WtTheme {
                ChatScreen(vm = vm, micGranted = micGranted, withMic = ::withMic)
            }
        }
    }

    /** Executa [action] quando houver permissão de microfone (pede na primeira vez). */
    private fun withMic(action: () -> Unit) {
        if (micGranted) action()
        else {
            afterGrant = action
            askMic.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    override fun onStop() {
        super.onStop()
        vm.speech.stop()
    }
}
