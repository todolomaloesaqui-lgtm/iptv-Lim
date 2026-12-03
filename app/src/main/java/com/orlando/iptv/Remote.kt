package com.orlando.iptv

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.focus.FocusRequester

/**
 * Estado del mando a distancia (cruceta / Android TV).
 * Los aros de foco solo se dibujan cuando se está usando un mando o cuando el
 * dispositivo es una TV, para no ensuciar la interfaz táctil.
 */
object Remote {
    var active by mutableStateOf(false)

    fun key() { active = true }
    fun touch() { active = false }
}

/**
 * Pide el foco del primer elemento de una pantalla en cuanto se dibuja.
 * Así la cruceta funciona nada más entrar, sin tener que tocar la pantalla.
 */
@Composable
fun rememberInitialFocus(key: Any? = Unit, enabled: Boolean = true): FocusRequester {
    val fr = remember { FocusRequester() }
    LaunchedEffect(key, enabled) {
        if (!enabled) return@LaunchedEffect
        withFrameNanos { }
        runCatching { fr.requestFocus() }
    }
    return fr
}
