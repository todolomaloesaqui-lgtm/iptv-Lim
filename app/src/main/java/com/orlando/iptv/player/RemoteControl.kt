package com.orlando.iptv

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent

/**
 * Control por mando: remoto de Android TV, D-pad, teclado, teclas multimedia y gamepad.
 *
 * MainActivity le pasa cada tecla antes que a Compose. Devuelve true si la consumió.
 * Reglas:
 *  - Teclas multimedia (play/pausa, siguiente, canal +/-…): siempre que haya algo reproduciéndose.
 *  - Reproductor a pantalla completa con controles ocultos: el D-pad actúa directamente
 *    (arriba/abajo = cambiar de canal, izquierda/derecha = buscar o lista de canales, OK = mostrar controles).
 *  - Controles visibles o cualquier otra pantalla: el D-pad mueve el foco del sistema (Compose).
 *  - Gamepad: A = OK, B = Atrás, X = formato de imagen, Y/Select = mostrar controles, L1/R1 = anterior/siguiente, Start = play/pausa.
 *  - Números 0-9 en TV en vivo (lista de canales o con video, no en buscadores): salto directo al canal.
 */
object RemoteControl {
    private val handler = Handler(Looper.getMainLooper())
    private val consumed = HashSet<Int>()
    private var digits = ""
    private var appCtx: Context? = null
    private val commit = Runnable { commitDigits() }

    /** Traduce botones de gamepad a las teclas que Compose ya entiende (A→OK, B→Atrás). */
    fun remap(ev: KeyEvent): KeyEvent {
        val to = when (ev.keyCode) {
            KeyEvent.KEYCODE_BUTTON_A -> KeyEvent.KEYCODE_DPAD_CENTER
            KeyEvent.KEYCODE_BUTTON_B -> KeyEvent.KEYCODE_BACK
            else -> return ev
        }
        return KeyEvent(ev.downTime, ev.eventTime, ev.action, to, ev.repeatCount, ev.metaState, ev.deviceId, ev.scanCode, ev.flags, ev.source)
    }

    fun isNavKey(code: Int) = when (code) {
        KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT,
        KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER, KeyEvent.KEYCODE_TAB -> true
        else -> false
    }

    /** true = la tecla ya está atendida y no debe llegar a Compose. */
    fun dispatch(ctx: Context, ev: KeyEvent): Boolean {
        val code = ev.keyCode
        if (ev.action == KeyEvent.ACTION_UP) return consumed.remove(code)
        if (ev.action != KeyEvent.ACTION_DOWN) return false
        if (isNavKey(code)) AppState.keyNav = true
        val handled = onDown(ctx.applicationContext, code, ev)
        if (handled) consumed.add(code)
        else if (AppState.fsNow && Playback.ctrl) Playback.tick++ // no ocultar los controles mientras navegas
        return handled
    }

    private fun digitOf(code: Int) = when (code) {
        in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 -> code - KeyEvent.KEYCODE_0
        in KeyEvent.KEYCODE_NUMPAD_0..KeyEvent.KEYCODE_NUMPAD_9 -> code - KeyEvent.KEYCODE_NUMPAD_0
        else -> -1
    }

    /** Los números solo cambian de canal en TV en vivo, y nunca mientras se escribe en un buscador. */
    private fun digitsAllowed(): Boolean {
        if (Playback.src == null || Nav.searching || Nav.liveSearch || AppState.multi) return false
        val cur = Playback.current
        return if (cur != null) cur.live else Nav.sec == Section.LIVE
    }

