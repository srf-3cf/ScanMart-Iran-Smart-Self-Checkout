package com.example.data

import com.example.data.local.CartItemEntity
import com.example.data.local.CartItemWithProduct
import com.example.data.local.IranCatalogSeed
import com.example.data.local.PreferencesRepository
import com.example.data.local.ProductEntity
import com.example.data.local.ReceiptEntity
import com.example.data.local.ScanMartDao
import com.example.data.local.UserPreferences
import com.example.data.model.IranStore
import com.example.util.AppLanguage
import com.example.util.IranFormat
import kotlinx.coroutines.flow.Flow
import kotlin.math.roundToLong

fun ProductEntity.priceAt(store: IranStore): Long = when (store) {
    IranStore.OFOGH_KOUROSH -> priceOfoghToman
    IranStore.REFAH -> priceRefahToman
    IranStore.SHAHRVAND -> priceShahrvandToman
    IranStore.ETKA -> priceEtkaToman
    IranStore.CANBO -> priceCanboToman
}

fun ProductEntity.cheapestStore(): Pair<IranStore, Long> =
    IranStore.entries
        .map { it to priceAt(it) }
        .minBy { it.second }

fun ProductEntity.displayName(language: AppLanguage): String =
    if (language == AppLanguage.FA) nameFa else nameEn

fun ProductEntity.displayBrand(language: AppLanguage): String =
    if (language == AppLanguage.FA) brandFa else brandEn

fun ProductEntity.displayUnit(language: AppLanguage): String =
    if (language == AppLanguage.FA) unitFa else unitEn

data class CartPricingBreakdown(
    val store: IranStore,
    val totalItemCount: Int,
    val baseSubtotalToman: Long,
    val storeSubtotalToman: Long,
    val clubDiscountToman: Long,
    val vatToman: Long,
    val payableTotalToman: Long,
    val totalSavingsToman: Long,
)

