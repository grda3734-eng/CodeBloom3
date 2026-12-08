package com.example.strikezone.model

data class GraphicsPresetInfo(
    val quality: GraphicsQuality,
    val label: String,
    val desc: String
)

object GameConstants {
    const val MEDKIT_HEAL_AMOUNT = 65f
    const val MEDKIT_USE_DURATION = 1.25f
    const val MAX_MEDKITS = 3

    const val PLAYER_EYE_HEIGHT = 1.72f
    const val PLAYER_CROUCH_HEIGHT = 1.08f
    const val PLAYER_SLIDE_HEIGHT = 0.78f
    const val PLAYER_DEATH_EYE_HEIGHT = 0.32f
    const val PLAYER_RADIUS = 0.42f
    const val PLAYER_WALK_SPEED = 7.6f
    const val PLAYER_SPRINT_SPEED = 11.4f
    const val PLAYER_CROUCH_SPEED = 4.8f
    const val PLAYER_SLIDE_SPEED = 15.6f
    const val PLAYER_SLIDE_DURATION = 0.56f
    const val PLAYER_JUMP_VELOCITY = 8.2f
    const val GRAVITY = 21.5f
    const val MATCH_DURATION_SECONDS = 480f

    val DEFAULT_HUD_LAYOUT: HudLayoutConfig = mapOf(
        HudControlId.STICK to HudControlPlacement(14f, 74f, 1f),
        HudControlId.FIRE to HudControlPlacement(86f, 70f, 1f),
        HudControlId.ADS to HudControlPlacement(74f, 66f, 1f),
        HudControlId.JUMP to HudControlPlacement(91f, 52f, 1f),
        HudControlId.CROUCH to HudControlPlacement(80f, 83f, 1f),
        HudControlId.RELOAD to HudControlPlacement(69f, 81f, 1f),
        HudControlId.HEAL to HudControlPlacement(50f, 65f, 1f),
        HudControlId.INTERACT to HudControlPlacement(50f, 54f, 1f),
        HudControlId.SLOTS to HudControlPlacement(50f, 93.5f, 1f)
    )

    val HUD_CONTROL_LABELS: Map<HudControlId, String> = mapOf(
        HudControlId.STICK to "Movement Joystick",
        HudControlId.FIRE to "Fire Button",
        HudControlId.ADS to "Aim Down Sights (ADS)",
        HudControlId.JUMP to "Jump Button",
        HudControlId.CROUCH to "Crouch / Slide",
        HudControlId.RELOAD to "Reload",
        HudControlId.HEAL to "Use Medkit (Heal)",
        HudControlId.INTERACT to "Open Crate / Pick Up",
        HudControlId.SLOTS to "Weapon & HP Dock"
    )

    val GRAPHICS_PRESETS = listOf(
        GraphicsPresetInfo(GraphicsQuality.LOW, "LOW", "Max FPS • No shadows, simple sky & wet ground"),
        GraphicsPresetInfo(GraphicsQuality.MEDIUM, "MEDIUM", "1024 shadows, dynamic clouds & basic reflections"),
        GraphicsPresetInfo(GraphicsQuality.HIGH, "HIGH", "Soft 1536 PCF shadows, sun haze & rippled water"),
        GraphicsPresetInfo(GraphicsQuality.ULTRA, "ULTRA", "2048 ultra-soft shadows, GI bounce & sparkling water")
    )

    val FPS_OPTIONS = listOf(30, 60, 90, 120)

    val BOT_DIFFICULTY_ORDER = listOf(
        BotDifficulty.EASY,
        BotDifficulty.NORMAL,
        BotDifficulty.HARD,
        BotDifficulty.VETERAN
    )

