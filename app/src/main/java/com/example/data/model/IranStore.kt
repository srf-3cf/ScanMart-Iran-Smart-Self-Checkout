package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.StoreCanboColor
import com.example.ui.theme.StoreEtkaColor
import com.example.ui.theme.StoreOfoghColor
import com.example.ui.theme.StoreRefahColor
import com.example.ui.theme.StoreShahrvandColor
import com.example.util.AppLanguage

enum class IranStore(
    val id: String,
    val nameFa: String,
    val nameEn: String,
    val shortNameFa: String,
    val shortNameEn: String,
    val priceMultiplier: Double,
    val clubDiscountRate: Double,
    val accentColor: Color,
) {
    OFOGH_KOUROSH(
        id = "ofogh",
        nameFa = "افق کوروش",
        nameEn = "Ofogh Kourosh",
        shortNameFa = "افق کوروش",
        shortNameEn = "Ofogh",
        priceMultiplier = 0.94,
        clubDiscountRate = 0.05,
        accentColor = StoreOfoghColor,
    ),
    REFAH(
        id = "refah",
        nameFa = "فروشگاه رفاه",
        nameEn = "Refah",
        shortNameFa = "رفاه",
        shortNameEn = "Refah",
        priceMultiplier = 0.97,
        clubDiscountRate = 0.04,
        accentColor = StoreRefahColor,
    ),
    SHAHRVAND(
        id = "shahrvand",
        nameFa = "شهروند",
        nameEn = "Shahrvand",
        shortNameFa = "شهروند",
        shortNameEn = "Shahrvand",
        priceMultiplier = 1.00,
        clubDiscountRate = 0.06,
        accentColor = StoreShahrvandColor,
    ),
    ETKA(
        id = "etka",
        nameFa = "اتکا",
        nameEn = "Etka",
        shortNameFa = "اتکا",
        shortNameEn = "Etka",
        priceMultiplier = 0.96,
        clubDiscountRate = 0.07,
        accentColor = StoreEtkaColor,
    ),
    CANBO(
        id = "canbo",
        nameFa = "جانبو",
        nameEn = "Canbo",
        shortNameFa = "جانبو",
        shortNameEn = "Canbo",
        priceMultiplier = 0.95,
        clubDiscountRate = 0.03,
        accentColor = StoreCanboColor,
    );

    fun displayName(language: AppLanguage): String =
        if (language == AppLanguage.FA) nameFa else nameEn

    fun shortName(language: AppLanguage): String =
        if (language == AppLanguage.FA) shortNameFa else shortNameEn

    companion object {
        fun fromId(id: String?): IranStore =
            entries.find { it.id == id } ?: OFOGH_KOUROSH
    }
}
