package com.example.model

import androidx.annotation.DrawableRes
import com.example.R

enum class GameMode(val label: String, val subtitle: String) {
    CAMPAIGN("CAMPAIGN OPS", "Tactical story missions"),
    SURVIVAL("WAVE SURVIVAL", "Endless escalating waves"),
    BOSS_RUSH("BOSS RUSH", "3 Super-Heavy Titan MBTs")
}

enum class DifficultyMode(
    val label: String,
    val enemyHpMult: Float,
    val enemyReloadMult: Float,
    val creditMult: Float
) {
    RECRUIT("RECRUIT", 0.85f, 1.20f, 1.0f),
    VETERAN("VETERAN", 1.05f, 1.00f, 1.35f),
    ACE("ACE", 1.30f, 0.82f, 1.75f)
}

enum class TheaterBiome(
    val label: String,
    val skyColor: FloatArray,
    val fogColor: FloatArray,
    val sunDir: FloatArray,
    val sunColor: FloatArray,
    val ambientColor: FloatArray,
    val groundLowRgb: FloatArray,
    val groundHighRgb: FloatArray,
    val terrainAmplitude: Float,
    val fogDensity: Float
) {
    DESERT_CANYON(
        label = "ARID CANYON",
        skyColor = floatArrayOf(0.58f, 0.42f, 0.27f),
        fogColor = floatArrayOf(0.55f, 0.41f, 0.28f),
        sunDir = floatArrayOf(0.55f, 0.65f, 0.52f),
        sunColor = floatArrayOf(1.0f, 0.87f, 0.68f),
        ambientColor = floatArrayOf(0.32f, 0.26f, 0.20f),
        groundLowRgb = floatArrayOf(0.62f, 0.49f, 0.33f),
        groundHighRgb = floatArrayOf(0.45f, 0.33f, 0.22f),
        terrainAmplitude = 4.2f,
        fogDensity = 0.0042f
    ),
    URBAN_RUINS(
        label = "URBAN RUINS",
        skyColor = floatArrayOf(0.24f, 0.27f, 0.32f),
        fogColor = floatArrayOf(0.26f, 0.29f, 0.33f),
        sunDir = floatArrayOf(-0.45f, 0.72f, 0.52f),
        sunColor = floatArrayOf(0.86f, 0.84f, 0.80f),
        ambientColor = floatArrayOf(0.25f, 0.28f, 0.32f),
        groundLowRgb = floatArrayOf(0.26f, 0.27f, 0.29f),
        groundHighRgb = floatArrayOf(0.38f, 0.36f, 0.34f),
        terrainAmplitude = 1.4f,
        fogDensity = 0.0052f
    ),
    ALPINE_PASS(
        label = "ALPINE RIDGE",
        skyColor = floatArrayOf(0.46f, 0.56f, 0.68f),
        fogColor = floatArrayOf(0.52f, 0.60f, 0.69f),
        sunDir = floatArrayOf(0.35f, 0.78f, -0.52f),
        sunColor = floatArrayOf(0.95f, 0.97f, 1.0f),
        ambientColor = floatArrayOf(0.32f, 0.37f, 0.44f),
        groundLowRgb = floatArrayOf(0.75f, 0.80f, 0.85f),
        groundHighRgb = floatArrayOf(0.33f, 0.38f, 0.42f),
        terrainAmplitude = 5.4f,
        fogDensity = 0.0046f
    ),
    NIGHT_AIRBASE(
        label = "NOCTURNAL ASSAULT",
        skyColor = floatArrayOf(0.06f, 0.09f, 0.14f),
        fogColor = floatArrayOf(0.08f, 0.11f, 0.17f),
        sunDir = floatArrayOf(-0.3f, 0.82f, 0.48f),
        sunColor = floatArrayOf(0.42f, 0.52f, 0.72f),
        ambientColor = floatArrayOf(0.11f, 0.14f, 0.20f),
        groundLowRgb = floatArrayOf(0.22f, 0.21f, 0.18f),
        groundHighRgb = floatArrayOf(0.16f, 0.17f, 0.20f),
        terrainAmplitude = 2.6f,
        fogDensity = 0.0068f
    )
}

