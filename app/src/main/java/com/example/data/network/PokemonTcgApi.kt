package com.example.data.network

import com.example.R
import com.example.data.model.CatalogCard
import com.example.data.model.OddsBand
import com.example.data.model.PackDefinition
import com.example.data.model.PartnerHouseDeal
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class PokemonTcgResponse(
    val data: List<PokemonApiCard> = emptyList()
)

@JsonClass(generateAdapter = true)
data class PokemonApiCard(
    val id: String = "",
    val name: String = "",
    val number: String? = null,
    val set: PokemonApiSet? = null,
    val images: PokemonApiImages? = null,
    val tcgplayer: PokemonApiTcgPlayer? = null
)

@JsonClass(generateAdapter = true)
data class PokemonApiSet(
    val name: String? = null
)

@JsonClass(generateAdapter = true)
data class PokemonApiImages(
    val small: String? = null,
    val large: String? = null
)

@JsonClass(generateAdapter = true)
data class PokemonApiTcgPlayer(
    val prices: Map<String, PokemonApiPriceTier>? = null
)

@JsonClass(generateAdapter = true)
data class PokemonApiPriceTier(
    val market: Double? = null,
    val mid: Double? = null
)

interface PokemonTcgApiService {
    @GET("v2/cards")
    suspend fun fetchRareCards(
        @Query("q") query: String = "supertype:Pokémon (rarity:\"Illustration Rare\" OR rarity:\"Special Illustration Rare\" OR rarity:\"Hyper Rare\")",
        @Query("pageSize") pageSize: Int = 24
    ): PokemonTcgResponse

    companion object {
        fun create(): PokemonTcgApiService {
            val client = OkHttpClient.Builder()
                .connectTimeout(7, TimeUnit.SECONDS)
                .readTimeout(7, TimeUnit.SECONDS)
                .build()
            val moshi = Moshi.Builder()
                .addLast(KotlinJsonAdapterFactory())
                .build()
            return Retrofit.Builder()
                .baseUrl("https://api.pokemontcg.io/")
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(PokemonTcgApiService::class.java)
        }
    }
}

object GroundedCatalog {
    const val THB_RATE = 34.5

    val PARTNER_VAULTS = listOf(
        "PSA Vault (Delaware, US)",
        "Fanatics Collect Vault (US)",
        "Arena Club Slab Vault",
        "Courtyard Partner Vault",
        "Beckett Vault (Texas, US)",
        "Tokyo Slab Hub / SNKRDUNK"
    )

