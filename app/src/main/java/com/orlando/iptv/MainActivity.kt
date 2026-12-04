package com.orlando.iptv

import android.Manifest
import android.app.PictureInPictureParams
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import coil.Coil
import coil.ImageLoader

class MainActivity : ComponentActivity() {
    private val notif = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CrashLog.install(this)
        if (savedInstanceState != null) Playback.lastRot = android.os.SystemClock.uptimeMillis()
        Store.init(this)
        Playback.resize = Store.resizeMode()
        Coil.setImageLoader(
            ImageLoader.Builder(this)
                .okHttpClient {
                    okhttp3.OkHttpClient.Builder()
                        .addInterceptor { ch -> ch.proceed(ch.request().newBuilder().header("User-Agent", "Mozilla/5.0").build()) }
                        .build()
                }
                .crossfade(true)
                .build()
        )
        window.attributes = window.attributes.apply { rotationAnimation = WindowManager.LayoutParams.ROTATION_ANIMATION_JUMPCUT }
        if (Build.VERSION.SDK_INT >= 28) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = if (Build.VERSION.SDK_INT >= 30) WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                else WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        if (Build.VERSION.SDK_INT >= 33) notif.launch(Manifest.permission.POST_NOTIFICATIONS)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = BLUE, background = BG, surface = BG)) { App() }
        }
        // quita la barra superior con el nombre de la app que añade el tema
        actionBar?.hide()
        CrashLog.take(this)?.let { t ->
            android.app.AlertDialog.Builder(this)
                .setTitle("Último cierre inesperado")
                .setMessage(t.take(3500))
                .setPositiveButton("OK", null)
                .show()
        }
    }

    /** Control remoto / teclas multimedia / gamepad: RemoteControl decide si consume la tecla. */
    override fun dispatchKeyEvent(ev: KeyEvent): Boolean {
        val e = RemoteControl.remap(ev)
        if (RemoteControl.dispatch(this, e)) return true
        return super.dispatchKeyEvent(e)
    }

    /** Girar el teléfono: se anota el momento para que no se confunda con el gesto de minimizar. */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        Playback.lastRot = android.os.SystemClock.uptimeMillis()
    }

    override fun onUserLeaveHint() {
        if (Playback.current != null && Store.pipOnLeave() && Build.VERSION.SDK_INT >= 26 && !isTv(this)) {
            runCatching { enterPictureInPictureMode(PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build()) }
        }
    }

    override fun onStart() {
        super.onStart()
        Playback.setVideoEnabled(true)
    }

    override fun onStop() {
        super.onStop()
        // al girar la pantalla la actividad se recrea: no hay que pausar ni detener la reproducción
        if (isChangingConfigurations) return
        if (isInPictureInPictureMode) {
            Playback.stop()
        } else if (Store.bgPlay()) {
            Playback.setVideoEnabled(false)
        } else {
            Playback.exo?.playWhenReady = false
        }
    }

    override fun onDestroy() {
        if (isFinishing) Playback.stop()
        super.onDestroy()
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        AppState.inPip = isInPictureInPictureMode
    }
}