data class EnemySpawnDef(
    val callsign: String,
    val archetype: TankArchetype,
    val x: Float,
    val z: Float,
    val maxHp: Int,
    val frontArmorMm: Int,
    val sideArmorMm: Int,
    val reloadSec: Float,
    val speedKph: Float,
    val hasEra: Boolean = false,
    val hasAps: Boolean = false,
    val camoRgb: FloatArray
)

enum class StructureType {
    BUILDING_BLOCK,
    CONCRETE_BUNKER,
    FUEL_SILO,
    JERSEY_BARRIER,
    WATCHTOWER,
    PINE_TREE,
    CAMO_NET_HIDEOUT
}

data class StructureSpawnDef(
    val type: StructureType,
    val x: Float,
    val z: Float,
    val yawDeg: Float = 0f,
    val scale: Float = 1f,
    val isObjectiveTarget: Boolean = false
)

data class CampaignMission(
    val id: Int,
    val codeName: String,
    val title: String,
    val theater: String,
    val biome: TheaterBiome,
    @DrawableRes val bannerRes: Int,
    val difficultyLabel: String,
    val rewardCredits: Int,
    val briefing: String,
    val primaryObjective: String,
    val tacticalTip: String,
    val playerStartX: Float,
    val playerStartZ: Float,
    val playerStartYawDeg: Float,
    val enemies: List<EnemySpawnDef>,
    val structures: List<StructureSpawnDef>
)

object CampaignCatalog {
    private val opforSand = floatArrayOf(0.60f, 0.50f, 0.35f)
    private val opforOlive = floatArrayOf(0.25f, 0.31f, 0.23f)
    private val opforSlate = floatArrayOf(0.32f, 0.36f, 0.40f)
    private val opforWinter = floatArrayOf(0.68f, 0.72f, 0.76f)
    private val opforElite = floatArrayOf(0.20f, 0.22f, 0.25f)

    private val defaultHideouts = listOf(
        StructureSpawnDef(StructureType.CAMO_NET_HIDEOUT, -34f, 46f, 15f),
        StructureSpawnDef(StructureType.CAMO_NET_HIDEOUT, 34f, 46f, -15f),
        StructureSpawnDef(StructureType.CAMO_NET_HIDEOUT, -52f, -10f, 5f),
        StructureSpawnDef(StructureType.CAMO_NET_HIDEOUT, 52f, -10f, -5f)
    )

