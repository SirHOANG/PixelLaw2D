package com.pixellaw.game

enum class MapLayer {
    OVERWORLD,
    MINE
}

enum class TileType(
    val solid: Boolean = false,
    val breakable: Boolean = false,
    val hp: Int = 30,
    val blocksSight: Boolean = false
) {
    GRASS(solid = false),
    GRASS_FLOWER(solid = false),
    PATH(solid = false),
    ASPHALT(solid = false),
    ASPHALT_HLINE(solid = false),
    ASPHALT_VLINE(solid = false),
    PARKING(solid = false),
    SAND(solid = false),
    WATER(solid = true, breakable = false),
    WOOD_FLOOR(solid = false),
    POLICE_FLOOR(solid = false),
    STONE_FLOOR(solid = false),
    MINE_FLOOR(solid = false),
    LAVA(solid = false),
    FARMLAND(solid = false),
    CROP_GROWING(solid = false),
    CROP_RIPE(solid = false, breakable = true, hp = 8),
    WOOD_WALL(solid = true, breakable = true, hp = 35, blocksSight = true),
    STONE_WALL(solid = true, breakable = true, hp = 60, blocksSight = true),
    BRICK_WALL(solid = true, breakable = true, hp = 70, blocksSight = true),
    RAIDER_WALL(solid = true, breakable = true, hp = 80, blocksSight = true),
    POLICE_WALL(solid = true, breakable = false, blocksSight = true),
    FENCE(solid = true, breakable = true, hp = 20, blocksSight = false),
    TREE(solid = true, breakable = true, hp = 30, blocksSight = true),
    ROCK(solid = true, breakable = true, hp = 38, blocksSight = true),
    COAL_ORE(solid = true, breakable = true, hp = 42, blocksSight = true),
    IRON_ORE(solid = true, breakable = true, hp = 52, blocksSight = true),
    GOLD_ORE(solid = true, breakable = true, hp = 62, blocksSight = true),
    DIAMOND_ORE(solid = true, breakable = true, hp = 80, blocksSight = true),
    TITANIUM_ORE(solid = true, breakable = true, hp = 100, blocksSight = true),
    CHEST(solid = true, breakable = true, hp = 35),
    RAIDER_VAULT(solid = true, breakable = false),
    DVR_BOX(solid = true, breakable = true, hp = 25),
    OUTFIT_RACK(solid = true, breakable = false),
    WORKBENCH(solid = true, breakable = false),
    TORCH(solid = false, breakable = true, hp = 10),
    KINGDOM_BANNER(solid = false, breakable = true, hp = 25),
    MINE_ENTRANCE(solid = false),
    MINE_EXIT(solid = false),
    BOSS_ALTAR(solid = false),
    SHOP_COUNTER(solid = true, breakable = false),
    DOOR(solid = false, breakable = true, hp = 25),
    SPIKE_TRAP(solid = false),
    FIRE_BLOCK(solid = false)
}

enum class ItemCategory { BLOCKS, RESOURCES, AMMO_PARTS, FOOD, SPECIAL }

enum class ItemType(
    val displayName: String,
    val category: ItemCategory,
    val placeTile: TileType? = null,
    val value: Int = 5
) {
    WOOD("Wood", ItemCategory.BLOCKS, value = 2),
    STONE("Stone", ItemCategory.BLOCKS, value = 3),
    WOOD_WALL("Wood Wall", ItemCategory.BLOCKS, TileType.WOOD_WALL, 6),
    STONE_WALL("Stone Wall", ItemCategory.BLOCKS, TileType.STONE_WALL, 10),
    FENCE("Fence", ItemCategory.BLOCKS, TileType.FENCE, 4),
    WOOD_FLOOR("Wood Floor", ItemCategory.BLOCKS, TileType.WOOD_FLOOR, 3),
    TORCH("Torch", ItemCategory.BLOCKS, TileType.TORCH, 5),
    CHEST("Chest", ItemCategory.BLOCKS, TileType.CHEST, 20),
    FARMLAND("Farm Soil", ItemCategory.BLOCKS, TileType.FARMLAND, 4),
    BANNER("Kingdom Flag", ItemCategory.BLOCKS, TileType.KINGDOM_BANNER, 100),

    COAL("Coal", ItemCategory.RESOURCES, value = 5),
    IRON("Iron", ItemCategory.RESOURCES, value = 12),
    GOLD("Gold", ItemCategory.RESOURCES, value = 25),
    DIAMOND("Diamond", ItemCategory.RESOURCES, value = 90),
    TITANIUM("Titanium", ItemCategory.RESOURCES, value = 140),
    ENERGY_CORE("Energy Core", ItemCategory.RESOURCES, value = 180),
    DRAGON_SCALE("Dragon Scale", ItemCategory.RESOURCES, value = 500),

    AMMO("Ammo", ItemCategory.AMMO_PARTS, value = 2),
    WEAPON_PART("Gun Part", ItemCategory.AMMO_PARTS, value = 30),
    WIRE_CUTTERS("Wire Cutters", ItemCategory.AMMO_PARTS, value = 40),
    WINDOW_BREAKER("Glass Hammer", ItemCategory.AMMO_PARTS, value = 55),
    MASK("Stealth Mask", ItemCategory.SPECIAL, value = 60),
    OUTFIT_PACK("Spare Outfit", ItemCategory.SPECIAL, value = 80),

    SEEDS("Crop Seeds", ItemCategory.FOOD, value = 4),
    WHEAT("Wheat", ItemCategory.FOOD, value = 8),
    BREAD("Bread", ItemCategory.FOOD, value = 18),
    MEDKIT("Medkit", ItemCategory.FOOD, value = 65),
    COUPON("Karen Coupon", ItemCategory.SPECIAL, value = 15),
    CASH("Cash", ItemCategory.SPECIAL, value = 1)
}

