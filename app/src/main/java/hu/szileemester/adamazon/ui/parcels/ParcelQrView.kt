package hu.szileemester.adamazon.ui.parcels

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import hu.szileemester.adamazon.domain.CardBarcode
import hu.szileemester.adamazon.domain.Parcel
import hu.szileemester.adamazon.domain.Store
import hu.szileemester.adamazon.ui.cards.BarcodeView
import hu.szileemester.adamazon.ui.cards.MaxBrightness
import hu.szileemester.adamazon.ui.components.StoreLogo

/**
 * A parcel's QR code full screen at full brightness, for the locker's scanner: the place's logo
 * and the pickup code at the top, the QR redrawn from its content in the middle.
 */
@Composable
fun ParcelQrView(place: Store?, parcel: Parcel, qr: CardBarcode, close: () -> Unit, edit: () -> Unit) {
    MaxBrightness()
    BackHandler(onBack = close)

    Box(Modifier.fillMaxSize().background(Color.Black).systemBarsPadding()) {
        Column(Modifier.align(Alignment.Center).fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            BarcodeView(qr, Modifier.fillMaxWidth(), showValue = false)
            Spacer(Modifier.height(16.dp))
            Text(parcel.code, color = Color.White, style = MaterialTheme.typography.headlineMedium, fontFamily = FontFamily.Monospace)
        }
        Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = close) { Icon(Icons.Default.Close, contentDescription = "Bezárás", tint = Color.White) }
            place?.let { place ->
                StoreLogo(place, size = 36.dp)
                Spacer(Modifier.width(12.dp))
                Text(
                    place.name,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            } ?: Spacer(Modifier.weight(1f))
            IconButton(onClick = edit) { Icon(Icons.Default.Edit, contentDescription = "Szerkesztés", tint = Color.White) }
        }
    }
}
