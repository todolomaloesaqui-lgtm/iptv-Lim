package com.orlando.iptv.series.ui


import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Visual series-library draft. Connect posterUrl/title/category to the app's existing series model. */
data class SeriesPosterUi(val title: String, val category: String = "Series", val posterUrl: String? = null)


@Composable
fun SeriesLibraryVisualDraft(
    categories: List<String>,
    featured: List<SeriesPosterUi>,
    continueWatching: List<SeriesPosterUi>,
    onSeriesSelected: (SeriesPosterUi) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.background(Color(0xFF080303)).fillMaxSize().then(modifier).padding(16.dp)) {
        Text("Series", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(categories) { category ->
                AssistChip(onClick = { }, label = { Text(category) }, colors = AssistChipDefaults.assistChipColors(
                    containerColor = Color(0xFF351215), labelColor = Color.White
                ))
            }
        }
        Spacer(Modifier.height(20.dp))
        PosterRow("Destacadas", featured, onSeriesSelected)
        Spacer(Modifier.height(18.dp))
        PosterRow("Continuar viendo", continueWatching, onSeriesSelected)
    }
}


@Composable
private fun PosterRow(title: String, posters: List<SeriesPosterUi>, onSelect: (SeriesPosterUi) -> Unit) {
    Column {
        Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(posters) { poster ->
                Column(Modifier.width(118.dp)) {
                    // Image slot intentionally uses a safe placeholder until connected to the app's image loader/model.
                    Box(Modifier.fillMaxWidth().height(170.dp).background(Color(0xFF21090C), RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                        Text("POSTER", color = Color(0xFFAAA5AE), fontSize = 12.sp)
                    }
                    Spacer(Modifier.height(7.dp))
                    Text(poster.title, color = Color.White, maxLines = 2, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}