enum class WeaponKind(
    val displayName: String,
    val ranged: Boolean,
    val damage: Int,
    val rangePx: Float,
    val cooldown: Float,
    val pellets: Int = 1,
    val spreadDeg: Float = 0f,
    val noiseRadius: Float = 240f,
    val projectileSpeed: Float = 460f,
    val color: Int = 0xFFCBD5E1.toInt(),
    val isTool: Boolean = false
) {
    PICKAXE("Pickaxe", false, 18, 42f, 0.28f, noiseRadius = 40f, color = 0xFF38BDF8.toInt(), isTool = true),
    ENERGY_SWORD("Energy Sword", false, 36, 52f, 0.26f, noiseRadius = 55f, color = 0xFF22D3EE.toInt()),
    PISTOL("Pistol", true, 24, 300f, 0.26f, noiseRadius = 240f, projectileSpeed = 480f, color = 0xFF94A3B8.toInt()),
    SUPPRESSED_PISTOL("Silenced 9mm", true, 26, 300f, 0.24f, noiseRadius = 60f, projectileSpeed = 500f, color = 0xFF475569.toInt()),
    SMG("SMG", true, 16, 260f, 0.11f, spreadDeg = 6f, noiseRadius = 260f, projectileSpeed = 460f, color = 0xFF64748B.toInt()),
    SHOTGUN("Shotgun", true, 15, 200f, 0.58f, pellets = 5, spreadDeg = 22f, noiseRadius = 330f, projectileSpeed = 420f, color = 0xFFB45309.toInt()),
    SNIPER("Sniper", true, 82, 460f, 0.85f, noiseRadius = 360f, projectileSpeed = 720f, color = 0xFF10B981.toInt()),
    TASER("Taser", true, 10, 170f, 0.45f, noiseRadius = 50f, projectileSpeed = 360f, color = 0xFFFACC15.toInt()),
    WARHAMMER("Titan Hammer", false, 52, 54f, 0.55f, noiseRadius = 110f, color = 0xFFF97316.toInt())
}

enum class ForgeFrame(val label: String, val baseDmg: Int, val ranged: Boolean, val baseCd: Float, val pellets: Int = 1, val spread: Float = 2f) {
    PISTOL("Pistol Frame", 26, true, 0.23f),
    RIFLE("Rifle Frame", 22, true, 0.13f, spread = 4f),
    SHOTGUN("Shotgun Frame", 16, true, 0.52f, pellets = 5, spread = 22f),
    SNIPER("Sniper Frame", 78, true, 0.78f, spread = 0f),
    BLADE("Energy Blade", 44, false, 0.25f)
}

enum class ForgeBarrel(val label: String, val dmgBonus: Int, val noiseMult: Float, val rangeBonus: Float) {
    STANDARD("Standard", 0, 1f, 0f),
    LONG("Long Precision", 10, 1.05f, 120f),
    SILENCER("Suppressor", 2, 0.22f, 0f)
}

enum class ForgeElement(val label: String, val color: Int, val dmgBonus: Int, val effectTag: String) {
    NONE("Kinetic", 0xFFE2E8F0.toInt(), 0, "none"),
    FIRE("Inferno", 0xFFF97316.toInt(), 8, "burn"),
    SHOCK("Volt", 0xFFFACC15.toInt(), 5, "stun"),
    CRYO("Cryo", 0xFF38BDF8.toInt(), 4, "slow"),
    UNLIMITED("Infinite Core", 0xFFA855F7.toInt(), 6, "noammo")
}