    val PACKS = listOf(
        PackDefinition(
            id = "basic",
            name = "Pokémon Basic Pack",
            subtitle = "ซองเริ่มต้น เกรด PSA / CGC",
            category = "Pokémon",
            priceUsd = 15.0,
            floorUsd = 7.0,
            ceilingUsd = 160.0,
            badge = "Popular",
            accentHex = 0xFF38BDF8,
            imageRes = R.drawable.pack_basic,
            bands = listOf(
                OddsBand("$7 – $15 (Common / Floor)", 7.0, 15.0, 70, "Common"),
                OddsBand("$16 – $35 (Uncommon)", 16.0, 35.0, 22, "Uncommon"),
                OddsBand("$36 – $80 (Chase)", 36.0, 80.0, 7, "Chase"),
                OddsBand("$81 – $160 (Grail Hit)", 81.0, 160.0, 1, "Grail")
            )
        ),
        PackDefinition(
            id = "starter",
            name = "Pokémon Starter Pack",
            subtitle = "ลุ้นการ์ดยอดนิยม สูงสุด 16x",
            category = "Pokémon",
            priceUsd = 25.0,
            floorUsd = 15.0,
            ceilingUsd = 400.0,
            badge = "Best Seller",
            accentHex = 0xFF10B981,
            imageRes = R.drawable.pack_starter,
            bands = listOf(
                OddsBand("$15 – $25 (Common)", 15.0, 25.0, 70, "Common"),
                OddsBand("$26 – $60 (Uncommon)", 26.0, 60.0, 22, "Uncommon"),
                OddsBand("$61 – $100 (Chase)", 61.0, 100.0, 7, "Chase"),
                OddsBand("$101 – $400 (Grail Hit)", 101.0, 400.0, 1, "Grail")
            )
        ),
        PackDefinition(
            id = "one_piece",
            name = "One Piece Grand Line Pack",
            subtitle = "การ์ดวันพีซแท้ เกรด PSA / BGS (OPTCG Live)",
            category = "One Piece",
            priceUsd = 35.0,
            floorUsd = 18.0,
            ceilingUsd = 950.0,
            badge = "One Piece Live",
            accentHex = 0xFFF43F5E,
            imageRes = R.drawable.pack_pro,
            bands = listOf(
                OddsBand("$18 – $35 (Common / SR)", 18.0, 35.0, 66, "Common"),
                OddsBand("$36 – $85 (Alt Art / SEC)", 36.0, 85.0, 24, "Uncommon"),
                OddsBand("$86 – $250 (Leader Alt)", 86.0, 250.0, 8, "Chase"),
                OddsBand("$251 – $950 (Manga Rare Grail)", 251.0, 950.0, 2, "Grail")
            )
        ),
        PackDefinition(
            id = "sports_hof",
            name = "Sports Hall of Fame Pack",
            subtitle = "บาส/บอล/เบสบอล Fanatics & PSA Vault",
            category = "Sports",
            priceUsd = 60.0,
            floorUsd = 32.0,
            ceilingUsd = 1800.0,
            badge = "Sports Vault",
            accentHex = 0xFF06B6D4,
            imageRes = R.drawable.pack_starter,
            bands = listOf(
                OddsBand("$32 – $60 (Rookie Slab)", 32.0, 60.0, 65, "Common"),
                OddsBand("$61 – $140 (Prizm Silver)", 61.0, 140.0, 25, "Uncommon"),
                OddsBand("$141 – $420 (Numbered Auto)", 141.0, 420.0, 8, "Chase"),
                OddsBand("$421 – $1,800 (1/1 & Iconic Grail)", 421.0, 1800.0, 2, "Grail")
            )
        ),
        PackDefinition(
            id = "pro",
            name = "Pokémon Pro Pack",
            subtitle = "การ์ดเกรดสูง & Secret Rare",
            category = "Pokémon",
            priceUsd = 50.0,
            floorUsd = 30.0,
            ceilingUsd = 1200.0,
            badge = "High Hit",
            accentHex = 0xFFA855F7,
            imageRes = R.drawable.pack_pro,
            bands = listOf(
                OddsBand("$30 – $50 (Common)", 30.0, 50.0, 65, "Common"),
                OddsBand("$51 – $110 (Uncommon)", 51.0, 110.0, 25, "Uncommon"),
                OddsBand("$111 – $300 (Chase)", 111.0, 300.0, 8, "Chase"),
                OddsBand("$301 – $1,200 (Grail Hit)", 301.0, 1200.0, 2, "Grail")
            )
        ),
        PackDefinition(
            id = "inferno",
            name = "Inferno Cross-Vault (50% Floor)",
            subtitle = "รวมทุกหมวด Pokémon + One Piece + Sports",
            category = "ALL",
            priceUsd = 170.0,
            floorUsd = 85.0,
            ceilingUsd = 3000.0,
            badge = "50% Floor",
            accentHex = 0xFFF59E0B,
            imageRes = R.drawable.pack_inferno,
            bands = listOf(
                OddsBand("$85 – $170 (50% Floor)", 85.0, 170.0, 60, "Common"),
                OddsBand("$171 – $340 (Uncommon)", 171.0, 340.0, 28, "Uncommon"),
                OddsBand("$341 – $800 (Chase)", 341.0, 800.0, 10, "Chase"),
                OddsBand("$801 – $3,000 (Grail Hit)", 801.0, 3000.0, 2, "Grail")
            )
        )
    )

