package com.example.model

enum class TankArchetype {
    ABRAMS,
    LEOPARD2,
    T90M,
    CHALLENGER3,
    K2_PANTHER,
    TYPE10
}

enum class ShellType(
    val id: String,
    val shortName: String,
    val fullName: String,
    val muzzleVelocityMs: Float,
    val penetrationMm: Int,
    val armorDamage: Int,
    val structuralDamage: Int,
    val blastRadius: Float,
    val gravityScale: Float,
    val description: String
) {
    APFSDS(
        id = "apfsds",
        shortName = "APFSDS",
        fullName = "APFSDS-T Kinetic Sabot",
        muzzleVelocityMs = 1680f,
        penetrationMm = 760,
        armorDamage = 440,
        structuralDamage = 260,
        blastRadius = 2.8f,
        gravityScale = 0.55f,
        description = "Depleted uranium/tungsten fin-stabilized dart. Flat trajectory and extreme RHAe armor penetration."
    ),
    HEAT_MP(
        id = "heat",
        shortName = "HEAT-MP",
        fullName = "HEAT-MP Shaped Charge",
        muzzleVelocityMs = 1140f,
        penetrationMm = 540,
        armorDamage = 380,
        structuralDamage = 620,
        blastRadius = 6.5f,
        gravityScale = 1.0f,
        description = "Multi-purpose shaped charge warhead. Devastates reinforced concrete structures, bunkers, and flank armor."
    ),
    HE_FRAG(
        id = "he",
        shortName = "HE-FRAG",
        fullName = "HE-FRAG High Explosive",
        muzzleVelocityMs = 920f,
        penetrationMm = 180,
        armorDamage = 240,
        structuralDamage = 880,
        blastRadius = 10.5f,
        gravityScale = 1.25f,
        description = "Heavy concussion warhead. Collapses buildings, blasts barricades, and strips ERA tiles via shockwave."
    )
}

data class SpecializedArmorUpgrade(
    val id: String,
    val name: String,
    val shortTag: String,
    val description: String,
    val cost: Int,
    val frontArmorBonusMm: Int,
    val sideArmorBonusMm: Int,
    val rearArmorBonusMm: Int,
    val hpBonus: Int,
    val speedPenaltyKph: Float = 0f,
    val hasEraBlocks: Boolean = false,
    val hasSlatCage: Boolean = false,
    val hasApsSystem: Boolean = false,
    val apsCooldownSec: Float = 0f,
    val stealthFactor: Float = 0f,
    val wedgeBonusSlopeDeg: Float = 0f
)

data class CamoLivery(
    val id: String,
    val name: String,
    val cost: Int,
    val primaryRgb: FloatArray,
    val secondaryRgb: FloatArray,
    val accentRgb: FloatArray,
    val previewHex: Long
)

data class PowerpackUpgrade(
    val id: String,
    val name: String,
    val cost: Int,
    val speedBonusKph: Float,
    val turnRateBonus: Float,
    val description: String
)

data class OpticsFcsUpgrade(
    val id: String,
    val name: String,
    val cost: Int,
    val reloadReductionSec: Float,
    val hasFlirThermal: Boolean,
    val dispersionReduction: Float,
    val description: String
)

data class TankSpec(
    val id: String,
    val name: String,
    val nation: String,
    val roleTag: String,
    val archetype: TankArchetype,
    val gunLabel: String,
    val unlockCost: Int,
    val unlockedByDefault: Boolean,
    val baseHp: Int,
    val frontArmorMm: Int,
    val sideArmorMm: Int,
    val rearArmorMm: Int,
    val topSpeedKph: Float,
    val hullTurnDegPerSec: Float,
    val turretTurnDegPerSec: Float,
    val reloadSec: Float,
    val penMultiplier: Float,
    val weightTons: Float,
    val hullLength: Float,
    val hullWidth: Float,
    val barrelLength: Float,
    val summary: String,
    val armorUpgrades: List<SpecializedArmorUpgrade>
)