data class CustomWeapon(
    val id: String,
    val name: String,
    val frame: ForgeFrame,
    val barrel: ForgeBarrel,
    val element: ForgeElement
) {
    val damage: Int get() = frame.baseDmg + barrel.dmgBonus + element.dmgBonus
    val cooldown: Float get() = frame.baseCd
    val noiseRadius: Float get() = (if (frame.ranged) 250f else 60f) * barrel.noiseMult
    val rangePx: Float get() = (if (frame.ranged) 300f else 54f) + barrel.rangeBonus
}

enum class NpcRole(val maxHp: Int, val speed: Float, val radius: Float = 11f, val hostileToPlayer: Boolean = false) {
    VILLAGER(70, 56f),
    FARMER(70, 52f),
    SHOPKEEPER(90, 20f),
    KAREN(45, 78f),
    GUARDIAN_PATROL(160, 86f),
    GUARDIAN_HEAVY(280, 72f, 13f),
    RAIDER(95, 82f, hostileToPlayer = true),
    RAIDER_RPG(125, 70f, hostileToPlayer = true),
    BOSS_DON_VIPER(520, 108f, 14f, hostileToPlayer = true),
    BOSS_CAPO_IRONJAW(720, 74f, 17f, hostileToPlayer = true),
    ZOMBIE(65, 62f, hostileToPlayer = true),
    COW(55, 36f, 12f),
    CHICKEN(28, 48f, 8f),
    ELDER_DRAGON(1200, 96f, 24f, hostileToPlayer = true)
}

enum class VehicleKind(
    val displayName: String,
    val maxSpeed: Float,
    val accel: Float,
    val color: Int,
    val width: Float,
    val height: Float,
    val isVoltXTrap: Boolean = false
) {
    BIKE("Street Bike", 185f, 320f, 0xFF22C55E.toInt(), 16f, 26f),
    SEDAN("Town Sedan", 225f, 280f, 0xFF3B82F6.toInt(), 26f, 44f),
    PICKUP("Cargo Pickup", 205f, 250f, 0xFFF59E0B.toInt(), 28f, 48f),
    SPORTS("Viper GT", 295f, 380f, 0xFFEF4444.toInt(), 26f, 44f),
    POLICE("Guard Cruiser", 260f, 340f, 0xFF1E293B.toInt(), 26f, 46f),
    VOLTX_EV("VoltX EV", 275f, 410f, 0xFFF8FAFC.toInt(), 26f, 46f, isVoltXTrap = true)
}

enum class WantedStarVisual {
    NONE,
    WARNING_FLASH,
    HOLLOW_WHITE,
    SOLID_WHITE,
    FLASHING_GREY,
    RED_SEARCH
}

enum class CriminalProfile(val label: String, val color: Int) {
    HERO("Hero", 0xFF34D399.toInt()),
    NEUTRAL("Neutral", 0xFFCBD5E1.toInt()),
    SUSPICIOUS("Suspicious", 0xFFFBBF24.toInt()),
    VIOLENT("Violent", 0xFFF97316.toInt()),
    PSYCHO("Psycho", 0xFFEF4444.toInt())
}

enum class OutfitStyle(val label: String, val shirtColor: Int) {
    CASUAL("Cyan Tee", 0xFF06B6D4.toInt()),
    SUIT("Mafia Suit", 0xFF1E293B.toInt()),
    HOODIE("Red Hoodie", 0xFFDC2626.toInt()),
    FOREST("Ranger", 0xFF16A34A.toInt())
}

data class NpcEntity(
    val id: Int,
    val role: NpcRole,
    var x: Float,
    var y: Float,
    val layer: MapLayer = MapLayer.OVERWORLD,
    var hp: Int = role.maxHp,
    var maxHp: Int = role.maxHp,
    var angle: Float = 0f,
    var homeX: Float = x,
    var homeY: Float = y,
    var targetX: Float = x,
    var targetY: Float = y,
    var aiTimer: Float = 0f,
    var attackCooldown: Float = 0f,
    var hitFlash: Float = 0f,
    var stunTimer: Float = 0f,
    var slowTimer: Float = 0f,
    var burnTimer: Float = 0f,
    var dead: Boolean = false,
    var bubbleText: String = "",
    var bubbleTimer: Float = 0f,
    var bubbleColor: Int = 0xFFFFFFFF.toInt(),
    var karenAggressor: Boolean = false,
    var alertLevel: Float = 0f,
    var callTimer: Float = 0f,
    var patrolIndex: Int = 0,
    var patrolPoints: List<Pair<Float, Float>> = emptyList(),
    var inVehicleId: Int? = null,
    var isBossDefeatedOnce: Boolean = false,
    var phaseTimer: Float = 0f
)

