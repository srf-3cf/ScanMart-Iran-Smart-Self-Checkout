package com.example

import com.example.data.ScanMartRepository
import com.example.data.local.CartItemEntity
import com.example.data.local.CartItemWithProduct
import com.example.data.local.IranCatalogSeed
import com.example.data.model.IranStore
import com.example.util.AppLanguage
import com.example.util.CurrencyUnit
import com.example.util.IranFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun `persian digits and currency formatting work for Toman and Rial`() {
        assertEquals(
            "۴۸,۰۰۰ تومان",
            IranFormat.formatPrice(48000L, CurrencyUnit.TOMAN, AppLanguage.FA, usePersianDigits = true),
        )
        assertEquals(
            "480,000 Rial",
            IranFormat.formatPrice(48000L, CurrencyUnit.RIAL, AppLanguage.EN, usePersianDigits = false),
        )
    }

    @Test
    fun `gregorian to jalali conversion matches expected Shamsi date`() {
        val (jy, jm, jd) = IranFormat.gregorianToJalali(2026, 12, 25)
        assertEquals(1405, jy)
        assertEquals(10, jm)
        assertEquals(4, jd)
    }

    @Test
    fun `barcode origin detects Iran 626 and foreign prefixes`() {
        val ir = IranFormat.detectBarcodeOrigin("6260152011028")
        assertTrue(ir.isIranian)
        assertEquals("626", ir.prefix)

        val tr = IranFormat.detectBarcodeOrigin("8690504012345")
        assertFalse(tr.isIranian)
        assertEquals("Turkey", tr.countryEn)
    }

    @Test
    fun `cart breakdown applies club discount and 10 percent Iran VAT`() {
        val milk = IranCatalogSeed.initialProducts().first()
        val items = listOf(
            CartItemWithProduct(
                cartItem = CartItemEntity(barcode = milk.barcode, quantity = 2),
                product = milk,
            )
        )
        val breakdown = ScanMartRepository.calculateBreakdown(items, IranStore.OFOGH_KOUROSH)
        assertEquals(2, breakdown.totalItemCount)
        assertEquals(88000L, breakdown.storeSubtotalToman)
        assertEquals(4400L, breakdown.clubDiscountToman)
        assertEquals(8360L, breakdown.vatToman)
        assertEquals(91960L, breakdown.payableTotalToman)
    }
}