    val missions: List<CampaignMission> = listOf(
        CampaignMission(
            id = 1,
            codeName = "OP-01",
            title = "Desert Anvil",
            theater = "Al-Qasr Oil Corridor",
            biome = TheaterBiome.DESERT_CANYON,
            bannerRes = R.drawable.img_theater_desert_1795886505181,
            difficultyLabel = "STANDARD",
            rewardCredits = 1200,
            briefing = "Hostile armored scouts have seized the Al-Qasr refinery corridor. Advance through the canyon dunes, shatter their forward barricades, and eliminate all enemy armor and fuel silos.",
            primaryObjective = "Destroy 3 Hostile MBTs & 2 Fuel Silos",
            tacticalTip = "Detonating Fuel Silos triggers massive chain-reaction shockwaves that cripple nearby tanks. Angle your front glacis to bounce incoming rounds.",
            playerStartX = 0f,
            playerStartZ = 75f,
            playerStartYawDeg = 180f,
            enemies = listOf(
                EnemySpawnDef("HOSTILE T-90A", TankArchetype.T90M, -28f, -5f, 920, 490, 210, 7.4f, 44f, hasEra = true, camoRgb = opforSand),
                EnemySpawnDef("HOSTILE T-90A", TankArchetype.T90M, 34f, -26f, 960, 510, 220, 7.2f, 46f, hasEra = true, camoRgb = opforSand),
                EnemySpawnDef("COMMAND M-90", TankArchetype.T90M, 2f, -68f, 1150, 560, 250, 6.8f, 48f, hasEra = true, camoRgb = opforSand)
            ),
            structures = listOf(
                StructureSpawnDef(StructureType.JERSEY_BARRIER, -10f, 38f, 10f),
                StructureSpawnDef(StructureType.JERSEY_BARRIER, 10f, 36f, -8f),
                StructureSpawnDef(StructureType.CONCRETE_BUNKER, -34f, 14f, 25f),
                StructureSpawnDef(StructureType.CONCRETE_BUNKER, 30f, 6f, -20f),
                StructureSpawnDef(StructureType.FUEL_SILO, -18f, -28f, 0f, 1.15f, isObjectiveTarget = true),
                StructureSpawnDef(StructureType.FUEL_SILO, 24f, -44f, 0f, 1.15f, isObjectiveTarget = true),
                StructureSpawnDef(StructureType.BUILDING_BLOCK, -46f, -40f, 15f, 1.1f),
                StructureSpawnDef(StructureType.BUILDING_BLOCK, 46f, -15f, -10f, 1.0f),
                StructureSpawnDef(StructureType.WATCHTOWER, 0f, -12f, 0f),
                StructureSpawnDef(StructureType.JERSEY_BARRIER, 0f, -52f, 0f)
            )
        ),
        CampaignMission(
            id = 2,
            codeName = "OP-02",
            title = "Iron Curtain",
            theater = "Krasnograd Industrial Sector",
            biome = TheaterBiome.URBAN_RUINS,
            bannerRes = R.drawable.img_theater_urban_1795886506193,
            difficultyLabel = "HARDENED",
            rewardCredits = 1650,
            briefing = "Enemy heavy armor has entrenched inside the shattered apartment grid of Krasnograd. Blast firing lanes straight through destructible concrete buildings to flank their turret arcs.",
            primaryObjective = "Eliminate 4 Urban Armored Contacts",
            tacticalTip = "Load HEAT-MP or HE-FRAG shells to collapse multi-story concrete blocks and expose enemy flank armor, then switch to APFSDS for lethal kinetic shots.",
            playerStartX = 0f,
            playerStartZ = 82f,
            playerStartYawDeg = 180f,
            enemies = listOf(
                EnemySpawnDef("T-90M VANGUARD", TankArchetype.T90M, -36f, 12f, 1120, 580, 260, 6.6f, 45f, hasEra = true, camoRgb = opforOlive),
                EnemySpawnDef("LEOPARD OPFOR", TankArchetype.LEOPARD2, 38f, -10f, 1180, 610, 265, 6.4f, 50f, hasEra = false, camoRgb = opforSlate),
                EnemySpawnDef("T-90M BREACHER", TankArchetype.T90M, -18f, -55f, 1220, 600, 280, 6.3f, 48f, hasEra = true, camoRgb = opforOlive),
                EnemySpawnDef("ABRAMS OPFOR", TankArchetype.ABRAMS, 22f, -72f, 1300, 640, 290, 6.1f, 50f, hasEra = true, camoRgb = opforSlate)
            ),
            structures = listOf(
                StructureSpawnDef(StructureType.BUILDING_BLOCK, -22f, 42f, 0f, 1.25f),
                StructureSpawnDef(StructureType.BUILDING_BLOCK, 22f, 40f, 0f, 1.25f),
                StructureSpawnDef(StructureType.JERSEY_BARRIER, 0f, 34f, 0f),
                StructureSpawnDef(StructureType.BUILDING_BLOCK, 0f, 4f, 0f, 1.35f),
                StructureSpawnDef(StructureType.BUILDING_BLOCK, -44f, -18f, 0f, 1.2f),
                StructureSpawnDef(StructureType.BUILDING_BLOCK, 44f, -26f, 0f, 1.2f),
                StructureSpawnDef(StructureType.CONCRETE_BUNKER, -20f, -28f, 35f),
                StructureSpawnDef(StructureType.FUEL_SILO, 18f, -24f, 0f, 1.0f),
                StructureSpawnDef(StructureType.JERSEY_BARRIER, -12f, -50f, 18f),
                StructureSpawnDef(StructureType.JERSEY_BARRIER, 16f, -50f, -18f),
                StructureSpawnDef(StructureType.BUILDING_BLOCK, 0f, -78f, 0f, 1.3f),
                StructureSpawnDef(StructureType.WATCHTOWER, -32f, -62f, 0f)
            )
        ),
        CampaignMission(
            id = 3,
            codeName = "OP-03",
            title = "Alpine Spear",
            theater = "Nordic Frost Pass",
            biome = TheaterBiome.ALPINE_PASS,
            bannerRes = R.drawable.img_theater_alpine_1795886504606,
            difficultyLabel = "VETERAN",
            rewardCredits = 2100,
            briefing = "An elite mountain armored company controls the elevated snow ridges. Use hull-down terrain crests, 4x/6x optics, and long-range APFSDS ballistics to crack their ridge line.",
            primaryObjective = "Neutralize 4 Mountain MBTs & 2 Bunkers",
            tacticalTip = "Terrain ridges elevate your tank naturally—crest just enough to clear your gun barrel while hiding your lower hull glacis.",
            playerStartX = -10f,
            playerStartZ = 84f,
            playerStartYawDeg = 175f,
            enemies = listOf(
                EnemySpawnDef("LEOPARD 2A7", TankArchetype.LEOPARD2, -40f, 0f, 1280, 660, 280, 6.2f, 52f, hasEra = true, camoRgb = opforWinter),
                EnemySpawnDef("K2 HUNTER", TankArchetype.K2_PANTHER, 42f, -8f, 1220, 630, 270, 5.6f, 56f, hasEra = true, camoRgb = opforWinter),
                EnemySpawnDef("CHALLENGER OPFOR", TankArchetype.CHALLENGER3, -12f, -56f, 1460, 710, 310, 6.0f, 44f, hasEra = true, camoRgb = opforWinter),
                EnemySpawnDef("LEOPARD COMMAND", TankArchetype.LEOPARD2, 26f, -74f, 1380, 680, 290, 5.9f, 52f, hasEra = true, camoRgb = opforWinter)
            ),
            structures = listOf(
                StructureSpawnDef(StructureType.PINE_TREE, -28f, 46f, 0f, 1.2f),
                StructureSpawnDef(StructureType.PINE_TREE, 24f, 48f, 0f, 1.3f),
                StructureSpawnDef(StructureType.PINE_TREE, -46f, 22f, 0f, 1.1f),
                StructureSpawnDef(StructureType.PINE_TREE, 48f, 18f, 0f, 1.2f),
                StructureSpawnDef(StructureType.CONCRETE_BUNKER, -26f, -22f, 20f, 1.2f, isObjectiveTarget = true),
                StructureSpawnDef(StructureType.CONCRETE_BUNKER, 28f, -26f, -20f, 1.2f, isObjectiveTarget = true),
                StructureSpawnDef(StructureType.WATCHTOWER, 2f, -18f, 0f, 1.15f),
                StructureSpawnDef(StructureType.FUEL_SILO, -4f, -44f, 0f, 1.1f),
                StructureSpawnDef(StructureType.PINE_TREE, -38f, -52f, 0f, 1.3f),
                StructureSpawnDef(StructureType.PINE_TREE, 40f, -56f, 0f, 1.25f),
                StructureSpawnDef(StructureType.JERSEY_BARRIER, 0f, 14f, 0f)
            )
        ),
        CampaignMission(
            id = 4,
            codeName = "OP-04",
            title = "Scorched Convoy",
            theater = "Red Mesa Freight Depot",
            biome = TheaterBiome.DESERT_CANYON,
            bannerRes = R.drawable.img_theater_desert_1795886505181,
            difficultyLabel = "VETERAN",
            rewardCredits = 2500,
            briefing = "Intercept a heavily escorted armored logistics column refueling inside Red Mesa Depot. Obliterate the fuel depots and escorting MBTs before they break out.",
            primaryObjective = "Destroy 5 Escort MBTs & 3 Fuel Silos",
            tacticalTip = "Deploy Smoke Screen when caught in crossfire—thermal smoke breaks enemy laser locks while you reposition.",
            playerStartX = 0f,
            playerStartZ = 86f,
            playerStartYawDeg = 180f,
            enemies = listOf(
                EnemySpawnDef("T-90M ESCORT-1", TankArchetype.T90M, -38f, 18f, 1280, 640, 280, 6.0f, 50f, hasEra = true, camoRgb = opforSand),
                EnemySpawnDef("T-90M ESCORT-2", TankArchetype.T90M, 38f, 16f, 1280, 640, 280, 6.0f, 50f, hasEra = true, camoRgb = opforSand),
                EnemySpawnDef("TYPE-10 RAIDER", TankArchetype.TYPE10, 0f, -26f, 1240, 620, 260, 5.0f, 60f, hasEra = true, camoRgb = opforSand),
                EnemySpawnDef("ABRAMS HEAVY", TankArchetype.ABRAMS, -30f, -64f, 1440, 700, 310, 5.8f, 52f, hasEra = true, camoRgb = opforSand),
                EnemySpawnDef("T-90M PRORYV", TankArchetype.T90M, 30f, -68f, 1420, 690, 310, 5.7f, 52f, hasEra = true, hasAps = true, camoRgb = opforSand)
            ),
            structures = listOf(
                StructureSpawnDef(StructureType.FUEL_SILO, -24f, -14f, 0f, 1.2f, isObjectiveTarget = true),
                StructureSpawnDef(StructureType.FUEL_SILO, 0f, -46f, 0f, 1.25f, isObjectiveTarget = true),
                StructureSpawnDef(StructureType.FUEL_SILO, 26f, -16f, 0f, 1.2f, isObjectiveTarget = true),
                StructureSpawnDef(StructureType.BUILDING_BLOCK, -46f, -20f, 0f, 1.2f),
                StructureSpawnDef(StructureType.BUILDING_BLOCK, 46f, -20f, 0f, 1.2f),
                StructureSpawnDef(StructureType.CONCRETE_BUNKER, 0f, 20f, 0f, 1.1f),
                StructureSpawnDef(StructureType.JERSEY_BARRIER, -16f, 44f, 15f),
                StructureSpawnDef(StructureType.JERSEY_BARRIER, 16f, 44f, -15f),
                StructureSpawnDef(StructureType.WATCHTOWER, -34f, -52f, 0f),
                StructureSpawnDef(StructureType.WATCHTOWER, 34f, -52f, 0f)
            )
        ),
        CampaignMission(
            id = 5,
            codeName = "OP-05",
            title = "Nightfall FLIR",
            theater = "Blackout Desert Airbase",
            biome = TheaterBiome.NIGHT_AIRBASE,
            bannerRes = R.drawable.img_hero_battlefield_1795886503125,
            difficultyLabel = "ELITE",
            rewardCredits = 3100,
            briefing = "Under zero-moon darkness, hostile elite armor guards a forward strike airbase. Activate Thermal FLIR optics to spot white-hot engine decks through the smoke and darkness.",
            primaryObjective = "Destroy 5 Nocturnal Elite MBTs",
            tacticalTip = "Tap OPTICS twice to engage 6x FLIR Thermal Imaging—hostile hulls and muzzle blasts glow bright against the dark desert tarmac.",
            playerStartX = 0f,
            playerStartZ = 88f,
            playerStartYawDeg = 180f,
            enemies = listOf(
                EnemySpawnDef("NIGHT T-90M", TankArchetype.T90M, -42f, 8f, 1380, 690, 300, 5.7f, 52f, hasEra = true, camoRgb = opforElite),
                EnemySpawnDef("NIGHT K2", TankArchetype.K2_PANTHER, 40f, 4f, 1360, 680, 290, 5.2f, 58f, hasEra = true, camoRgb = opforElite),
                EnemySpawnDef("NIGHT LEOPARD", TankArchetype.LEOPARD2, -24f, -44f, 1460, 720, 310, 5.6f, 54f, hasEra = true, hasAps = true, camoRgb = opforElite),
                EnemySpawnDef("NIGHT TYPE-10", TankArchetype.TYPE10, 28f, -48f, 1320, 660, 280, 4.7f, 62f, hasEra = true, camoRgb = opforElite),
                EnemySpawnDef("APEX ABRAMS", TankArchetype.ABRAMS, 0f, -80f, 1620, 760, 340, 5.4f, 55f, hasEra = true, hasAps = true, camoRgb = opforElite)
            ),
            structures = listOf(
                StructureSpawnDef(StructureType.BUILDING_BLOCK, -36f, 36f, 0f, 1.3f),
                StructureSpawnDef(StructureType.BUILDING_BLOCK, 36f, 36f, 0f, 1.3f),
                StructureSpawnDef(StructureType.CONCRETE_BUNKER, 0f, 12f, 0f, 1.15f),
                StructureSpawnDef(StructureType.FUEL_SILO, -28f, -18f, 0f, 1.2f),
                StructureSpawnDef(StructureType.FUEL_SILO, 28f, -18f, 0f, 1.2f),
                StructureSpawnDef(StructureType.WATCHTOWER, -48f, -38f, 0f, 1.2f),
                StructureSpawnDef(StructureType.WATCHTOWER, 48f, -38f, 0f, 1.2f),
                StructureSpawnDef(StructureType.BUILDING_BLOCK, 0f, -60f, 0f, 1.35f),
                StructureSpawnDef(StructureType.JERSEY_BARRIER, -14f, -28f, 12f),
                StructureSpawnDef(StructureType.JERSEY_BARRIER, 14f, -28f, -12f)
            )
        ),
        CampaignMission(
            id = 6,
            codeName = "OP-06",
            title = "Vanguard Apex",
            theater = "Citadel Bastion",
            biome = TheaterBiome.URBAN_RUINS,
            bannerRes = R.drawable.img_theater_urban_1795886506193,
            difficultyLabel = "APEX",
            rewardCredits = 4200,
            briefing = "The final armored citadel. Six elite modern MBTs equipped with ERA and hard-kill APS defend the central fortress complex. Bring upgraded specialized armor and dominate the battlefield.",
            primaryObjective = "Annihilate Citadel Armored Battalion (6 MBTs)",
            tacticalTip = "APS-equipped enemies intercept the first shot while charged—bait their APS intercept or punish them during its cooldown window.",
            playerStartX = 0f,
            playerStartZ = 92f,
            playerStartYawDeg = 180f,
            enemies = listOf(
                EnemySpawnDef("T-90M PRORYV", TankArchetype.T90M, -44f, 22f, 1450, 710, 320, 5.5f, 54f, hasEra = true, hasAps = true, camoRgb = opforOlive),
                EnemySpawnDef("LEOPARD 2A7V", TankArchetype.LEOPARD2, 44f, 20f, 1520, 750, 320, 5.4f, 56f, hasEra = true, hasAps = true, camoRgb = opforSlate),
                EnemySpawnDef("K2 PANTHER", TankArchetype.K2_PANTHER, -32f, -24f, 1480, 720, 310, 5.0f, 58f, hasEra = true, camoRgb = opforElite),
                EnemySpawnDef("TYPE 10 ELITE", TankArchetype.TYPE10, 32f, -28f, 1400, 690, 295, 4.6f, 62f, hasEra = true, camoRgb = opforElite),
                EnemySpawnDef("CHALLENGER 3", TankArchetype.CHALLENGER3, -18f, -72f, 1780, 800, 360, 5.4f, 48f, hasEra = true, hasAps = true, camoRgb = opforSlate),
                EnemySpawnDef("ABRAMS SEP V3", TankArchetype.ABRAMS, 20f, -78f, 1740, 790, 355, 5.3f, 54f, hasEra = true, hasAps = true, camoRgb = opforElite)
            ),
            structures = listOf(
                StructureSpawnDef(StructureType.BUILDING_BLOCK, -28f, 48f, 0f, 1.3f),
                StructureSpawnDef(StructureType.BUILDING_BLOCK, 28f, 48f, 0f, 1.3f),
                StructureSpawnDef(StructureType.CONCRETE_BUNKER, -16f, 8f, 25f, 1.2f),
                StructureSpawnDef(StructureType.CONCRETE_BUNKER, 16f, 8f, -25f, 1.2f),
                StructureSpawnDef(StructureType.BUILDING_BLOCK, 0f, -36f, 0f, 1.45f),
                StructureSpawnDef(StructureType.FUEL_SILO, -46f, -12f, 0f, 1.2f),
                StructureSpawnDef(StructureType.FUEL_SILO, 46f, -12f, 0f, 1.2f),
                StructureSpawnDef(StructureType.BUILDING_BLOCK, -44f, -64f, 0f, 1.3f),
                StructureSpawnDef(StructureType.BUILDING_BLOCK, 44f, -64f, 0f, 1.3f),
                StructureSpawnDef(StructureType.JERSEY_BARRIER, 0f, 32f, 0f),
                StructureSpawnDef(StructureType.WATCHTOWER, 0f, -64f, 0f, 1.25f)
            )
        )
    ).map { it.copy(structures = it.structures + defaultHideouts) }

