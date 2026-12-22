package com.pixellaw.game

import android.content.Context
import kotlin.math.*
import kotlin.random.Random

data class ContextAction(
    val label: String,
    val accentColor: Int,
    val actionId: String,
    val progress: Float = -1f
)

data class AchievementDef(val id: String, val title: String, val desc: String)

val ALL_ACHIEVEMENTS = listOf(
    AchievementDef("karen_ko", "Manager Denied", "Defeat a Karen with 0 Wanted Stars (on CCTV!)"),
    AchievementDef("ev_escape", "VoltX Jailbreak", "Smash the window & jump out of the auto-lock VoltX EV"),
    AchievementDef("no_witness", "Ghost Outlaw", "Smash a Local CCTV DVR box to wipe evidence"),
    AchievementDef("vault_raid", "Stronghold Heist", "Loot a trapped Raider Vault chest"),
    AchievementDef("first_diamond", "Diamond Hunter", "Mine or collect your first Diamond"),
    AchievementDef("custom_gun", "No Mods Needed", "Forge a Custom Weapon in the Weapon Forge"),
    AchievementDef("viper_down", "Snake Charmer", "Defeat Mafia Boss Don Viper"),
    AchievementDef("capo_down", "Heavy Metal", "Defeat Mafia Boss Big Capo Ironjaw"),
    AchievementDef("dragon_slayer", "Pixel Legend", "Defeat the Elder Dragon!"),
    AchievementDef("stack_king", "No 64 Limit!", "Hold 250+ of any single item in 1 slot")
)

class GameEngine(private val context: Context) {
    private val rng = Random(System.currentTimeMillis())

    var overworld: GameWorld
    var mine: GameWorld
    var currentLayer: MapLayer = MapLayer.OVERWORLD
    val currentWorld: GameWorld get() = if (currentLayer == MapLayer.OVERWORLD) overworld else mine

    val npcs: MutableList<NpcEntity>
    val vehicles: MutableList<VehicleEntity>
    val cameras: MutableList<CctvCamera>
    val traps: MutableList<TrapNode>
    val chests: MutableList<ChestData>
    val projectiles = mutableListOf<Projectile>()
    val particles = mutableListOf<Particle>()
    val floatingTexts = mutableListOf<FloatingText>()

    val roadWaypoints: List<Pair<Float, Float>>
    val policeDropX: Float
    val policeDropY: Float
    val mineEntryTx: Int
    val mineEntryTy: Int
    val mineExitTx: Int
    val mineExitTy: Int

    // Player state
    var playerX: Float
    var playerY: Float
    var playerAngle: Float = 0f
    var playerHp: Int = 120
    var playerMaxHp: Int = 120
    var playerHunger: Float = 100f
    var playerHitFlash: Float = 0f
    var playerSpeed: Float = 132f
    var stealthMode: Boolean = false
    var wearingMask: Boolean = false
    var outfit: OutfitStyle = OutfitStyle.CASUAL
    var cash: Long = 250L
    var inVehicleId: Int? = null
    var attackCooldown: Float = 0f
    var mineSwingAnim: Float = 0f
    var tumbleTimer: Float = 0f
    var tumbleVx: Float = 0f
    var tumbleVy: Float = 0f
    var screenShake: Float = 0f
    var controlMode: ControlMode = ControlMode.COMBAT

    // Unlimited Stack Inventory (ZERO 64 cap!)
    val inventory = linkedMapOf<ItemType, Long>()

    // Native weapons + Custom Forged Weapons
    val ownedWeapons = mutableListOf(
        WeaponKind.PICKAXE,
        WeaponKind.ENERGY_SWORD,
        WeaponKind.SUPPRESSED_PISTOL,
        WeaponKind.SMG,
        WeaponKind.SHOTGUN,
        WeaponKind.SNIPER,
        WeaponKind.TASER
    )
    val customWeapons = mutableListOf<CustomWeapon>()
    var selectedHotbarIndex: Int = 1 // 0=Pickaxe, 1=Energy Sword, 2=Silenced, 3=SMG, 4=Shotgun, 5=Custom/Build
    var selectedCustomWeaponIndex: Int = 0
    var selectedPlaceItem: ItemType = ItemType.WOOD_WALL

    // GTA 6-Inspired Law, CCTV & Heat System
    var wantedStars: Int = 0
    var starVisual: WantedStarVisual = WantedStarVisual.NONE
    val heatEvidence = HeatEvidence()
    var lastCrimeX: Float = 0f
    var lastCrimeY: Float = 0f
    var heatRadius: Float = 260f
    var heatDecayTimer: Float = 0f
    var warningTimer: Float = 0f
    var policeSeenPlayerRecently: Float = 0f
    var profileScore: Int = 0 // >=20 Hero, <=-20 Suspicious, <=-50 Violent, <=-90 Psycho
    var fineAmount: Long = 0L
    var arrestedReason: String = ""
    var sirenCooldown: Float = 0f

    // Day/Night & Weather
    var timeOfDay: Float = 0.28f // 0..1 (0.25 morning, 0.5 noon, 0.78 dusk, 0.0 midnight)
    var dayNumber: Int = 1
    var isRaining: Boolean = false
    var weatherTimer: Float = 55f
    var raidTimer: Float = 140f
    var autoSaveTimer: Float = 15f

    // Boss tracking & Achievements
    var activeBoss: NpcEntity? = null
    val unlockedAchievements = linkedSetOf<String>()
    var toastText: String = ""
    var toastColor: Int = 0xFFFDE047.toInt()
    var toastTimer: Float = 0f

    // UI Modal state
    var activeModal: ActiveModal = ActiveModal.NONE
    var openChest: ChestData? = null
    var bagFilter: ItemCategory? = null

    // Forging draft
    var forgeFrame: ForgeFrame = ForgeFrame.RIFLE
    var forgeBarrel: ForgeBarrel = ForgeBarrel.SILENCER
    var forgeElement: ForgeElement = ForgeElement.SHOCK

    // Input from GameView touch controls
    var moveX: Float = 0f
    var moveY: Float = 0f
    var aimX: Float = 0f
    var aimY: Float = 0f
    var isFiring: Boolean = false

    val criminalProfile: CriminalProfile
        get() = when {
            profileScore >= 25 -> CriminalProfile.HERO
            profileScore > -20 -> CriminalProfile.NEUTRAL
            profileScore > -55 -> CriminalProfile.SUSPICIOUS
            profileScore > -95 -> CriminalProfile.VIOLENT
            else -> CriminalProfile.PSYCHO
        }

    init {
        val gen = WorldGen.generate()
        overworld = gen.overworld
        mine = gen.mine
        npcs = gen.npcs
        vehicles = gen.vehicles
        cameras = gen.cameras
        traps = gen.traps
        chests = gen.chests
        roadWaypoints = gen.roadWaypoints
        policeDropX = gen.policeDropX
        policeDropY = gen.policeDropY
        mineEntryTx = gen.mineEntryTx
        mineEntryTy = gen.mineEntryTy
        mineExitTx = gen.mineExitTx
        mineExitTy = gen.mineExitTy
        playerX = gen.playerSpawnX
        playerY = gen.playerSpawnY

        // Starter Unlimited-Stack Bag (demoing 192+ in ONE slot immediately!)
        inventory[ItemType.WOOD] = 192L
        inventory[ItemType.STONE] = 96L
        inventory[ItemType.WOOD_WALL] = 48L
        inventory[ItemType.TORCH] = 20L
        inventory[ItemType.AMMO] = 180L
        inventory[ItemType.WEAPON_PART] = 4L
        inventory[ItemType.ENERGY_CORE] = 1L
        inventory[ItemType.IRON] = 16L
        inventory[ItemType.WIRE_CUTTERS] = 2L
        inventory[ItemType.WINDOW_BREAKER] = 1L
        inventory[ItemType.MASK] = 1L
        inventory[ItemType.OUTFIT_PACK] = 2L
        inventory[ItemType.SEEDS] = 15L
        inventory[ItemType.BREAD] = 8L
        inventory[ItemType.MEDKIT] = 3L
        inventory[ItemType.FARMLAND] = 12L
        inventory[ItemType.CHEST] = 2L

        SaveManager.load(context, this)
        showToast("Welcome to PixelLaw 2D! Visit Parking Lot for cars & Market for Karen!", 0xFF38BDF8.toInt(), 4.2f)
    }

    fun getCount(item: ItemType): Long = inventory[item] ?: 0L

    fun addItem(item: ItemType, amount: Long) {
        if (amount <= 0L) return
        if (item == ItemType.CASH) {
            cash += amount
            return
        }
        val next = (inventory[item] ?: 0L) + amount
        inventory[item] = next
        if (item == ItemType.DIAMOND) unlockAchievement("first_diamond")
        if (next >= 250L) unlockAchievement("stack_king")
    }

    fun consumeItem(item: ItemType, amount: Long): Boolean {
        val have = getCount(item)
        if (have < amount) return false
        inventory[item] = have - amount
        return true
    }

    fun unlockAchievement(id: String) {
        if (unlockedAchievements.add(id)) {
            val def = ALL_ACHIEVEMENTS.find { it.id == id } ?: return
            SoundFx.victory()
            showToast("★ ACHIEVEMENT: ${def.title}!", 0xFFFDE047.toInt(), 3.6f)
        }
    }

    fun showToast(msg: String, color: Int = 0xFFFFFFFF.toInt(), duration: Float = 2.6f) {
        toastText = msg
        toastColor = color
        toastTimer = duration
    }