    val FALLBACK_POOL = listOf(
        // Pokémon
        CatalogCard("fb-1", "Eevee ex - Holo #126/187", "2024 Terastal Fest ex", "CGC 10 GEM MINT", 48.0, "Pokémon", "https://images.pokemontcg.io/sv8pt5/75_hires.png"),
        CatalogCard("fb-2", "Mew ex - Super Rare Holo #195/165", "2023 Pokémon Card 151", "CGC 10 GEM MINT", 72.0, "Pokémon", "https://images.pokemontcg.io/sv3pt5/151_hires.png"),
        CatalogCard("fb-3", "Gengar - Holo #048/172", "2022 VSTAR Universe", "CGC 9 MINT", 24.0, "Pokémon", "https://images.pokemontcg.io/swsh11/66_hires.png"),
        CatalogCard("fb-4", "M Charizard EX - Holo #13", "2016 XY Evolutions", "PSA 9 MINT", 115.0, "Pokémon", "https://images.pokemontcg.io/xy12/13_hires.png"),
        CatalogCard("fb-5", "Pikachu #014", "2022 Dark Phantasma", "PSA 8 NM-MT", 14.5, "Pokémon", "https://images.pokemontcg.io/swsh11tg/TG05_hires.png"),
        CatalogCard("fb-6", "Charizard ex - SIR", "2023 Obsidian Flames", "PSA 10 GEM MINT", 245.0, "Pokémon", "https://images.pokemontcg.io/sv3/223_hires.png"),
        CatalogCard("fb-7", "Umbreon VMAX - Alternate Art", "2021 Evolving Skies", "PSA 10 GEM MINT", 1180.0, "Pokémon", "https://images.pokemontcg.io/swsh7/215_hires.png"),
        CatalogCard("fb-8", "Lugia V - Alternate Art", "2022 Silver Tempest", "PSA 10 GEM MINT", 385.0, "Pokémon", "https://images.pokemontcg.io/swsh12/186_hires.png"),
        // One Piece TCG (OPTCG Partner Pool)
        CatalogCard("op-1", "Monkey D. Luffy (Manga Rare) #OP05-119", "Awakening of the New Era", "PSA 10 GEM MINT", 920.0, "One Piece", "https://optcgapi.com/media/static/Card_Images/OP05-119.jpg"),
        CatalogCard("op-2", "Trafalgar Law (Manga Rare) #OP05-069", "Awakening of the New Era", "BGS 9.5 GEM MINT", 480.0, "One Piece", "https://optcgapi.com/media/static/Card_Images/OP05-069.jpg"),
        CatalogCard("op-3", "Roronoa Zoro (Parallel) #OP01-025", "Romance Dawn", "PSA 10 GEM MINT", 145.0, "One Piece", "https://optcgapi.com/media/static/Card_Images/OP01-025.jpg"),
        CatalogCard("op-4", "Nami (Parallel Alt Art) #OP01-016", "Romance Dawn", "PSA 10 GEM MINT", 110.0, "One Piece", "https://optcgapi.com/media/static/Card_Images/OP01-016.jpg"),
        CatalogCard("op-5", "Portgas.D.Ace (SP / Alt) #OP02-013", "Paramount War", "PSA 9 MINT", 42.0, "One Piece", "https://optcgapi.com/media/static/Card_Images/OP02-013.jpg"),
        CatalogCard("op-6", "Yamato (Secret Rare) #OP01-121", "Romance Dawn", "CGC 10 GEM MINT", 29.0, "One Piece", "https://optcgapi.com/media/static/Card_Images/OP01-121.jpg"),
        // Sports Cards (Fanatics Collect / PSA Vault / Arena Club Pool)
        CatalogCard("sp-1", "Victor Wembanyama Prizm Silver RC #136", "2023-24 Panini Prizm Basketball", "PSA 10 GEM MINT", 640.0, "Sports", ""),
        CatalogCard("sp-2", "Shohei Ohtani Topps Chrome Refractor #150", "2018 Topps Chrome Baseball", "PSA 10 GEM MINT", 495.0, "Sports", ""),
        CatalogCard("sp-3", "Lionel Messi Megacracks / Select Holo", "Panini Select FIFA", "PSA 10 GEM MINT", 210.0, "Sports", ""),
        CatalogCard("sp-4", "Son Heung-Min Panini Prizm EPL #188", "2019-20 Panini Prizm Premier League", "PSA 9 MINT", 82.0, "Sports", ""),
        CatalogCard("sp-5", "Stephen Curry Topps Chrome Rookie #101", "2009 Topps Basketball", "PSA 9 MINT", 1350.0, "Sports", ""),
        CatalogCard("sp-6", "Lamine Yamal Topps Chrome UEFA RC", "2023-24 Topps Chrome UCC", "PSA 10 GEM MINT", 118.0, "Sports", ""),
        CatalogCard("sp-7", "Jude Bellingham Prizm World Cup #71", "2022 Panini Prizm World Cup", "PSA 9 MINT", 45.0, "Sports", "")
    )