    val provingGroundsMission = CampaignMission(
        id = 99,
        codeName = "RANGE-00",
        title = "Proving Grounds",
        theater = "Ballistics & Destruction Test Range",
        biome = TheaterBiome.DESERT_CANYON,
        bannerRes = R.drawable.img_theater_desert_1795886505181,
        difficultyLabel = "SANDBOX",
        rewardCredits = 800,
        briefing = "Live-fire armored test facility packed with multi-story concrete buildings, fuel silos, jersey barriers, bunkers, and live-armor target MBTs to benchmark your specialized armor upgrades and shell ballistics.",
        primaryObjective = "Destroy 3 Test Targets & 3 Explosive Silos",
        tacticalTip = "Test APFSDS penetration against front wedges, plow through concrete jersey barriers at full throttle, and detonate fuel silos to collapse nearby buildings.",
        playerStartX = 0f,
        playerStartZ = 72f,
        playerStartYawDeg = 180f,
        enemies = listOf(
            EnemySpawnDef("TARGET T-90M", TankArchetype.T90M, -26f, 0f, 900, 480, 210, 9.5f, 32f, hasEra = true, camoRgb = opforOlive),
            EnemySpawnDef("TARGET LEO-2", TankArchetype.LEOPARD2, 26f, -12f, 950, 520, 220, 9.2f, 34f, hasEra = false, camoRgb = opforSlate),
            EnemySpawnDef("TARGET ABRAMS", TankArchetype.ABRAMS, 0f, -52f, 1100, 560, 240, 8.8f, 36f, hasEra = true, hasAps = true, camoRgb = opforSand)
        ),
        structures = listOf(
            StructureSpawnDef(StructureType.JERSEY_BARRIER, -8f, 44f, 0f),
            StructureSpawnDef(StructureType.JERSEY_BARRIER, 8f, 44f, 0f),
            StructureSpawnDef(StructureType.BUILDING_BLOCK, -22f, 22f, 0f, 1.2f),
            StructureSpawnDef(StructureType.BUILDING_BLOCK, 22f, 22f, 0f, 1.2f),
            StructureSpawnDef(StructureType.FUEL_SILO, -16f, -8f, 0f, 1.15f, isObjectiveTarget = true),
            StructureSpawnDef(StructureType.FUEL_SILO, 16f, -8f, 0f, 1.15f, isObjectiveTarget = true),
            StructureSpawnDef(StructureType.FUEL_SILO, 0f, -34f, 0f, 1.2f, isObjectiveTarget = true),
            StructureSpawnDef(StructureType.CONCRETE_BUNKER, 0f, 6f, 0f, 1.1f),
            StructureSpawnDef(StructureType.WATCHTOWER, -34f, -26f, 0f),
            StructureSpawnDef(StructureType.WATCHTOWER, 34f, -26f, 0f),
            StructureSpawnDef(StructureType.PINE_TREE, -30f, 42f, 0f, 1.2f),
            StructureSpawnDef(StructureType.PINE_TREE, 30f, 42f, 0f, 1.2f)
        ) + defaultHideouts
    )