    fun zoneName(): String {
        if (currentLayer == MapLayer.MINE) return "Underground Mine"
        val tx = (playerX / TILE_SIZE).toInt()
        val ty = (playerY / TILE_SIZE).toInt()
        return when {
            tx in 8..20 && ty in 12..21 -> "Police Station"
            tx in 26..41 && ty in 12..20 -> "Parking Lot"
            tx in 42..48 && ty in 26..31 -> "Town Shop"
            tx in 24..40 && ty in 24..33 -> "Market Square"
            tx in 6..22 && ty in 38..52 -> "Your Kingdom"
            tx in 59..79 && ty in 8..36 -> "Raider Stronghold"
            tx in 60..78 && ty in 42..58 -> "Dragon Arena"
            tx in 40..52 && ty in 38..50 -> "Mine Woods"
            else -> "Pixel Plains"
        }
    }

    fun isNight(): Boolean = timeOfDay < 0.22f || timeOfDay > 0.78f

    fun darknessAlpha(): Int {
        return when {
            timeOfDay in 0.28f..0.72f -> 0
            timeOfDay in 0.22f..0.28f -> ((0.28f - timeOfDay) / 0.06f * 135f).toInt()
            timeOfDay in 0.72f..0.78f -> ((timeOfDay - 0.72f) / 0.06f * 135f).toInt()
            else -> 135
        }
    }

    fun update(dtRaw: Float) {
        val dt = dtRaw.coerceIn(0f, 0.05f)
        if (activeModal != ActiveModal.NONE) return

        // Timers
        if (toastTimer > 0f) toastTimer -= dt
        if (playerHitFlash > 0f) playerHitFlash -= dt
        if (attackCooldown > 0f) attackCooldown -= dt
        if (mineSwingAnim > 0f) mineSwingAnim -= dt
        if (screenShake > 0f) screenShake = (screenShake - dt * 18f).coerceAtLeast(0f)
        if (sirenCooldown > 0f) sirenCooldown -= dt

        // Day/night + weather
        timeOfDay += dt / 180f // 3-minute full day cycle
        if (timeOfDay >= 1f) {
            timeOfDay -= 1f
            dayNumber++
            showToast("Day $dayNumber — Kingdom tax +\$60!", 0xFF34D399.toInt(), 3f)
            cash += 60L
            // Regrow crops slowly
            for (y in 0 until overworld.height) {
                for (x in 0 until overworld.width) {
                    if (overworld.tiles[y][x].type == TileType.CROP_GROWING) {
                        overworld.set(x, y, TileType.CROP_RIPE)
                    }
                }
            }
        }
        weatherTimer -= dt
        if (weatherTimer <= 0f) {
            isRaining = !isRaining
            weatherTimer = rng.nextFloat() * 40f + 35f
            if (isRaining) showToast("Rain started — quieter stealth footsteps!", 0xFF60A5FA.toInt(), 2.8f)
        }

        // Hunger gentle tick
        playerHunger = (playerHunger - dt * 0.14f).coerceAtLeast(5f)
        if (playerHunger < 20f && playerHp > 20 && rng.nextFloat() < dt * 0.3f) {
            playerHp -= 1
        }

        // Periodic Raider Raid event (keeps kingdom alive!)
        raidTimer -= dt
        if (raidTimer <= 0f) {
            raidTimer = 175f
            spawnRaiderRaid()
        }

        // Periodic auto-save
        autoSaveTimer -= dt
        if (autoSaveTimer <= 0f) {
            autoSaveTimer = 20f
            SaveManager.save(context, this)
        }

        // Update player movement or vehicle driving
        if (tumbleTimer > 0f) {
            tumbleTimer -= dt
            tryMoveEntity(tumbleVx * dt, tumbleVy * dt, 10f)
            tumbleVx *= 0.90f
            tumbleVy *= 0.90f
        } else if (inVehicleId != null) {
            updatePlayerVehicle(dt)
        } else {
            updatePlayerOnFoot(dt)
        }

        // Check spike traps & lava
        updateTileHazards(dt)

        // Update traffic & parked vehicles
        updateVehicles(dt)

        // Update CCTV cameras
        updateCameras(dt)

        // Update NPCs
        updateNpcs(dt)

        // Update projectiles, particles, floating texts
        updateProjectiles(dt)
        updateParticles(dt)
        updateFloatingTexts(dt)

        // Update GTA 6-style Heat & Wanted Stars
        updateLawSystem(dt)

        // Combat auto-fire with aim stick
        val aimMag = hypot(aimX, aimY)
        if (aimMag > 0.35f) {
            playerAngle = atan2(aimY, aimX)
            if (controlMode == ControlMode.COMBAT && inVehicleId == null && attackCooldown <= 0f) {
                performAttackOrMine(playerAngle)
            } else if (controlMode == ControlMode.MINE_BUILD && inVehicleId == null && attackCooldown <= 0f) {
                mineOrHarvestInFront(playerAngle)
            }
        } else if (isFiring && inVehicleId == null && attackCooldown <= 0f) {
            if (controlMode == ControlMode.COMBAT) performAttackOrMine(playerAngle)
            else mineOrHarvestInFront(playerAngle)
        }
    }

    private fun updatePlayerOnFoot(dt: Float) {
        val mag = hypot(moveX, moveY)
        if (mag > 0.1f) {
            val nx = moveX / max(1f, mag)
            val ny = moveY / max(1f, mag)
            val speed = if (stealthMode) playerSpeed * 0.56f else playerSpeed
            tryMoveEntity(nx * speed * dt, ny * speed * dt, 10f)
            if (hypot(aimX, aimY) < 0.25f) {
                playerAngle = atan2(ny, nx)
            }
        }
        // Auto-harvest ripe crops when walking right over them? Keep button/mine for fun, or gentle pickup
    }

    private fun tryMoveEntity(dx: Float, dy: Float, radius: Float) {
        val w = currentWorld
        val nextX = playerX + dx
        if (!isCircleBlocked(w, nextX, playerY, radius)) {
            playerX = nextX
        }
        val nextY = playerY + dy
        if (!isCircleBlocked(w, playerX, nextY, radius)) {
            playerY = nextY
        }
    }

    fun isCircleBlocked(w: GameWorld, x: Float, y: Float, r: Float): Boolean {
        val minTx = floor((x - r) / TILE_SIZE).toInt()
        val maxTx = floor((x + r) / TILE_SIZE).toInt()
        val minTy = floor((y - r) / TILE_SIZE).toInt()
        val maxTy = floor((y + r) / TILE_SIZE).toInt()
        for (ty in minTy..maxTy) {
            for (tx in minTx..maxTx) {
                if (!w.inBounds(tx, ty)) return true
                if (w.get(tx, ty).solid) return true
            }
        }
        return false
    }

    private fun updatePlayerVehicle(dt: Float) {
        val v = vehicles.find { it.id == inVehicleId } ?: run { inVehicleId = null; return }

        if (v.lockTrapActive) {
            // ===== VOLTX EV AUTO-LOCK TRAP! Autopilot drives to Police Station! =====
            val dx = policeDropX - v.x
            val dy = policeDropY - v.y
            val dist = hypot(dx, dy)
            val targetAngle = atan2(dy, dx)
            v.angle = targetAngle
            val speed = 155f
            v.speed = speed
            val stepX = cos(targetAngle) * speed * dt
            val stepY = sin(targetAngle) * speed * dt
            v.x += stepX
            v.y += stepY
            playerX = v.x
            playerY = v.y

            if (sirenCooldown <= 0f) {
                SoundFx.siren()
                sirenCooldown = 0.75f
            }
            if (rng.nextFloat() < 0.35f) {
                spawnParticle(v.x, v.y, 0xFFEF4444.toInt(), 4f, 0.25f)
            }

            if (dist < 28f) {
                // Delivered directly to the Police Station!
                v.lockTrapActive = false
                v.isPlayerInside = false
                v.speed = 0f
                v.windowIntegrity = 100f
                v.windowBroken = false
                inVehicleId = null
                triggerArrest("VoltX EV Auto-Lock delivered you to Police Station!", 180L)
            }
            return
        }

        // Normal smooth arcade driving
        val mag = hypot(moveX, moveY)
        if (mag > 0.12f) {
            val targetAngle = atan2(moveY, moveX)
            v.angle = lerpAngle(v.angle, targetAngle, dt * 7f)
            v.speed = (v.speed + v.kind.accel * dt).coerceAtMost(v.kind.maxSpeed)
        } else {
            v.speed *= 0.88f
            if (abs(v.speed) < 6f) v.speed = 0f
        }
        val dx = cos(v.angle) * v.speed * dt
        val dy = sin(v.angle) * v.speed * dt
        val nextX = v.x + dx
        val nextY = v.y + dy
        if (!isCircleBlocked(overworld, nextX, v.y, 12f)) v.x = nextX else v.speed *= -0.25f
        if (!isCircleBlocked(overworld, v.x, nextY, 12f)) v.y = nextY else v.speed *= -0.25f
        playerX = v.x
        playerY = v.y
        playerAngle = v.angle
    }

    private fun updateVehicles(dt: Float) {
        if (currentLayer != MapLayer.OVERWORLD) return
        for (v in vehicles) {
            if (v.isPlayerInside || !v.isNpcTraffic) continue
            val (wx, wy) = roadWaypoints[v.waypointIndex % roadWaypoints.size]
            val dx = wx - v.x
            val dy = wy - v.y
            val dist = hypot(dx, dy)
            if (dist < 18f) {
                v.waypointIndex = (v.waypointIndex + 1) % roadWaypoints.size
            } else {
                val ta = atan2(dy, dx)
                v.angle = lerpAngle(v.angle, ta, dt * 5f)
                v.x += cos(ta) * 78f * dt
                v.y += sin(ta) * 78f * dt
            }
        }
    }