    val BOT_DIFFICULTY_CONFIGS: Map<BotDifficulty, BotDifficultyConfig> = mapOf(
        BotDifficulty.EASY to BotDifficultyConfig(
            id = BotDifficulty.EASY,
            nameFa = "EASY",
            nameEn = "RECRUIT",
            descFa = "Relaxed reaction time and lighter accuracy for warm-up",
            reactionTime = 0.56f,
            aimSpreadMult = 1.55f,
            hitAccuracyMult = 0.52f,
            turnSpeed = 5.5f,
            moveSpeedMult = 0.88f,
            evadeChance = 0.12f,
            slideChance = 0f,
            crouchPeekChance = 0.08f,
            leadTarget = 0f,
            burstMax = 3,
            memoryDuration = 2.2f,
            visionRange = 38f
        ),
        BotDifficulty.NORMAL to BotDifficultyConfig(
            id = BotDifficulty.NORMAL,
            nameFa = "NORMAL",
            nameEn = "REGULAR",
            descFa = "Balanced combat with tactical cover and flanking",
            reactionTime = 0.3f,
            aimSpreadMult = 1.0f,
            hitAccuracyMult = 0.88f,
            turnSpeed = 8.8f,
            moveSpeedMult = 1.0f,
            evadeChance = 0.35f,
            slideChance = 0.14f,
            crouchPeekChance = 0.25f,
            leadTarget = 0.35f,
            burstMax = 5,
            memoryDuration = 3.8f,
            visionRange = 48f
        ),
        BotDifficulty.HARD to BotDifficultyConfig(
            id = BotDifficulty.HARD,
            nameFa = "HARD",
            nameEn = "HARDENED",
            descFa = "Sharp aim, evasive sliding, and smart pursuit",
            reactionTime = 0.18f,
            aimSpreadMult = 0.65f,
            hitAccuracyMult = 1.18f,
            turnSpeed = 12.2f,
            moveSpeedMult = 1.12f,
            evadeChance = 0.62f,
            slideChance = 0.34f,
            crouchPeekChance = 0.52f,
            leadTarget = 0.72f,
            burstMax = 7,
            memoryDuration = 5.2f,
            visionRange = 56f
        ),
        BotDifficulty.VETERAN to BotDifficultyConfig(
            id = BotDifficulty.VETERAN,
            nameFa = "VETERAN",
            nameEn = "ELITE",
            descFa = "Lightning reflexes, target leading, and lethal precision",
            reactionTime = 0.11f,
            aimSpreadMult = 0.42f,
            hitAccuracyMult = 1.44f,
            turnSpeed = 16.0f,
            moveSpeedMult = 1.2f,
            evadeChance = 0.85f,
            slideChance = 0.52f,
            crouchPeekChance = 0.72f,
            leadTarget = 0.96f,
            burstMax = 9,
            memoryDuration = 6.8f,
            visionRange = 64f
        )
    )