    fun getMission(id: Int): CampaignMission =
        if (id == provingGroundsMission.id) provingGroundsMission
        else missions.firstOrNull { it.id == id } ?: missions.first()

    fun createSurvivalMission(biome: TheaterBiome): CampaignMission {
        val banner = when (biome) {
            TheaterBiome.DESERT_CANYON -> R.drawable.img_theater_desert_1795886505181
            TheaterBiome.URBAN_RUINS -> R.drawable.img_theater_urban_1795886506193
            TheaterBiome.ALPINE_PASS -> R.drawable.img_theater_alpine_1795886504606
            TheaterBiome.NIGHT_AIRBASE -> R.drawable.img_hero_battlefield_1795886503125
        }
        return CampaignMission(
            id = 900 + biome.ordinal,
            codeName = "SURVIVAL",
            title = "Endless Blitz: ${biome.label}",
            theater = biome.label,
            biome = biome,
            bannerRes = banner,
            difficultyLabel = "ENDLESS",
            rewardCredits = 1600,
            briefing = "Hold the sector against endless escalating armored waves. Each cleared wave restores 25% hull integrity, resupplies ammo, and awards bonus War Credits.",
            primaryObjective = "Survive & eliminate hostile waves",
            tacticalTip = "Use Artillery Barrage on clustered waves and save Field Repairs for heavy boss waves.",
            playerStartX = 0f,
            playerStartZ = 65f,
            playerStartYawDeg = 180f,
            enemies = listOf(
                EnemySpawnDef("SCOUT T-90A", TankArchetype.T90M, -32f, -20f, 880, 460, 200, 7.6f, 46f, hasEra = true, camoRgb = opforOlive),
                EnemySpawnDef("RAIDER LEO-2", TankArchetype.LEOPARD2, 32f, -25f, 920, 490, 210, 7.4f, 48f, hasEra = false, camoRgb = opforSlate)
            ),
            structures = listOf(
                StructureSpawnDef(StructureType.CONCRETE_BUNKER, -28f, 18f, 20f),
                StructureSpawnDef(StructureType.CONCRETE_BUNKER, 28f, 18f, -20f),
                StructureSpawnDef(StructureType.FUEL_SILO, -18f, -35f, 0f, 1.15f),
                StructureSpawnDef(StructureType.FUEL_SILO, 18f, -35f, 0f, 1.15f),
                StructureSpawnDef(StructureType.JERSEY_BARRIER, -10f, 36f, 0f),
                StructureSpawnDef(StructureType.JERSEY_BARRIER, 10f, 36f, 0f),
                StructureSpawnDef(StructureType.WATCHTOWER, 0f, -15f, 0f)
            ) + defaultHideouts
        )
    }

