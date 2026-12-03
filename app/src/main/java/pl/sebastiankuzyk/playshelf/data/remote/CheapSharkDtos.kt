package pl.sebastiankuzyk.playshelf.data.remote

data class CheapDealDto(
    val title: String? = null,
    val dealID: String? = null,
    val storeID: String? = null,
    val salePrice: String? = null,
    val normalPrice: String? = null,
    val savings: String? = null,
    val thumb: String? = null,
    val steamRatingPercent: String? = null,
    val metacriticScore: String? = null
)

data class CheapGameSearchDto(
    val gameID: String? = null,
    val external: String? = null,
    val cheapest: String? = null
)

data class CheapGameLookupDto(
    val info: CheapInfoDto? = null,
    val cheapestPriceEver: CheapEverDto? = null,
    val deals: List<CheapLookupDealDto>? = null
)

data class CheapInfoDto(
    val title: String? = null
)

data class CheapEverDto(
    val price: String? = null,
    val date: Double? = null
)

data class CheapLookupDealDto(
    val storeID: String? = null,
    val dealID: String? = null,
    val price: String? = null,
    val retailPrice: String? = null,
    val savings: String? = null
)

data class CheapStoreDto(
    val storeID: String? = null,
    val storeName: String? = null,
    val isActive: Int? = null
)