    val WEAPONS: Map<WeaponId, WeaponConfig> = mapOf(
        WeaponId.M4A1 to WeaponConfig(
            id = WeaponId.M4A1,
            name = "M4A1",
            categoryFa = "ASSAULT RIFLE",
            descriptionFa = "Balanced power, crisp accuracy, and high fire rate with holographic reflex optics.",
            slot = 1,
            damage = 27f,
            headshotMultiplier = 1.8f,
            rpm = 690f,
            automatic = true,
            pellets = 1,
            magSize = 30,
            reserveAmmo = 150,
            reloadTime = 1.75f,
            adsFov = 52f,
            adsSpeed = 12f,
            moveSpeedMult = 1.0f,
            hipSpread = 0.022f,
            adsSpread = 0.0024f,
            recoilPitch = 0.016f,
            recoilYaw = 0.0085f,
            range = 135f,
            isSniperScope = false,
            stats = WeaponStats(72, 78, 84, 76)
        ),
        WeaponId.AK47 to WeaponConfig(
            id = WeaponId.AK47,
            name = "AK-47",
            categoryFa = "HEAVY ASSAULT RIFLE",
            descriptionFa = "Hard-hitting 7.62 caliber platform with iconic curved magazine and punchy stopping power.",
            slot = 1,
            damage = 35f,
            headshotMultiplier = 1.9f,
            rpm = 560f,
            automatic = true,
            pellets = 1,
            magSize = 30,
            reserveAmmo = 150,
            reloadTime = 1.9f,
            adsFov = 52f,
            adsSpeed = 11f,
            moveSpeedMult = 0.96f,
            hipSpread = 0.028f,
            adsSpread = 0.0032f,
            recoilPitch = 0.022f,
            recoilYaw = 0.012f,
            range = 140f,
            isSniperScope = false,
            stats = WeaponStats(85, 66, 76, 71)
        ),
        WeaponId.AK47_MYTHIC to WeaponConfig(
            id = WeaponId.AK47_MYTHIC,
            name = "AK-47 RADIANCE",
            categoryFa = "MYTHIC RIFLE",
            descriptionFa = "Luminous mythic edition with violet plasma core, floating crystal fins, crystalline mag, and crystal shatter eliminations.",
            isMythic = true,
            slot = 1,
            damage = 42f,
            headshotMultiplier = 2.0f,
            rpm = 620f,
            automatic = true,
            pellets = 1,
            magSize = 38,
            reserveAmmo = 190,
            reloadTime = 1.65f,
            adsFov = 50f,
            adsSpeed = 13f,
            moveSpeedMult = 0.99f,
            hipSpread = 0.02f,
            adsSpread = 0.0018f,
            recoilPitch = 0.017f,
            recoilYaw = 0.0085f,
            range = 150f,
            isSniperScope = false,
            stats = WeaponStats(94, 76, 88, 78)
        ),
        WeaponId.AKS_TACTICAL to WeaponConfig(
            id = WeaponId.AKS_TACTICAL,
            name = "AKS TACTICAL",
            categoryFa = "SUPPRESSED CARBINE",
            descriptionFa = "Suppressed AKS-74U tactical upgrade with wire folding stock, crisp 5.45mm accuracy, and stealth muzzle profile.",
            slot = 1,
            damage = 31f,
            headshotMultiplier = 1.9f,
            rpm = 650f,
            automatic = true,
            pellets = 1,
            magSize = 30,
            reserveAmmo = 150,
            reloadTime = 1.78f,
            adsFov = 50f,
            adsSpeed = 13f,
            moveSpeedMult = 1.03f,
            hipSpread = 0.019f,
            adsSpread = 0.0019f,
            recoilPitch = 0.014f,
            recoilYaw = 0.007f,
            range = 142f,
            isSniperScope = false,
            stats = WeaponStats(80, 76, 89, 83)
        ),
        WeaponId.MP5 to WeaponConfig(
            id = WeaponId.MP5,
            name = "MP5",
            categoryFa = "SUBMACHINE GUN",
            descriptionFa = "Blistering fire rate and agile handling with integrated tactical suppressor for CQB dominance.",
            slot = 2,
            damage = 21f,
            headshotMultiplier = 1.65f,
            rpm = 900f,
            automatic = true,
            pellets = 1,
            magSize = 35,
            reserveAmmo = 175,
            reloadTime = 1.45f,
            adsFov = 58f,
            adsSpeed = 15f,
            moveSpeedMult = 1.12f,
            hipSpread = 0.017f,
            adsSpread = 0.0042f,
            recoilPitch = 0.0115f,
            recoilYaw = 0.01f,
            range = 88f,
            isSniperScope = false,
            stats = WeaponStats(58, 92, 72, 94)
        ),
        WeaponId.P90 to WeaponConfig(
            id = WeaponId.P90,
            name = "P90 PDW",
            categoryFa = "TACTICAL PDW / SMG",
            descriptionFa = "Ergonomic bullpup PDW with top-mounted 50-round translucent magazine and relentless fire rate.",
            slot = 2,
            damage = 19f,
            headshotMultiplier = 1.6f,
            rpm = 980f,
            automatic = true,
            pellets = 1,
            magSize = 50,
            reserveAmmo = 200,
            reloadTime = 1.65f,
            adsFov = 58f,
            adsSpeed = 15f,
            moveSpeedMult = 1.14f,
            hipSpread = 0.015f,
            adsSpread = 0.0048f,
            recoilPitch = 0.01f,
            recoilYaw = 0.011f,
            range = 82f,
            isSniperScope = false,
            stats = WeaponStats(54, 98, 70, 96)
        ),
        WeaponId.SHOTGUN to WeaponConfig(
            id = WeaponId.SHOTGUN,
            name = "M870 TAC",
            categoryFa = "PUMP-ACTION SHOTGUN",
            descriptionFa = "12-gauge 8-pellet blast with shell-by-shell tubular loading and devastating close-quarters power.",
            slot = 2,
            damage = 18f,
            headshotMultiplier = 1.5f,
            rpm = 76f,
            automatic = false,
            pellets = 8,
            magSize = 8,
            reserveAmmo = 40,
            reloadTime = 2.05f,
            adsFov = 60f,
            adsSpeed = 13f,
            moveSpeedMult = 1.04f,
            hipSpread = 0.088f,
            adsSpread = 0.056f,
            recoilPitch = 0.048f,
            recoilYaw = 0.018f,
            range = 38f,
            isSniperScope = false,
            stats = WeaponStats(96, 30, 48, 84)
        ),
        WeaponId.AWP to WeaponConfig(
            id = WeaponId.AWP,
            name = "AWP",
            categoryFa = "BOLT-ACTION SNIPER",
            descriptionFa = "Lethal long-range magnum sniper rifle with high-magnification precision scope.",
            slot = 3,
            damage = 98f,
            headshotMultiplier = 2.0f,
            rpm = 52f,
            automatic = false,
            pellets = 1,
            magSize = 5,
            reserveAmmo = 30,
            reloadTime = 2.45f,
            adsFov = 22f,
            adsSpeed = 7.5f,
            moveSpeedMult = 0.85f,
            hipSpread = 0.065f,
            adsSpread = 0.0004f,
            recoilPitch = 0.055f,
            recoilYaw = 0.018f,
            range = 210f,
            isSniperScope = true,
            stats = WeaponStats(99, 24, 97, 54)
        ),
        WeaponId.DEAGLE to WeaponConfig(
            id = WeaponId.DEAGLE,
            name = "DESERT EAGLE",
            categoryFa = "HEAVY HANDGUN",
            descriptionFa = ".50 caliber sidearm with lightning swap speed, crisp ironsights, and lethal headshot power.",
            slot = 2,
            damage = 52f,
            headshotMultiplier = 2.0f,
            rpm = 240f,
            automatic = false,
            pellets = 1,
            magSize = 7,
            reserveAmmo = 49,
            reloadTime = 1.25f,
            adsFov = 62f,
            adsSpeed = 18f,
            moveSpeedMult = 1.18f,
            hipSpread = 0.018f,
            adsSpread = 0.0018f,
            recoilPitch = 0.032f,
            recoilYaw = 0.012f,
            range = 95f,
            isSniperScope = false,
            stats = WeaponStats(86, 52, 86, 99)
        )
    )