    val PARTNER_HOUSE_DEALS = listOf(
        PartnerHouseDeal("mk-1", "2022 Marvel Spider-Man Noir #85", "Marvel M/U S-M", "PSA 8 NM-MT", 30.00, 21.60, "Marvel", "Courtyard Partner", "", "Courtyard Partner Vault"),
        PartnerHouseDeal("mk-2", "Victor Wembanyama Panini Prizm RC #136", "2023-24 Panini Prizm", "PSA 10 GEM MINT", 195.00, 152.00, "Sports", "Fanatics Collect Vault", "", "Fanatics Collect Vault (US)"),
        PartnerHouseDeal("mk-3", "2013 Panini UCL Robert Lewandowski #447", "UEFA Champions League", "PSA 9 MINT", 101.97, 73.42, "Sports", "Arena Club Vault", "", "Arena Club Slab Vault"),
        PartnerHouseDeal("mk-op1", "Monkey D. Luffy SEC #OP05-119", "Awakening of the New Era", "PSA 10 GEM MINT", 128.00, 99.00, "One Piece", "Tokyo Slab Hub / SNKRDUNK", "https://optcgapi.com/media/static/Card_Images/OP05-119.jpg", "Tokyo Slab Hub / SNKRDUNK"),
        PartnerHouseDeal("mk-op2", "Roronoa Zoro Alt Art #OP01-025", "Romance Dawn", "PSA 10 GEM MINT", 145.00, 114.00, "One Piece", "PSA Vault Partner", "https://optcgapi.com/media/static/Card_Images/OP01-025.jpg", "PSA Vault (Delaware, US)"),
        PartnerHouseDeal("mk-4", "2006 EX Legend Maker Lapras - Holo #8/92", "EX Legend Maker", "CGC 10 PRISTINE", 2591.50, 1917.71, "Pokémon", "GrailVault Partner", "https://images.pokemontcg.io/ex12/8_hires.png", "PSA Vault (Delaware, US)"),
        PartnerHouseDeal("mk-5", "2006 EX Crystal Guardians Mysterious Shard", "EX Crystal Guardians", "CGC 10 GEM MINT", 3000.00, 2220.00, "Pokémon", "GrailVault Partner", "https://images.pokemontcg.io/ex14/81_hires.png", "PSA Vault (Delaware, US)")
    )

    val TICKER_ITEMS = listOf(
        "One Piece OP05 Monkey D. Luffy Manga (PSA 10) • \$920.00",
        "2023-24 Panini Prizm Wembanyama Silver RC (PSA 10) • \$640.00",
        "2024 Terastal Fest ex Eevee ex (CGC 10) • \$48.00",
        "2018 Topps Chrome Shohei Ohtani RC (PSA 10) • \$495.00",
        "One Piece OP01 Roronoa Zoro Parallel (PSA 10) • \$145.00",
        "2019-20 Panini Prizm Son Heung-Min (PSA 9) • \$82.00"
    )
}
