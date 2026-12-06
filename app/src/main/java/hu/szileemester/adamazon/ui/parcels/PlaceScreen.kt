package hu.szileemester.adamazon.ui.parcels

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hu.szileemester.adamazon.domain.CardBarcode
import hu.szileemester.adamazon.domain.Parcel
import hu.szileemester.adamazon.domain.Parcels
import hu.szileemester.adamazon.ui.appViewModel
import hu.szileemester.adamazon.ui.components.StoreDescriptionDialog
import hu.szileemester.adamazon.ui.components.StoreLogo
import hu.szileemester.adamazon.ui.components.rememberPhotoPicker
import hu.szileemester.adamazon.ui.list.SwipeToDelete
import hu.szileemester.adamazon.ui.theme.storeContainerColor
import kotlinx.coroutines.launch

/**
 * One pickup place's parcels: tick one when it is picked up, tap one with a QR code to show it
 * full screen for the locker's scanner, tap one without to edit it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaceScreen(placeId: String, back: () -> Unit, openSettings: () -> Unit) {
    val vm = appViewModel(key = "place-$placeId") { PlaceViewModel(it, placeId) }
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var input by rememberSaveable { mutableStateOf("") }
    var pickedUpExpanded by rememberSaveable { mutableStateOf(false) }
    var showingDescription by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Parcel?>(null) }
    /** The parcel whose QR code is shown full screen. */
    var showingQr by rememberSaveable { mutableStateOf<String?>(null) }
    /** A QR read from a picked image, waiting for its code in the dialog. */
    var newFromQr by remember { mutableStateOf<CardBarcode?>(null) }

    fun showMessage(text: String) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(text, duration = SnackbarDuration.Short)
        }
    }

    val qrPicker = rememberPhotoPicker { uri ->
        scope.launch {
            val qr = vm.scan(uri)
            if (qr == null) showMessage("Nem találtam QR-kódot a képen.") else newFromQr = qr
        }
    }

    LaunchedEffect(vm) {
        vm.events.collect { event ->
            when (event) {
                is PlaceEvent.Duplicate -> showMessage(
                    if (event.restored) "A(z) ${event.code} kód már szerepelt, visszakerült az átvehetők közé."
                    else "A(z) ${event.code} kód már szerepel.",
                )
                is PlaceEvent.Deleted -> scope.launch {
                    snackbar.currentSnackbarData?.dismiss()
                    val result = snackbar.showSnackbar(
                        "${event.parcel.code} törölve",
                        actionLabel = "Visszavonás",
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed) vm.restore(event.parcel)
                }
            }
        }
    }
    // The place was deleted (possibly by someone else) while we were looking at it.
    LaunchedEffect(state.loaded, state.place) { if (state.loaded && state.place == null) back() }

    val place = state.place
    val open: (Parcel) -> Unit = { parcel -> if (parcel.qr != null) showingQr = parcel.id else editing = parcel }
    // Gone when the parcel is deleted or its QR removed in the editor.
    val qrParcel = state.all.firstOrNull { it.id == showingQr }
    val qr = qrParcel?.qr
    // Closed for good, so a QR attached later does not pop it up again.
    LaunchedEffect(state.loaded, qr) { if (state.loaded && qr == null) showingQr = null }

    if (qrParcel != null && qr != null) {
        ParcelQrView(place, qrParcel, qr, close = { showingQr = null }, edit = { editing = qrParcel })
    } else Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    if (place != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clip(CircleShape).clickable { showingDescription = true },
                        ) {
                            StoreLogo(place, size = 32.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(place.name)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Vissza") }
                },
                actions = {
                    IconButton(onClick = openSettings) { Icon(Icons.Default.Settings, contentDescription = "Átvevőhely beállításai") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = storeContainerColor(place?.colorArgb ?: 0L)),
            )
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Row(
                    Modifier.navigationBarsPadding().imePadding().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it.take(Parcel.CODE_MAX) },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Új csomag kódja") },
                        leadingIcon = { Icon(Icons.Default.Add, contentDescription = null) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            if (input.isNotBlank()) {
                                vm.add(input)
                                input = ""
                            }
                        }),
                    )
                    Spacer(Modifier.width(4.dp))
                    FilledTonalIconButton(onClick = qrPicker.fromGallery, modifier = Modifier.size(52.dp)) {
                        Icon(Icons.Default.QrCode2, contentDescription = "Új csomag QR-kódból")
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 16.dp)) {
            if (state.loaded && state.waiting.isEmpty()) {
                item(key = "empty") {
                    Text(
                        "Nincs átvehető csomag. Írd be alul a kódot, vagy olvass be egy QR-kódot egy képernyőképről.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                    )
                }
            }
            items(state.waiting, key = { it.id }) { parcel ->
                SwipeToDelete(onDelete = { vm.delete(parcel) }, modifier = Modifier.animateItem()) {
                    ParcelRow(parcel, onToggle = { vm.toggle(parcel) }, onClick = { open(parcel) })
                }
            }
            if (state.pickedUp.isNotEmpty()) {
                item(key = "picked-up-header") {
                    HorizontalDivider(Modifier.padding(top = 16.dp))
                    Row(
                        Modifier.fillMaxWidth().clickable { pickedUpExpanded = !pickedUpExpanded }.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(if (pickedUpExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Átvett (${state.pickedUp.size})", Modifier.weight(1f))
                        Text("egy nap után törlődik", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (pickedUpExpanded) {
                    items(state.pickedUp, key = { it.id }) { parcel ->
                        SwipeToDelete(onDelete = { vm.delete(parcel) }, modifier = Modifier.animateItem()) {
                            ParcelRow(parcel, onToggle = { vm.toggle(parcel) }, onClick = { open(parcel) })
                        }
                    }
                }
            }
        }
    }

    newFromQr?.let { qr ->
        ParcelDialog(
            title = "Új csomag",
            code = Parcels.codeFromQr(qr.value).orEmpty(),
            qr = qr,
            scan = vm::scan,
            onDismiss = { newFromQr = null },
            onSave = { code, scanned ->
                vm.add(code, scanned)
                newFromQr = null
            },
        )
    }

    editing?.let { parcel ->
        ParcelDialog(
            title = "Csomag",
            code = parcel.code,
            qr = parcel.qr,
            scan = vm::scan,
            onDismiss = { editing = null },
            onSave = { code, qr -> if (vm.update(parcel, code, qr)) editing = null },
            onDelete = {
                vm.delete(parcel)
                editing = null
            },
        )
    }

    if (showingDescription && place != null) {
        StoreDescriptionDialog(
            store = place,
            onDismiss = { showingDescription = false },
            onSave = {
                vm.setDescription(it)
                showingDescription = false
            },
        )
    }
}

@Composable
private fun ParcelRow(parcel: Parcel, onToggle: () -> Unit, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(start = 4.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = parcel.checked, onCheckedChange = { onToggle() })
        Spacer(Modifier.width(6.dp))
        Text(
            parcel.code,
            style = MaterialTheme.typography.titleLarge,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            textDecoration = if (parcel.checked) TextDecoration.LineThrough else null,
            color = if (parcel.checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (parcel.qr != null) {
            Icon(Icons.Default.QrCode2, contentDescription = "Van QR-kódja", tint = MaterialTheme.colorScheme.primary)
        }
    }
}
