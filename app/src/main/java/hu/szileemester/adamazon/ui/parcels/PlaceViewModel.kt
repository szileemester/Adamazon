package hu.szileemester.adamazon.ui.parcels

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import hu.szileemester.adamazon.AppContainer
import hu.szileemester.adamazon.domain.CardBarcode
import hu.szileemester.adamazon.domain.Parcel
import hu.szileemester.adamazon.domain.Parcels
import hu.szileemester.adamazon.domain.Store
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PlaceState(
    val place: Store? = null,
    val waiting: List<Parcel> = emptyList(),
    val pickedUp: List<Parcel> = emptyList(),
    val loaded: Boolean = false,
) {
    val all: List<Parcel> = waiting + pickedUp
}

sealed interface PlaceEvent {
    data class Duplicate(val code: String, val restored: Boolean) : PlaceEvent
    data class Deleted(val parcel: Parcel) : PlaceEvent
}

class PlaceViewModel(private val c: AppContainer, private val placeId: String) : ViewModel() {
    private val parcels = c.session.parcels

    val state: StateFlow<PlaceState> = combine(c.session.places.store(placeId), parcels.parcelsOf(placeId)) { place, all ->
        PlaceState(
            place = place,
            waiting = all.filter { !it.checked },
            pickedUp = all.filter { it.checked }.sortedByDescending { it.checkedAt ?: 0 },
            loaded = true,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlaceState())

    private val _events = Channel<PlaceEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        // Parcels picked up more than a day ago are cleared whenever the place is opened.
        viewModelScope.launch {
            val expired = Parcels.expired(state.first { it.loaded }.all, System.currentTimeMillis())
            if (expired.isNotEmpty()) parcels.deleteAll(placeId, expired.map { it.id })
        }
    }

    /**
     * Records a parcel. A code already on this place is not added twice: a picked-up one comes
     * back to the waiting list instead.
     */
    fun add(typed: String, qr: CardBarcode? = null) {
        val code = Parcel.cleanCode(typed) ?: return
        Parcels.findDuplicate(state.value.all, code)?.let { existing ->
            if (existing.checked) parcels.setChecked(placeId, existing.id, false, System.currentTimeMillis())
            if (qr != null && existing.qr == null) parcels.setQr(placeId, existing.id, qr)
            _events.trySend(PlaceEvent.Duplicate(existing.code, restored = existing.checked))
            return
        }
        parcels.add(placeId, Parcel(id = "", code = code, qr = qr, createdAt = System.currentTimeMillis(), createdBy = c.auth.currentEmail))
    }

    /** Saves an edited parcel; false (and nothing saved) if another parcel already has the code. */
    fun update(parcel: Parcel, typed: String, qr: CardBarcode?): Boolean {
        val code = Parcel.cleanCode(typed) ?: return false
        Parcels.findDuplicate(state.value.all.filter { it.id != parcel.id }, code)?.let {
            _events.trySend(PlaceEvent.Duplicate(it.code, restored = false))
            return false
        }
        parcels.setCode(placeId, parcel.id, code, qr)
        return true
    }

    fun toggle(parcel: Parcel) = parcels.setChecked(placeId, parcel.id, !parcel.checked, System.currentTimeMillis())

    fun delete(parcel: Parcel) {
        parcels.delete(placeId, parcel.id)
        _events.trySend(PlaceEvent.Deleted(parcel))
    }

    fun restore(parcel: Parcel) = parcels.put(placeId, parcel)

    fun setDescription(description: String?) = c.session.places.setDescription(placeId, description)

    /** The QR code on a picked image, or null if it has none (other barcode kinds do not count). */
    suspend fun scan(uri: Uri): CardBarcode? = c.barcodes.read(uri) { it.isSquare }
}