    private fun updateTileHazards(dt: Float) {
        val tx = (playerX / TILE_SIZE).toInt()
        val ty = (playerY / TILE_SIZE).toInt()
        val tile = currentWorld.get(tx, ty)
        if (tile == TileType.LAVA && rng.nextFloat() < dt * 3f) {
            damagePlayer(8, "LAVA!")
        }
        if (tile == TileType.BOSS_ALTAR && currentLayer == MapLayer.OVERWORLD) {
            val dragon = npcs.find { it.role == NpcRole.ELDER_DRAGON && !it.dead }
            if (dragon != null) activeBoss = dragon
        }
        for (trap in traps) {
            if (trap.layer != currentLayer || trap.disarmed) continue
            if (trap.cooldown > 0f) trap.cooldown -= dt
            if (trap.tx == tx && trap.ty == ty && trap.cooldown <= 0f) {
                trap.cooldown = 1.6f
                damagePlayer(18, "SPIKE TRAP!")
                SoundFx.alert()
                reportCrime("TRESPASS", 1, playerX, playerY, forcedByAlarm = false)
            }
        }
    }

    private fun updateCameras(dt: Float) {
        if (currentLayer != MapLayer.OVERWORLD) return
        val now = System.currentTimeMillis() / 1000.0
        for (cam in cameras) {
            // Check if linked local DVR was smashed
            if (!cam.isCloud && cam.dvrTx >= 0 && overworld.get(cam.dvrTx, cam.dvrTy) != TileType.DVR_BOX) {
                cam.disabled = true
            }
            if (cam.disabled) continue
            cam.currentAngle = cam.baseAngle + sin(now * 0.9 + cam.id).toFloat() * cam.sweepAmp
            if (cam.alertFlash > 0f) cam.alertFlash -= dt
        }
    }

    fun isPointInCameraCone(cam: CctvCamera, px: Float, py: Float): Boolean {
        if (cam.disabled) return false
        val dx = px - cam.x
        val dy = py - cam.y
        val dist = hypot(dx, dy)
        if (dist > cam.rangePx) return false
        val ang = atan2(dy, dx)
        val diff = abs(normalizeAngle(ang - cam.currentAngle))
        return diff < 0.42f
    }

    private fun updateNpcs(dt: Float) {
        val layerNpcs = npcs.filter { !it.dead && it.layer == currentLayer }
        var anyGuardSeesPlayer = false

        for (n in layerNpcs) {
            if (n.hitFlash > 0f) n.hitFlash -= dt
            if (n.attackCooldown > 0f) n.attackCooldown -= dt
            if (n.bubbleTimer > 0f) n.bubbleTimer -= dt
            if (n.stunTimer > 0f) { n.stunTimer -= dt; continue }
            if (n.burnTimer > 0f) {
                n.burnTimer -= dt
                if (rng.nextFloat() < dt * 2.5f) {
                    damageNpc(n, 6, fromPlayer = true, isKarenSelfDefense = n.role == NpcRole.KAREN)
                    spawnParticle(n.x, n.y, 0xFFF97316.toInt(), 3f, 0.25f)
                }
            }
            val speedMult = if (n.slowTimer > 0f) { n.slowTimer -= dt; 0.45f } else 1f
            val distToPlayer = hypot(playerX - n.x, playerY - n.y)

            when (n.role) {
                NpcRole.KAREN -> {
                    // Karen patrols, gets offended easily, hits first -> CCTV ignores her call!
                    if (distToPlayer < 125f && n.bubbleTimer <= 0f) {
                        val lines = listOf("EXCUSE ME?!", "MY PARKING!", "CALLING COPS!", "I KNOW MAYOR!", "HEY YOU!")
                        n.bubbleText = lines.random(rng)
                        n.bubbleTimer = 2.8f
                        n.bubbleColor = 0xFFF472B6.toInt()
                        n.karenAggressor = true
                    }
                    if (distToPlayer < 95f && inVehicleId == null) {
                        val ang = atan2(playerY - n.y, playerX - n.x)
                        n.angle = ang
                        if (distToPlayer > 22f) {
                            moveNpc(n, cos(ang) * n.role.speed * speedMult * dt, sin(ang) * n.role.speed * speedMult * dt)
                        } else if (n.attackCooldown <= 0f) {
                            n.attackCooldown = 1.2f
                            n.karenAggressor = true
                            damagePlayer(3, "KAREN SLAP!")
                            n.bubbleText = "HELP! ASSAULT!"
                            n.bubbleTimer = 2.2f
                            n.bubbleColor = 0xFFFB7185.toInt()
                            // Nearby guardian laughs and ignores Karen!
                            val nearbyGuard = layerNpcs.find {
                                (it.role == NpcRole.GUARDIAN_PATROL || it.role == NpcRole.GUARDIAN_HEAVY) &&
                                    hypot(it.x - n.x, it.y - n.y) < 340f
                            }
                            if (nearbyGuard != null) {
                                nearbyGuard.bubbleText = "IGNORED (Cam)"
                                nearbyGuard.bubbleTimer = 2.5f
                                nearbyGuard.bubbleColor = 0xFF94A3B8.toInt()
                                SoundFx.karenIgnore()
                            }
                        }
                    } else {
                        wanderNpc(n, dt, speedMult * 0.55f)
                    }
                }

                NpcRole.GUARDIAN_PATROL, NpcRole.GUARDIAN_HEAVY -> {
                    // Guardians defend villagers from Raiders/Zombies AND chase Wanted players!
                    val enemy = layerNpcs.find {
                        !it.dead && (it.role == NpcRole.RAIDER || it.role == NpcRole.RAIDER_RPG || it.role == NpcRole.ZOMBIE) &&
                            hypot(it.x - n.x, it.y - n.y) < 230f
                    }
                    if (enemy != null) {
                        val ang = atan2(enemy.y - n.y, enemy.x - n.x)
                        n.angle = ang
                        if (hypot(enemy.x - n.x, enemy.y - n.y) > 90f) {
                            moveNpc(n, cos(ang) * n.role.speed * speedMult * dt, sin(ang) * n.role.speed * speedMult * dt)
                        }
                        if (n.attackCooldown <= 0f) {
                            n.attackCooldown = if (n.role == NpcRole.GUARDIAN_HEAVY) 0.5f else 0.7f
                            fireNpcBullet(n, ang, 22, 0xFF38BDF8.toInt(), 380f)
                        }
                    } else if (wantedStars > 0 && starVisual != WantedStarVisual.RED_SEARCH) {
                        // Chase wanted player if they see them (or search last crime spot!)
                        val canSee = distToPlayer < (if (stealthMode && wearingMask) 135f else 225f) &&
                            hasLineOfSight(n.x, n.y, playerX, playerY)
                        if (canSee) {
                            anyGuardSeesPlayer = true
                            policeSeenPlayerRecently = 5f
                            starVisual = WantedStarVisual.SOLID_WHITE
                            heatEvidence.knowFace = !wearingMask
                            heatEvidence.knowClothes = true
                            if (inVehicleId != null) heatEvidence.knowVehicle = true

                            val ang = atan2(playerY - n.y, playerX - n.x)
                            n.angle = ang
                            moveNpc(n, cos(ang) * n.role.speed * 1.1f * speedMult * dt, sin(ang) * n.role.speed * 1.1f * speedMult * dt)

                            if (distToPlayer < 26f && inVehicleId == null && wantedStars <= 2 && criminalProfile != CriminalProfile.PSYCHO) {
                                triggerArrest("Guardian arrested you!", wantedStars * 120L)
                            } else if (n.attackCooldown <= 0f && distToPlayer < 210f) {
                                n.attackCooldown = if (n.role == NpcRole.GUARDIAN_HEAVY) 0.55f else 0.85f
                                val useTaser = wantedStars == 1 && criminalProfile != CriminalProfile.PSYCHO
                                fireNpcBullet(n, ang, if (useTaser) 6 else 14, if (useTaser) 0xFFFACC15.toInt() else 0xFF60A5FA.toInt(), 370f, isTaser = useTaser)
                            }
                        } else {
                            // Move to investigate last known crime area
                            val ang = atan2(lastCrimeY - n.y, lastCrimeX - n.x)
                            if (hypot(lastCrimeX - n.x, lastCrimeY - n.y) > 40f) {
                                n.angle = ang
                                moveNpc(n, cos(ang) * n.role.speed * 0.75f * speedMult * dt, sin(ang) * n.role.speed * 0.75f * speedMult * dt)
                            } else {
                                patrolNpc(n, dt, speedMult * 0.7f)
                            }
                        }
                    } else {
                        patrolNpc(n, dt, speedMult * 0.7f)
                    }
                }

                NpcRole.RAIDER, NpcRole.RAIDER_RPG -> {
                    val seeDist = if (stealthMode && wearingMask) 125f else 210f
                    val angToP = atan2(playerY - n.y, playerX - n.x)
                    val angleDiff = abs(normalizeAngle(angToP - n.angle))
                    val spotted = (distToPlayer < seeDist && angleDiff < 0.85f && hasLineOfSight(n.x, n.y, playerX, playerY)) ||
                        distToPlayer < 60f || n.hp < n.maxHp

                    if (spotted) {
                        n.angle = angToP
                        if (distToPlayer > 110f) {
                            moveNpc(n, cos(angToP) * n.role.speed * speedMult * dt, sin(angToP) * n.role.speed * speedMult * dt)
                        }
                        if (n.attackCooldown <= 0f) {
                            n.attackCooldown = if (n.role == NpcRole.RAIDER_RPG) 1.35f else 0.75f
                            val col = if (n.role == NpcRole.RAIDER_RPG) 0xFFF97316.toInt() else 0xFFEF4444.toInt()
                            val dmg = if (n.role == NpcRole.RAIDER_RPG) 20 else 10
                            fireNpcBullet(n, angToP, dmg, col, if (n.role == NpcRole.RAIDER_RPG) 280f else 360f)
                        }
                    } else {
                        patrolNpc(n, dt, speedMult * 0.6f)
                    }
                }

                NpcRole.BOSS_DON_VIPER -> {
                    if (distToPlayer < 260f || n.hp < n.maxHp) {
                        activeBoss = n
                        n.phaseTimer += dt
                        val ang = atan2(playerY - n.y, playerX - n.x)
                        n.angle = ang
                        // Smoke dash teleport every 4.5s!
                        if (n.phaseTimer > 4.5f) {
                            n.phaseTimer = 0f
                            repeat(12) { spawnParticle(n.x, n.y, 0xFFA855F7.toInt(), 5f, 0.5f) }
                            val dashAng = rng.nextFloat() * (2f * PI.toFloat())
                            val tx = (n.x + cos(dashAng) * 95f).coerceIn(69f * TILE_SIZE, 78f * TILE_SIZE)
                            val ty = (n.y + sin(dashAng) * 95f).coerceIn(10f * TILE_SIZE, 17f * TILE_SIZE)
                            if (!isCircleBlocked(currentWorld, tx, ty, 14f)) {
                                n.x = tx; n.y = ty
                            }
                            n.bubbleText = "SMOKE!"
                            n.bubbleTimer = 1.2f
                            n.bubbleColor = 0xFFC084FC.toInt()
                        } else if (distToPlayer > 95f) {
                            moveNpc(n, cos(ang) * n.role.speed * speedMult * dt, sin(ang) * n.role.speed * speedMult * dt)
                        }
                        if (n.attackCooldown <= 0f) {
                            n.attackCooldown = 0.55f
                            fireNpcBullet(n, ang - 0.12f, 12, 0xFFA855F7.toInt(), 420f)
                            fireNpcBullet(n, ang + 0.12f, 12, 0xFFA855F7.toInt(), 420f)
                        }
                    }
                }

                NpcRole.BOSS_CAPO_IRONJAW -> {
                    if (distToPlayer < 260f || n.hp < n.maxHp) {
                        activeBoss = n
                        n.phaseTimer += dt
                        val ang = atan2(playerY - n.y, playerX - n.x)
                        n.angle = ang
                        if (distToPlayer > 75f) {
                            moveNpc(n, cos(ang) * n.role.speed * speedMult * dt, sin(ang) * n.role.speed * speedMult * dt)
                        }
                        if (n.attackCooldown <= 0f) {
                            if (n.phaseTimer > 3.5f) {
                                n.phaseTimer = 0f
                                n.attackCooldown = 1.2f
                                n.bubbleText = "MINIGUN!"
                                n.bubbleTimer = 1.4f
                                n.bubbleColor = 0xFFEF4444.toInt()
                                for (k in -2..2) {
                                    fireNpcBullet(n, ang + k * 0.18f, 13, 0xFFF97316.toInt(), 360f)
                                }
                                SoundFx.explosion()
                            } else {
                                n.attackCooldown = 0.4f
                                fireNpcBullet(n, ang, 11, 0xFFEF4444.toInt(), 380f)
                            }
                        }
                    }
                }

                NpcRole.ELDER_DRAGON -> {
                    if (distToPlayer < 330f || n.hp < n.maxHp) {
                        activeBoss = n
                        n.phaseTimer += dt
                        val ang = atan2(playerY - n.y, playerX - n.x)
                        n.angle = ang
                        // Hover/orbit player
                        val orbitAng = ang + (if (sin(n.phaseTimer) > 0) 0.7f else -0.7f)
                        val moveAng = if (distToPlayer > 170f) ang else orbitAng
                        n.x = (n.x + cos(moveAng) * n.role.speed * speedMult * dt).coerceIn(64f * TILE_SIZE, 74f * TILE_SIZE)
                        n.y = (n.y + sin(moveAng) * n.role.speed * speedMult * dt).coerceIn(46f * TILE_SIZE, 54f * TILE_SIZE)
                        if (n.attackCooldown <= 0f) {
                            n.attackCooldown = 0.95f
                            for (k in -1..1) {
                                fireNpcBullet(n, ang + k * 0.22f, 18, 0xFFE879F9.toInt(), 320f)
                            }
                            SoundFx.explosion()
                        }
                    }
                }

                NpcRole.ZOMBIE -> {
                    if (distToPlayer < 210f) {
                        val ang = atan2(playerY - n.y, playerX - n.x)
                        n.angle = ang
                        moveNpc(n, cos(ang) * n.role.speed * speedMult * dt, sin(ang) * n.role.speed * speedMult * dt)
                        if (distToPlayer < 22f && n.attackCooldown <= 0f) {
                            n.attackCooldown = 1.0f
                            damagePlayer(10, "ZOMBIE!")
                        }
                    } else {
                        wanderNpc(n, dt, speedMult * 0.5f)
                    }
                }

                NpcRole.VILLAGER, NpcRole.FARMER, NpcRole.COW, NpcRole.CHICKEN -> {
                    wanderNpc(n, dt, speedMult * 0.45f)
                }

                NpcRole.SHOPKEEPER -> {
                    // stays by counter
                }
            }
        }

        if (anyGuardSeesPlayer) {
            policeSeenPlayerRecently = 5f
        }
        // Clear boss bar if player walked far away or boss died
        val b = activeBoss
        if (b != null && (b.dead || b.layer != currentLayer || hypot(playerX - b.x, playerY - b.y) > 420f)) {
            activeBoss = null
        }
    }