    val WEAPON_ORDER = listOf(
        WeaponId.M4A1,
        WeaponId.AK47,
        WeaponId.AK47_MYTHIC,
        WeaponId.AKS_TACTICAL,
        WeaponId.MP5,
        WeaponId.P90,
        WeaponId.SHOTGUN,
        WeaponId.AWP,
        WeaponId.DEAGLE
    )

    val MELEES: Map<MeleeId, MeleeConfig> = mapOf(
        MeleeId.KNIFE to MeleeConfig(
            id = MeleeId.KNIFE,
            name = "COMBAT KNIFE",
            nameFa = "COMBAT KNIFE",
            categoryFa = "FAST TACTICAL BLADE",
            descriptionFa = "Ultra-fast forward CQB blade with crisp horizontal slashes and lethal reverse-grip thrusts (1.65m reach).",
            damage = 55f,
            heavyDamage = 90f,
            headshotMultiplier = 1.85f,
            cooldown = 0.4f,
            heavyCooldown = 0.62f,
            reach = 1.65f,
            moveSpeedMult = 1.24f,
            stats = MeleeStats(64, 96, 56, 99)
        ),
        MeleeId.WRENCH to MeleeConfig(
            id = MeleeId.WRENCH,
            name = "HEAVY WRENCH",
            nameFa = "HEAVY WRENCH",
            categoryFa = "HEAVY BLUNT WEAPON",
            descriptionFa = "Forged industrial pipe wrench held upright for crushing side bashes and overhead smashes (1.82m reach).",
            damage = 78f,
            heavyDamage = 112f,
            headshotMultiplier = 1.75f,
            cooldown = 0.56f,
            heavyCooldown = 0.8f,
            reach = 1.82f,
            moveSpeedMult = 1.18f,
            stats = MeleeStats(84, 74, 72, 90)
        ),
        MeleeId.KATANA to MeleeConfig(
            id = MeleeId.KATANA,
            name = "KATANA",
            nameFa = "KATANA",
            categoryFa = "SAMURAI LONG BLADE",
            descriptionFa = "Two-handed curved samurai blade in diagonal guard with sweeping cuts and one-hit 100 DMG strikes (2.35m reach).",
            damage = 100f,
            heavyDamage = 145f,
            headshotMultiplier = 1.65f,
            cooldown = 0.66f,
            heavyCooldown = 0.88f,
            reach = 2.35f,
            moveSpeedMult = 1.22f,
            stats = MeleeStats(100, 68, 96, 94)
        )
    )