data class EffectiveTankStats(
    val spec: TankSpec,
    val armor: SpecializedArmorUpgrade,
    val camo: CamoLivery,
    val powerpack: PowerpackUpgrade,
    val fcs: OpticsFcsUpgrade,
    val maxHp: Int,
    val frontArmorMm: Int,
    val sideArmorMm: Int,
    val rearArmorMm: Int,
    val topSpeedKph: Float,
    val hullTurnDegPerSec: Float,
    val reloadSec: Float,
    val hasAps: Boolean,
    val apsCooldownSec: Float,
    val hasFlir: Boolean,
    val stealthFactor: Float,
    val wedgeBonusSlopeDeg: Float,
    val apfsdsCount: Int,
    val heatCount: Int,
    val heCount: Int
)

object TankCatalog {
    val camos: List<CamoLivery> = listOf(
        CamoLivery(
            id = "nato_carc",
            name = "NATO Woodland CARC",
            cost = 0,
            primaryRgb = floatArrayOf(0.28f, 0.34f, 0.24f),
            secondaryRgb = floatArrayOf(0.21f, 0.23f, 0.17f),
            accentRgb = floatArrayOf(0.14f, 0.15f, 0.13f),
            previewHex = 0xFF47573D
        ),
        CamoLivery(
            id = "desert_tan",
            name = "Desert Sandstorm",
            cost = 0,
            primaryRgb = floatArrayOf(0.68f, 0.59f, 0.43f),
            secondaryRgb = floatArrayOf(0.54f, 0.45f, 0.32f),
            accentRgb = floatArrayOf(0.36f, 0.30f, 0.22f),
            previewHex = 0xFFAD966E
        ),
        CamoLivery(
            id = "russian_taiga",
            name = "Taiga Protective Green",
            cost = 0,
            primaryRgb = floatArrayOf(0.22f, 0.31f, 0.23f),
            secondaryRgb = floatArrayOf(0.16f, 0.23f, 0.17f),
            accentRgb = floatArrayOf(0.11f, 0.15f, 0.12f),
            previewHex = 0xFF384F3B
        ),
        CamoLivery(
            id = "urban_digital",
            name = "Urban Concrete Digital",
            cost = 450,
            primaryRgb = floatArrayOf(0.41f, 0.44f, 0.47f),
            secondaryRgb = floatArrayOf(0.29f, 0.32f, 0.35f),
            accentRgb = floatArrayOf(0.18f, 0.20f, 0.22f),
            previewHex = 0xFF697078
        ),
        CamoLivery(
            id = "arctic_splinter",
            name = "Arctic Splinter",
            cost = 600,
            primaryRgb = floatArrayOf(0.76f, 0.80f, 0.84f),
            secondaryRgb = floatArrayOf(0.46f, 0.52f, 0.58f),
            accentRgb = floatArrayOf(0.22f, 0.26f, 0.30f),
            previewHex = 0xFFC2CCD6
        ),
        CamoLivery(
            id = "obsidian_ops",
            name = "Night Ops Carbon",
            cost = 900,
            primaryRgb = floatArrayOf(0.15f, 0.17f, 0.20f),
            secondaryRgb = floatArrayOf(0.24f, 0.22f, 0.18f),
            accentRgb = floatArrayOf(0.55f, 0.40f, 0.16f),
            previewHex = 0xFF262B33
        )
    )

    val powerpacks: List<PowerpackUpgrade> = listOf(
        PowerpackUpgrade(
            id = "stock_engine",
            name = "Standard 1,500 HP Powerpack",
            cost = 0,
            speedBonusKph = 0f,
            turnRateBonus = 0f,
            description = "Factory multi-fuel turbine or twin-turbo V12 drive assembly."
        ),
        PowerpackUpgrade(
            id = "high_torque",
            name = "Tactical High-Torque Governor",
            cost = 650,
            speedBonusKph = 7f,
            turnRateBonus = 7f,
            description = "Upgraded final drives and boosted torque for rapid hill climbing and pivot turns."
        ),
        PowerpackUpgrade(
            id = "combat_overdrive",
            name = "1,800 HP Combat Overdrive",
            cost = 1400,
            speedBonusKph = 14f,
            turnRateBonus = 14f,
            description = "Maximum output powerpack with tuned torsion-bar damping and instant throttle response."
        )
    )