    private fun moveNpc(n: NpcEntity, dx: Float, dy: Float) {
        val w = if (n.layer == MapLayer.OVERWORLD) overworld else mine
        if (!isCircleBlocked(w, n.x + dx, n.y, n.role.radius)) n.x += dx
        if (!isCircleBlocked(w, n.x, n.y + dy, n.role.radius)) n.y += dy
    }

    private fun wanderNpc(n: NpcEntity, dt: Float, mult: Float) {
        n.aiTimer -= dt
        if (n.aiTimer <= 0f) {
            n.aiTimer = rng.nextFloat() * 3f + 1.8f
            val a = rng.nextFloat() * (2f * PI.toFloat())
            n.targetX = n.homeX + cos(a) * 65f
            n.targetY = n.homeY + sin(a) * 65f
        }
        val dx = n.targetX - n.x
        val dy = n.targetY - n.y
        if (hypot(dx, dy) > 8f) {
            val a = atan2(dy, dx)
            n.angle = a
            moveNpc(n, cos(a) * n.role.speed * mult * dt, sin(a) * n.role.speed * mult * dt)
        }
    }

    private fun patrolNpc(n: NpcEntity, dt: Float, mult: Float) {
        if (n.patrolPoints.isEmpty()) { wanderNpc(n, dt, mult); return }
        val (tx, ty) = n.patrolPoints[n.patrolIndex % n.patrolPoints.size]
        val dx = tx - n.x
        val dy = ty - n.y
        if (hypot(dx, dy) < 12f) {
            n.patrolIndex = (n.patrolIndex + 1) % n.patrolPoints.size
        } else {
            val a = atan2(dy, dx)
            n.angle = a
            moveNpc(n, cos(a) * n.role.speed * mult * dt, sin(a) * n.role.speed * mult * dt)
        }
    }

    private fun fireNpcBullet(n: NpcEntity, angle: Float, dmg: Int, color: Int, speed: Float, isTaser: Boolean = false) {
        projectiles.add(
            Projectile(
                x = n.x + cos(angle) * 12f,
                y = n.y + sin(angle) * 12f,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed,
                fromPlayer = false,
                damage = dmg,
                color = color,
                life = 1.1f,
                layer = n.layer,
                isTaser = isTaser
            )
        )
    }

    fun hasLineOfSight(x1: Float, y1: Float, x2: Float, y2: Float): Boolean {
        val w = currentWorld
        val steps = (hypot(x2 - x1, y2 - y1) / 14f).toInt().coerceAtLeast(1)
        for (i in 1 until steps) {
            val t = i.toFloat() / steps
            val tx = ((x1 + (x2 - x1) * t) / TILE_SIZE).toInt()
            val ty = ((y1 + (y2 - y1) * t) / TILE_SIZE).toInt()
            if (w.get(tx, ty).blocksSight) return false
        }
        return true
    }