class ScanMartRepository(
    private val dao: ScanMartDao,
    private val preferencesRepository: PreferencesRepository,
) {
    val products: Flow<List<ProductEntity>> = dao.observeAllProducts()
    val cartItems: Flow<List<CartItemWithProduct>> = dao.observeCartItems()
    val receipts: Flow<List<ReceiptEntity>> = dao.observeReceipts()
    val preferences: Flow<UserPreferences> = preferencesRepository.preferences

    suspend fun ensureSeeded() {
        if (dao.countProducts() == 0) {
            dao.insertProducts(IranCatalogSeed.initialProducts())
        }
    }

    suspend fun findProductByBarcode(rawBarcode: String): ProductEntity? {
        val cleaned = IranFormat.toLatinDigits(rawBarcode).trim()
        return dao.getProductByBarcode(cleaned)
    }

    suspend fun addCustomProduct(
        rawBarcode: String,
        name: String,
        brand: String,
        basePriceToman: Long,
        unit: String,
        categoryId: String,
    ): ProductEntity {
        val cleanedBarcode = IranFormat.toLatinDigits(rawBarcode).filter { it.isDigit() }
        val safeBase = basePriceToman.coerceAtLeast(1000L)
        val product = ProductEntity(
            barcode = cleanedBarcode,
            nameFa = name.trim(),
            nameEn = name.trim(),
            brandFa = brand.trim().ifEmpty { "سفارشی" },
            brandEn = brand.trim().ifEmpty { "Custom" },
            categoryId = categoryId,
            unitFa = unit.trim().ifEmpty { "۱ عدد" },
            unitEn = unit.trim().ifEmpty { "1 pc" },
            basePriceToman = safeBase,
            discountPercent = 5,
            priceOfoghToman = (safeBase * IranStore.OFOGH_KOUROSH.priceMultiplier).roundToLong(),
            priceRefahToman = (safeBase * IranStore.REFAH.priceMultiplier).roundToLong(),
            priceShahrvandToman = safeBase,
            priceEtkaToman = (safeBase * IranStore.ETKA.priceMultiplier).roundToLong(),
            priceCanboToman = (safeBase * IranStore.CANBO.priceMultiplier).roundToLong(),
            isCustom = true,
        )
        dao.insertProduct(product)
        return product
    }

    suspend fun addToCart(barcode: String) {
        val existing = dao.getCartItem(barcode)
        val nextQty = (existing?.quantity ?: 0) + 1
        dao.upsertCartItem(
            CartItemEntity(
                barcode = barcode,
                quantity = nextQty,
                addedAtMillis = existing?.addedAtMillis ?: System.currentTimeMillis(),
            )
        )
    }

    suspend fun updateQuantity(barcode: String, delta: Int) {
        val existing = dao.getCartItem(barcode) ?: return
        val next = existing.quantity + delta
        if (next <= 0) {
            dao.deleteCartItem(barcode)
        } else {
            dao.upsertCartItem(existing.copy(quantity = next))
        }
    }

    suspend fun removeFromCart(barcode: String) = dao.deleteCartItem(barcode)

    suspend fun clearCart() = dao.clearCart()

    suspend fun checkout(
        items: List<CartItemWithProduct>,
        store: IranStore,
    ): ReceiptEntity? {
        if (items.isEmpty()) return null
        val breakdown = calculateBreakdown(items, store)
        val now = System.currentTimeMillis()
        val tracking = IranFormat.generateTrackingCode(now)
        val summary = items.joinToString(separator = "\n") {
            "${it.product.nameFa} × ${it.cartItem.quantity} — ${it.product.priceAt(store) * it.cartItem.quantity}"
        }
        val qrPayload = buildString {
            append("SCANMART-IR|")
            append("CODE=$tracking|")
            append("STORE=${store.id.uppercase()}|")
            append("ITEMS=${breakdown.totalItemCount}|")
            append("TOTAL_TOMAN=${breakdown.payableTotalToman}|")
            append("VAT=${breakdown.vatToman}|")
            append("TS=$now")
        }
        val draft = ReceiptEntity(
            trackingCode = tracking,
            storeId = store.id,
            timestampMillis = now,
            itemCount = breakdown.totalItemCount,
            subtotalToman = breakdown.storeSubtotalToman,
            discountToman = breakdown.clubDiscountToman,
            vatToman = breakdown.vatToman,
            totalToman = breakdown.payableTotalToman,
            itemsSummaryJson = summary,
            qrPayload = qrPayload,
        )
        val insertedId = dao.insertReceipt(draft)
        dao.clearCart()
        return draft.copy(id = insertedId)
    }

    suspend fun deleteReceipt(id: Long) = dao.deleteReceipt(id)

    suspend fun setLanguage(language: AppLanguage) = preferencesRepository.setLanguage(language)
    suspend fun setCurrency(currency: com.example.util.CurrencyUnit) =
        preferencesRepository.setCurrency(currency)
    suspend fun setPersianDigits(enabled: Boolean) =
        preferencesRepository.setUsePersianDigits(enabled)
    suspend fun setDarkMode(enabled: Boolean) = preferencesRepository.setDarkMode(enabled)
    suspend fun setSelectedStore(store: IranStore) = preferencesRepository.setSelectedStore(store)

    companion object {
        const val IRAN_VAT_RATE = 0.10

        fun calculateBreakdown(
            items: List<CartItemWithProduct>,
            store: IranStore,
        ): CartPricingBreakdown {
            val totalCount = items.sumOf { it.cartItem.quantity }
            val baseSubtotal = items.sumOf { it.product.basePriceToman * it.cartItem.quantity }
            val storeSubtotal = items.sumOf { it.product.priceAt(store) * it.cartItem.quantity }
            val clubDiscount = (storeSubtotal * store.clubDiscountRate).roundToLong()
            val afterDiscount = (storeSubtotal - clubDiscount).coerceAtLeast(0L)
            val vat = (afterDiscount * IRAN_VAT_RATE).roundToLong()
            val payable = afterDiscount + vat
            val totalSavings = ((baseSubtotal - storeSubtotal).coerceAtLeast(0L)) + clubDiscount
            return CartPricingBreakdown(
                store = store,
                totalItemCount = totalCount,
                baseSubtotalToman = baseSubtotal,
                storeSubtotalToman = storeSubtotal,
                clubDiscountToman = clubDiscount,
                vatToman = vat,
                payableTotalToman = payable,
                totalSavingsToman = totalSavings,
            )
        }

        fun findBestAlternativeStore(
            items: List<CartItemWithProduct>,
            currentStore: IranStore,
        ): Pair<IranStore, Long>? {
            if (items.isEmpty()) return null
            val currentTotal = calculateBreakdown(items, currentStore).payableTotalToman
            val best = IranStore.entries
                .filter { it != currentStore }
                .map { it to calculateBreakdown(items, it).payableTotalToman }
                .minByOrNull { it.second } ?: return null
            val diff = currentTotal - best.second
            return if (diff >= 1000L) best.first to diff else null
        }
    }
}