    val fcsUpgrades: List<OpticsFcsUpgrade> = listOf(
        OpticsFcsUpgrade(
            id = "stock_fcs",
            name = "Digital Ballistic Computer",
            cost = 0,
            reloadReductionSec = 0f,
            hasFlirThermal = true,
            dispersionReduction = 0f,
            description = "Standard stabilized day/night optics with laser rangefinder and FLIR thermal sight."
        ),
        OpticsFcsUpgrade(
            id = "hunter_killer",
            name = "CITV Hunter-Killer Suite",
            cost = 750,
            reloadReductionSec = 0.55f,
            hasFlirThermal = true,
            dispersionReduction = 0.35f,
            description = "Independent commander thermal viewer and rapid target handoff reducing reload cycle."
        ),
        OpticsFcsUpgrade(
            id = "gen3_stabilizer",
            name = "Gen-3 Dual-Axis Gyro & Autoload",
            cost = 1550,
            reloadReductionSec = 1.1f,
            hasFlirThermal = true,
            dispersionReduction = 0.65f,
            description = "Precision gun stabilizer and accelerated breech cycle for pinpoint fire on the move."
        )
    )

    val tanks: List<TankSpec> = listOf(
        TankSpec(
            id = "m1a2_abrams",
            name = "M1A2 SEP v3 Abrams",
            nation = "USA",
            roleTag = "HEAVY ASSAULT MBT",
            archetype = TankArchetype.ABRAMS,
            gunLabel = "120mm L/44 M256 Smoothbore",
            unlockCost = 0,
            unlockedByDefault = true,
            baseHp = 1650,
            frontArmorMm = 740,
            sideArmorMm = 320,
            rearArmorMm = 140,
            topSpeedKph = 67f,
            hullTurnDegPerSec = 42f,
            turretTurnDegPerSec = 48f,
            reloadSec = 5.4f,
            penMultiplier = 1.04f,
            weightTons = 66.8f,
            hullLength = 7.9f,
            hullWidth = 3.66f,
            barrelLength = 5.3f,
            summary = "Gas-turbine powerhouse combining heavy Chobham-composite cheeks, rapid turret slew, and high-velocity M829A4 DU penetrators.",
            armorUpgrades = listOf(
                SpecializedArmorUpgrade(
                    id = "abrams_stock",
                    name = "Standard Composite Hull",
                    shortTag = "STOCK",
                    description = "Factory Burlington-derived composite turret cheeks and blowout ammo panels.",
                    cost = 0,
                    frontArmorBonusMm = 0,
                    sideArmorBonusMm = 0,
                    rearArmorBonusMm = 0,
                    hpBonus = 0
                ),
                SpecializedArmorUpgrade(
                    id = "abrams_du_gen3",
                    name = "NGAP Gen-3 DU Cheek Inserts",
                    shortTag = "DU GEN-3",
                    description = "Next-Generation Armor Package with heavy Depleted Uranium turret inserts for extreme frontal kinetic resistance.",
                    cost = 900,
                    frontArmorBonusMm = 155,
                    sideArmorBonusMm = 45,
                    rearArmorBonusMm = 15,
                    hpBonus = 240,
                    speedPenaltyKph = 2f
                ),
                SpecializedArmorUpgrade(
                    id = "abrams_tusk2",
                    name = "TUSK II ARAT-2 Reactive Kit",
                    shortTag = "TUSK II ERA",
                    description = "Urban survival kit adding curved ARAT-2 reactive armor tiles along hull flanks and rear engine slat cage.",
                    cost = 1350,
                    frontArmorBonusMm = 110,
                    sideArmorBonusMm = 150,
                    rearArmorBonusMm = 85,
                    hpBonus = 340,
                    speedPenaltyKph = 3f,
                    hasEraBlocks = true,
                    hasSlatCage = true
                ),
                SpecializedArmorUpgrade(
                    id = "abrams_trophy",
                    name = "Trophy HV Hard-Kill APS + TUSK",
                    shortTag = "TROPHY APS",
                    description = "Radar-guided hard-kill Active Protection System mounted on turret cheeks that intercepts incoming shells every 8s.",
                    cost = 2100,
                    frontArmorBonusMm = 135,
                    sideArmorBonusMm = 125,
                    rearArmorBonusMm = 70,
                    hpBonus = 380,
                    speedPenaltyKph = 2f,
                    hasEraBlocks = true,
                    hasSlatCage = true,
                    hasApsSystem = true,
                    apsCooldownSec = 8.0f
                )
            )
        ),
        TankSpec(
            id = "leopard_2a7v",
            name = "Leopard 2A7V",
            nation = "GERMANY",
            roleTag = "PRECISION SPEARHEAD",
            archetype = TankArchetype.LEOPARD2,
            gunLabel = "120mm L/55A1 High-Pressure",
            unlockCost = 0,
            unlockedByDefault = true,
            baseHp = 1600,
            frontArmorMm = 760,
            sideArmorMm = 300,
            rearArmorMm = 135,
            topSpeedKph = 68f,
            hullTurnDegPerSec = 44f,
            turretTurnDegPerSec = 50f,
            reloadSec = 5.2f,
            penMultiplier = 1.12f,
            weightTons = 66.5f,
            hullLength = 7.7f,
            hullWidth = 3.76f,
            barrelLength = 6.4f,
            summary = "Extended L/55A1 smoothbore delivers unmatched DM73 kinetic penetration paired with iconic sloped arrowhead turret armor.",
            armorUpgrades = listOf(
                SpecializedArmorUpgrade(
                    id = "leo_stock",
                    name = "Standard Arrowhead Armor",
                    shortTag = "STOCK",
                    description = "Baseline spaced composite turret wedges and armored front glacis.",
                    cost = 0,
                    frontArmorBonusMm = 0,
                    sideArmorBonusMm = 0,
                    rearArmorBonusMm = 0,
                    hpBonus = 0,
                    wedgeBonusSlopeDeg = 5f
                ),
                SpecializedArmorUpgrade(
                    id = "leo_mexas",
                    name = "MEXAS-H Composite Wedge Kit",
                    shortTag = "MEXAS-H",
                    description = "Reinforced modular arrowhead turret cheeks increasing oblique ricochet angle and kinetic deflection.",
                    cost = 950,
                    frontArmorBonusMm = 170,
                    sideArmorBonusMm = 55,
                    rearArmorBonusMm = 20,
                    hpBonus = 230,
                    wedgeBonusSlopeDeg = 12f
                ),
                SpecializedArmorUpgrade(
                    id = "leo_amap",
                    name = "AMAP-B Ceramic Hull Skirts",
                    shortTag = "AMAP-B",
                    description = "Advanced Modular Armor Protection ceramic side blocks and belly blast plate for urban survivability.",
                    cost = 1400,
                    frontArmorBonusMm = 125,
                    sideArmorBonusMm = 145,
                    rearArmorBonusMm = 75,
                    hpBonus = 330,
                    speedPenaltyKph = 2f,
                    hasEraBlocks = true,
                    hasSlatCage = true,
                    wedgeBonusSlopeDeg = 9f
                ),
                SpecializedArmorUpgrade(
                    id = "leo_eurotrophy",
                    name = "EuroTrophy Active Defense Suite",
                    shortTag = "EUROTROPHY",
                    description = "Full 2A8-spec hard-kill EuroTrophy intercept radar integrated with reinforced composite side modules.",
                    cost = 2200,
                    frontArmorBonusMm = 150,
                    sideArmorBonusMm = 125,
                    rearArmorBonusMm = 65,
                    hpBonus = 370,
                    hasEraBlocks = true,
                    hasApsSystem = true,
                    apsCooldownSec = 7.5f,
                    wedgeBonusSlopeDeg = 11f
                )
            )
        ),
        TankSpec(
            id = "t90m_proryv",
            name = "T-90M Proryv (M-90)",
            nation = "RUSSIA",
            roleTag = "LOW-PROFILE BRAWLER",
            archetype = TankArchetype.T90M,
            gunLabel = "125mm 2A46M-5 Autoloader",
            unlockCost = 0,
            unlockedByDefault = true,
            baseHp = 1520,
            frontArmorMm = 735,
            sideArmorMm = 330,
            rearArmorMm = 150,
            topSpeedKph = 65f,
            hullTurnDegPerSec = 46f,
            turretTurnDegPerSec = 44f,
            reloadSec = 5.6f,
            penMultiplier = 1.07f,
            weightTons = 48.0f,
            hullLength = 6.9f,
            hullWidth = 3.45f,
            barrelLength = 5.8f,
            summary = "Compact welded-turret Russian M-90 main battle tank armed with a heavy 125mm gun, high-explosive punch, and dense Relikt ERA coverage.",
            armorUpgrades = listOf(
                SpecializedArmorUpgrade(
                    id = "t90_stock",
                    name = "Kontakt-5 Baseline ERA",
                    shortTag = "KONTAKT-5",
                    description = "Integrated Kontakt-5 explosive reactive armor bricks across upper glacis and turret brow.",
                    cost = 0,
                    frontArmorBonusMm = 0,
                    sideArmorBonusMm = 0,
                    rearArmorBonusMm = 0,
                    hpBonus = 0,
                    hasEraBlocks = true
                ),
                SpecializedArmorUpgrade(
                    id = "t90_relikt",
                    name = "Relikt Dual-Layer Modular ERA",
                    shortTag = "RELIKT ERA",
                    description = "Next-gen Relikt reactive panels engineered to shear incoming APFSDS darts and nullify tandem HEAT warheads.",
                    cost = 950,
                    frontArmorBonusMm = 165,
                    sideArmorBonusMm = 130,
                    rearArmorBonusMm = 50,
                    hpBonus = 280,
                    hasEraBlocks = true,
                    hasSlatCage = true
                ),
                SpecializedArmorUpgrade(
                    id = "t90_nakidka",
                    name = "Nakidka Thermal Cloak + Relikt",
                    shortTag = "NAKIDKA",
                    description = "Radar- and infrared-absorbing camouflage cladding reducing enemy AI target acquisition accuracy and lock range.",
                    cost = 1450,
                    frontArmorBonusMm = 140,
                    sideArmorBonusMm = 115,
                    rearArmorBonusMm = 60,
                    hpBonus = 290,
                    hasEraBlocks = true,
                    hasSlatCage = true,
                    stealthFactor = 0.32f
                ),
                SpecializedArmorUpgrade(
                    id = "t90_arena_m",
                    name = "Arena-M Hard-Kill APS + Cage",
                    shortTag = "ARENA-M APS",
                    description = "360-degree Doppler radar countermeasure pods paired with Relikt hull bags and turret bustle slat nets.",
                    cost = 2150,
                    frontArmorBonusMm = 155,
                    sideArmorBonusMm = 140,
                    rearArmorBonusMm = 90,
                    hpBonus = 360,
                    hasEraBlocks = true,
                    hasSlatCage = true,
                    hasApsSystem = true,
                    apsCooldownSec = 7.8f
                )
            )
        ),
        TankSpec(
            id = "challenger_3",
            name = "Challenger 3",
            nation = "UK",
            roleTag = "ARMORED FORTRESS",
            archetype = TankArchetype.CHALLENGER3,
            gunLabel = "120mm L/55A1 Smoothbore",
            unlockCost = 2400,
            unlockedByDefault = false,
            baseHp = 1820,
            frontArmorMm = 810,
            sideArmorMm = 360,
            rearArmorMm = 165,
            topSpeedKph = 60f,
            hullTurnDegPerSec = 38f,
            turretTurnDegPerSec = 45f,
            reloadSec = 5.3f,
            penMultiplier = 1.10f,
            weightTons = 66.0f,
            hullLength = 8.1f,
            hullWidth = 3.55f,
            barrelLength = 6.3f,
            summary = "Digitized British fortress MBT featuring next-gen Epsom & Farnham modular armor and Rheinmetall L/55A1 firepower.",
            armorUpgrades = listOf(
                SpecializedArmorUpgrade(
                    id = "ch3_stock",
                    name = "Farnham Composite Base",
                    shortTag = "FARNHAM",
                    description = "Classified British composite turret architecture designed to shrug off direct frontal engagements.",
                    cost = 0,
                    frontArmorBonusMm = 0,
                    sideArmorBonusMm = 0,
                    rearArmorBonusMm = 0,
                    hpBonus = 0
                ),
                SpecializedArmorUpgrade(
                    id = "ch3_epsom",
                    name = "Epsom + Farnham Heavy Package",
                    shortTag = "EPSOM MAX",
                    description = "Layered modular composite inserts pushing frontal RHAe past 980mm equivalent protection.",
                    cost = 1100,
                    frontArmorBonusMm = 185,
                    sideArmorBonusMm = 95,
                    rearArmorBonusMm = 40,
                    hpBonus = 320,
                    speedPenaltyKph = 2f
                ),
                SpecializedArmorUpgrade(
                    id = "ch3_theatre",
                    name = "Theatre Entry Dorchester 2F",
                    shortTag = "TES 2F",
                    description = "Heavy lower-glacis ERA block, full-length Dorchester side slabs, and rear bar armor.",
                    cost = 1600,
                    frontArmorBonusMm = 155,
                    sideArmorBonusMm = 175,
                    rearArmorBonusMm = 95,
                    hpBonus = 420,
                    speedPenaltyKph = 3f,
                    hasEraBlocks = true,
                    hasSlatCage = true
                ),
                SpecializedArmorUpgrade(
                    id = "ch3_trophy_mv",
                    name = "Trophy MV Active Defense",
                    shortTag = "TROPHY MV",
                    description = "British Trophy Medium-Variant APS integrated into the Challenger 3 turret flanks.",
                    cost = 2300,
                    frontArmorBonusMm = 170,
                    sideArmorBonusMm = 145,
                    rearArmorBonusMm = 80,
                    hpBonus = 450,
                    hasEraBlocks = true,
                    hasSlatCage = true,
                    hasApsSystem = true,
                    apsCooldownSec = 7.2f
                )
            )
        ),
        TankSpec(
            id = "k2_panther",
            name = "K2 Black Panther",
            nation = "SOUTH KOREA",
            roleTag = "HIGH-MOBILITY HUNTER",
            archetype = TankArchetype.K2_PANTHER,
            gunLabel = "120mm CN08 L/55 Autoloader",
            unlockCost = 2900,
            unlockedByDefault = false,
            baseHp = 1580,
            frontArmorMm = 745,
            sideArmorMm = 310,
            rearArmorMm = 140,
            topSpeedKph = 72f,
            hullTurnDegPerSec = 52f,
            turretTurnDegPerSec = 54f,
            reloadSec = 4.5f,
            penMultiplier = 1.11f,
            weightTons = 55.0f,
            hullLength = 7.5f,
            hullWidth = 3.60f,
            barrelLength = 6.2f,
            summary = "Agile alpine predator with hydropneumatic in-arm suspension, rapid 4.5s bustle autoloader, and indigenous KAPS defense.",
            armorUpgrades = listOf(
                SpecializedArmorUpgrade(
                    id = "k2_stock",
                    name = "KSAP Modular Composite",
                    shortTag = "KSAP",
                    description = "Korean Special Armor Plate composite modules tuned for low weight and steep ricochet geometry.",
                    cost = 0,
                    frontArmorBonusMm = 0,
                    sideArmorBonusMm = 0,
                    rearArmorBonusMm = 0,
                    hpBonus = 0,
                    wedgeBonusSlopeDeg = 6f
                ),
                SpecializedArmorUpgrade(
                    id = "k2_nera",
                    name = "KSAP + Side ERA/NERA Array",
                    shortTag = "NERA ERA",
                    description = "Adds non-energetic reactive armor cassettes along turret flanks and hull sponsons.",
                    cost = 1050,
                    frontArmorBonusMm = 145,
                    sideArmorBonusMm = 135,
                    rearArmorBonusMm = 55,
                    hpBonus = 280,
                    hasEraBlocks = true,
                    wedgeBonusSlopeDeg = 9f
                ),
                SpecializedArmorUpgrade(
                    id = "k2_isu",
                    name = "ISU Combat Suspension + Slat",
                    shortTag = "ISU BOOST",
                    description = "Tuned In-Arm Hydropneumatic Suspension enhancing slope agility and flank bar protection.",
                    cost = 1500,
                    frontArmorBonusMm = 120,
                    sideArmorBonusMm = 110,
                    rearArmorBonusMm = 70,
                    hpBonus = 310,
                    speedPenaltyKph = -5f, // Actually boosts speed by +5 kph!
                    hasSlatCage = true,
                    wedgeBonusSlopeDeg = 8f
                ),
                SpecializedArmorUpgrade(
                    id = "k2_kaps",
                    name = "KAPS Hard-Kill Active Suite",
                    shortTag = "KAPS APS",
                    description = "Fast-cycling Korean Active Protection System countering incoming projectiles every 6.8 seconds.",
                    cost = 2400,
                    frontArmorBonusMm = 150,
                    sideArmorBonusMm = 130,
                    rearArmorBonusMm = 75,
                    hpBonus = 360,
                    hasEraBlocks = true,
                    hasApsSystem = true,
                    apsCooldownSec = 6.8f,
                    wedgeBonusSlopeDeg = 10f
                )
            )
        ),
        TankSpec(
            id = "type_10",
            name = "Type 10 Hitomaru",
            nation = "JAPAN",
            roleTag = "RAPID AUTOLOADER",
            archetype = TankArchetype.TYPE10,
            gunLabel = "120mm JSW L/44 Rapid Auto",
            unlockCost = 3400,
            unlockedByDefault = false,
            baseHp = 1480,
            frontArmorMm = 710,
            sideArmorMm = 290,
            rearArmorMm = 135,
            topSpeedKph = 75f,
            hullTurnDegPerSec = 56f,
            turretTurnDegPerSec = 58f,
            reloadSec = 4.0f,
            penMultiplier = 1.09f,
            weightTons = 44.0f,
            hullLength = 7.1f,
            hullWidth = 3.24f,
            barrelLength = 5.4f,
            summary = "Ultra-agile 44-ton CVT transmission MBT firing every 4.0 seconds with nano-crystal modular ceramic armor.",
            armorUpgrades = listOf(
                SpecializedArmorUpgrade(
                    id = "t10_stock",
                    name = "Light Modular Composite",
                    shortTag = "LIGHT MOD",
                    description = "Rapid-deployment composite layout maximizing CVT acceleration and reverse agility.",
                    cost = 0,
                    frontArmorBonusMm = 0,
                    sideArmorBonusMm = 0,
                    rearArmorBonusMm = 0,
                    hpBonus = 0,
                    wedgeBonusSlopeDeg = 8f
                ),
                SpecializedArmorUpgrade(
                    id = "t10_nanocrystal",
                    name = "Nano-Crystal Heavy Steel Plates",
                    shortTag = "NANO-STEEL",
                    description = "High-hardness triple-layered nano-crystal steel add-on modules with zero mobility penalty.",
                    cost = 1150,
                    frontArmorBonusMm = 160,
                    sideArmorBonusMm = 90,
                    rearArmorBonusMm = 45,
                    hpBonus = 260,
                    wedgeBonusSlopeDeg = 12f
                ),
                SpecializedArmorUpgrade(
                    id = "t10_ceramic_full",
                    name = "Full Ceramic Side Skirt Kit",
                    shortTag = "CERAMIC KIT",
                    description = "Heavy combat-weight ceramic modules shielding turret cheeks and side tracks.",
                    cost = 1650,
                    frontArmorBonusMm = 145,
                    sideArmorBonusMm = 155,
                    rearArmorBonusMm = 75,
                    hpBonus = 340,
                    hasEraBlocks = true,
                    hasSlatCage = true,
                    wedgeBonusSlopeDeg = 10f
                ),
                SpecializedArmorUpgrade(
                    id = "t10_c4i_defense",
                    name = "C4I Laser Counter + APS",
                    shortTag = "C4I APS",
                    description = "Networked laser warning sensors, signature damping, and hard-kill projectile defense.",
                    cost = 2500,
                    frontArmorBonusMm = 150,
                    sideArmorBonusMm = 130,
                    rearArmorBonusMm = 70,
                    hpBonus = 360,
                    hasEraBlocks = true,
                    hasApsSystem = true,
                    apsCooldownSec = 7.0f,
                    stealthFactor = 0.25f,
                    wedgeBonusSlopeDeg = 11f
                )
            )
        )
    )