    // ===== GTA 6-INSPIRED LAW & WITNESS SYSTEM =====
    fun reportCrime(kind: String, severityStars: Int, cx: Float, cy: Float, forcedByAlarm: Boolean = false, noiseRadius: Float = 220f) {
        if (currentLayer != MapLayer.OVERWORLD) return
        val rainFactor = if (isRaining) 0.72f else 1f
        val stealthFactor = if (stealthMode) 0.65f else 1f
        val effectiveRadius = noiseRadius * rainFactor * stealthFactor

        var witnessedByNpc = false
        var caughtByLocalCam = false
        var caughtByCloudCam = false

        for (cam in cameras) {
            if (isPointInCameraCone(cam, cx, cy)) {
                cam.alertFlash = 2.5f
                if (cam.isCloud) caughtByCloudCam = true else caughtByLocalCam = true
            }
        }
        for (n in npcs) {
            if (n.dead || n.layer != MapLayer.OVERWORLD) continue
            // Karen calls are IGNORED by Guardians!
            if (n.role == NpcRole.KAREN) continue
            if (n.role == NpcRole.VILLAGER || n.role == NpcRole.FARMER || n.role == NpcRole.SHOPKEEPER ||
                n.role == NpcRole.GUARDIAN_PATROL || n.role == NpcRole.GUARDIAN_HEAVY
            ) {
                val d = hypot(n.x - cx, n.y - cy)
                if (d < effectiveRadius && hasLineOfSight(n.x, n.y, cx, cy)) {
                    witnessedByNpc = true
                    n.bubbleText = "!"
                    n.bubbleTimer = 1.6f
                    n.bubbleColor = 0xFFEF4444.toInt()
                }
            }
        }

        if (!forcedByAlarm && !witnessedByNpc && !caughtByLocalCam && !caughtByCloudCam) {
            // Nobody saw it! Clean stealth crime — zero stars!
            spawnFloatingText(playerX, playerY - 24f, "NO WITNESS!", 0xFF34D399.toInt())
            return
        }

        lastCrimeX = cx
        lastCrimeY = cy
        wantedStars = max(wantedStars, severityStars).coerceAtMost(6)
        heatRadius = 220f + wantedStars * 65f
        heatDecayTimer = 11f + wantedStars * 4f
        profileScore = (profileScore - severityStars * 6).coerceAtLeast(-140)

        if (caughtByLocalCam) heatEvidence.localCctv = true
        if (caughtByCloudCam) heatEvidence.cloudCctv = true
        if (witnessedByNpc || caughtByLocalCam || caughtByCloudCam || forcedByAlarm) {
            if (!wearingMask) heatEvidence.knowFace = true
            heatEvidence.knowClothes = true
            if (inVehicleId != null) heatEvidence.knowVehicle = true
            if (kind == "SHOOTING" || kind == "KILL") heatEvidence.knowWeapon = true
        }

        starVisual = if (heatEvidence.knowFace || heatEvidence.knowClothes || heatEvidence.knowVehicle || forcedByAlarm) {
            WantedStarVisual.SOLID_WHITE
        } else {
            WantedStarVisual.HOLLOW_WHITE
        }
        SoundFx.alert()
        showToast("WANTED $wantedStars★ ($kind) — ${if (caughtByCloudCam) "Cloud CCTV!" else if (caughtByLocalCam) "Local CCTV (Smash DVR!)" else "Witness!"}", 0xFFEF4444.toInt(), 3f)
    }

    private fun updateLawSystem(dt: Float) {
        if (wantedStars <= 0) {
            starVisual = WantedStarVisual.NONE
            return
        }
        if (policeSeenPlayerRecently > 0f) {
            policeSeenPlayerRecently -= dt
            starVisual = WantedStarVisual.SOLID_WHITE
            heatDecayTimer = 11f + wantedStars * 3f
            return
        }

        val distFromCrime = hypot(playerX - lastCrimeX, playerY - lastCrimeY)
        if (distFromCrime > heatRadius) {
            starVisual = WantedStarVisual.RED_SEARCH
            heatDecayTimer -= dt * 1.45f
        } else {
            starVisual = WantedStarVisual.FLASHING_GREY
            heatDecayTimer -= dt * 0.55f
        }

        if (heatDecayTimer <= 0f) {
            wantedStars = 0
            starVisual = WantedStarVisual.NONE
            heatEvidence.clearAll()
            showToast("HEAT CLEARED! Clean slate.", 0xFF34D399.toInt(), 2.8f)
        }
    }

    fun triggerArrest(reason: String, fine: Long) {
        arrestedReason = reason
        fineAmount = fine.coerceAtLeast(50L)
        activeModal = ActiveModal.ARRESTED
        SoundFx.siren()
    }

    fun resolveArrestPayFine() {
        cash = (cash - fineAmount).coerceAtLeast(0L)
        wantedStars = 0
        starVisual = WantedStarVisual.NONE
        heatEvidence.clearAll()
        playerX = 14f * TILE_SIZE
        playerY = 23f * TILE_SIZE
        playerHp = playerMaxHp
        activeModal = ActiveModal.NONE
        showToast("Paid \$$fineAmount fine. Released!", 0xFFFBBF24.toInt(), 3f)
    }

    fun resolveArrestJailbreak() {
        // Fun breakout escape: keep cash, run with 1 star!
        wantedStars = 1
        starVisual = WantedStarVisual.FLASHING_GREY
        playerX = 20.5f * TILE_SIZE
        playerY = 22.5f * TILE_SIZE
        lastCrimeX = 14f * TILE_SIZE
        lastCrimeY = 20f * TILE_SIZE
        heatDecayTimer = 12f
        playerHp = (playerMaxHp * 0.7f).toInt()
        activeModal = ActiveModal.NONE
        showToast("JAILBREAK! Leave the red zone!", 0xFFF97316.toInt(), 3f)
    }

    // ===== COMBAT, MINING, BUILDING & FORGE =====
    fun currentWeaponSummary(): Pair<String, Boolean> {
        if (selectedHotbarIndex == 5 && customWeapons.isNotEmpty()) {
            val cw = customWeapons[selectedCustomWeaponIndex.coerceIn(0, customWeapons.lastIndex)]
            return cw.name to cw.frame.ranged
        }
        val wk = ownedWeapons.getOrElse(selectedHotbarIndex) { WeaponKind.ENERGY_SWORD }
        return wk.displayName to wk.ranged
    }

    fun performAttackOrMine(angle: Float) {
        playerAngle = angle
        if (selectedHotbarIndex == 5 && customWeapons.isNotEmpty()) {
            val cw = customWeapons[selectedCustomWeaponIndex.coerceIn(0, customWeapons.lastIndex)]
            attackCooldown = cw.cooldown
            if (cw.frame.ranged) {
                if (cw.element.effectTag != "noammo" && !consumeItem(ItemType.AMMO, 1)) {
                    showToast("Out of Ammo! Craft/Buy more.", 0xFFFBBF24.toInt(), 1.8f)
                    return
                }
                val pellets = cw.frame.pellets
                for (i in 0 until pellets) {
                    val spread = if (pellets > 1) (i - pellets / 2f) * 0.14f else (rng.nextFloat() - 0.5f) * 0.06f
                    val a = angle + spread
                    projectiles.add(
                        Projectile(
                            playerX + cos(a) * 14f, playerY + sin(a) * 14f,
                            cos(a) * 520f, sin(a) * 520f,
                            fromPlayer = true, damage = cw.damage, color = cw.element.color,
                            life = cw.rangePx / 520f, layer = currentLayer, element = cw.element.effectTag
                        )
                    )
                }
                if (cw.barrel == ForgeBarrel.SILENCER) SoundFx.silenced() else SoundFx.shoot()
                screenShake = 2.5f
                if (cw.barrel != ForgeBarrel.SILENCER) {
                    reportCrime("SHOOTING", 1, playerX, playerY, noiseRadius = cw.noiseRadius)
                }
            } else {
                meleeArc(angle, cw.damage, cw.rangePx, cw.element.color, cw.element.effectTag)
            }
            return
        }

        val wk = ownedWeapons.getOrElse(selectedHotbarIndex) { WeaponKind.ENERGY_SWORD }
        attackCooldown = wk.cooldown
        if (wk.isTool) {
            mineOrHarvestInFront(angle)
            return
        }
        if (wk.ranged) {
            if (wk != WeaponKind.TASER && !consumeItem(ItemType.AMMO, 1)) {
                showToast("Out of Ammo! Buy Ammo at Shop!", 0xFFFBBF24.toInt(), 1.8f)
                return
            }
            for (i in 0 until wk.pellets) {
                val spreadRad = Math.toRadians(((rng.nextFloat() - 0.5f) * wk.spreadDeg).toDouble()).toFloat()
                val a = angle + spreadRad
                projectiles.add(
                    Projectile(
                        playerX + cos(a) * 14f, playerY + sin(a) * 14f,
                        cos(a) * wk.projectileSpeed, sin(a) * wk.projectileSpeed,
                        fromPlayer = true, damage = wk.damage, color = wk.color,
                        life = wk.rangePx / wk.projectileSpeed, layer = currentLayer,
                        isTaser = wk == WeaponKind.TASER
                    )
                )
            }
            if (wk == WeaponKind.SUPPRESSED_PISTOL || wk == WeaponKind.TASER) SoundFx.silenced() else SoundFx.shoot()
            screenShake = if (wk == WeaponKind.SHOTGUN || wk == WeaponKind.SNIPER) 5f else 2f
            if (wk != WeaponKind.SUPPRESSED_PISTOL && wk != WeaponKind.TASER) {
                // Only warn/report shooting inside Town zone
                val tx = (playerX / TILE_SIZE).toInt()
                if (currentLayer == MapLayer.OVERWORLD && tx < 56) {
                    reportCrime("SHOOTING", 1, playerX, playerY, noiseRadius = wk.noiseRadius)
                }
            }
        } else {
            meleeArc(angle, wk.damage, wk.rangePx, wk.color, "none")
        }
    }

