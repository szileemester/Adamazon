package hu.szileemester.adamazon.ui.parcels

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import hu.szileemester.adamazon.AppContainer
import hu.szileemester.adamazon.domain.Parcel
import hu.szileemester.adamazon.domain.Store
import hu.szileemester.adamazon.domain.StoreKind
import hu.szileemester.adamazon.ui.appViewModel
import hu.szileemester.adamazon.ui.stores.AddStoreDialog
import hu.szileemester.adamazon.ui.stores.addStore
import hu.szileemester.adamazon.ui.stores.MoreLine
import hu.szileemester.adamazon.ui.stores.PREVIEW_COUNT
import hu.szileemester.adamazon.ui.stores.StoreCard
import hu.szileemester.adamazon.ui.stores.StoreCardGrid
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class PlaceSummary(val place: Store, val waiting: List<Parcel>)

@OptIn(ExperimentalCoroutinesApi::class)
class PlacesViewModel(private val c: AppContainer) : ViewModel() {
    val summaries = c.session.places.stores.flatMapLatest { places ->
        if (places.isEmpty()) return@flatMapLatest flowOf(emptyList())
        combine(places.map { place -> c.session.parcels.waitingOf(place.id).map { PlaceSummary(place, it) } }) {
            it.toList()
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun addPlace(name: String, domain: String?, colorArgb: Long, description: String?) =
        c.addStore(StoreKind.PICKUP, name, domain, colorArgb, description, sortIndex = summaries.value?.size ?: 0)
}

/** The pickup places (lockers, shops) with the number of parcels waiting at each. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlacesScreen(bottomBar: @Composable () -> Unit, openPlace: (String) -> Unit, openOrder: () -> Unit) {
    val vm = appViewModel { PlacesViewModel(it) }
    val summaries by vm.summaries.collectAsStateWithLifecycle()
    var adding by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Csomagok") },
                actions = {
                    IconButton(onClick = openOrder) { Icon(Icons.Default.SwapVert, contentDescription = "Átvevőhelyek sorrendje") }
                },
            )
        },
        bottomBar = bottomBar,
        floatingActionButton = {
            FloatingActionButton(onClick = { adding = true }) { Icon(Icons.Default.Add, contentDescription = "Új átvevőhely") }
        },
    ) { padding ->
        val list = summaries
        when {
            list == null -> Unit
            list.isEmpty() -> Text(
                "Még nincs átvevőhely.\nA + gombbal vehetsz fel egyet, pl. egy Foxpost automatát vagy a sarki trafikot.",
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxSize().padding(padding).padding(32.dp),
            )
            else -> StoreCardGrid(list, { it.place }, Modifier.padding(padding)) { summary ->
                StoreCard(summary.place, summary.waiting.size, onClick = { openPlace(summary.place.id) }) {
                    summary.waiting.take(PREVIEW_COUNT).forEach { parcel ->
                        Text(
                            (if (parcel.qr != null) "▦ " else "") + parcel.code,
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                        )
                    }
                    MoreLine(summary.waiting.size - PREVIEW_COUNT)
                }
            }
        }
    }

    if (adding) {
        AddStoreDialog(
            presets = emptyList(),
            kind = StoreKind.PICKUP,
            onDismiss = { adding = false },
            onAdd = { name, domain, color, description ->
                vm.addPlace(name, domain, color, description)
                adding = false
            },
        )
    }
}
