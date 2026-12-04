package com.orlando.iptv

import android.content.Context
import java.io.File

/**
 * Guarda el error que cierra la app y lo muestra en el siguiente arranque,
 * para poder verlo sin adb/logcat.
 */
object CrashLog {
    private const val FILE = "ultimo_cierre.txt"

    fun install(c: Context) {
        val app = c.applicationContext
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            save(app, "Cierre inesperado (hilo " + t.name + ")", e)
            prev?.uncaughtException(t, e)
        }
    }

    fun save(c: Context, where: String, e: Throwable) {
        runCatching {
            File(c.applicationContext.filesDir, FILE)
                .appendText(where + "\n" + android.util.Log.getStackTraceString(e) + "\n\n")
        }
    }

    /** Devuelve y borra el último error guardado (o null si no hay). */
    fun take(c: Context): String? {
        val f = File(c.applicationContext.filesDir, FILE)
        if (!f.exists()) return null
        val t = runCatching { f.readText() }.getOrNull()
        f.delete()
        return t
    }
}