data class VehicleEntity(
    val id: Int,
    val kind: VehicleKind,
    var x: Float,
    var y: Float,
    var angle: Float = 0f,
    var speed: Float = 0f,
    var ownerIsNpc: Boolean = true,
    var isNpcTraffic: Boolean = false,
    var waypointIndex: Int = 0,
    var isPlayerInside: Boolean = false,
    var stolenByPlayer: Boolean = false,
    var lockTrapActive: Boolean = false,
    var windowIntegrity: Float = 100f,
    var windowBroken: Boolean = false,
    var sirenTimer: Float = 0f,
    var colorOverride: Int? = null,
    var hasSpareOutfit: Boolean = true
)

data class CctvCamera(
    val id: Int,
    var x: Float,
    var y: Float,
    val layer: MapLayer = MapLayer.OVERWORLD,
    val isCloud: Boolean,
    var baseAngle: Float,
    var currentAngle: Float = baseAngle,
    var sweepAmp: Float = 0.7f,
    var rangePx: Float = 175f,
    var dvrTx: Int = -1,
    var dvrTy: Int = -1,
    var disabled: Boolean = false,
    var alertFlash: Float = 0f
)

data class TrapNode(
    val id: Int,
    val tx: Int,
    val ty: Int,
    val layer: MapLayer,
    var kind: String, // "spikes", "laser", "decoy_alarm"
    var disarmed: Boolean = false,
    var cooldown: Float = 0f
)

data class ChestData(
    val tx: Int,
    val ty: Int,
    val layer: MapLayer,
    val isVault: Boolean = false,
    val items: MutableMap<ItemType, Long> = mutableMapOf(),
    var opened: Boolean = false,
    var trapped: Boolean = false
)

data class Projectile(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val fromPlayer: Boolean,
    val damage: Int,
    val color: Int,
    var life: Float,
    val layer: MapLayer,
    val element: String = "none",
    val isTaser: Boolean = false
)

data class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val color: Int,
    var size: Float,
    var life: Float,
    var maxLife: Float
)

data class FloatingText(
    var x: Float,
    var y: Float,
    val text: String,
    val color: Int,
    var life: Float = 1.4f,
    val maxLife: Float = 1.4f
)

data class HeatEvidence(
    var knowFace: Boolean = false,
    var knowClothes: Boolean = false,
    var knowVehicle: Boolean = false,
    var knowWeapon: Boolean = false,
    var localCctv: Boolean = false,
    var cloudCctv: Boolean = false
) {
    fun clearAll() {
        knowFace = false; knowClothes = false; knowVehicle = false
        knowWeapon = false; localCctv = false; cloudCctv = false
    }
    fun any(): Boolean = knowFace || knowClothes || knowVehicle || knowWeapon || localCctv || cloudCctv
}

enum class ActiveModal {
    NONE,
    BAG,
    FORGE,
    CRAFT_SHOP,
    CHEST,
    ARRESTED,
    ACHIEVEMENTS,
    MAP
}

enum class ControlMode {
    COMBAT,
    MINE_BUILD
}

data class WorldTile(
    var type: TileType,
    var damage: Int = 0,
    var growTimer: Float = 0f,
    var playerPlaced: Boolean = false
)

class GameWorld(
    val layer: MapLayer,
    val width: Int,
    val height: Int,
    val tiles: Array<Array<WorldTile>>
) {
    fun inBounds(tx: Int, ty: Int): Boolean = tx in 0 until width && ty in 0 until height
    fun get(tx: Int, ty: Int): TileType = if (inBounds(tx, ty)) tiles[ty][tx].type else TileType.STONE_WALL
    fun tileObj(tx: Int, ty: Int): WorldTile? = if (inBounds(tx, ty)) tiles[ty][tx] else null
    fun set(tx: Int, ty: Int, type: TileType, playerPlaced: Boolean = false) {
        if (inBounds(tx, ty)) {
            tiles[ty][tx].type = type
            tiles[ty][tx].damage = 0
            tiles[ty][tx].growTimer = 0f
            tiles[ty][tx].playerPlaced = playerPlaced
        }
    }
}

fun formatStackCount(count: Long): String {
    return when {
        count >= 1_000_000L -> String.format("%.1fM", count / 1_000_000.0)
        count >= 10_000L -> String.format("%.1fK", count / 1_000.0)
        else -> count.toString()
    }
}
