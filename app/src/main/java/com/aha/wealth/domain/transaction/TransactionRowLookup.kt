package com.aha.wealth.domain.transaction

import com.aha.wealth.core.common.TextSearch
import com.aha.wealth.domain.asset.Asset
import com.aha.wealth.domain.asset.AssetCategory
import com.aha.wealth.domain.platform.Platform

/** Joins transactions with the assets, platforms and groups they name, and tells whether one fits a query. */
internal class TransactionRowLookup(
    assets: List<Asset>,
    private val platforms: List<Platform>,
    categories: List<AssetCategory>,
) {
    private val assets = assets.associateBy { it.id }
    private val platformNames = platforms.associate { it.id to it.name }
    private val investing = categories.associate { it.id to it.countsAsInvestment }

    /** Null only for a transaction whose asset is gone, which the foreign key prevents. */
    fun row(transaction: AssetTransaction): TransactionRow? {
        val asset = assets[transaction.assetId] ?: return null
        val target = transaction.counterAssetId?.let(assets::get)
        return TransactionRow(
            transaction = transaction,
            assetName = asset.name,
            unit = asset.unit,
            platformName = platformNames[asset.platformId].orEmpty(),
            targetName = target?.name,
            cashFlow = CashFlowClassifier.of(transaction, invests(asset), target?.let(::invests) ?: false),
        )
    }

    /** The platforms [transactions] touch, in the platform list's order. */
    fun platformsOf(transactions: List<AssetTransaction>): List<Platform> {
        val ids = transactions.flatMapTo(mutableSetOf(), ::platformIds)
        return platforms.filter { it.id in ids }
    }

    /** The platforms of the source and, for a transfer, of the target. */
    private fun platformIds(transaction: AssetTransaction): Set<String> =
        setOfNotNull(
            assets[transaction.assetId]?.platformId,
            transaction.counterAssetId?.let { assets[it]?.platformId },
        )

    fun matches(
        row: TransactionRow,
        query: TransactionQuery,
    ): Boolean {
        val tx = row.transaction
        return (query.type == null || tx.type == query.type) &&
            (query.platformId == null || query.platformId in platformIds(tx)) &&
            (query.assetId == null || tx.assetId == query.assetId || tx.counterAssetId == query.assetId) &&
            TextSearch.matches(query.text, row.assetName, row.targetName, tx.note)
    }

    private fun invests(asset: Asset): Boolean = investing[asset.categoryId] ?: true
}
