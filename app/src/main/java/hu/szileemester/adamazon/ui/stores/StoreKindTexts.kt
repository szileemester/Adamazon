package hu.szileemester.adamazon.ui.stores

import hu.szileemester.adamazon.domain.StoreKind

/** The wording of the screens shops and pickup places share. */
class StoreKindTexts(
    val newTitle: String,
    val websiteExample: String,
    val settingsTitle: String,
    val deleteLabel: String,
    val deleteConfirm: String,
    val orderTitle: String,
    /** What is dragged on the order screen, e.g. "a boltot". */
    val dragged: String,
)

val StoreKind.texts: StoreKindTexts
    get() = when (this) {
        StoreKind.SHOP -> StoreKindTexts(
            newTitle = "Új üzlet",
            websiteExample = "pl. auchan.hu",
            settingsTitle = "Üzlet beállításai",
            deleteLabel = "Üzlet törlése",
            deleteConfirm = "Az üzlet és a teljes listája véglegesen törlődik mindkettőtöknél.",
            orderTitle = "Boltok sorrendje",
            dragged = "a boltot",
        )
        StoreKind.PICKUP -> StoreKindTexts(
            newTitle = "Új átvevőhely",
            websiteExample = "pl. foxpost.hu",
            settingsTitle = "Átvevőhely beállításai",
            deleteLabel = "Átvevőhely törlése",
            deleteConfirm = "A hely és a rögzített csomagkódjai véglegesen törlődnek az egész csoportnál.",
            orderTitle = "Átvevőhelyek sorrendje",
            dragged = "a helyet",
        )
    }
