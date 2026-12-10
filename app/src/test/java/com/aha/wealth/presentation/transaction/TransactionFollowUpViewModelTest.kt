package com.aha.wealth.presentation.transaction

import com.aha.wealth.domain.asset.AddValuationUseCase
import com.aha.wealth.domain.asset.AssetUnit
import com.aha.wealth.domain.asset.InMemoryAssetCategoryRepository
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.sequentialIds
import com.aha.wealth.domain.asset.testToday
import com.aha.wealth.domain.asset.testZone
import com.aha.wealth.domain.transaction.FollowUpValuation
import com.aha.wealth.domain.transaction.InMemoryTransactionRepository
import com.aha.wealth.domain.transaction.RecordTransactionUseCase
import com.aha.wealth.domain.transaction.TransactionInput
import com.aha.wealth.domain.transaction.TransactionResult
import com.aha.wealth.domain.transaction.TransactionType
import com.aha.wealth.domain.transaction.sampleAssets
import com.aha.wealth.domain.transaction.sampleValuationDate
import com.aha.wealth.domain.transaction.sampleValuations
import com.aha.wealth.testing.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class TransactionFollowUpViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val assets = InMemoryAssetRepository(sampleAssets, sampleValuations)
    private val transactions = InMemoryTransactionRepository(assets)
    private val record =
        RecordTransactionUseCase(
            assets,
            InMemoryAssetCategoryRepository(),
            transactions,
            sequentialIds(),
            fixedAssetClock,
            testZone,
        )
    private val viewModel =
        TransactionFollowUpViewModel(
            transactions,
            assets,
            AddValuationUseCase(assets, sequentialIds(), fixedAssetClock, testZone),
        )

    private suspend fun recorded(
        assetId: String,
        input: TransactionInput,
    ): String = ((record(assetId, input)) as TransactionResult.Saved).transaction.id

    private val buy100 =
        TransactionInput(TransactionType.BUY, testToday, quantity = "100", unitPrice = "90000", fee = "13500")

    @Test
    fun aBuyIsAnnouncedAndOffersTheNewQuantity() =
        runTest {
            viewModel.onRecorded(recorded("fpt", buy100))

            val state = viewModel.state.value
            assertEquals(FollowUpMessage.Recorded(TransactionType.BUY, "FPT"), state.message)
            assertEquals(
                FollowUpOffer(
                    "fpt",
                    AssetUnit.SHARE,
                    FollowUpValuation.Quantity(BigDecimal("1100"), BigDecimal("90000"), testToday),
                ),
                state.offer,
            )
        }

    @Test
    fun updatingAddsTheValuationAndSaysSo() =
        runTest {
            viewModel.onRecorded(recorded("fpt", buy100))
            viewModel.onMessageShown()

            viewModel.confirm()

            assertNull(viewModel.state.value.offer)
            assertEquals(
                FollowUpMessage.ValuationSaved(BigDecimal("99000000"), testToday),
                viewModel.state.value.message,
            )
            assertEquals(
                BigDecimal("99000000"),
                assets
                    .observeById("fpt")
                    .first()!!
                    .current.value,
            )
        }

    @Test
    fun decliningKeepsTheValuationAsItIs() =
        runTest {
            viewModel.onRecorded(recorded("fpt", buy100))

            viewModel.dismiss()

            assertNull(viewModel.state.value.offer)
            assertEquals(
                BigDecimal("85000000"),
                assets
                    .observeById("fpt")
                    .first()!!
                    .current.value,
            )
        }

    @Test
    fun aDepositOffersTheNewValue() =
        runTest {
            viewModel.onRecorded(
                recorded("fund-b", TransactionInput(TransactionType.DEPOSIT, testToday, amount = "10000000")),
            )

            assertEquals(
                FollowUpValuation.Value(BigDecimal("60000000"), testToday),
                viewModel.state.value.offer
                    ?.valuation,
            )
        }

    @Test
    fun addingABackfilledBuyReplacesTheCurrentValuation() =
        runTest {
            viewModel.onRecorded(recorded("fpt", buy100.copy(date = LocalDate.of(2026, 11, 30))))
            viewModel.onMessageShown()

            viewModel.confirm()

            val valuations = assets.observeValuations("fpt").first()
            assertEquals(1, valuations.size)
            assertEquals(sampleValuationDate, valuations.single().valuationDate)
            assertEquals(0, BigDecimal("1100").compareTo(valuations.single().quantity))
            assertEquals(0, BigDecimal("85000").compareTo(valuations.single().unitPrice))
            assertEquals(
                FollowUpMessage.ValuationSaved(BigDecimal("93500000"), sampleValuationDate),
                viewModel.state.value.message,
            )
        }

    @Test
    fun decliningABackfilledBuyKeepsTheCurrentValuation() =
        runTest {
            viewModel.onRecorded(recorded("fpt", buy100.copy(date = LocalDate.of(2026, 11, 30))))

            viewModel.dismiss()

            assertEquals(sampleValuations.first(), assets.observeValuations("fpt").first().single())
        }

    @Test
    fun anUnknownTransactionSaysNothing() {
        viewModel.onRecorded("gone")

        assertEquals(FollowUpState(), viewModel.state.value)
    }
}
