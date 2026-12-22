package com.pixellaw.game

import kotlin.math.PI
import kotlin.random.Random

const val TILE_SIZE = 32f

data class GeneratedWorldData(
    val overworld: GameWorld,
    val mine: GameWorld,
    val npcs: MutableList<NpcEntity>,
    val vehicles: MutableList<VehicleEntity>,
    val cameras: MutableList<CctvCamera>,
    val traps: MutableList<TrapNode>,
    val chests: MutableList<ChestData>,
    val roadWaypoints: List<Pair<Float, Float>>,
    val policeDropX: Float,
    val policeDropY: Float,
    val mineEntryTx: Int,
    val mineEntryTy: Int,
    val mineExitTx: Int,
    val mineExitTy: Int,
    val playerSpawnX: Float,
    val playerSpawnY: Float
)

object WorldGen {
    fun generate(seed: Int = 2026): GeneratedWorldData {
        val rng = Random(seed)
        val ow = 84
        val oh = 64
        val owTiles = Array(oh) { y ->
            Array(ow) { x ->
                val t = if (rng.nextFloat() < 0.14f) TileType.GRASS_FLOWER else TileType.GRASS
                WorldTile(t)
            }
        }
        val overworld = GameWorld(MapLayer.OVERWORLD, ow, oh, owTiles)

        fun rectFill(w: GameWorld, x1: Int, y1: Int, x2: Int, y2: Int, t: TileType) {
            for (y in y1..y2) for (x in x1..x2) w.set(x, y, t)
        }
        fun rectBorder(w: GameWorld, x1: Int, y1: Int, x2: Int, y2: Int, t: TileType) {
            for (x in x1..x2) { w.set(x, y1, t); w.set(x, y2, t) }
            for (y in y1..y2) { w.set(x1, y, t); w.set(x2, y, t) }
        }

        // Border water/trees
        rectBorder(overworld, 0, 0, ow - 1, oh - 1, TileType.WATER)
        rectBorder(overworld, 1, 1, ow - 2, oh - 2, TileType.SAND)

        // Scenic pond
        rectFill(overworld, 34, 48, 40, 54, TileType.WATER)
        rectBorder(overworld, 33, 47, 41, 55, TileType.SAND)
        rectFill(overworld, 34, 48, 40, 54, TileType.WATER)

        // ===== ROAD LOOP (Town + Highway to Raider Border) =====
        // Horizontal main roads
        rectFill(overworld, 8, 22, 52, 24, TileType.ASPHALT)
        rectFill(overworld, 8, 23, 52, 23, TileType.ASPHALT_HLINE)
        rectFill(overworld, 8, 33, 52, 35, TileType.ASPHALT)
        rectFill(overworld, 8, 34, 52, 34, TileType.ASPHALT_HLINE)
        // Vertical connecting roads
        rectFill(overworld, 8, 22, 10, 35, TileType.ASPHALT)
        rectFill(overworld, 9, 23, 9, 34, TileType.ASPHALT_VLINE)
        rectFill(overworld, 22, 11, 24, 35, TileType.ASPHALT)
        rectFill(overworld, 23, 12, 23, 34, TileType.ASPHALT_VLINE)
        rectFill(overworld, 50, 12, 52, 46, TileType.ASPHALT)
        rectFill(overworld, 51, 13, 51, 45, TileType.ASPHALT_VLINE)
        // Road east to Raider Stronghold entrance
        rectFill(overworld, 52, 22, 59, 24, TileType.ASPHALT)
        rectFill(overworld, 52, 23, 58, 23, TileType.ASPHALT_HLINE)

        // ===== POLICE STATION (Top-Left Town) =====
        rectFill(overworld, 8, 12, 20, 20, TileType.POLICE_FLOOR)
        rectBorder(overworld, 8, 12, 20, 20, TileType.POLICE_WALL)
        // Garage/entrance facing road
        rectFill(overworld, 12, 20, 16, 21, TileType.PARKING)
        overworld.set(18, 14, TileType.DVR_BOX) // Local CCTV DVR inside precinct!
        val policeDropX = 14f * TILE_SIZE + TILE_SIZE / 2f
        val policeDropY = 20.5f * TILE_SIZE

        // ===== TOWN PARKING LOT (VoltX EV + Parked Cars!) =====
        rectFill(overworld, 26, 12, 41, 20, TileType.ASPHALT)
        for (px in listOf(28, 31, 34, 37)) {
            rectFill(overworld, px, 13, px + 1, 16, TileType.PARKING)
        }
        overworld.set(40, 13, TileType.DVR_BOX) // Parking lot local DVR box

        // ===== MARKET & SHOP PLAZA (Middle Town) =====
        rectFill(overworld, 26, 26, 40, 31, TileType.PATH)
        rectFill(overworld, 42, 26, 48, 31, TileType.WOOD_FLOOR)
        rectBorder(overworld, 42, 26, 48, 31, TileType.BRICK_WALL)
        overworld.set(45, 31, TileType.DOOR)
        overworld.set(44, 28, TileType.SHOP_COUNTER)
        overworld.set(46, 27, TileType.OUTFIT_RACK) // Swap outfit to clear Clothes Heat!
        overworld.set(43, 27, TileType.WORKBENCH)   // Weapon Forge access point!
        overworld.set(47, 27, TileType.DVR_BOX)

        // ===== PLAYER STARTER KINGDOM PLOT (South-West) =====
        rectFill(overworld, 6, 38, 22, 52, TileType.GRASS)
        rectBorder(overworld, 6, 38, 22, 52, TileType.FENCE)
        rectFill(overworld, 13, 38, 15, 38, TileType.PATH) // Gate to road
        rectFill(overworld, 13, 36, 15, 38, TileType.PATH)
        // Starter cabin
        rectFill(overworld, 8, 40, 15, 45, TileType.WOOD_FLOOR)
        rectBorder(overworld, 8, 40, 15, 45, TileType.WOOD_WALL)
        overworld.set(11, 45, TileType.DOOR)
        overworld.set(12, 45, TileType.DOOR)
        overworld.set(9, 41, TileType.CHEST)
        overworld.set(10, 41, TileType.WORKBENCH)
        overworld.set(14, 41, TileType.OUTFIT_RACK)
        overworld.set(11, 42, TileType.TORCH)
        // Starter farm plot
        rectFill(overworld, 17, 42, 20, 46, TileType.FARMLAND)
        overworld.set(17, 42, TileType.CROP_RIPE)
        overworld.set(18, 42, TileType.CROP_RIPE)
        overworld.set(19, 43, TileType.CROP_GROWING)
        overworld.set(20, 43, TileType.CROP_GROWING)
        // Kingdom Flag
        overworld.set(17, 39, TileType.KINGDOM_BANNER)
        overworld.set(13, 39, TileType.TORCH)

        // ===== FOREST & MINE ENTRANCE (Center-South) =====
        for (i in 0 until 75) {
            val tx = rng.nextInt(25, 55)
            val ty = rng.nextInt(37, 58)
            if (overworld.get(tx, ty) == TileType.GRASS || overworld.get(tx, ty) == TileType.GRASS_FLOWER) {
                if (tx !in 44..49 || ty !in 42..47) {
                    overworld.set(tx, ty, TileType.TREE)
                }
            }
        }
        for (i in 0 until 20) {
            val tx = rng.nextInt(25, 55)
            val ty = rng.nextInt(37, 58)
            if (overworld.get(tx, ty) == TileType.GRASS) {
                overworld.set(tx, ty, if (rng.nextFloat() < 0.35f) TileType.IRON_ORE else TileType.ROCK)
            }
        }
        // Clear Mine Entrance plaza
        val mineEntryTx = 46
        val mineEntryTy = 44
        rectFill(overworld, 44, 42, 48, 46, TileType.STONE_FLOOR)
        overworld.set(mineEntryTx, mineEntryTy, TileType.MINE_ENTRANCE)
        overworld.set(45, 43, TileType.TORCH)
        overworld.set(47, 43, TileType.TORCH)

        // ===== RAIDER / TERRORIST KINGDOM STRONGHOLD (East) =====
        rectFill(overworld, 59, 8, 79, 36, TileType.STONE_FLOOR)
        rectBorder(overworld, 59, 8, 79, 36, TileType.RAIDER_WALL)
        // Main gate + breachable back gap
        rectFill(overworld, 59, 22, 59, 24, TileType.STONE_FLOOR)
        // Interior partition rooms
        rectFill(overworld, 68, 8, 68, 18, TileType.RAIDER_WALL)
        overworld.set(68, 14, TileType.STONE_FLOOR)
        rectFill(overworld, 68, 25, 68, 36, TileType.RAIDER_WALL)
        overworld.set(68, 30, TileType.STONE_FLOOR)
        // Raider Vault Chests (trapped!)
        overworld.set(76, 11, TileType.RAIDER_VAULT) // North Mafia Viper vault
        overworld.set(76, 33, TileType.RAIDER_VAULT) // South Capo Ironjaw vault
        overworld.set(73, 22, TileType.RAIDER_VAULT) // Center trapped decoy/loot vault
        overworld.set(62, 11, TileType.DVR_BOX)      // Stronghold alarm DVR
        overworld.set(61, 21, TileType.TORCH)
        overworld.set(61, 25, TileType.TORCH)

        // Spike traps inside Raider Stronghold
        val traps = mutableListOf<TrapNode>()
        var trapId = 1
        val spikeCoords = listOf(
            64 to 14, 65 to 14, 71 to 12, 74 to 12,
            71 to 22, 72 to 23, 71 to 32, 74 to 32, 64 to 30
        )
        for ((tx, ty) in spikeCoords) {
            overworld.set(tx, ty, TileType.SPIKE_TRAP)
            traps.add(TrapNode(trapId++, tx, ty, MapLayer.OVERWORLD, "spikes"))
        }

        // ===== ELDER DRAGON BOSS ARENA (South-East Wasteland) =====
        rectFill(overworld, 60, 42, 78, 58, TileType.SAND)
        rectFill(overworld, 63, 45, 75, 55, TileType.STONE_FLOOR)
        rectBorder(overworld, 63, 45, 75, 55, TileType.RAIDER_WALL)
        rectFill(overworld, 63, 49, 63, 51, TileType.STONE_FLOOR)
        overworld.set(69, 50, TileType.BOSS_ALTAR)
        overworld.set(65, 47, TileType.TORCH)
        overworld.set(73, 47, TileType.TORCH)
        overworld.set(65, 53, TileType.TORCH)
        overworld.set(73, 53, TileType.TORCH)

        // ===== UNDERGROUND MINE FLOOR (36 x 36) =====
        val mw = 36
        val mh = 36
        val mTiles = Array(mh) { Array(mw) { WorldTile(TileType.MINE_FLOOR) } }
        val mine = GameWorld(MapLayer.MINE, mw, mh, mTiles)
        rectBorder(mine, 0, 0, mw - 1, mh - 1, TileType.STONE_WALL)
        val mineExitTx = 5
        val mineExitTy = 5
        for (y in 2 until mh - 2) {
            for (x in 2 until mw - 2) {
                val distFromStart = kotlin.math.hypot((x - mineExitTx).toDouble(), (y - mineExitTy).toDouble())
                if (distFromStart < 4.5) continue
                val r = rng.nextFloat()
                when {
                    r < 0.05f && distFromStart > 12 -> mine.set(x, y, TileType.LAVA)
                    r < 0.09f && distFromStart > 16 -> mine.set(x, y, TileType.TITANIUM_ORE)
                    r < 0.14f && distFromStart > 11 -> mine.set(x, y, TileType.DIAMOND_ORE)
                    r < 0.20f && distFromStart > 7 -> mine.set(x, y, TileType.GOLD_ORE)
                    r < 0.29f -> mine.set(x, y, TileType.IRON_ORE)
                    r < 0.37f -> mine.set(x, y, TileType.COAL_ORE)
                    r < 0.56f -> mine.set(x, y, TileType.ROCK)
                }
            }
        }
        mine.set(mineExitTx, mineExitTy, TileType.MINE_EXIT)
        mine.set(mineExitTx + 1, mineExitTy, TileType.TORCH)
        mine.set(30, 30, TileType.CHEST)
        mine.set(29, 30, TileType.TORCH)

        // ===== CHESTS =====
        val chests = mutableListOf(
            ChestData(
                tx = 9, ty = 41, layer = MapLayer.OVERWORLD, isVault = false,
                items = mutableMapOf(
                    ItemType.WOOD to 192L, // Classic anti-64 demo! 192 in ONE slot!
                    ItemType.STONE to 128L,
                    ItemType.AMMO to 120L,
                    ItemType.WIRE_CUTTERS to 2L,
                    ItemType.WINDOW_BREAKER to 1L,
                    ItemType.OUTFIT_PACK to 2L,
                    ItemType.BREAD to 12L
                )
            ),
            ChestData(
                tx = 76, ty = 11, layer = MapLayer.OVERWORLD, isVault = true, trapped = true,
                items = mutableMapOf(
                    ItemType.CASH to 900L,
                    ItemType.DIAMOND to 14L,
                    ItemType.WEAPON_PART to 8L,
                    ItemType.ENERGY_CORE to 2L,
                    ItemType.AMMO to 250L
                )
            ),
            ChestData(
                tx = 76, ty = 33, layer = MapLayer.OVERWORLD, isVault = true, trapped = true,
                items = mutableMapOf(
                    ItemType.CASH to 1200L,
                    ItemType.TITANIUM to 10L,
                    ItemType.WEAPON_PART to 12L,
                    ItemType.ENERGY_CORE to 3L,
                    ItemType.MEDKIT to 6L
                )
            ),
            ChestData(
                tx = 73, ty = 22, layer = MapLayer.OVERWORLD, isVault = true, trapped = true,
                items = mutableMapOf(
                    ItemType.CASH to 550L,
                    ItemType.GOLD to 24L,
                    ItemType.DIAMOND to 6L,
                    ItemType.MASK to 1L
                )
            ),
            ChestData(
                tx = 30, ty = 30, layer = MapLayer.MINE, isVault = false,
                items = mutableMapOf(
                    ItemType.DIAMOND to 10L,
                    ItemType.TITANIUM to 6L,
                    ItemType.ENERGY_CORE to 2L,
                    ItemType.MEDKIT to 4L
                )
            )
        )

        // ===== CCTV CAMERAS (Local DVR vs Cloud Dish!) =====
        var camId = 1
        val cameras = mutableListOf(
            // Police Station local CCTV (linked to DVR at 18,14)
            CctvCamera(camId++, 17.5f * TILE_SIZE, 20.5f * TILE_SIZE, MapLayer.OVERWORLD, isCloud = false, baseAngle = (PI / 2).toFloat(), dvrTx = 18, dvrTy = 14),
            // Parking Lot local CCTV (watches cars — linked to DVR at 40,13)
            CctvCamera(camId++, 39.5f * TILE_SIZE, 13.5f * TILE_SIZE, MapLayer.OVERWORLD, isCloud = false, baseAngle = (PI * 0.85).toFloat(), dvrTx = 40, dvrTy = 13),
            // Market Square CLOUD CCTV (cannot destroy! Watches Karen fairness too!)
            CctvCamera(camId++, 28.5f * TILE_SIZE, 25.5f * TILE_SIZE, MapLayer.OVERWORLD, isCloud = true, baseAngle = (PI * 0.45).toFloat(), sweepAmp = 0.85f),
            // Shop local CCTV (linked to DVR at 47,27)
            CctvCamera(camId++, 46.5f * TILE_SIZE, 30.5f * TILE_SIZE, MapLayer.OVERWORLD, isCloud = false, baseAngle = (PI * 0.6).toFloat(), dvrTx = 47, dvrTy = 27),
            // Raider Stronghold local CCTV (linked to DVR at 62,11)
            CctvCamera(camId++, 63.5f * TILE_SIZE, 20.5f * TILE_SIZE, MapLayer.OVERWORLD, isCloud = false, baseAngle = (PI * 0.4).toFloat(), rangePx = 160f, dvrTx = 62, dvrTy = 11)
        )

        // ===== VEHICLES (Parking Lot + NPC Traffic + Auto-Lock VoltX EV!) =====
        val roadWaypoints = listOf(
            9.5f * TILE_SIZE to 23.5f * TILE_SIZE,
            51.5f * TILE_SIZE to 23.5f * TILE_SIZE,
            51.5f * TILE_SIZE to 34.5f * TILE_SIZE,
            9.5f * TILE_SIZE to 34.5f * TILE_SIZE
        )
        var vid = 1
        val vehicles = mutableListOf(
            // Parked cars in Town Parking Lot
            VehicleEntity(vid++, VehicleKind.SEDAN, 29f * TILE_SIZE, 15f * TILE_SIZE, angle = (-PI / 2).toFloat(), ownerIsNpc = true),
            VehicleEntity(vid++, VehicleKind.PICKUP, 32f * TILE_SIZE, 15f * TILE_SIZE, angle = (-PI / 2).toFloat(), ownerIsNpc = true),
            VehicleEntity(vid++, VehicleKind.SPORTS, 35f * TILE_SIZE, 15f * TILE_SIZE, angle = (-PI / 2).toFloat(), ownerIsNpc = true),
            // THE INFAMOUS VOLTX EV TRAP CAR!!
            VehicleEntity(vid++, VehicleKind.VOLTX_EV, 38f * TILE_SIZE, 15f * TILE_SIZE, angle = (-PI / 2).toFloat(), ownerIsNpc = true),
            // Police cruiser outside precinct
            VehicleEntity(vid++, VehicleKind.POLICE, 11f * TILE_SIZE, 21.5f * TILE_SIZE, angle = 0f, ownerIsNpc = true),
            // Free starter street bike near player's kingdom gate!
            VehicleEntity(vid++, VehicleKind.BIKE, 16f * TILE_SIZE, 36.5f * TILE_SIZE, angle = 0f, ownerIsNpc = false, hasSpareOutfit = false),
            // Moving NPC traffic cars driving the loop!
            VehicleEntity(vid++, VehicleKind.SEDAN, 26f * TILE_SIZE, 23.5f * TILE_SIZE, angle = 0f, isNpcTraffic = true, waypointIndex = 1, colorOverride = 0xFF10B981.toInt()),
            VehicleEntity(vid++, VehicleKind.PICKUP, 34f * TILE_SIZE, 34.5f * TILE_SIZE, angle = PI.toFloat(), isNpcTraffic = true, waypointIndex = 3, colorOverride = 0xFF8B5CF6.toInt())
        )

        // ===== NPCs, KAREN, GUARDIANS, RAIDERS, MAFIA BOSSES & DRAGON =====
        var nid = 1
        val npcs = mutableListOf(
            // Villagers & Farmers
            NpcEntity(nid++, NpcRole.FARMER, 18.5f * TILE_SIZE, 44.5f * TILE_SIZE),
            NpcEntity(nid++, NpcRole.VILLAGER, 27f * TILE_SIZE, 28f * TILE_SIZE),
            NpcEntity(nid++, NpcRole.VILLAGER, 32f * TILE_SIZE, 29f * TILE_SIZE),
            NpcEntity(nid++, NpcRole.VILLAGER, 36f * TILE_SIZE, 27f * TILE_SIZE),
            NpcEntity(nid++, NpcRole.SHOPKEEPER, 44.5f * TILE_SIZE, 27.3f * TILE_SIZE),

            // TWO hilarious KAREN NPCs (easy to defeat, CCTV tags them as Aggressor -> 0 stars!)
            NpcEntity(nid++, NpcRole.KAREN, 29f * TILE_SIZE, 27f * TILE_SIZE, bubbleText = "Manager NOW!", bubbleTimer = 3f, bubbleColor = 0xFFF472B6.toInt()),
            NpcEntity(nid++, NpcRole.KAREN, 36f * TILE_SIZE, 18f * TILE_SIZE, bubbleText = "Hey! My spot!", bubbleTimer = 3f, bubbleColor = 0xFFF472B6.toInt()),

            // Guardians (Upgraded Iron Golem + Police Hybrid)
            NpcEntity(
                nid++, NpcRole.GUARDIAN_PATROL, 15f * TILE_SIZE, 22.5f * TILE_SIZE,
                patrolPoints = listOf(13f * TILE_SIZE to 22.5f * TILE_SIZE, 25f * TILE_SIZE to 25.5f * TILE_SIZE, 33f * TILE_SIZE to 25.5f * TILE_SIZE)
            ),
            NpcEntity(
                nid++, NpcRole.GUARDIAN_HEAVY, 14f * TILE_SIZE, 17f * TILE_SIZE,
                patrolPoints = listOf(12f * TILE_SIZE to 17f * TILE_SIZE, 17f * TILE_SIZE to 17f * TILE_SIZE)
            ),
            NpcEntity(
                nid++, NpcRole.GUARDIAN_PATROL, 17f * TILE_SIZE, 39.5f * TILE_SIZE,
                patrolPoints = listOf(15f * TILE_SIZE to 39.5f * TILE_SIZE, 20f * TILE_SIZE to 39.5f * TILE_SIZE)
            ),

            // Animals in Forest / Pasture
            NpcEntity(nid++, NpcRole.COW, 28f * TILE_SIZE, 42f * TILE_SIZE),
            NpcEntity(nid++, NpcRole.COW, 30f * TILE_SIZE, 45f * TILE_SIZE),
            NpcEntity(nid++, NpcRole.CHICKEN, 26f * TILE_SIZE, 46f * TILE_SIZE),
            NpcEntity(nid++, NpcRole.CHICKEN, 32f * TILE_SIZE, 41f * TILE_SIZE),

            // Raider Kingdom Patrols & RPG Minions
            NpcEntity(
                nid++, NpcRole.RAIDER, 63f * TILE_SIZE, 23f * TILE_SIZE,
                patrolPoints = listOf(62f * TILE_SIZE to 18f * TILE_SIZE, 62f * TILE_SIZE to 28f * TILE_SIZE)
            ),
            NpcEntity(
                nid++, NpcRole.RAIDER, 66f * TILE_SIZE, 15f * TILE_SIZE,
                patrolPoints = listOf(62f * TILE_SIZE to 14f * TILE_SIZE, 66f * TILE_SIZE to 20f * TILE_SIZE)
            ),
            NpcEntity(
                nid++, NpcRole.RAIDER_RPG, 72f * TILE_SIZE, 20f * TILE_SIZE,
                patrolPoints = listOf(70f * TILE_SIZE to 18f * TILE_SIZE, 75f * TILE_SIZE to 24f * TILE_SIZE)
            ),
            NpcEntity(
                nid++, NpcRole.RAIDER, 66f * TILE_SIZE, 31f * TILE_SIZE,
                patrolPoints = listOf(62f * TILE_SIZE to 29f * TILE_SIZE, 66f * TILE_SIZE to 33f * TILE_SIZE)
            ),

            // 2 DANGEROUS MAFIA BOSSES!
            NpcEntity(nid++, NpcRole.BOSS_DON_VIPER, 74f * TILE_SIZE, 13f * TILE_SIZE, bubbleText = "Viper rules here.", bubbleTimer = 4f, bubbleColor = 0xFFC084FC.toInt()),
            NpcEntity(nid++, NpcRole.BOSS_CAPO_IRONJAW, 74f * TILE_SIZE, 31f * TILE_SIZE, bubbleText = "IRONJAW SMASH!", bubbleTimer = 4f, bubbleColor = 0xFFFB7185.toInt()),

            // PIXEL ELDER DRAGON (Boss Arena)
            NpcEntity(nid++, NpcRole.ELDER_DRAGON, 70f * TILE_SIZE, 50f * TILE_SIZE, bubbleText = "ELDER DRAGON", bubbleTimer = 5f, bubbleColor = 0xFFE879F9.toInt()),

            // Zombies inside the Underground Mine!
            NpcEntity(nid++, NpcRole.ZOMBIE, 14f * TILE_SIZE, 14f * TILE_SIZE, layer = MapLayer.MINE),
            NpcEntity(nid++, NpcRole.ZOMBIE, 22f * TILE_SIZE, 18f * TILE_SIZE, layer = MapLayer.MINE),
            NpcEntity(nid++, NpcRole.ZOMBIE, 26f * TILE_SIZE, 26f * TILE_SIZE, layer = MapLayer.MINE),
            NpcEntity(nid++, NpcRole.ZOMBIE, 18f * TILE_SIZE, 28f * TILE_SIZE, layer = MapLayer.MINE)
        )

        return GeneratedWorldData(
            overworld = overworld,
            mine = mine,
            npcs = npcs,
            vehicles = vehicles,
            cameras = cameras,
            traps = traps,
            chests = chests,
            roadWaypoints = roadWaypoints,
            policeDropX = policeDropX,
            policeDropY = policeDropY,
            mineEntryTx = mineEntryTx,
            mineEntryTy = mineEntryTy,
            mineExitTx = mineExitTx,
            mineExitTy = mineExitTy,
            playerSpawnX = 14f * TILE_SIZE,
            playerSpawnY = 47f * TILE_SIZE
        )
    }
}