    val MELEE_ORDER = listOf(MeleeId.KNIFE, MeleeId.WRENCH, MeleeId.KATANA)

    val SKINS: Map<SkinId, SkinConfig> = mapOf(
        SkinId.MATTE_BLACK to SkinConfig(
            id = SkinId.MATTE_BLACK,
            nameFa = "Obsidian Ops",
            nameEn = "Obsidian Ops",
            swatchColor = 0xff1c2026L,
            accentColor = 0xff56606eL
        ),
        SkinId.GOLD to SkinConfig(
            id = SkinId.GOLD,
            nameFa = "Gold Camo",
            nameEn = "Gold Camo",
            swatchColor = 0xffd4af37L,
            accentColor = 0xfffff1a8L
        ),
        SkinId.RED_TIGER to SkinConfig(
            id = SkinId.RED_TIGER,
            nameFa = "Red Tiger",
            nameEn = "Red Tiger",
            swatchColor = 0xff9e1c24L,
            accentColor = 0xffff3b47L
        ),
        SkinId.CYBER_NEON to SkinConfig(
            id = SkinId.CYBER_NEON,
            nameFa = "Cyber Neon",
            nameEn = "Cyber Neon",
            swatchColor = 0xff0c2338L,
            accentColor = 0xff00e5ffL
        )
    )

    val SKIN_ORDER = listOf(SkinId.MATTE_BLACK, SkinId.GOLD, SkinId.RED_TIGER, SkinId.CYBER_NEON)

