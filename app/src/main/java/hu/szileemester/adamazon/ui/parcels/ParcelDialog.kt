package hu.szileemester.adamazon.ui.parcels

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import hu.szileemester.adamazon.domain.CardBarcode
import hu.szileemester.adamazon.domain.Parcel
import hu.szileemester.adamazon.domain.Parcels
import hu.szileemester.adamazon.ui.cards.BarcodeView
import hu.szileemester.adamazon.ui.components.rememberPhotoPicker
import kotlinx.coroutines.launch

/**
 * A parcel's pickup code (required) and its optional QR code, read from a picked image such as a
 * screenshot of the notification e-mail. Used for new parcels from a QR and for editing.
 */
@Composable
fun ParcelDialog(
    title: String,
    code: String,
    qr: CardBarcode?,
    scan: suspend (Uri) -> CardBarcode?,
    onDismiss: () -> Unit,
    onSave: (code: String, qr: CardBarcode?) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    var typed by remember { mutableStateOf(code) }
    var current by remember { mutableStateOf(qr) }
    var scanning by remember { mutableStateOf(false) }
    var notFound by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val picker = rememberPhotoPicker { uri ->
        scanning = true
        notFound = false
        scope.launch {
            val found = scan(uri)
            scanning = false
            if (found == null) {
                notFound = true
            } else {
                current = found
                if (typed.isBlank()) Parcels.codeFromQr(found.value)?.let { typed = it }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = typed,
                    onValueChange = { typed = it.take(Parcel.CODE_MAX) },
                    label = { Text("Átvételi kód") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Monospace),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier.fillMaxWidth(),
                )
                val shown = current
                when {
                    scanning -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(Modifier.size(24.dp))
                        Text("QR-kód keresése…")
                    }
                    shown != null -> BarcodeView(shown, Modifier.fillMaxWidth(), showValue = false)
                    notFound -> Text("Nem találtam QR-kódot a képen.", color = MaterialTheme.colorScheme.error)
                }
                Row {
                    TextButton(onClick = picker.fromGallery, enabled = !scanning) {
                        Text(if (current == null) "QR-kód képből" else "Másik kép")
                    }
                    if (current != null) TextButton(onClick = { current = null }) { Text("QR törlése") }
                }
                if (onDelete != null) {
                    TextButton(onClick = onDelete) { Text("Csomag törlése", color = MaterialTheme.colorScheme.error) }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = typed.isNotBlank() && !scanning, onClick = { onSave(typed, current) }) { Text("Mentés") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Mégse") } },
    )
}