    private fun onDown(ctx: Context, code: Int, ev: KeyEvent): Boolean {
        val d = digitOf(code)
        if (d >= 0 && digitsAllowed()) { if (ev.repeatCount == 0) addDigit(ctx, d); return true }
        val cur = Playback.current ?: return false
        val e = Playback.exo
        val live = cur.live
        val first = ev.repeatCount == 0
        val full = AppState.fsNow

        // 1) Teclas multimedia: valen siempre que haya algo reproduciéndose
        when (code) {
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_HEADSETHOOK -> { if (first) toggle(); return true }
            KeyEvent.KEYCODE_MEDIA_PLAY -> { e?.playWhenReady = true; return true }
            KeyEvent.KEYCODE_MEDIA_PAUSE -> { e?.playWhenReady = false; return true }
            KeyEvent.KEYCODE_MEDIA_STOP -> { if (first) Playback.stop(); return true }
            KeyEvent.KEYCODE_MEDIA_NEXT, KeyEvent.KEYCODE_CHANNEL_UP -> { if (first) miniSkip(ctx, 1); return true }
            KeyEvent.KEYCODE_MEDIA_PREVIOUS, KeyEvent.KEYCODE_CHANNEL_DOWN -> { if (first) miniSkip(ctx, -1); return true }
            KeyEvent.KEYCODE_MEDIA_FAST_FORWARD, KeyEvent.KEYCODE_MEDIA_STEP_FORWARD -> { if (!live) seek(ev, 1); return true }
            KeyEvent.KEYCODE_MEDIA_REWIND, KeyEvent.KEYCODE_MEDIA_STEP_BACKWARD -> { if (!live) seek(ev, -1); return true }
        }
        if (!full) return false

        // 2) Gamepad (solo a pantalla completa, para no estorbar la navegación normal)
        when (code) {
            KeyEvent.KEYCODE_BUTTON_START -> { if (first) toggle(); return true }
            KeyEvent.KEYCODE_BUTTON_R1 -> { if (first) miniSkip(ctx, 1); return true }
            KeyEvent.KEYCODE_BUTTON_L1 -> { if (first) miniSkip(ctx, -1); return true }
            KeyEvent.KEYCODE_BUTTON_X -> { if (first) Playback.cycleResize(); return true }
        }

        // 3) Con la lista de canales abierta, el foco del sistema navega por ella
        if (Playback.chanList) return false

        // 5) Controles visibles: el D-pad mueve el foco entre botones
        if (Playback.ctrl) return false

        // 6) Controles ocultos: el D-pad actúa directamente sobre el reproductor
        return when (code) {
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER,
            KeyEvent.KEYCODE_BUTTON_Y, KeyEvent.KEYCODE_BUTTON_SELECT, KeyEvent.KEYCODE_INFO, KeyEvent.KEYCODE_MENU -> { if (first) show(); true }
            KeyEvent.KEYCODE_DPAD_UP -> { if (first) { if (live) Playback.zap(ctx, 1) else show() }; true }
            KeyEvent.KEYCODE_DPAD_DOWN -> { if (first) { if (live) Playback.zap(ctx, -1) else show() }; true }
            KeyEvent.KEYCODE_DPAD_LEFT -> { if (live) { if (first) { Playback.chanList = true } } else seek(ev, -1); true }
            KeyEvent.KEYCODE_DPAD_RIGHT -> { if (live) { if (first) { Playback.chanList = true } } else seek(ev, 1); true }
            else -> false
        }
    }

    private fun show() { Playback.ctrl = true; Playback.tick++ }

    private fun toggle() {
        val e = Playback.exo ?: return
        e.playWhenReady = !e.playWhenReady
        Playback.banner = if (e.playWhenReady) "▶  Reproduciendo" else "⏸  Pausa"
    }

    /** Buscar ±10 s; manteniendo la tecla acelera (30 s, 60 s). */
    private fun seek(ev: KeyEvent, dir: Int) {
        val e = Playback.exo ?: return
        val rc = ev.repeatCount
        val step = when { rc >= 20 -> 60_000L; rc >= 8 -> 30_000L; else -> 10_000L }
        val dur = e.duration
        var t = e.currentPosition + dir * step
        t = if (dur > 0) t.coerceIn(0L, dur) else t.coerceAtLeast(0L)
        e.seekTo(t)
        Playback.banner = (if (dir > 0) "⏩ " else "⏪ ") + fmtTime(t) + if (dur > 0) " / " + fmtTime(dur) else ""
    }

    private fun addDigit(ctx: Context, d: Int) {
        appCtx = ctx
        if (digits.length >= 4) digits = ""
        digits += d
        notify(ctx, "Canal: $digits")
        handler.removeCallbacks(commit)
        handler.postDelayed(commit, 1500)
    }

    private fun commitDigits() {
        val n = digits.toIntOrNull() ?: 0
        digits = ""
        val ctx = appCtx ?: return
        val list = Playback.channels
        if (n !in 1..list.size) { notify(ctx, "No existe el canal $n"); return }
        val ch = list[n - 1]
        if (Playback.current?.live == true) {
            Playback.selectChannel(ctx, ch)
        } else {
            val s = Playback.src ?: return
            Playback.start(ctx, Play(listOf(s.url(ch)), listOf(ch.name), 0, ch, live = true))
            Playback.banner = "$n   ${ch.name}"
        }
    }

    /** Con video visible se avisa sobre la imagen; en la lista, con un aviso breve. */
    private fun notify(ctx: Context, text: String) {
        if (Playback.current != null && (AppState.fsNow || Playback.expanded)) Playback.banner = text
        else android.widget.Toast.makeText(ctx, text, android.widget.Toast.LENGTH_SHORT).show()
    }
}
