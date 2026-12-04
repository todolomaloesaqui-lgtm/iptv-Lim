package com.orlando.iptv

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

/**
 * Servicio de reproducción en segundo plano.
 * Publica una MediaSession: así Android muestra el reproductor multimedia
 * (notificación + pantalla de bloqueo + panel de medios) con play/pausa/siguiente.
 *
 * IMPORTANTE: la app lo arranca con startForegroundService(). Android obliga a llamar a
 * startForeground() en ~5-10 s; si no, mata la app ("se cierra a los 10 segundos").
 * Antes la sesión solo se creaba cuando alguien se conectaba (onGetSession) y nadie lo hacía,
 * así que nunca se llamaba a startForeground(). Ahora la sesión se crea en onCreate y
 * se muestra una notificación al instante.
 */
class PlaybackService : MediaSessionService() {
    private var session: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        ensureSession()
        // Mismo id y canal que usa media3 por defecto: su notificación reemplaza a esta.
        runCatching { goForeground() }.onFailure { CrashLog.save(this, "PlaybackService.goForeground", it) }
    }

    private fun ensureSession(): MediaSession? {
        session?.let { return it }
        val player = Playback.exo ?: return null
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val s = MediaSession.Builder(this, player).setSessionActivity(open).build()
        session = s
        addSession(s)
        return s
    }

    private fun goForeground() {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL, "Reproducción", NotificationManager.IMPORTANCE_LOW))
        }
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, CHANNEL) else Notification.Builder(this)
        val n = b.setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("Lumio")
            .setContentText("Reproduciendo")
            .setContentIntent(open)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 29) startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        else startForeground(NOTIF_ID, n)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Si Android reinicia el servicio y no hay reproductor, no hay nada que mostrar.
        if (ensureSession() == null) {
            runCatching { goForeground() }.onFailure { CrashLog.save(this, "PlaybackService.goForeground", it) }
            stopSelf()
            return START_NOT_STICKY
        }
        runCatching { goForeground() }.onFailure { CrashLog.save(this, "PlaybackService.goForeground", it) }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = ensureSession()

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Si no está sonando nada, cierra el servicio al quitar la app de recientes.
        if (Playback.exo?.playWhenReady != true) stopSelf()
    }

    override fun onDestroy() {
        runCatching { session?.release() }
        session = null
        super.onDestroy()
    }

    private companion object {
        const val CHANNEL = "default_channel_id"
        const val NOTIF_ID = 1001
    }
}