    fun getTank(id: String): TankSpec = tanks.firstOrNull { it.id == id } ?: tanks.first()
    fun getCamo(id: String): CamoLivery = camos.firstOrNull { it.id == id } ?: camos.first()
    fun getPowerpack(id: String): PowerpackUpgrade = powerpacks.firstOrNull { it.id == id } ?: powerpacks.first()
    fun getFcs(id: String): OpticsFcsUpgrade = fcsUpgrades.firstOrNull { it.id == id } ?: fcsUpgrades.first()
    fun getArmor(tankId: String, armorId: String): SpecializedArmorUpgrade {
        val tank = getTank(tankId)
        return tank.armorUpgrades.firstOrNull { it.id == armorId } ?: tank.armorUpgrades.first()
    }

    fun computeEffectiveStats(
        tankId: String,
        armorId: String,
        camoId: String,
        powerpackId: String,
        fcsId: String,
        apfsdsCount: Int,
        heatCount: Int,
        heCount: Int
    ): EffectiveTankStats {
        val spec = getTank(tankId)
        val armor = getArmor(tankId, armorId)
        val camo = getCamo(camoId)
        val pp = getPowerpack(powerpackId)
        val fcs = getFcs(fcsId)
        return EffectiveTankStats(
            spec = spec,
            armor = armor,
            camo = camo,
            powerpack = pp,
            fcs = fcs,
            maxHp = spec.baseHp + armor.hpBonus,
            frontArmorMm = spec.frontArmorMm + armor.frontArmorBonusMm,
            sideArmorMm = spec.sideArmorMm + armor.sideArmorBonusMm,
            rearArmorMm = spec.rearArmorMm + armor.rearArmorBonusMm,
            topSpeedKph = (spec.topSpeedKph + pp.speedBonusKph - armor.speedPenaltyKph).coerceAtLeast(45f),
            hullTurnDegPerSec = spec.hullTurnDegPerSec + pp.turnRateBonus,
            reloadSec = (spec.reloadSec - fcs.reloadReductionSec).coerceAtLeast(2.8f),
            hasAps = armor.hasApsSystem,
            apsCooldownSec = armor.apsCooldownSec,
            hasFlir = fcs.hasFlirThermal,
            stealthFactor = armor.stealthFactor,
            wedgeBonusSlopeDeg = armor.wedgeBonusSlopeDeg,
            apfsdsCount = apfsdsCount,
            heatCount = heatCount,
            heCount = heCount
        )
    }
}