    fun createBossRushMission(biome: TheaterBiome): CampaignMission {
        val banner = when (biome) {
            TheaterBiome.DESERT_CANYON -> R.drawable.img_theater_desert_1795886505181
            TheaterBiome.URBAN_RUINS -> R.drawable.img_theater_urban_1795886506193
            TheaterBiome.ALPINE_PASS -> R.drawable.img_theater_alpine_1795886504606
            TheaterBiome.NIGHT_AIRBASE -> R.drawable.img_hero_battlefield_1795886503125
        }
        return CampaignMission(
            id = 950 + biome.ordinal,
            codeName = "TITAN HUNT",
            title = "Boss Rush: ${biome.label}",
            theater = biome.label,
            biome = biome,
            bannerRes = banner,
            difficultyLabel = "APEX BOSS",
            rewardCredits = 4200,
            briefing = "Three experimental Super-Heavy Prototype MBTs equipped with ERA and Active Protection Systems are converging on your position. Strip their APS with Coax MG and flank their rear armor.",
            primaryObjective = "Destroy 3 Prototype Titan MBTs",
            tacticalTip = "Always fire a Coax MG burst first to trigger enemy APS cooldown, then slam APFSDS into their side or turret ring.",
            playerStartX = 0f,
            playerStartZ = 78f,
            playerStartYawDeg = 180f,
            enemies = listOf(
                EnemySpawnDef("TITAN OBLITERATOR", TankArchetype.CHALLENGER3, -38f, -18f, 1750, 680, 310, 6.4f, 42f, hasEra = true, hasAps = true, camoRgb = opforElite),
                EnemySpawnDef("IRON LEVIATHAN", TankArchetype.ABRAMS, 38f, -22f, 1850, 700, 320, 6.2f, 44f, hasEra = true, hasAps = true, camoRgb = opforSand),
                EnemySpawnDef("APEX KRONOS", TankArchetype.K2_PANTHER, 0f, -68f, 2200, 760, 340, 5.8f, 46f, hasEra = true, hasAps = true, camoRgb = opforWinter)
            ),
            structures = listOf(
                StructureSpawnDef(StructureType.CONCRETE_BUNKER, -24f, 30f, 15f),
                StructureSpawnDef(StructureType.CONCRETE_BUNKER, 24f, 30f, -15f),
                StructureSpawnDef(StructureType.FUEL_SILO, -22f, -42f, 0f, 1.2f),
                StructureSpawnDef(StructureType.FUEL_SILO, 22f, -42f, 0f, 1.2f),
                StructureSpawnDef(StructureType.BUILDING_BLOCK, -48f, 0f, 0f, 1.2f),
                StructureSpawnDef(StructureType.BUILDING_BLOCK, 48f, 0f, 0f, 1.2f)
            ) + defaultHideouts
        )
    }
}
