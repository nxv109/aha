package com.aha.wealth.domain.asset

data class AssetCategory(
    val id: String,
    val defaultMethod: ValuationMethod,
    val units: List<AssetUnit>,
) {
    fun allows(method: ValuationMethod): Boolean = method == ValuationMethod.TOTAL_VALUE || units.isNotEmpty()
}

object DefaultAssetCategories {
    val all: List<AssetCategory> =
        listOf(
            AssetCategory("cash", ValuationMethod.TOTAL_VALUE, emptyList()),
            AssetCategory("deposit", ValuationMethod.TOTAL_VALUE, emptyList()),
            AssetCategory(
                "gold",
                ValuationMethod.QUANTITY_PRICE,
                listOf(AssetUnit.CHI, AssetUnit.LUONG, AssetUnit.GRAM),
            ),
            AssetCategory("stock", ValuationMethod.QUANTITY_PRICE, listOf(AssetUnit.SHARE)),
            AssetCategory("etf", ValuationMethod.QUANTITY_PRICE, listOf(AssetUnit.FUND_CERT)),
            AssetCategory("fund", ValuationMethod.TOTAL_VALUE, listOf(AssetUnit.FUND_CERT)),
            AssetCategory("bond", ValuationMethod.QUANTITY_PRICE, listOf(AssetUnit.BOND)),
            AssetCategory("real_estate", ValuationMethod.TOTAL_VALUE, emptyList()),
            AssetCategory("other", ValuationMethod.TOTAL_VALUE, listOf(AssetUnit.UNIT)),
        )

    fun byId(id: String): AssetCategory? = all.firstOrNull { it.id == id }
}
