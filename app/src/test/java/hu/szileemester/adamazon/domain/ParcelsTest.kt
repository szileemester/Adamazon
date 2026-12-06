package hu.szileemester.adamazon.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ParcelsTest {
    private val now = 10L * Parcels.KEEP_PICKED_UP_MS

    private fun parcel(id: String, code: String = id, checkedAgo: Long? = null) = Parcel(
        id = id,
        code = code,
        checked = checkedAgo != null,
        checkedAt = checkedAgo?.let { now - it },
    )

    @Test
    fun `parcels picked up more than a day ago expire, the rest stay`() {
        val parcels = listOf(
            parcel("waiting"),
            parcel("today", checkedAgo = Parcels.KEEP_PICKED_UP_MS - 1),
            parcel("yesterday", checkedAgo = Parcels.KEEP_PICKED_UP_MS + 1),
        )
        assertEquals(listOf("yesterday"), Parcels.expired(parcels, now).map { it.id })
    }

    @Test
    fun `a ticked parcel without a time counts as old`() {
        assertEquals(listOf("a"), Parcels.expired(listOf(Parcel("a", "1", checked = true)), now).map { it.id })
    }

    @Test
    fun `the same code typed differently is a duplicate`() {
        val parcels = listOf(parcel("a", code = "AB 12 34"))
        assertEquals("a", Parcels.findDuplicate(parcels, "ab1234")?.id)
        assertNull(Parcels.findDuplicate(parcels, "ab1235"))
    }

    @Test
    fun `a QR holding just a short number is the pickup code`() {
        assertEquals("482913", Parcels.codeFromQr(" 482913 "))
        assertNull(Parcels.codeFromQr("https://foxpost.hu/p/482913"))
        assertNull(Parcels.codeFromQr("123"))
        assertNull(Parcels.codeFromQr("1234567890123"))
    }

    @Test
    fun `codes are trimmed and capped`() {
        assertEquals("482913", Parcel.cleanCode("  482913 "))
        assertNull(Parcel.cleanCode("   "))
        assertEquals(Parcel.CODE_MAX, Parcel.cleanCode("x".repeat(60))?.length)
    }
}
