package com.orlando.iptv

import android.app.PendingIntent
import android.content.Intent
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

/**
 * Servicio de reproducción en segundo plano.
 * Publica una MediaSession: así Android muestra el reproductor multimedia
 * (notificación + pantalla de bloqueo + panel de medios) con play/pausa/siguiente.
 */
class PlaybackService : MediaSessionService() {
    private var session: MediaSession? = null

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        val player = Playback.exo ?: return session
        if (session == null) {
            val open = PendingIntent.getActivity(
                this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            session = MediaSession.Builder(this, player).setSessionActivity(open).build()
        }
        return session
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Si no está sonando nada, cierra el servicio al quitar la app de recientes.
        if (Playback.exo?.playWhenReady != true) stopSelf()
    }

    override fun onDestroy() {
        session?.release()
        session = null
        super.onDestroy()
    }
}