    val MAPS: Map<MapId, MapConfig> = mapOf(
        MapId.NUKETOWN to MapConfig(
            id = MapId.NUKETOWN,
            nameEn = "NUKETOWN",
            nameFa = "CLASSIC ARENA",
            subtitleFa = "Two enterable two-story houses, interior stairs & central school bus",
            skyTop = 0x256cc4,
            skyBottom = 0xd9ecfa,
            fogColor = 0xcbe0ee,
            fogDensity = 0.006f,
            ambientSky = 0x8ec4ff,
            ambientGround = 0x7d684f,
            sunColor = 0xffecc4,
            sunIntensity = 2.85f,
            sunPosition = Triple(-58f, 24f, 36f)
        ),
        MapId.CARGO to MapConfig(
            id = MapId.CARGO,
            nameEn = "CARGO",
            nameFa = "PORT DOCKS",
            subtitleFa = "Shipping container yard with enterable warehouse, catwalks & cranes",
            skyTop = 0x162b4a,
            skyBottom = 0x6a86a6,
            fogColor = 0x3b526b,
            fogDensity = 0.0076f,
            ambientSky = 0x7ba8dc,
            ambientGround = 0x2c3642,
            sunColor = 0xffc074,
            sunIntensity = 2.75f,
            sunPosition = Triple(-62f, 18f, 30f)
        ),
        MapId.KILLHOUSE to MapConfig(
            id = MapId.KILLHOUSE,
            nameEn = "KILLHOUSE",
            nameFa = "CQB TRAINING",
            subtitleFa = "Tactical shoothouse maze, training lanes, watchtower & steel bridge",
            skyTop = 0x265486,
            skyBottom = 0xc5daf0,
            fogColor = 0xa2b9ce,
            fogDensity = 0.0064f,
            ambientSky = 0x99c0e8,
            ambientGround = 0x565a60,
            sunColor = 0xffe9c8,
            sunIntensity = 2.75f,
            sunPosition = Triple(52f, 26f, -38f)
        ),
        MapId.BAZAAR to MapConfig(
            id = MapId.BAZAAR,
            nameEn = "BAZAAR",
            nameFa = "DESERT MARKET",
            subtitleFa = "Winding sandstone alleys, two-story courtyard buildings & rooftops",
            skyTop = 0x1a64c2,
            skyBottom = 0xf2dcb4,
            fogColor = 0xe0cba4,
            fogDensity = 0.0062f,
            ambientSky = 0x9ecbff,
            ambientGround = 0x947049,
            sunColor = 0xffdfa0,
            sunIntensity = 2.95f,
            sunPosition = Triple(-50f, 27f, -32f)
        )
    )

    val MAP_ORDER = listOf(MapId.NUKETOWN, MapId.CARGO, MapId.KILLHOUSE, MapId.BAZAAR)

    val GAME_MODE_ORDER = listOf(GameMode.TDM, GameMode.DEATHMATCH, GameMode.KNIVES)

    val GAME_MODES: Map<GameMode, GameModeConfig> = mapOf(
        GameMode.TDM to GameModeConfig(
            id = GameMode.TDM,
            nameFa = "5v5 TEAM BATTLE",
            nameEn = "TEAM DEATHMATCH",
            targetScore = 30,
            descFa = "Blue Squad (You + 4 AI Allies) vs Red Squad • Target Score: 30"
        ),
        GameMode.DEATHMATCH to GameModeConfig(
            id = GameMode.DEATHMATCH,
            nameFa = "SOLO SURVIVAL",
            nameEn = "FREE-FOR-ALL",
            targetScore = 20,
            descFa = "Every operator for themselves • First to 20 eliminations wins"
        ),
        GameMode.KNIVES to GameModeConfig(
            id = GameMode.KNIVES,
            nameFa = "MELEE ONLY",
            nameEn = "KNIFE FIGHT",
            targetScore = 25,
            descFa = "Blades, wrenches & katanas only! Close-quarters team clash • Target Score: 25"
        )
    )

    val BOT_NAMES_BLUE = listOf("GHOST-01", "SOAP-7", "PRICE-X", "ROACH-4")
    val BOT_NAMES_RED = listOf("VIPER-9", "REAPER", "SPECTRE", "KRAKEN", "PHANTOM")
    val BOT_NAMES_FFA = listOf("VIPER-9", "REAPER", "SPECTRE", "KRAKEN", "PHANTOM", "SHADOW-3", "APEX-2")
}