    private fun meleeArc(angle: Float, damage: Int, range: Float, color: Int, element: String) {
        mineSwingAnim = 0.22f
        SoundFx.slash()
        repeat(5) {
            val a = angle + (rng.nextFloat() - 0.5f) * 1.1f
            spawnParticle(playerX + cos(a) * (range * 0.65f), playerY + sin(a) * (range * 0.65f), color, 4f, 0.18f)
        }
        var hitAny = false
        for (n in npcs) {
            if (n.dead || n.layer != currentLayer) continue
            val d = hypot(n.x - playerX, n.y - playerY)
            if (d <= range + n.role.radius) {
                val a = atan2(n.y - playerY, n.x - playerX)
                if (abs(normalizeAngle(a - angle)) < 1.0f || d < 26f) {
                    hitAny = true
                    if (element == "burn") n.burnTimer = 3f
                    if (element == "stun") n.stunTimer = 1.4f
                    if (element == "slow") n.slowTimer = 3f
                    damageNpc(n, damage, fromPlayer = true, isKarenSelfDefense = n.role == NpcRole.KAREN)
                }
            }
        }
        if (!hitAny) mineOrHarvestInFront(angle)
    }

    fun mineOrHarvestInFront(angle: Float) {
        mineSwingAnim = 0.20f
        attackCooldown = 0.26f
        val tx = ((playerX + cos(angle) * 28f) / TILE_SIZE).toInt()
        val ty = ((playerY + sin(angle) * 28f) / TILE_SIZE).toInt()
        val w = currentWorld
        val tObj = w.tileObj(tx, ty) ?: return
        val t = tObj.type

        if (!t.breakable) return
        SoundFx.mine()
        spawnParticle(tx * TILE_SIZE + 16f, ty * TILE_SIZE + 16f, 0xFFFDE047.toInt(), 3.5f, 0.25f)
        tObj.damage += 20
        if (tObj.damage >= t.hp) {
            when (t) {
                TileType.TREE -> { addItem(ItemType.WOOD, rng.nextLong(3, 7)); w.set(tx, ty, TileType.GRASS); spawnFloatingText(tx * 32f + 16f, ty * 32f, "+Wood", 0xFFD97706.toInt()) }
                TileType.ROCK -> { addItem(ItemType.STONE, rng.nextLong(2, 5)); w.set(tx, ty, if (currentLayer == MapLayer.MINE) TileType.MINE_FLOOR else TileType.GRASS) }
                TileType.COAL_ORE -> { addItem(ItemType.COAL, rng.nextLong(2, 5)); w.set(tx, ty, TileType.MINE_FLOOR); spawnFloatingText(tx * 32f + 16f, ty * 32f, "+Coal", 0xFFCBD5E1.toInt()) }
                TileType.IRON_ORE -> { addItem(ItemType.IRON, rng.nextLong(2, 4)); w.set(tx, ty, if (currentLayer == MapLayer.MINE) TileType.MINE_FLOOR else TileType.GRASS); spawnFloatingText(tx * 32f + 16f, ty * 32f, "+Iron", 0xFFF1F5F9.toInt()) }
                TileType.GOLD_ORE -> { addItem(ItemType.GOLD, rng.nextLong(1, 3)); w.set(tx, ty, TileType.MINE_FLOOR); spawnFloatingText(tx * 32f + 16f, ty * 32f, "+Gold!", 0xFFFACC15.toInt()) }
                TileType.DIAMOND_ORE -> { addItem(ItemType.DIAMOND, rng.nextLong(1, 3)); w.set(tx, ty, TileType.MINE_FLOOR); spawnFloatingText(tx * 32f + 16f, ty * 32f, "+DIAMOND!", 0xFF22D3EE.toInt()) }
                TileType.TITANIUM_ORE -> { addItem(ItemType.TITANIUM, rng.nextLong(1, 3)); w.set(tx, ty, TileType.MINE_FLOOR); spawnFloatingText(tx * 32f + 16f, ty * 32f, "+TITANIUM!", 0xFFA855F7.toInt()) }
                TileType.CROP_RIPE -> { addItem(ItemType.WHEAT, 3); addItem(ItemType.SEEDS, 2); w.set(tx, ty, TileType.CROP_GROWING); spawnFloatingText(tx * 32f + 16f, ty * 32f, "+Wheat", 0xFFFACC15.toInt()) }
                TileType.DVR_BOX -> {
                    w.set(tx, ty, TileType.STONE_FLOOR)
                    heatEvidence.localCctv = false
                    SoundFx.explosion()
                    unlockAchievement("no_witness")
                    showToast("LOCAL CCTV DVR SMASHED! Evidence wiped!", 0xFF34D399.toInt(), 3f)
                }
                else -> {
                    w.set(tx, ty, if (currentLayer == MapLayer.MINE) TileType.MINE_FLOOR else TileType.GRASS)
                    addItem(ItemType.STONE, 1)
                }
            }
        }
    }

    fun placeSelectedBlock() {
        val placeTile = selectedPlaceItem.placeTile ?: return
        val tx = ((playerX + cos(playerAngle) * 32f) / TILE_SIZE).toInt()
        val ty = ((playerY + sin(playerAngle) * 32f) / TILE_SIZE).toInt()
        val cur = currentWorld.get(tx, ty)
        if (cur.solid || cur == TileType.WATER) {
            showToast("Tile occupied!", 0xFFFBBF24.toInt(), 1.2f)
            return
        }
        if (!consumeItem(selectedPlaceItem, 1)) {
            showToast("Need more ${selectedPlaceItem.displayName}!", 0xFFFBBF24.toInt(), 1.5f)
            return
        }
        currentWorld.set(tx, ty, placeTile, playerPlaced = true)
        if (placeTile == TileType.CHEST) {
            chests.add(ChestData(tx, ty, currentLayer))
        }
        SoundFx.mine()
        spawnParticle(tx * 32f + 16f, ty * 32f + 16f, 0xFF34D399.toInt(), 4f, 0.25f)
    }

    fun forgeCustomWeapon(name: String): Boolean {
        val ironNeed = 4L
        val partNeed = 2L
        val coreNeed = if (forgeElement != ForgeElement.NONE) 1L else 0L
        if (getCount(ItemType.IRON) < ironNeed || getCount(ItemType.WEAPON_PART) < partNeed || getCount(ItemType.ENERGY_CORE) < coreNeed) {
            showToast("Need $ironNeed Iron, $partNeed Gun Parts${if (coreNeed > 0) ", 1 Energy Core" else ""}!", 0xFFFB7185.toInt(), 2.8f)
            return false
        }
        consumeItem(ItemType.IRON, ironNeed)
        consumeItem(ItemType.WEAPON_PART, partNeed)
        if (coreNeed > 0) consumeItem(ItemType.ENERGY_CORE, coreNeed)

        val cleanName = name.ifBlank { "${forgeElement.label} ${forgeFrame.label.substringBefore(" ")}" }
        val cw = CustomWeapon("cw_${System.currentTimeMillis()}", cleanName, forgeFrame, forgeBarrel, forgeElement)
        customWeapons.add(cw)
        selectedCustomWeaponIndex = customWeapons.lastIndex
        selectedHotbarIndex = 5
        SoundFx.victory()
        unlockAchievement("custom_gun")
        showToast("FORGED: $cleanName (${cw.damage} DMG)!", 0xFF22D3EE.toInt(), 3.2f)
        return true
    }

    // ===== SMART CONTEXT ACTION BUTTON =====
    fun currentContextAction(): ContextAction? {
        // 1. Inside a vehicle
        if (inVehicleId != null) {
            val v = vehicles.find { it.id == inVehicleId } ?: return null
            if (v.lockTrapActive) {
                return if (!v.windowBroken) {
                    ContextAction("SMASH GLASS ${(100 - v.windowIntegrity).toInt()}%", 0xFFEF4444.toInt(), "smash_window", (100f - v.windowIntegrity) / 100f)
                } else {
                    ContextAction("JUMP OUT!", 0xFF22C55E.toInt(), "jump_out")
                }
            }
            return ContextAction("EXIT CAR", 0xFF38BDF8.toInt(), "exit_car")
        }

        // 2. Nearby Vehicle
        val nearVeh = vehicles.find { currentLayer == MapLayer.OVERWORLD && hypot(it.x - playerX, it.y - playerY) < 46f }
        if (nearVeh != null) {
            return if (nearVeh.kind.isVoltXTrap) {
                ContextAction("STEAL VOLTX ⚡", 0xFFFACC15.toInt(), "enter_car")
            } else if (nearVeh.ownerIsNpc) {
                ContextAction("STEAL ${nearVeh.kind.displayName}", 0xFFF97316.toInt(), "enter_car")
            } else {
                ContextAction("RIDE ${nearVeh.kind.displayName}", 0xFF34D399.toInt(), "enter_car")
            }
        }

        // 3. Nearby interactable tile
        val ptx = (playerX / TILE_SIZE).toInt()
        val pty = (playerY / TILE_SIZE).toInt()
        for (dy in -1..1) {
            for (dx in -1..1) {
                val tx = ptx + dx
                val ty = pty + dy
                val t = currentWorld.get(tx, ty)
                when (t) {
                    TileType.MINE_ENTRANCE -> return ContextAction("ENTER MINE", 0xFF38BDF8.toInt(), "enter_mine")
                    TileType.MINE_EXIT -> return ContextAction("EXIT MINE", 0xFF38BDF8.toInt(), "exit_mine")
                    TileType.DVR_BOX -> return ContextAction("SMASH DVR", 0xFFEF4444.toInt(), "smash_dvr:$tx:$ty")
                    TileType.OUTFIT_RACK -> return ContextAction("SWAP OUTFIT", 0xFFA855F7.toInt(), "swap_outfit")
                    TileType.WORKBENCH -> return ContextAction("WEAPON FORGE", 0xFF22D3EE.toInt(), "open_forge")
                    TileType.SHOP_COUNTER -> return ContextAction("SHOP / SELL", 0xFF34D399.toInt(), "open_shop")
                    TileType.CHEST, TileType.RAIDER_VAULT -> {
                        val label = if (t == TileType.RAIDER_VAULT) "RAID VAULT" else "OPEN CHEST"
                        return ContextAction(label, 0xFFFACC15.toInt(), "open_chest:$tx:$ty")
                    }
                    TileType.BOSS_ALTAR -> return ContextAction("FIGHT DRAGON", 0xFFE879F9.toInt(), "summon_dragon")
                    TileType.SPIKE_TRAP -> {
                        val trap = traps.find { it.tx == tx && it.ty == ty && !it.disarmed && it.layer == currentLayer }
                        if (trap != null) return ContextAction("DISARM TRAP", 0xFFFBBF24.toInt(), "disarm:${trap.id}")
                    }
                    else -> {}
                }
            }
        }

        // 4. Nearby ripe crop quick-harvest or food eat
        return if (controlMode == ControlMode.MINE_BUILD) {
            ContextAction("PLACE ${selectedPlaceItem.displayName}", 0xFF34D399.toInt(), "place_block")
        } else null
    }

