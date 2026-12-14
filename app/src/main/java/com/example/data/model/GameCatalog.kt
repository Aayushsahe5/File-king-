package com.example.data.model

import com.example.R

object GameCatalog {
    val miniGames: List<MiniGameSpec> = listOf(
        MiniGameSpec(
            id = "fire_striker",
            title = "Fire Striker 4K",
            subtitle = "Twin-plasma starfighter shooter with boss waves & gold orbs",
            category = GameCategory.ACTION,
            rating = "4.9",
            badge = "FEATURED 4K",
            coverRes = R.drawable.img_hero_fire_striker,
        ),
        MiniGameSpec(
            id = "crimson_drift",
            title = "Crimson Drift",
            subtitle = "High-speed 3-lane cyber racer with nitro coins & dodge combos",
            category = GameCategory.RACING,
            rating = "4.8",
            badge = "TURBO HD",
            coverRes = R.drawable.img_game_drift,
        ),
        MiniGameSpec(
            id = "gold_bricks",
            title = "Gold Brick Blitz",
            subtitle = "Shatter crimson & molten gold armored walls with physics bounce",
            category = GameCategory.ARCADE,
            rating = "4.7",
            badge = "ARCADE 60FPS",
            coverRes = R.drawable.img_game_bricks,
        ),
        MiniGameSpec(
            id = "ember_matrix",
            title = "Ember Matrix",
            subtitle = "Esports tactical memory & reflex rune sequence challenge",
            category = GameCategory.PUZZLE,
            rating = "4.8",
            badge = "PRO REFLEX",
            coverRes = R.drawable.img_game_matrix,
        ),
    )

    val promoCodes: List<PromoCodeSpec> = listOf(
        PromoCodeSpec(
            code = "IN-FIRE-500",
            region = "IN",
            rewardTitle = "India Fire Starter Pack",
            serviceTag = "India In-App Coins",
            coinsAwarded = 500L,
            description = "Official India welcome drop for 4K Game Hub players",
        ),
        PromoCodeSpec(
            code = "DIWALI-SPARK",
            region = "IN",
            rewardTitle = "Diwali Blaze Bonus",
            serviceTag = "India Festival Event",
            coinsAwarded = 350L,
            description = "Seasonal Fire Esports celebration coins",
        ),
        PromoCodeSpec(
            code = "IN-ARENA-400",
            region = "IN",
            rewardTitle = "India Arena Pass",
            serviceTag = "India VIP Boost",
            coinsAwarded = 400L,
            description = "Unlock tournament frames & badges faster",
        ),
        PromoCodeSpec(
            code = "NP-EVEREST-500",
            region = "NP",
            rewardTitle = "Nepal Everest Pack",
            serviceTag = "Nepal In-App Coins",
            coinsAwarded = 500L,
            description = "Official Nepal welcome drop for 4K Game Hub players",
        ),
        PromoCodeSpec(
            code = "DASHAIN-GOLD",
            region = "NP",
            rewardTitle = "Dashain Gold Chest",
            serviceTag = "Nepal Festival Event",
            coinsAwarded = 350L,
            description = "Seasonal Himalayan Esports celebration coins",
        ),
        PromoCodeSpec(
            code = "KTM-ARENA-VIP",
            region = "NP",
            rewardTitle = "Kathmandu Arena Boost",
            serviceTag = "Nepal VIP Boost",
            coinsAwarded = 400L,
            description = "Unlock elite esports badges & gold frames",
        ),
        PromoCodeSpec(
            code = "AKS-GOLD-PASS",
            region = "ALL",
            rewardTitle = "AKS Fire Founders Drop",
            serviceTag = "IN & NP Founders",
            coinsAwarded = 600L,
            description = "Cross-region Founders reward for India & Nepal",
        ),
        PromoCodeSpec(
            code = "HUB-4K-VIP",
            region = "ALL",
            rewardTitle = "4K Hub Launch Gift",
            serviceTag = "Global Launch Drop",
            coinsAwarded = 300L,
            description = "Launch bonus usable in both India & Nepal",
        ),
    )

    val vaultItems: List<VaultItemSpec> = listOf(
        VaultItemSpec(
            itemId = "frame_crimson_crown",
            title = "Crimson Crown Frame",
            category = "FRAME",
            costCoins = 250L,
            description = "Blazing red & gold animated profile border",
        ),
        VaultItemSpec(
            itemId = "frame_gold_phoenix",
            title = "Gold Phoenix Aura",
            category = "FRAME",
            costCoins = 500L,
            description = "Championship tournament gold avatar halo",
        ),
        VaultItemSpec(
            itemId = "vip_fire_pass",
            title = "Fire Esports VIP Pass",
            category = "VIP",
            costCoins = 400L,
            description = "Season VIP crest on profile & hub header",
        ),
        VaultItemSpec(
            itemId = "badge_south_asia_champ",
            title = "IN/NP Champion Crest",
            category = "BADGE",
            costCoins = 300L,
            description = "South Asia esports collector emblem",
        ),
        VaultItemSpec(
            itemId = "badge_4k_striker",
            title = "4K Striker Elite",
            category = "BADGE",
            costCoins = 450L,
            description = "Pro pilot badge for top arcade scorers",
        ),
    )

    fun findGame(gameId: String): MiniGameSpec? = miniGames.firstOrNull { it.id == gameId }

    fun findPromoCode(rawCode: String): PromoCodeSpec? {
        val normalized = rawCode.trim().uppercase()
        return promoCodes.firstOrNull { it.code == normalized }
    }

    fun rankForXp(xp: Long): String = when {
        xp >= 5000L -> "Grandmaster"
        xp >= 2500L -> "Blaze Legend"
        xp >= 1000L -> "Gold Striker"
        xp >= 300L -> "Crimson Ace"
        else -> "Rookie"
    }
}
