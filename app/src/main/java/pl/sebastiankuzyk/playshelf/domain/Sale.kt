package pl.sebastiankuzyk.playshelf.domain

import kotlin.math.max

data class OwnedGame(
    val gameId: Long,
    val title: String,
    val coverUrl: String?
)

data class SaleOffer(
    val storeName: String,
    val salePriceUsd: Double,
    val normalPriceUsd: Double,
    val savingsPercent: Double
)

data class SaleHit(
    val gameId: Long,
    val title: String,
    val coverUrl: String?,
    val storeName: String,
    val salePriceUsd: Double,
    val normalPriceUsd: Double,
    val savingsPercent: Double,
    val cheapestEverUsd: Double? = null,
    val alertMaxPln: Double? = null,
    val belowAlert: Boolean = false
)

fun promotionPercent(offer: SaleOffer): Double {
    val fromPrices = if (offer.normalPriceUsd > 0.0 && offer.salePriceUsd < offer.normalPriceUsd) {
        ((offer.normalPriceUsd - offer.salePriceUsd) * 100.0) / offer.normalPriceUsd
    } else {
        0.0
    }
    return max(offer.savingsPercent.coerceAtLeast(0.0), fromPrices)
}

fun bestPromotion(offers: List<SaleOffer>): SaleOffer? {
    return offers
        .filter { promotionPercent(it) >= 1.0 }
        .maxWithOrNull(compareBy({ promotionPercent(it) }, { -it.salePriceUsd }))
}
