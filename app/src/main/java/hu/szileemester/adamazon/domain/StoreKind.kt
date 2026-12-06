package hu.szileemester.adamazon.domain

/**
 * Shops (with shopping lists) and pickup places (with parcels) are the same kind of document –
 * name, website logo, colour, description, order – kept apart. Only shops learn a category order.
 */
enum class StoreKind(val learnsCategoryOrder: Boolean) {
    SHOP(learnsCategoryOrder = true),
    PICKUP(learnsCategoryOrder = false),
}