    fun triggerContextAction() {
        val action = currentContextAction() ?: return
        val id = action.actionId
        when {
            id == "smash_window" -> {
                val v = vehicles.find { it.id == inVehicleId } ?: return
                val power = if (getCount(ItemType.WINDOW_BREAKER) > 0) 34f else 18f
                v.windowIntegrity = (v.windowIntegrity - power).coerceAtLeast(0f)
                screenShake = 6f
                if (v.windowIntegrity <= 0f) {
                    v.windowBroken = true
                    SoundFx.glassShatter()
                    repeat(18) { spawnParticle(v.x, v.y, 0xFFE0F2FE.toInt(), 4f, 0.55f) }
                    showToast("GLASS SHATTERED! TAP JUMP OUT NOW!", 0xFF22C55E.toInt(), 2.5f)
                } else {
                    SoundFx.glassCrack()
                    repeat(7) { spawnParticle(v.x, v.y, 0xFFBAE6FD.toInt(), 3f, 0.35f) }
                }
            }
            id == "jump_out" -> {
                val v = vehicles.find { it.id == inVehicleId } ?: return
                v.isPlayerInside = false
                v.lockTrapActive = false
                inVehicleId = null
                val perp = v.angle + (PI / 2).toFloat()
                playerX = v.x + cos(perp) * 28f
                playerY = v.y + sin(perp) * 28f
                tumbleTimer = 0.45f
                tumbleVx = cos(perp) * 145f
                tumbleVy = sin(perp) * 145f
                damagePlayer(10, "JUMP ROLL!")
                SoundFx.victory()
                unlockAchievement("ev_escape")
                showToast("ESCAPED THE VOLTX EV! +Escape Legend!", 0xFF22C55E.toInt(), 3.2f)
            }
            id == "exit_car" -> {
                val v = vehicles.find { it.id == inVehicleId } ?: return
                v.isPlayerInside = false
                v.speed = 0f
                inVehicleId = null
                playerX = v.x + cos(v.angle + 1.57f) * 26f
                playerY = v.y + sin(v.angle + 1.57f) * 26f
            }
            id == "enter_car" -> {
                val v = vehicles.find { currentLayer == MapLayer.OVERWORLD && hypot(it.x - playerX, it.y - playerY) < 46f } ?: return
                v.isPlayerInside = true
                v.isNpcTraffic = false
                inVehicleId = v.id
                if (v.ownerIsNpc) {
                    v.stolenByPlayer = true
                    if (v.kind.isVoltXTrap) {
                        // ===== TRIGGER AUTO-LOCK EV TRAP! =====
                        v.lockTrapActive = true
                        v.windowIntegrity = 100f
                        v.windowBroken = false
                        SoundFx.siren()
                        wantedStars = max(wantedStars, 2)
                        heatEvidence.cloudCctv = true
                        heatEvidence.knowVehicle = true
                        heatEvidence.knowClothes = true
                        starVisual = WantedStarVisual.SOLID_WHITE
                        lastCrimeX = v.x; lastCrimeY = v.y
                        heatRadius = 360f; heatDecayTimer = 20f
                        showToast("⚠ VOLTX DOORS LOCKED! Auto-driving to Police! SMASH GLASS!", 0xFFEF4444.toInt(), 4.5f)
                    } else {
                        reportCrime("CAR THEFT", 1, v.x, v.y, noiseRadius = 220f)
                        showToast("Stole ${v.kind.displayName}!", 0xFFF97316.toInt(), 2.2f)
                    }
                }
            }
            id == "enter_mine" -> {
                currentLayer = MapLayer.MINE
                playerX = (mineExitTx + 1) * TILE_SIZE + 16f
                playerY = mineExitTy * TILE_SIZE + 16f
                showToast("Underground Mine — Mine Diamonds & Titanium!", 0xFF22D3EE.toInt(), 3f)
            }
            id == "exit_mine" -> {
                currentLayer = MapLayer.OVERWORLD
                playerX = mineEntryTx * TILE_SIZE + 16f
                playerY = (mineEntryTy + 1) * TILE_SIZE + 16f
                showToast("Back to Overworld!", 0xFF34D399.toInt(), 2f)
            }
            id.startsWith("smash_dvr:") -> {
                val parts = id.split(":")
                val tx = parts[1].toInt(); val ty = parts[2].toInt()
                overworld.set(tx, ty, TileType.STONE_FLOOR)
                heatEvidence.localCctv = false
                SoundFx.explosion()
                unlockAchievement("no_witness")
                showToast("LOCAL DVR DESTROYED! Camera evidence wiped!", 0xFF34D399.toInt(), 3f)
            }
            id == "swap_outfit" -> {
                val all = OutfitStyle.values()
                outfit = all[(outfit.ordinal + 1) % all.size]
                heatEvidence.knowClothes = false
                SoundFx.coin()
                showToast("Swapped to ${outfit.label}! Clothes Heat cleared.", 0xFFA855F7.toInt(), 2.8f)
            }
            id == "open_forge" -> activeModal = ActiveModal.FORGE
            id == "open_shop" -> activeModal = ActiveModal.CRAFT_SHOP
            id.startsWith("open_chest:") -> {
                val parts = id.split(":")
                val tx = parts[1].toInt(); val ty = parts[2].toInt()
                val chest = chests.find { it.tx == tx && it.ty == ty && it.layer == currentLayer }
                    ?: ChestData(tx, ty, currentLayer).also { chests.add(it) }
                if (chest.trapped && !chest.opened) {
                    if (consumeItem(ItemType.WIRE_CUTTERS, 1)) {
                        chest.trapped = false
                        showToast("Disarmed Vault Trap with Wire Cutters!", 0xFF34D399.toInt(), 2.6f)
                        SoundFx.coin()
                    } else {
                        chest.trapped = false
                        damagePlayer(24, "VAULT TRAP!")
                        SoundFx.explosion()
                        screenShake = 8f
                        showToast("TRAP TRIGGERED! (Bring Wire Cutters next time!)", 0xFFEF4444.toInt(), 3f)
                    }
                }
                if (chest.isVault && !chest.opened) {
                    chest.opened = true
                    unlockAchievement("vault_raid")
                }
                openChest = chest
                activeModal = ActiveModal.CHEST
            }
            id == "disarm:" || id.startsWith("disarm:") -> {
                val tid = id.substringAfter("disarm:").toInt()
                val trap = traps.find { it.id == tid } ?: return
                if (getCount(ItemType.WIRE_CUTTERS) > 0) {
                    trap.disarmed = true
                    overworld.set(trap.tx, trap.ty, TileType.STONE_FLOOR)
                    addItem(ItemType.WEAPON_PART, 1)
                    SoundFx.coin()
                    showToast("Trap disarmed! +1 Gun Part", 0xFF34D399.toInt(), 2f)
                } else {
                    showToast("Need Wire Cutters to disarm!", 0xFFFBBF24.toInt(), 2f)
                }
            }
            id == "summon_dragon" -> {
                val dragon = npcs.find { it.role == NpcRole.ELDER_DRAGON }
                if (dragon != null && dragon.dead) {
                    dragon.dead = false
                    dragon.hp = dragon.maxHp
                    dragon.x = 70f * TILE_SIZE
                    dragon.y = 50f * TILE_SIZE
                    activeBoss = dragon
                    SoundFx.explosion()
                    showToast("ELDER DRAGON AWAKENED!", 0xFFE879F9.toInt(), 3f)
                } else if (dragon != null) {
                    activeBoss = dragon
                    showToast("Defeat the Elder Dragon!", 0xFFE879F9.toInt(), 2.2f)
                }
            }
            id == "place_block" -> placeSelectedBlock()
        }
    }

    fun swapOutfitFromTrunk() {
        val all = OutfitStyle.values()
        outfit = all[(outfit.ordinal + 1) % all.size]
        heatEvidence.knowClothes = false
        showToast("Trunk Swap -> ${outfit.label}! Clothes Heat cleared!", 0xFFA855F7.toInt(), 2.5f)
    }

