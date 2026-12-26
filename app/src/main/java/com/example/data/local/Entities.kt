package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val barcode: String,
    val nameFa: String,
    val nameEn: String,
    val brandFa: String,
    val brandEn: String,
    val categoryId: String,
    val unitFa: String,
    val unitEn: String,
    val basePriceToman: Long,
    val discountPercent: Int = 0,
    val priceOfoghToman: Long,
    val priceRefahToman: Long,
    val priceShahrvandToman: Long,
    val priceEtkaToman: Long,
    val priceCanboToman: Long,
    val isCustom: Boolean = false,
)

@Entity(
    tableName = "cart_items",
    foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["barcode"],
            childColumns = ["barcode"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("barcode")],
)
data class CartItemEntity(
    @PrimaryKey val barcode: String,
    val quantity: Int,
    val addedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "receipts")
data class ReceiptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trackingCode: String,
    val storeId: String,
    val timestampMillis: Long,
    val itemCount: Int,
    val subtotalToman: Long,
    val discountToman: Long,
    val vatToman: Long,
    val totalToman: Long,
    val itemsSummaryJson: String,
    val qrPayload: String,
)
