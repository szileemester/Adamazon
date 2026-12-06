package hu.szileemester.adamazon.domain

/** Rules of the parcel lists that need no Android or Firestore. */
object Parcels {
    /** Picked-up parcels are kept for a day, so a mistaken tick can still be seen and undone. */
    const val KEEP_PICKED_UP_MS = 24L * 60 * 60 * 1000

    /** The parcels picked up more than [KEEP_PICKED_UP_MS] before [now]: removed when a place opens. */
    fun expired(parcels: List<Parcel>, now: Long): List<Parcel> =
        parcels.filter { it.checked && (it.checkedAt ?: 0) < now - KEEP_PICKED_UP_MS }

    /** The parcel already recorded with [code] (ignoring case and spaces), if any. */
    fun findDuplicate(parcels: List<Parcel>, code: String): Parcel? {
        val key = key(code)
        return parcels.firstOrNull { key(it.code) == key }
    }

    /**
     * The pickup code inside a QR's content, when the QR holds nothing but a short number (many
     * lockers encode just the PIN); null for links and longer data.
     */
    fun codeFromQr(value: String): String? = value.trim().takeIf { DIGITS.matches(it) }

    private val DIGITS = Regex("\\d{4,12}")

    private fun key(code: String) = code.filterNot { it.isWhitespace() }.lowercase()
}