    fun toggleMask() {
        if (!wearingMask && getCount(ItemType.MASK) <= 0L) {
            showToast("Buy a Stealth Mask in Shop!", 0xFFFBBF24.toInt(), 2f)
            return
        }
        wearingMask = !wearingMask
        showToast(if (wearingMask) "Mask ON — harder to ID face!" else "Mask OFF", 0xFFCBD5E1.toInt(), 2f)
    }

    fun useFoodOrMed(item: ItemType) {
        when (item) {
            ItemType.BREAD -> if (consumeItem(item, 1)) {
                playerHunger = (playerHunger + 38f).coerceAtMost(100f)
                playerHp = (playerHp + 18).coerceAtMost(playerMaxHp)
                SoundFx.coin()
                spawnFloatingText(playerX, playerY - 22f, "+18 HP", 0xFF34D399.toInt())
            }
            ItemType.MEDKIT -> if (consumeItem(item, 1)) {
                playerHp = (playerHp + 70).coerceAtMost(playerMaxHp)
                SoundFx.coin()
                spawnFloatingText(playerX, playerY - 22f, "+70 HP", 0xFF22C55E.toInt())
            }
            else -> {}
        }
    }

    private fun spawnRaiderRaid() {
        if (currentLayer != MapLayer.OVERWORLD) return
        val baseId = (npcs.maxOfOrNull { it.id } ?: 100) + 1
        npcs.add(NpcEntity(baseId, NpcRole.RAIDER, 54f * TILE_SIZE, 24f * TILE_SIZE, targetX = 32f * TILE_SIZE, targetY = 27f * TILE_SIZE))
        npcs.add(NpcEntity(baseId + 1, NpcRole.RAIDER_RPG, 55f * TILE_SIZE, 25f * TILE_SIZE, targetX = 32f * TILE_SIZE, targetY = 27f * TILE_SIZE))
        SoundFx.alert()
        showToast("⚠ RAIDER RAID incoming from East highway!", 0xFFEF4444.toInt(), 4f)
    }

    private fun updateProjectiles(dt: Float) {
        val iter = projectiles.iterator()
        while (iter.hasNext()) {
            val pr = iter.next()
            pr.life -= dt
            pr.x += pr.vx * dt
            pr.y += pr.vy * dt
            val w = if (pr.layer == MapLayer.OVERWORLD) overworld else mine
            val tx = (pr.x / TILE_SIZE).toInt()
            val ty = (pr.y / TILE_SIZE).toInt()
            if (pr.life <= 0f || w.get(tx, ty).solid) {
                spawnParticle(pr.x, pr.y, pr.color, 3f, 0.2f)
                iter.remove()
                continue
            }

            if (pr.fromPlayer) {
                var hit = false
                for (n in npcs) {
                    if (n.dead || n.layer != pr.layer) continue
                    if (hypot(n.x - pr.x, n.y - pr.y) < n.role.radius + 6f) {
                        if (pr.element == "burn") n.burnTimer = 3f
                        if (pr.element == "stun" || pr.isTaser) n.stunTimer = 1.6f
                        if (pr.element == "slow") n.slowTimer = 3f
                        damageNpc(n, pr.damage, fromPlayer = true, isKarenSelfDefense = n.role == NpcRole.KAREN)
                        hit = true
                        break
                    }
                }
                if (hit) iter.remove()
            } else {
                if (pr.layer == currentLayer && hypot(playerX - pr.x, playerY - pr.y) < 13f) {
                    damagePlayer(pr.damage, if (pr.isTaser) "TASED!" else "-${pr.damage}")
                    iter.remove()
                }
            }
        }
    }

    private fun damageNpc(n: NpcEntity, dmg: Int, fromPlayer: Boolean, isKarenSelfDefense: Boolean) {
        n.hp -= dmg
        n.hitFlash = 0.14f
        spawnFloatingText(n.x, n.y - 18f, "-$dmg", 0xFFFDE047.toInt())
        spawnParticle(n.x, n.y, 0xFFEF4444.toInt(), 3.5f, 0.25f)

        if (fromPlayer && !isKarenSelfDefense) {
            if (n.role == NpcRole.VILLAGER || n.role == NpcRole.FARMER || n.role == NpcRole.SHOPKEEPER ||
                n.role == NpcRole.GUARDIAN_PATROL || n.role == NpcRole.GUARDIAN_HEAVY
            ) {
                val sev = if (n.hp <= 0) 3 else 2
                reportCrime(if (n.hp <= 0) "KILL" else "ASSAULT", sev, n.x, n.y, noiseRadius = 240f)
            }
        }

        if (n.hp <= 0) {
            n.dead = true
            repeat(12) { spawnParticle(n.x, n.y, 0xFFF97316.toInt(), 4.5f, 0.5f) }
            when (n.role) {
                NpcRole.KAREN -> {
                    addItem(ItemType.CASH, rng.nextLong(35, 85))
                    addItem(ItemType.COUPON, 2)
                    unlockAchievement("karen_ko")
                    showToast("KAREN DEFEATED — 0 STARS! (CCTV saw her start it!)", 0xFFF472B6.toInt(), 3.5f)
                }
                NpcRole.RAIDER, NpcRole.RAIDER_RPG -> {
                    addItem(ItemType.CASH, rng.nextLong(45, 110))
                    addItem(ItemType.AMMO, 18)
                    addItem(ItemType.WEAPON_PART, 1)
                    profileScore += 6
                }
                NpcRole.BOSS_DON_VIPER -> {
                    addItem(ItemType.CASH, 1200)
                    addItem(ItemType.DIAMOND, 10)
                    addItem(ItemType.ENERGY_CORE, 2)
                    addItem(ItemType.WEAPON_PART, 6)
                    unlockAchievement("viper_down")
                    SoundFx.victory()
                    showToast("DON VIPER DEFEATED! +\$1200 +10 Diamonds!", 0xFFC084FC.toInt(), 4.5f)
                }
                NpcRole.BOSS_CAPO_IRONJAW -> {
                    addItem(ItemType.CASH, 1600)
                    addItem(ItemType.TITANIUM, 12)
                    addItem(ItemType.ENERGY_CORE, 3)
                    addItem(ItemType.WEAPON_PART, 8)
                    unlockAchievement("capo_down")
                    SoundFx.victory()
                    showToast("CAPO IRONJAW DEFEATED! +\$1600 +12 Titanium!", 0xFFFB7185.toInt(), 4.5f)
                }
                NpcRole.ELDER_DRAGON -> {
                    addItem(ItemType.CASH, 2500)
                    addItem(ItemType.DRAGON_SCALE, 5)
                    addItem(ItemType.DIAMOND, 20)
                    unlockAchievement("dragon_slayer")
                    SoundFx.victory()
                    showToast("🏆 ELDER DRAGON SLAIN! YOU ARE A PIXEL LEGEND!", 0xFFFDE047.toInt(), 5f)
                }
                NpcRole.ZOMBIE -> {
                    addItem(ItemType.IRON, 1); addItem(ItemType.CASH, 25)
                }
                NpcRole.COW, NpcRole.CHICKEN -> {
                    addItem(ItemType.BREAD, 2)
                }
                else -> {}
            }
        }
    }

    private fun damagePlayer(dmg: Int, tag: String) {
        playerHp -= dmg
        playerHitFlash = 0.22f
        screenShake = max(screenShake, 4f)
        spawnFloatingText(playerX, playerY - 22f, tag, 0xFFEF4444.toInt())
        if (playerHp <= 0) {
            playerHp = playerMaxHp
            inVehicleId?.let { vid -> vehicles.find { it.id == vid }?.apply { isPlayerInside = false; lockTrapActive = false } }
            inVehicleId = null
            currentLayer = MapLayer.OVERWORLD
            playerX = 14f * TILE_SIZE
            playerY = 47f * TILE_SIZE
            wantedStars = 0
            starVisual = WantedStarVisual.NONE
            heatEvidence.clearAll()
            showToast("Respawned at your Kingdom! (All items kept!)", 0xFFFBBF24.toInt(), 3.2f)
        }
    }

    private fun spawnParticle(x: Float, y: Float, color: Int, size: Float, life: Float) {
        val a = rng.nextFloat() * (2f * PI.toFloat())
        val spd = rng.nextFloat() * 75f + 15f
        particles.add(Particle(x, y, cos(a) * spd, sin(a) * spd, color, size, life, life))
    }

    private fun spawnFloatingText(x: Float, y: Float, text: String, color: Int) {
        floatingTexts.add(FloatingText(x, y, text, color))
    }

    private fun updateParticles(dt: Float) {
        val it = particles.iterator()
        while (it.hasNext()) {
            val pt = it.next()
            pt.life -= dt
            pt.x += pt.vx * dt
            pt.y += pt.vy * dt
            pt.vx *= 0.92f; pt.vy *= 0.92f
            if (pt.life <= 0f) it.remove()
        }
    }

    private fun updateFloatingTexts(dt: Float) {
        val it = floatingTexts.iterator()
        while (it.hasNext()) {
            val ft = it.next()
            ft.life -= dt
            ft.y -= 28f * dt
            if (ft.life <= 0f) it.remove()
        }
    }

    private fun normalizeAngle(a: Float): Float {
        var r = a
        while (r > PI) r -= (2 * PI).toFloat()
        while (r < -PI) r += (2 * PI).toFloat()
        return r
    }

    private fun lerpAngle(a: Float, b: Float, t: Float): Float {
        return a + normalizeAngle(b - a) * t.coerceIn(0f, 1f)
    }
}
