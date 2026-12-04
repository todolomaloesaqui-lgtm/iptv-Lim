package com.orlando.iptv.anim

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.delay

/** Ejemplo de uso. Pon esto dentro de tu pantalla principal, encima de la lista. */
@Composable
fun AnimationsDemo() {
    val sheet = rememberPlayerSheetState()
    var loading by remember { mutableStateOf(true) }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Text(
            "Toca para abrir el reproductor", color = Color.White,
            modifier = Modifier.align(Alignment.Center).clickable {
                loading = true
                sheet.open()
            }
        )
        ExpandablePlayerSheet(
            state = sheet,
            title = "Canal de ejemplo",
            isLoading = loading,
            player = { m -> Box(m.background(Color.DarkGray)) }, // <- aquí tu PlayerView de Media3
            expandedContent = { Text("Contenido real", color = Color.White) }
        )
        LaunchedEffect(sheet.visible, loading) {
            if (sheet.visible && loading) { delay(1200); loading = false }
        }
    }
}
