package com.pixellaw.game

import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import kotlin.math.*
import kotlin.random.Random

class GameView(context: Context, val engine: GameEngine) : SurfaceView(context), SurfaceHolder.Callback, Runnable {
    private var gameThread: Thread? = null
    @Volatile private var running = false
    private val rng = Random(7)

    private val paint = Paint().apply { isAntiAlias = true }
    private val textPaint = Paint().apply { isAntiAlias = true; color = Color.WHITE; typeface = Typeface.MONOSPACE }
    private val boldPaint = Paint().apply { isAntiAlias = true; color = Color.WHITE; typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD) }

    // Screen dimensions
    private var sw = 1280f
    private var sh = 720f
    private var zoom = 1.65f

    // Touch controls tracking
    private var movePointerId = -1
    private var aimPointerId = -1
    private var moveOriginX = 0f
    private var moveOriginY = 0f
    private var aimOriginX = 0f
    private var aimOriginY = 0f
    private var moveKnobX = 0f
    private var moveKnobY = 0f
    private var aimKnobX = 0f
    private var aimKnobY = 0f

    // Clickable HUD regions rebuilt each frame
    private val hitButtons = mutableListOf<Pair<RectF, () -> Unit>>()
    private val modalButtons = mutableListOf<Pair<RectF, () -> Unit>>()

    private var customNameCounter = 1

    init {
        holder.addCallback(this)
        isFocusable = true
        PixelSprites.init()
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        running = true
        gameThread = Thread(this, "PixelLawLoop").apply { start() }
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        sw = width.toFloat()
        sh = height.toFloat()
        zoom = (sh / 380f).coerceIn(1.35f, 2.6f)
        moveOriginX = sh * 0.19f
        moveOriginY = sh * 0.77f
        aimOriginX = sw - sh * 0.19f
        aimOriginY = sh * 0.77f
        moveKnobX = moveOriginX; moveKnobY = moveOriginY
        aimKnobX = aimOriginX; aimKnobY = aimOriginY
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        running = false
        try { gameThread?.join(500) } catch (_: InterruptedException) {}
    }

    fun resumeGame() {
        if (!running && holder.surface.isValid) {
            running = true
            gameThread = Thread(this, "PixelLawLoop").apply { start() }
        }
    }

    fun pauseGame() {
        running = false
        try { gameThread?.join(400) } catch (_: InterruptedException) {}
    }

    override fun run() {
        var lastNs = System.nanoTime()
        while (running) {
            val nowNs = System.nanoTime()
            val dt = ((nowNs - lastNs) / 1_000_000_000.0).toFloat().coerceIn(0.001f, 0.05f)
            lastNs = nowNs

            engine.update(dt)

            val canvas = try { holder.lockCanvas() } catch (_: Throwable) { null }
            if (canvas != null) {
                try {
                    synchronized(holder) {
                        render(canvas)
                    }
                } finally {
                    try { holder.unlockCanvasAndPost(canvas) } catch (_: Throwable) {}
                }
            }

            val elapsedMs = (System.nanoTime() - nowNs) / 1_000_000L
            val sleepMs = (16L - elapsedMs).coerceAtLeast(1L)
            try { Thread.sleep(sleepMs) } catch (_: InterruptedException) {}
        }
    }

    private fun render(canvas: Canvas) {
        hitButtons.clear()
        modalButtons.clear()
        canvas.drawColor(0xFF0F172A.toInt())

        val w = engine.currentWorld
        val shakeX = if (engine.screenShake > 0f) (rng.nextFloat() - 0.5f) * engine.screenShake * 2f else 0f
        val shakeY = if (engine.screenShake > 0f) (rng.nextFloat() - 0.5f) * engine.screenShake * 2f else 0f

        canvas.save()
        canvas.translate(sw / 2f + shakeX, sh / 2f + shakeY)
        canvas.scale(zoom, zoom)
        canvas.translate(-engine.playerX, -engine.playerY)

        // 1. Visible tiles
        val halfW = sw / (2f * zoom) + TILE_SIZE * 2
        val halfH = sh / (2f * zoom) + TILE_SIZE * 2
        val minTx = floor((engine.playerX - halfW) / TILE_SIZE).toInt().coerceAtLeast(0)
        val maxTx = floor((engine.playerX + halfW) / TILE_SIZE).toInt().coerceAtMost(w.width - 1)
        val minTy = floor((engine.playerY - halfH) / TILE_SIZE).toInt().coerceAtLeast(0)
        val maxTy = floor((engine.playerY + halfH) / TILE_SIZE).toInt().coerceAtMost(w.height - 1)

        val dst = RectF()
        for (ty in minTy..maxTy) {
            for (tx in minTx..maxTx) {
                val tileObj = w.tiles[ty][tx]
                val x = tx * TILE_SIZE
                val y = ty * TILE_SIZE
                dst.set(x, y, x + TILE_SIZE + 0.5f, y + TILE_SIZE + 0.5f)
                canvas.drawBitmap(PixelSprites.tile(tileObj.type), null, dst, PixelSprites.pixelPaint)

                // Crack visual while mining
                if (tileObj.damage > 0) {
                    val ratio = (tileObj.damage.toFloat() / tileObj.type.hp).coerceIn(0f, 1f)
                    paint.color = Color.argb((ratio * 150).toInt(), 255, 255, 255)
                    canvas.drawRect(x + 4f, y + 4f, x + TILE_SIZE - 4f, y + TILE_SIZE - 4f, paint)
                }
            }
        }

        // World landmark signposts in Overworld
        if (engine.currentLayer == MapLayer.OVERWORLD) {
            drawWorldLabel(canvas, 14f * TILE_SIZE, 11.4f * TILE_SIZE, "POLICE DEPT", 0xFF60A5FA.toInt())
            drawWorldLabel(canvas, 33.5f * TILE_SIZE, 11.4f * TILE_SIZE, "PARKING LOT (VoltX ⚡)", 0xFFFACC15.toInt())
            drawWorldLabel(canvas, 45f * TILE_SIZE, 25.3f * TILE_SIZE, "SHOP & OUTFITS", 0xFF34D399.toInt())
            drawWorldLabel(canvas, 33f * TILE_SIZE, 25.3f * TILE_SIZE, "MARKET", 0xFFF472B6.toInt())
            drawWorldLabel(canvas, 14.5f * TILE_SIZE, 37.3f * TILE_SIZE, "YOUR KINGDOM", 0xFF38BDF8.toInt())
            drawWorldLabel(canvas, 46.5f * TILE_SIZE, 41.3f * TILE_SIZE, "MINE SHAFT ▼", 0xFFCBD5E1.toInt())
            drawWorldLabel(canvas, 69f * TILE_SIZE, 7.2f * TILE_SIZE, "RAIDER STRONGHOLD", 0xFFEF4444.toInt())
            drawWorldLabel(canvas, 69.5f * TILE_SIZE, 44.2f * TILE_SIZE, "ELDER DRAGON ARENA", 0xFFE879F9.toInt())

            // GTA 6 Red Heat Search Zone circle on ground when Wanted!
            if (engine.wantedStars > 0) {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 3f
                paint.color = 0x99EF4444.toInt()
                canvas.drawCircle(engine.lastCrimeX, engine.lastCrimeY, engine.heatRadius, paint)
                paint.style = Paint.Style.FILL
                paint.color = 0x16EF4444
                canvas.drawCircle(engine.lastCrimeX, engine.lastCrimeY, engine.heatRadius, paint)
            }

            // Sweeping CCTV Vision Cones
            for (cam in engine.cameras) {
                if (cam.disabled) continue
                drawCone(
                    canvas, cam.x, cam.y, cam.currentAngle, cam.rangePx, 0.42f,
                    when {
                        cam.alertFlash > 0f -> 0x55EF4444
                        cam.isCloud -> 0x353B82F6
                        else -> 0x3522C55E
                    }
                )
                // Camera mount dot
                paint.color = if (cam.isCloud) 0xFF3B82F6.toInt() else 0xFF22C55E.toInt()
                canvas.drawCircle(cam.x, cam.y, 5f, paint)
                paint.color = if (cam.alertFlash > 0f) 0xFFEF4444.toInt() else 0xFF0F172A.toInt()
                canvas.drawCircle(cam.x, cam.y, 2.5f, paint)
            }
        }

        // 2. Vehicles
        if (engine.currentLayer == MapLayer.OVERWORLD) {
            for (v in engine.vehicles) {
                PixelSprites.drawVehicle(canvas, v)
                if (v.kind.isVoltXTrap && !v.isPlayerInside) {
                    drawWorldLabel(canvas, v.x, v.y - 28f, "VoltX ⚡", 0xFFFACC15.toInt())
                }
            }
        }

        // 3. NPCs & Vision Cones for Raiders
        for (n in engine.npcs) {
            if (n.dead || n.layer != engine.currentLayer) continue
            if (n.role == NpcRole.RAIDER || n.role == NpcRole.RAIDER_RPG) {
                drawCone(canvas, n.x, n.y, n.angle, 130f, 0.65f, 0x22F97316)
            }
            val (body, head, hat) = npcColors(n.role)
            PixelSprites.drawCharacter(
                canvas, n.x, n.y,
                bodyColor = body, headColor = head, hatColor = hat,
                scale = if (n.role == NpcRole.BOSS_CAPO_IRONJAW) 1.32f else if (n.role == NpcRole.BOSS_DON_VIPER) 1.15f else 1f,
                hitFlash = n.hitFlash > 0f,
                facingAngle = n.angle,
                isKaren = n.role == NpcRole.KAREN,
                isGuardian = n.role == NpcRole.GUARDIAN_PATROL || n.role == NpcRole.GUARDIAN_HEAVY,
                isBoss = n.role == NpcRole.BOSS_DON_VIPER || n.role == NpcRole.BOSS_CAPO_IRONJAW,
                isDragon = n.role == NpcRole.ELDER_DRAGON,
                isAnimal = n.role == NpcRole.COW || n.role == NpcRole.CHICKEN,
                animalKind = n.role
            )

            // NPC HP bar if damaged
            if (n.hp < n.maxHp && n.role != NpcRole.ELDER_DRAGON && n.role != NpcRole.BOSS_DON_VIPER && n.role != NpcRole.BOSS_CAPO_IRONJAW) {
                val bw = 22f
                paint.color = 0xAA0F172A.toInt()
                canvas.drawRect(n.x - bw / 2f, n.y - 24f, n.x + bw / 2f, n.y - 20f, paint)
                paint.color = if (n.role == NpcRole.KAREN) 0xFFF472B6.toInt() else 0xFFEF4444.toInt()
                canvas.drawRect(n.x - bw / 2f, n.y - 24f, n.x - bw / 2f + bw * (n.hp.toFloat() / n.maxHp), n.y - 20f, paint)
            }

            // Speech bubble (Karen drama, Guardian "IGNORED (Cam)", Boss taunts)
            if (n.bubbleTimer > 0f && n.bubbleText.isNotEmpty()) {
                boldPaint.textSize = 9.5f
                boldPaint.textAlign = Paint.Align.CENTER
                val tw = boldPaint.measureText(n.bubbleText) + 10f
                val bx = n.x
                val by = n.y - (if (n.role == NpcRole.ELDER_DRAGON) 38f else 30f)
                paint.color = 0xDD0F172A.toInt()
                canvas.drawRoundRect(RectF(bx - tw / 2f, by - 11f, bx + tw / 2f, by + 3f), 4f, 4f, paint)
                boldPaint.color = n.bubbleColor
                canvas.drawText(n.bubbleText, bx, by - 1f, boldPaint)
            }
        }

        // 4. Player (if on foot)
        if (engine.inVehicleId == null) {
            PixelSprites.drawCharacter(
                canvas, engine.playerX, engine.playerY,
                bodyColor = engine.outfit.shirtColor,
                headColor = if (engine.wearingMask) 0xFF0F172A.toInt() else 0xFFFBD38D.toInt(),
                hatColor = if (engine.wearingMask) 0xFF020617.toInt() else 0xFF451A03.toInt(),
                hitFlash = engine.playerHitFlash > 0f,
                facingAngle = engine.playerAngle,
                crouching = engine.stealthMode
            )
            // Drawn weapon in hand
            paint.color = if (engine.mineSwingAnim > 0f) 0xFF22D3EE.toInt() else 0xFFE2E8F0.toInt()
            val wx = engine.playerX + cos(engine.playerAngle) * 14f
            val wy = engine.playerY + sin(engine.playerAngle) * 14f
            canvas.drawCircle(wx, wy, if (engine.mineSwingAnim > 0f) 5f else 3f, paint)

            // Build mode placement preview reticle
            if (engine.controlMode == ControlMode.MINE_BUILD) {
                val ptx = ((engine.playerX + cos(engine.playerAngle) * 32f) / TILE_SIZE).toInt()
                val pty = ((engine.playerY + sin(engine.playerAngle) * 32f) / TILE_SIZE).toInt()
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2f
                paint.color = 0xCC34D399.toInt()
                canvas.drawRect(ptx * TILE_SIZE, pty * TILE_SIZE, (ptx + 1) * TILE_SIZE, (pty + 1) * TILE_SIZE, paint)
                paint.style = Paint.Style.FILL
            }
        }

        // 5. Projectiles & Particles & Floating Text
        for (pr in engine.projectiles) {
            if (pr.layer != engine.currentLayer) continue
            paint.color = pr.color
            canvas.drawCircle(pr.x, pr.y, if (pr.damage >= 50) 4.2f else 3f, paint)
        }
        for (pt in engine.particles) {
            paint.color = pt.color
            paint.alpha = ((pt.life / pt.maxLife).coerceIn(0f, 1f) * 255).toInt()
            canvas.drawRect(pt.x - pt.size / 2f, pt.y - pt.size / 2f, pt.x + pt.size / 2f, pt.y + pt.size / 2f, paint)
        }
        paint.alpha = 255
        for (ft in engine.floatingTexts) {
            boldPaint.textSize = 11f
            boldPaint.textAlign = Paint.Align.CENTER
            boldPaint.color = ft.color
            boldPaint.alpha = ((ft.life / ft.maxLife).coerceIn(0f, 1f) * 255).toInt()
            canvas.drawText(ft.text, ft.x, ft.y, boldPaint)
        }
        boldPaint.alpha = 255

        canvas.restore()

        // 6. Night / Mine Atmosphere + Rain overlay
        val dark = if (engine.currentLayer == MapLayer.MINE) 55 else engine.darknessAlpha()
        if (dark > 0) {
            paint.color = Color.argb(dark, 10, 18, 40)
            canvas.drawRect(0f, 0f, sw, sh, paint)
        }
        if (engine.isRaining && engine.currentLayer == MapLayer.OVERWORLD) {
            paint.color = 0x5593C5FD
            paint.strokeWidth = 2f
            val t = (System.currentTimeMillis() % 600L) / 600f
            for (i in 0 until 28) {
                val rx = ((i * 97f + t * 180f) % sw)
                val ry = ((i * 173f + t * 720f) % sh)
                canvas.drawLine(rx, ry, rx - 8f, ry + 18f, paint)
            }
        }

        // Urgent VoltX EV Lock Trap pulsing red border!
        val insideVoltX = engine.vehicles.find { it.id == engine.inVehicleId && it.lockTrapActive }
        if (insideVoltX != null) {
            val pulse = ((System.currentTimeMillis() / 160) % 2L == 0L)
            if (pulse) {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 18f
                paint.color = 0xCCEF4444.toInt()
                canvas.drawRect(0f, 0f, sw, sh, paint)
                paint.style = Paint.Style.FILL
            }
            drawPill(canvas, sw / 2f - 210f, sh * 0.14f, 420f, 38f, 0xEE7F1D1D.toInt(), 0xFFEF4444.toInt())
            boldPaint.textSize = 17f; boldPaint.textAlign = Paint.Align.CENTER; boldPaint.color = 0xFFFDE047.toInt()
            canvas.drawText("⚠ VOLTX LOCKED → POLICE STATION! SMASH GLASS!", sw / 2f, sh * 0.14f + 25f, boldPaint)
        }

        // 7. HUD
        drawHud(canvas)

        // 8. Active Modal Panels
        if (engine.activeModal != ActiveModal.NONE) {
            drawModal(canvas)
        }
    }

    private fun drawWorldLabel(canvas: Canvas, x: Float, y: Float, text: String, color: Int) {
        boldPaint.textSize = 9.5f
        boldPaint.textAlign = Paint.Align.CENTER
        val tw = boldPaint.measureText(text) + 8f
        paint.color = 0x990F172A.toInt()
        canvas.drawRoundRect(RectF(x - tw / 2f, y - 9f, x + tw / 2f, y + 3f), 3f, 3f, paint)
        boldPaint.color = color
        canvas.drawText(text, x, y + 0.5f, boldPaint)
    }

    private fun drawCone(canvas: Canvas, x: Float, y: Float, angle: Float, range: Float, halfSpread: Float, color: Int) {
        val path = Path()
        path.moveTo(x, y)
        val steps = 8
        for (i in 0..steps) {
            val a = angle - halfSpread + (halfSpread * 2f * i / steps)
            path.lineTo(x + cos(a) * range, y + sin(a) * range)
        }
        path.close()
        paint.color = color
        canvas.drawPath(path, paint)
    }

    private fun npcColors(role: NpcRole): Triple<Int, Int, Int?> = when (role) {
        NpcRole.VILLAGER -> Triple(0xFF3B82F6.toInt(), 0xFFFBD38D.toInt(), 0xFF78350F.toInt())
        NpcRole.FARMER -> Triple(0xFF16A34A.toInt(), 0xFFFBD38D.toInt(), 0xFFFACC15.toInt())
        NpcRole.SHOPKEEPER -> Triple(0xFF10B981.toInt(), 0xFFFBD38D.toInt(), 0xFFFFFFFF.toInt())
        NpcRole.KAREN -> Triple(0xFFEC4899.toInt(), 0xFFFEE2E2.toInt(), 0xFFFDE047.toInt())
        NpcRole.GUARDIAN_PATROL -> Triple(0xFF1D4ED8.toInt(), 0xFF94A3B8.toInt(), 0xFF0F172A.toInt())
        NpcRole.GUARDIAN_HEAVY -> Triple(0xFF0F172A.toInt(), 0xFFCBD5E1.toInt(), 0xFF38BDF8.toInt())
        NpcRole.RAIDER -> Triple(0xFF7F1D1D.toInt(), 0xFFFCA5A5.toInt(), 0xFF111827.toInt())
        NpcRole.RAIDER_RPG -> Triple(0xFF9A3412.toInt(), 0xFFFDBA74.toInt(), 0xFF0F172A.toInt())
        NpcRole.BOSS_DON_VIPER -> Triple(0xFF581C87.toInt(), 0xFFE9D5FF.toInt(), 0xFF1E1B4B.toInt())
        NpcRole.BOSS_CAPO_IRONJAW -> Triple(0xFF991B1B.toInt(), 0xFFD1D5DB.toInt(), 0xFF450A0A.toInt())
        NpcRole.ZOMBIE -> Triple(0xFF166534.toInt(), 0xFF4ADE80.toInt(), null)
        else -> Triple(0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), null)
    }

    private fun drawPill(canvas: Canvas, x: Float, y: Float, w: Float, h: Float, fill: Int, stroke: Int) {
        val r = RectF(x, y, x + w, y + h)
        paint.color = fill
        canvas.drawRoundRect(r, 10f, 10f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        paint.color = stroke
        canvas.drawRoundRect(r, 10f, 10f, paint)
        paint.style = Paint.Style.FILL
    }

    private fun drawButton(canvas: Canvas, x: Float, y: Float, w: Float, h: Float, label: String, bg: Int, border: Int, onClick: () -> Unit) {
        drawPill(canvas, x, y, w, h, bg, border)
        boldPaint.textSize = (h * 0.36f).coerceIn(12f, 18f)
        boldPaint.textAlign = Paint.Align.CENTER
        boldPaint.color = Color.WHITE
        canvas.drawText(label, x + w / 2f, y + h / 2f + boldPaint.textSize * 0.35f, boldPaint)
        hitButtons.add(RectF(x, y, x + w, y + h) to onClick)
    }

    private fun drawHud(canvas: Canvas) {
        // ===== TOP-LEFT: Player Stats =====
        drawPill(canvas, 14f, 12f, 240f, 92f, 0xCC0F172A.toInt(), 0xFF334155.toInt())
        // HP Bar
        paint.color = 0xFF1E293B.toInt()
        canvas.drawRect(26f, 24f, 200f, 38f, paint)
        paint.color = 0xFFEF4444.toInt()
        canvas.drawRect(26f, 24f, 26f + 174f * (engine.playerHp.toFloat() / engine.playerMaxHp), 38f, paint)
        boldPaint.textSize = 11f; boldPaint.textAlign = Paint.Align.LEFT; boldPaint.color = Color.WHITE
        canvas.drawText("HP ${engine.playerHp}/${engine.playerMaxHp}", 32f, 35f, boldPaint)

        // Hunger Bar
        paint.color = 0xFF1E293B.toInt()
        canvas.drawRect(26f, 44f, 200f, 56f, paint)
        paint.color = 0xFFF59E0B.toInt()
        canvas.drawRect(26f, 44f, 26f + 174f * (engine.playerHunger / 100f), 56f, paint)
        canvas.drawText("FOOD ${engine.playerHunger.toInt()}%", 32f, 54f, boldPaint)

        // Cash + Day + Zone + Profile
        boldPaint.color = 0xFF34D399.toInt()
        boldPaint.textSize = 14f
        canvas.drawText("\$${formatStackCount(engine.cash)}", 208f, 38f, boldPaint)
        textPaint.textSize = 11.5f; textPaint.textAlign = Paint.Align.LEFT; textPaint.color = 0xFFE2E8F0.toInt()
        canvas.drawText("Day ${engine.dayNumber} • ${engine.zoneName()}", 26f, 75f, textPaint)
        boldPaint.textSize = 11f; boldPaint.color = engine.criminalProfile.color
        canvas.drawText("Profile: ${engine.criminalProfile.label}  |  Ammo: ${formatStackCount(engine.getCount(ItemType.AMMO))}", 26f, 94f, boldPaint)

        // ===== TOP-RIGHT: GTA 6-Style Wanted Stars + Heat Icons + Mini-Map =====
        val starBoxW = 215f
        val starBoxX = sw - starBoxW - 14f
        drawPill(canvas, starBoxX, 12f, starBoxW, 66f, 0xCC0F172A.toInt(), if (engine.wantedStars > 0) 0xFFEF4444.toInt() else 0xFF334155.toInt())
        val blinkOn = ((System.currentTimeMillis() / 240) % 2L == 0L)
        for (i in 0 until 6) {
            val sx = starBoxX + 22f + i * 31f
            val sy = 34f
            val active = i < engine.wantedStars
            if (!active) {
                paint.color = 0x44475569
                canvas.drawCircle(sx, sy, 8f, paint)
            } else {
                val (col, hollow) = when (engine.starVisual) {
                    WantedStarVisual.HOLLOW_WHITE -> 0xFFFFFFFF.toInt() to true
                    WantedStarVisual.SOLID_WHITE -> 0xFFFFFFFF.toInt() to false
                    WantedStarVisual.FLASHING_GREY -> (if (blinkOn) 0xFF94A3B8.toInt() else 0x44475569) to false
                    WantedStarVisual.RED_SEARCH -> (if (blinkOn) 0xFFEF4444.toInt() else 0xFF991B1B.toInt()) to false
                    else -> 0xFFFACC15.toInt() to false
                }
                paint.color = col
                paint.style = if (hollow) Paint.Style.STROKE else Paint.Style.FILL
                paint.strokeWidth = 3f
                drawStarShape(canvas, sx, sy, 10f, 4.8f)
                paint.style = Paint.Style.FILL
            }
        }
        // Heat evidence icon chips!
        val evChips = buildList {
            if (engine.heatEvidence.knowFace) add("FACE" to 0xFFEF4444.toInt())
            if (engine.heatEvidence.knowClothes) add("CLTH" to 0xFFF97316.toInt())
            if (engine.heatEvidence.knowVehicle) add("CAR" to 0xFFFACC15.toInt())
            if (engine.heatEvidence.knowWeapon) add("GUN" to 0xFFA855F7.toInt())
            if (engine.heatEvidence.localCctv) add("L-CAM" to 0xFF22C55E.toInt())
            if (engine.heatEvidence.cloudCctv) add("C-CAM" to 0xFF3B82F6.toInt())
        }
        var cx = starBoxX + 10f
        textPaint.textSize = 9.5f; textPaint.textAlign = Paint.Align.LEFT
        if (evChips.isEmpty()) {
            textPaint.color = 0xFF94A3B8.toInt()
            canvas.drawText("CLEAN — NO WITNESS / HEAT", cx, 64f, textPaint)
        } else {
            for ((lbl, col) in evChips.take(5)) {
                paint.color = col
                canvas.drawRoundRect(RectF(cx, 51f, cx + 36f, 67f), 4f, 4f, paint)
                boldPaint.textSize = 8.5f; boldPaint.color = 0xFF0F172A.toInt(); boldPaint.textAlign = Paint.Align.CENTER
                canvas.drawText(lbl, cx + 18f, 62f, boldPaint)
                cx += 40f
            }
        }

        // Compact Mini-Map Radar (tap to open big Map!)
        val mmSize = 86f
        val mmX = sw - mmSize - 14f
        val mmY = 86f
        drawPill(canvas, mmX, mmY, mmSize, mmSize, 0xCC0F172A.toInt(), 0xFF475569.toInt())
        hitButtons.add(RectF(mmX, mmY, mmX + mmSize, mmY + mmSize) to { engine.activeModal = ActiveModal.MAP })
        if (engine.currentLayer == MapLayer.OVERWORLD) {
            val sx = mmSize / (engine.overworld.width * TILE_SIZE)
            val sy = mmSize / (engine.overworld.height * TILE_SIZE)
            // Landmarks on minimap
            paint.color = 0xFF3B82F6.toInt(); canvas.drawRect(mmX + 8 * 32 * sx, mmY + 12 * 32 * sy, mmX + 20 * 32 * sx, mmY + 20 * 32 * sy, paint)
            paint.color = 0xFFFACC15.toInt(); canvas.drawRect(mmX + 26 * 32 * sx, mmY + 12 * 32 * sy, mmX + 41 * 32 * sx, mmY + 20 * 32 * sy, paint)
            paint.color = 0xFF34D399.toInt(); canvas.drawRect(mmX + 6 * 32 * sx, mmY + 38 * 32 * sy, mmX + 22 * 32 * sx, mmY + 52 * 32 * sy, paint)
            paint.color = 0xFFEF4444.toInt(); canvas.drawRect(mmX + 59 * 32 * sx, mmY + 8 * 32 * sy, mmX + 79 * 32 * sx, mmY + 36 * 32 * sy, paint)
            paint.color = 0xFFE879F9.toInt(); canvas.drawRect(mmX + 63 * 32 * sx, mmY + 45 * 32 * sy, mmX + 75 * 32 * sx, mmY + 55 * 32 * sy, paint)
            // Heat search circle (no omniscient cops!)
            if (engine.wantedStars > 0) {
                paint.style = Paint.Style.STROKE; paint.color = 0xFFEF4444.toInt(); paint.strokeWidth = 2f
                canvas.drawCircle(mmX + engine.lastCrimeX * sx, mmY + engine.lastCrimeY * sy, engine.heatRadius * sx, paint)
                paint.style = Paint.Style.FILL
            }
            // Player arrow
            paint.color = Color.WHITE
            canvas.drawCircle(mmX + engine.playerX * sx, mmY + engine.playerY * sy, 3.5f, paint)
        } else {
            boldPaint.textSize = 11f; boldPaint.textAlign = Paint.Align.CENTER; boldPaint.color = 0xFF38BDF8.toInt()
            canvas.drawText("MINE", mmX + mmSize / 2f, mmY + mmSize / 2f, boldPaint)
        }

        // ===== BOSS HP BAR =====
        engine.activeBoss?.let { b ->
            if (!b.dead) {
                val bw = 360f
                val bx = sw / 2f - bw / 2f
                drawPill(canvas, bx, 14f, bw, 38f, 0xDD1E1B4B.toInt(), 0xFFE879F9.toInt())
                paint.color = 0xFFEC4899.toInt()
                canvas.drawRect(bx + 10f, 34f, bx + 10f + (bw - 20f) * (b.hp.toFloat() / b.maxHp), 44f, paint)
                boldPaint.textSize = 12f; boldPaint.textAlign = Paint.Align.CENTER; boldPaint.color = Color.WHITE
                val name = when (b.role) {
                    NpcRole.BOSS_DON_VIPER -> "MAFIA BOSS: DON VIPER"
                    NpcRole.BOSS_CAPO_IRONJAW -> "MAFIA BOSS: BIG CAPO IRONJAW"
                    else -> "PIXEL ELDER DRAGON"
                }
                canvas.drawText("$name  ${b.hp}/${b.maxHp}", sw / 2f, 29f, boldPaint)
            }
        }

        // ===== TOAST NOTIFICATION =====
        if (engine.toastTimer > 0f && engine.toastText.isNotEmpty()) {
            boldPaint.textSize = 14f
            boldPaint.textAlign = Paint.Align.CENTER
            val tw = (boldPaint.measureText(engine.toastText) + 32f).coerceAtMost(sw - 60f)
            drawPill(canvas, sw / 2f - tw / 2f, sh * 0.21f, tw, 34f, 0xDD0F172A.toInt(), engine.toastColor)
            boldPaint.color = engine.toastColor
            canvas.drawText(engine.toastText, sw / 2f, sh * 0.21f + 22f, boldPaint)
        }

        // ===== LEFT MENU BUTTON STACK =====
        var by = 116f
        val bx = 14f
        val btnW = 86f
        val btnH = 34f
        drawButton(canvas, bx, by, btnW, btnH, "BAG ∞", 0xCC1E293B.toInt(), 0xFF34D399.toInt()) { engine.activeModal = ActiveModal.BAG }; by += 40f
        drawButton(canvas, bx, by, btnW, btnH, "FORGE", 0xCC1E293B.toInt(), 0xFF22D3EE.toInt()) { engine.activeModal = ActiveModal.FORGE }; by += 40f
        drawButton(canvas, bx, by, btnW, btnH, "SHOP", 0xCC1E293B.toInt(), 0xFFFACC15.toInt()) { engine.activeModal = ActiveModal.CRAFT_SHOP }; by += 40f
        drawButton(canvas, bx, by, btnW, btnH, if (engine.controlMode == ControlMode.COMBAT) "COMBAT" else "BUILD", 0xCC1E293B.toInt(), if (engine.controlMode == ControlMode.COMBAT) 0xFFEF4444.toInt() else 0xFF34D399.toInt()) {
            engine.controlMode = if (engine.controlMode == ControlMode.COMBAT) ControlMode.MINE_BUILD else ControlMode.COMBAT
        }; by += 40f
        drawButton(canvas, bx, by, btnW, btnH, if (engine.stealthMode) "SNEAK ON" else "SNEAK", if (engine.stealthMode) 0xCC064E3B.toInt() else 0xCC1E293B.toInt(), 0xFF60A5FA.toInt()) {
            engine.stealthMode = !engine.stealthMode
        }; by += 40f
        drawButton(canvas, bx, by, btnW, btnH, if (engine.wearingMask) "MASK ON" else "MASK", if (engine.wearingMask) 0xCC581C87.toInt() else 0xCC1E293B.toInt(), 0xFFA855F7.toInt()) {
            engine.toggleMask()
        }

        // Top-center mini utility pills (Awards / Mute / Trunk swap if in car)
        drawButton(canvas, 264f, 12f, 82f, 32f, "TROPHY", 0xCC1E293B.toInt(), 0xFFFDE047.toInt()) { engine.activeModal = ActiveModal.ACHIEVEMENTS }
        drawButton(canvas, 354f, 12f, 68f, 32f, if (SoundFx.muted) "SFX OFF" else "SFX ON", 0xCC1E293B.toInt(), 0xFF64748B.toInt()) { SoundFx.muted = !SoundFx.muted }
        if (engine.inVehicleId != null && insideVoltXOrNormal() == false) {
            drawButton(canvas, 430f, 12f, 112f, 32f, "TRUNK OUTFIT", 0xCC581C87.toInt(), 0xFFC084FC.toInt()) { engine.swapOutfitFromTrunk() }
        }

        // ===== BOTTOM HOTBAR =====
        val slots = 6
        val slotW = 72f
        val gap = 6f
        val hbW = slots * slotW + (slots - 1) * gap
        val hbX = sw / 2f - hbW / 2f
        val hbY = sh - 68f
        val labels = listOf("PICK", "SWORD", "SIL-9", "SMG", "SHOTG", if (engine.customWeapons.isNotEmpty()) "CUSTOM" else "SNIPER")
        for (i in 0 until slots) {
            val sx = hbX + i * (slotW + gap)
            val sel = engine.selectedHotbarIndex == i
            drawPill(canvas, sx, hbY, slotW, 54f, if (sel) 0xEE0EA5E9.toInt() else 0xCC0F172A.toInt(), if (sel) 0xFFFDE047.toInt() else 0xFF475569.toInt())
            boldPaint.textSize = 11f; boldPaint.textAlign = Paint.Align.CENTER; boldPaint.color = Color.WHITE
            canvas.drawText(labels[i], sx + slotW / 2f, hbY + 33f, boldPaint)
            hitButtons.add(RectF(sx, hbY, sx + slotW, hbY + 54f) to {
                engine.selectedHotbarIndex = i
                if (i == 0) engine.controlMode = ControlMode.MINE_BUILD else engine.controlMode = ControlMode.COMBAT
            })
        }

        // ===== CONTEXT ACTION BUTTON =====
        val act = engine.currentContextAction()
        if (act != null) {
            val aw = 210f
            val ah = 54f
            val ax = sw / 2f - aw / 2f
            val ay = hbY - 68f
            drawPill(canvas, ax, ay, aw, ah, 0xEE0F172A.toInt(), act.accentColor)
            if (act.progress >= 0f) {
                paint.color = act.accentColor
                canvas.drawRoundRect(RectF(ax + 4f, ay + 4f, ax + 4f + (aw - 8f) * act.progress.coerceIn(0f, 1f), ay + ah - 4f), 8f, 8f, paint)
            }
            boldPaint.textSize = 15f; boldPaint.textAlign = Paint.Align.CENTER; boldPaint.color = Color.WHITE
            canvas.drawText(act.label, ax + aw / 2f, ay + 33f, boldPaint)
            hitButtons.add(RectF(ax, ay, ax + aw, ay + ah) to { engine.triggerContextAction() })
        }

        // ===== VIRTUAL JOYSTICKS =====
        drawJoystick(canvas, moveOriginX, moveOriginY, moveKnobX, moveKnobY, 0x6638BDF8, "MOVE")
        drawJoystick(canvas, aimOriginX, aimOriginY, aimKnobX, aimKnobY, if (engine.controlMode == ControlMode.COMBAT) 0x66EF4444 else 0x6634D399, if (engine.controlMode == ControlMode.COMBAT) "FIRE" else "MINE")
    }

    private fun insideVoltXOrNormal(): Boolean {
        val v = engine.vehicles.find { it.id == engine.inVehicleId } ?: return false
        return v.lockTrapActive
    }

    private fun drawJoystick(canvas: Canvas, ox: Float, oy: Float, kx: Float, ky: Float, col: Int, label: String) {
        paint.color = 0x330F172A
        canvas.drawCircle(ox, oy, 64f, paint)
        paint.style = Paint.Style.STROKE; paint.strokeWidth = 3f; paint.color = col
        canvas.drawCircle(ox, oy, 64f, paint)
        paint.style = Paint.Style.FILL
        paint.color = col
        canvas.drawCircle(kx, ky, 26f, paint)
        boldPaint.textSize = 11f; boldPaint.textAlign = Paint.Align.CENTER; boldPaint.color = 0xCCFFFFFF.toInt()
        canvas.drawText(label, ox, oy + 50f, boldPaint)
    }

    private fun drawStarShape(canvas: Canvas, cx: Float, cy: Float, outerR: Float, innerR: Float) {
        val path = Path()
        for (i in 0 until 10) {
            val r = if (i % 2 == 0) outerR else innerR
            val a = -PI / 2 + i * PI / 5
            val x = (cx + cos(a) * r).toFloat()
            val y = (cy + sin(a) * r).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        canvas.drawPath(path, paint)
    }

    private fun modalBtn(canvas: Canvas, x: Float, y: Float, w: Float, h: Float, label: String, bg: Int, border: Int, onClick: () -> Unit) {
        drawPill(canvas, x, y, w, h, bg, border)
        boldPaint.textSize = (h * 0.35f).coerceIn(11f, 16f)
        boldPaint.textAlign = Paint.Align.CENTER
        boldPaint.color = Color.WHITE
        canvas.drawText(label, x + w / 2f, y + h / 2f + boldPaint.textSize * 0.34f, boldPaint)
        modalButtons.add(RectF(x, y, x + w, y + h) to onClick)
    }

    private fun drawModal(canvas: Canvas) {
        canvas.drawColor(0xAA020617.toInt())
        val mw = (sw * 0.80f).coerceAtMost(840f)
        val mh = (sh * 0.82f).coerceAtMost(540f)
        val mx = sw / 2f - mw / 2f
        val my = sh / 2f - mh / 2f
        drawPill(canvas, mx, my, mw, mh, 0xF50F172A.toInt(), 0xFF38BDF8.toInt())

        if (engine.activeModal != ActiveModal.ARRESTED) {
            modalBtn(canvas, mx + mw - 54f, my + 10f, 44f, 34f, "✕", 0xFF7F1D1D.toInt(), 0xFFEF4444.toInt()) {
                engine.activeModal = ActiveModal.NONE
            }
        }

        when (engine.activeModal) {
            ActiveModal.BAG -> drawBagModal(canvas, mx, my, mw, mh)
            ActiveModal.FORGE -> drawForgeModal(canvas, mx, my, mw, mh)
            ActiveModal.CRAFT_SHOP -> drawShopModal(canvas, mx, my, mw, mh)
            ActiveModal.CHEST -> drawChestModal(canvas, mx, my, mw, mh)
            ActiveModal.ARRESTED -> drawArrestModal(canvas, mx, my, mw, mh)
            ActiveModal.ACHIEVEMENTS -> drawAchievementsModal(canvas, mx, my, mw, mh)
            ActiveModal.MAP -> drawMapModal(canvas, mx, my, mw, mh)
            else -> {}
        }
    }

    private fun drawBagModal(canvas: Canvas, mx: Float, my: Float, mw: Float, mh: Float) {
        boldPaint.textSize = 20f; boldPaint.textAlign = Paint.Align.LEFT; boldPaint.color = 0xFF34D399.toInt()
        canvas.drawText("UNLIMITED STACK BAG  (NO 64 LIMIT!)", mx + 22f, my + 34f, boldPaint)
        textPaint.textSize = 12f; textPaint.color = 0xFFCBD5E1.toInt()
        canvas.drawText("Tap Bread/Medkit to use • Tap Blocks to select for BUILD mode • Cash: \$${formatStackCount(engine.cash)}", mx + 22f, my + 54f, textPaint)

        val entries = engine.inventory.entries.filter { it.value > 0L }
        val cols = 6
        val cw = (mw - 48f) / cols
        val ch = 66f
        val startX = mx + 20f
        val startY = my + 70f
        val dst = RectF()
        entries.take(24).forEachIndexed { idx, (item, count) ->
            val r = idx / cols
            val c = idx % cols
            val ix = startX + c * cw + 4f
            val iy = startY + r * (ch + 6f)
            val sel = engine.selectedPlaceItem == item
            drawPill(canvas, ix, iy, cw - 8f, ch, if (sel) 0xFF0C4A6E.toInt() else 0xFF1E293B.toInt(), if (sel) 0xFFFDE047.toInt() else 0xFF475569.toInt())
            dst.set(ix + 8f, iy + 8f, ix + 38f, iy + 38f)
            canvas.drawBitmap(PixelSprites.item(item), null, dst, PixelSprites.pixelPaint)
            boldPaint.textSize = 15f; boldPaint.textAlign = Paint.Align.RIGHT; boldPaint.color = 0xFFFDE047.toInt()
            canvas.drawText(formatStackCount(count), ix + cw - 16f, iy + 28f, boldPaint)
            textPaint.textSize = 10.5f; textPaint.textAlign = Paint.Align.LEFT; textPaint.color = Color.WHITE
            canvas.drawText(item.displayName, ix + 8f, iy + 54f, textPaint)
            modalButtons.add(RectF(ix, iy, ix + cw - 8f, iy + ch) to {
                when {
                    item == ItemType.BREAD || item == ItemType.MEDKIT -> engine.useFoodOrMed(item)
                    item.placeTile != null -> {
                        engine.selectedPlaceItem = item
                        engine.controlMode = ControlMode.MINE_BUILD
                        engine.activeModal = ActiveModal.NONE
                        engine.showToast("BUILD: ${item.displayName}", 0xFF34D399.toInt(), 1.8f)
                    }
                }
            })
        }
    }

    private fun drawForgeModal(canvas: Canvas, mx: Float, my: Float, mw: Float, mh: Float) {
        boldPaint.textSize = 20f; boldPaint.textAlign = Paint.Align.LEFT; boldPaint.color = 0xFF22D3EE.toInt()
        canvas.drawText("CUSTOM WEAPON FORGE  (ZERO MODS!)", mx + 22f, my + 34f, boldPaint)
        textPaint.textSize = 12f; textPaint.color = 0xFFCBD5E1.toInt()
        canvas.drawText("Cost: 4 Iron + 2 Gun Parts + 1 Energy Core (for element)  |  Have: Iron=${engine.getCount(ItemType.IRON)} Parts=${engine.getCount(ItemType.WEAPON_PART)} Core=${engine.getCount(ItemType.ENERGY_CORE)}", mx + 22f, my + 56f, textPaint)

        var y = my + 78f
        boldPaint.textSize = 13f; boldPaint.color = 0xFFFDE047.toInt(); canvas.drawText("1. FRAME:", mx + 22f, y + 18f, boldPaint)
        var fx = mx + 120f
        for (f in ForgeFrame.values()) {
            val sel = engine.forgeFrame == f
            modalBtn(canvas, fx, y, 128f, 34f, f.label, if (sel) 0xFF0369A1.toInt() else 0xFF1E293B.toInt(), if (sel) 0xFFFDE047.toInt() else 0xFF475569.toInt()) { engine.forgeFrame = f }
            fx += 134f
        }
        y += 48f
        boldPaint.textSize = 13f; boldPaint.color = 0xFFFDE047.toInt(); boldPaint.textAlign = Paint.Align.LEFT
        canvas.drawText("2. BARREL:", mx + 22f, y + 18f, boldPaint)
        fx = mx + 120f
        for (b in ForgeBarrel.values()) {
            val sel = engine.forgeBarrel == b
            modalBtn(canvas, fx, y, 155f, 34f, b.label, if (sel) 0xFF0369A1.toInt() else 0xFF1E293B.toInt(), if (sel) 0xFFFDE047.toInt() else 0xFF475569.toInt()) { engine.forgeBarrel = b }
            fx += 162f
        }
        y += 48f
        boldPaint.textSize = 13f; boldPaint.color = 0xFFFDE047.toInt(); boldPaint.textAlign = Paint.Align.LEFT
        canvas.drawText("3. CORE:", mx + 22f, y + 18f, boldPaint)
        fx = mx + 120f
        for (e in ForgeElement.values()) {
            val sel = engine.forgeElement == e
            modalBtn(canvas, fx, y, 126f, 34f, e.label, if (sel) 0xFF581C87.toInt() else 0xFF1E293B.toInt(), if (sel) e.color else 0xFF475569.toInt()) { engine.forgeElement = e }
            fx += 132f
        }
        y += 62f
        val previewDmg = engine.forgeFrame.baseDmg + engine.forgeBarrel.dmgBonus + engine.forgeElement.dmgBonus
        boldPaint.textSize = 16f; boldPaint.color = engine.forgeElement.color; boldPaint.textAlign = Paint.Align.LEFT
        canvas.drawText("Preview: ${engine.forgeElement.label} ${engine.forgeFrame.label} • $previewDmg DMG • ${if (engine.forgeBarrel == ForgeBarrel.SILENCER) "STEALTH SILENCED" else "LOUD"}", mx + 24f, y, boldPaint)

        modalBtn(canvas, mx + 24f, y + 22f, 240f, 48f, "⚡ FORGE WEAPON!", 0xFF059669.toInt(), 0xFF34D399.toInt()) {
            val nm = "${engine.forgeElement.label} Mk.${customNameCounter++}"
            if (engine.forgeCustomWeapon(nm)) engine.activeModal = ActiveModal.NONE
        }

        // Owned custom weapons list
        y += 96f
        boldPaint.textSize = 13f; boldPaint.color = 0xFFCBD5E1.toInt(); boldPaint.textAlign = Paint.Align.LEFT
        canvas.drawText("Your Forged Weapons (${engine.customWeapons.size}):", mx + 24f, y, boldPaint)
        var cx = mx + 24f
        engine.customWeapons.take(4).forEachIndexed { i, cw ->
            modalBtn(canvas, cx, y + 12f, 180f, 38f, "${cw.name} (${cw.damage})", 0xFF1E293B.toInt(), cw.element.color) {
                engine.selectedCustomWeaponIndex = i
                engine.selectedHotbarIndex = 5
                engine.activeModal = ActiveModal.NONE
            }
            cx += 188f
        }
    }

    private fun drawShopModal(canvas: Canvas, mx: Float, my: Float, mw: Float, mh: Float) {
        boldPaint.textSize = 20f; boldPaint.textAlign = Paint.Align.LEFT; boldPaint.color = 0xFFFACC15.toInt()
        canvas.drawText("TOWN SHOP & CRAFT  |  CASH: \$${formatStackCount(engine.cash)}", mx + 22f, my + 34f, boldPaint)

        val buyList = listOf(
            Triple(ItemType.AMMO, 40L, 45L),
            Triple(ItemType.MEDKIT, 1L, 55L),
            Triple(ItemType.WIRE_CUTTERS, 1L, 40L),
            Triple(ItemType.WINDOW_BREAKER, 1L, 60L),
            Triple(ItemType.MASK, 1L, 70L),
            Triple(ItemType.WEAPON_PART, 2L, 80L),
            Triple(ItemType.ENERGY_CORE, 1L, 180L),
            Triple(ItemType.WOOD_WALL, 24L, 30L),
            Triple(ItemType.STONE_WALL, 24L, 55L),
            Triple(ItemType.CHEST, 1L, 25L),
            Triple(ItemType.BREAD, 5L, 30L),
            Triple(ItemType.SEEDS, 10L, 20L)
        )
        var i = 0
        val cols = 4
        val bw = (mw - 60f) / cols
        buyList.forEach { (item, qty, cost) ->
            val r = i / cols; val c = i % cols
            val x = mx + 22f + c * (bw + 6f)
            val y = my + 62f + r * 58f
            modalBtn(canvas, x, y, bw, 50f, "BUY ${qty}x ${item.displayName} (\$$cost)", 0xFF1E293B.toInt(), 0xFF34D399.toInt()) {
                if (engine.cash >= cost) {
                    engine.cash -= cost
                    engine.addItem(item, qty)
                    SoundFx.coin()
                    engine.showToast("Bought ${qty}x ${item.displayName}!", 0xFF34D399.toInt(), 1.5f)
                } else {
                    engine.showToast("Not enough cash!", 0xFFEF4444.toInt(), 1.5f)
                }
            }
            i++
        }

        // Sell valuables row
        val sy = my + mh - 90f
        boldPaint.textSize = 14f; boldPaint.color = 0xFF38BDF8.toInt(); boldPaint.textAlign = Paint.Align.LEFT
        canvas.drawText("SELL LOOT FOR CASH:", mx + 22f, sy - 10f, boldPaint)
        val sellItems = listOf(ItemType.DIAMOND, ItemType.GOLD, ItemType.TITANIUM, ItemType.WHEAT, ItemType.COUPON, ItemType.DRAGON_SCALE)
        var sx = mx + 22f
        val sbw = (mw - 66f) / sellItems.size
        for (it in sellItems) {
            modalBtn(canvas, sx, sy, sbw, 50f, "SELL ${it.displayName.take(7)} (+\$${it.value})", 0xFF312E81.toInt(), 0xFFA855F7.toInt()) {
                if (engine.consumeItem(it, 1)) {
                    engine.cash += it.value
                    SoundFx.coin()
                }
            }
            sx += sbw + 5f
        }
    }

    private fun drawChestModal(canvas: Canvas, mx: Float, my: Float, mw: Float, mh: Float) {
        val ch = engine.openChest ?: return
        boldPaint.textSize = 20f; boldPaint.textAlign = Paint.Align.LEFT; boldPaint.color = 0xFFFACC15.toInt()
        canvas.drawText(if (ch.isVault) "RAIDER VAULT LOOT (UNLIMITED STACK)" else "CHEST (UNLIMITED STACK)", mx + 22f, my + 34f, boldPaint)

        modalBtn(canvas, mx + mw - 230f, my + 12f, 165f, 34f, "LOOT ALL → BAG", 0xFF059669.toInt(), 0xFF34D399.toInt()) {
            for ((item, count) in ch.items) engine.addItem(item, count)
            ch.items.clear()
            SoundFx.coin()
            engine.showToast("Looted everything!", 0xFF34D399.toInt(), 2f)
            engine.activeModal = ActiveModal.NONE
        }

        val entries = ch.items.entries.filter { it.value > 0L }
        if (entries.isEmpty()) {
            textPaint.textSize = 16f; textPaint.textAlign = Paint.Align.CENTER; textPaint.color = 0xFF94A3B8.toInt()
            canvas.drawText("Empty — all loot moved to your Unlimited Bag!", mx + mw / 2f, my + mh / 2f, textPaint)
            return
        }
        val cols = 5
        val cw = (mw - 48f) / cols
        entries.forEachIndexed { idx, (item, count) ->
            val r = idx / cols; val c = idx % cols
            val ix = mx + 22f + c * cw
            val iy = my + 74f + r * 68f
            modalBtn(canvas, ix, iy, cw - 8f, 60f, "${item.displayName}: ${formatStackCount(count)}", 0xFF1E293B.toInt(), 0xFFFACC15.toInt()) {
                engine.addItem(item, count)
                ch.items.remove(item)
                SoundFx.coin()
            }
        }
    }

    private fun drawArrestModal(canvas: Canvas, mx: Float, my: Float, mw: Float, mh: Float) {
        boldPaint.textSize = 26f; boldPaint.textAlign = Paint.Align.CENTER; boldPaint.color = 0xFFEF4444.toInt()
        canvas.drawText("BUSTED — POLICE PRECINCT", mx + mw / 2f, my + 76f, boldPaint)
        textPaint.textSize = 16f; textPaint.textAlign = Paint.Align.CENTER; textPaint.color = Color.WHITE
        canvas.drawText(engine.arrestedReason, mx + mw / 2f, my + 122f, textPaint)
        textPaint.color = 0xFFCBD5E1.toInt()
        canvas.drawText("Your Diamonds, Guns & Unlimited Bag are SAFE!", mx + mw / 2f, my + 158f, textPaint)

        modalBtn(canvas, mx + mw / 2f - 230f, my + 220f, 210f, 62f, "PAY FINE (\$${engine.fineAmount})", 0xFF0369A1.toInt(), 0xFF38BDF8.toInt()) {
            engine.resolveArrestPayFine()
        }
        modalBtn(canvas, mx + mw / 2f + 20f, my + 220f, 210f, 62f, "JAILBREAK! (1★)", 0xFF991B1B.toInt(), 0xFFF97316.toInt()) {
            engine.resolveArrestJailbreak()
        }
    }

    private fun drawAchievementsModal(canvas: Canvas, mx: Float, my: Float, mw: Float, mh: Float) {
        boldPaint.textSize = 20f; boldPaint.textAlign = Paint.Align.LEFT; boldPaint.color = 0xFFFDE047.toInt()
        canvas.drawText("ACHIEVEMENTS (${engine.unlockedAchievements.size}/${ALL_ACHIEVEMENTS.size})", mx + 22f, my + 34f, boldPaint)
        val cols = 2
        val cw = (mw - 52f) / cols
        ALL_ACHIEVEMENTS.forEachIndexed { idx, a ->
            val r = idx / cols; val c = idx % cols
            val x = mx + 22f + c * (cw + 8f)
            val y = my + 60f + r * 66f
            val done = a.id in engine.unlockedAchievements
            drawPill(canvas, x, y, cw, 56f, if (done) 0xFF064E3B.toInt() else 0xFF1E293B.toInt(), if (done) 0xFF34D399.toInt() else 0xFF475569.toInt())
            boldPaint.textSize = 13f; boldPaint.textAlign = Paint.Align.LEFT; boldPaint.color = if (done) 0xFFFDE047.toInt() else Color.WHITE
            canvas.drawText((if (done) "★ " else "☆ ") + a.title, x + 12f, y + 23f, boldPaint)
            textPaint.textSize = 10.5f; textPaint.textAlign = Paint.Align.LEFT; textPaint.color = 0xFFCBD5E1.toInt()
            canvas.drawText(a.desc, x + 12f, y + 43f, textPaint)
        }
    }

    private fun drawMapModal(canvas: Canvas, mx: Float, my: Float, mw: Float, mh: Float) {
        boldPaint.textSize = 20f; boldPaint.textAlign = Paint.Align.LEFT; boldPaint.color = 0xFF38BDF8.toInt()
        canvas.drawText("WORLD MAP (OVERWORLD)", mx + 22f, my + 34f, boldPaint)
        val mapX = mx + 30f; val mapY = my + 56f
        val mapW = mw - 60f; val mapH = mh - 86f
        drawPill(canvas, mapX, mapY, mapW, mapH, 0xFF1E293B.toInt(), 0xFF475569.toInt())
        val sx = mapW / engine.overworld.width
        val sy = mapH / engine.overworld.height

        fun mark(tx1: Int, ty1: Int, tx2: Int, ty2: Int, col: Int, label: String) {
            paint.color = col
            canvas.drawRect(mapX + tx1 * sx, mapY + ty1 * sy, mapX + tx2 * sx, mapY + ty2 * sy, paint)
            boldPaint.textSize = 11f; boldPaint.textAlign = Paint.Align.CENTER; boldPaint.color = Color.WHITE
            canvas.drawText(label, mapX + ((tx1 + tx2) / 2f) * sx, mapY + ((ty1 + ty2) / 2f) * sy + 4f, boldPaint)
        }
        mark(8, 12, 20, 20, 0xFF1D4ED8.toInt(), "Police")
        mark(26, 12, 41, 20, 0xFFD97706.toInt(), "Parking / VoltX")
        mark(26, 26, 40, 31, 0xFFDB2777.toInt(), "Market / Karen")
        mark(42, 26, 48, 31, 0xFF059669.toInt(), "Shop")
        mark(6, 38, 22, 52, 0xFF0284C7.toInt(), "Your Kingdom")
        mark(44, 42, 48, 46, 0xFF64748B.toInt(), "Mine ▼")
        mark(59, 8, 79, 36, 0xFF991B1B.toInt(), "Raider Stronghold + 2 Bosses")
        mark(63, 45, 75, 55, 0xFF6B21A8.toInt(), "Elder Dragon")

        if (engine.currentLayer == MapLayer.OVERWORLD) {
            paint.color = 0xFFFDE047.toInt()
            canvas.drawCircle(mapX + (engine.playerX / TILE_SIZE) * sx, mapY + (engine.playerY / TILE_SIZE) * sy, 7f, paint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val action = event.actionMasked
        val idx = event.actionIndex
        val pid = event.getPointerId(idx)
        val x = event.getX(idx)
        val y = event.getY(idx)

        if (engine.activeModal != ActiveModal.NONE) {
            if (action == MotionEvent.ACTION_DOWN) {
                for ((rect, fn) in modalButtons.reversed()) {
                    if (rect.contains(x, y)) { fn(); return true }
                }
            }
            return true
        }

        when (action) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                // Check HUD buttons first
                for ((rect, fn) in hitButtons.reversed()) {
                    if (rect.contains(x, y)) { fn(); return true }
                }
                if (x < sw * 0.45f && movePointerId == -1) {
                    movePointerId = pid
                    moveOriginX = x; moveOriginY = y
                    updateMoveKnob(x, y)
                } else if (x >= sw * 0.55f && aimPointerId == -1) {
                    aimPointerId = pid
                    aimOriginX = x; aimOriginY = y
                    engine.isFiring = true
                    updateAimKnob(x, y)
                }
            }
            MotionEvent.ACTION_MOVE -> {
                for (i in 0 until event.pointerCount) {
                    val p = event.getPointerId(i)
                    if (p == movePointerId) updateMoveKnob(event.getX(i), event.getY(i))
                    if (p == aimPointerId) updateAimKnob(event.getX(i), event.getY(i))
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_CANCEL -> {
                if (pid == movePointerId) {
                    movePointerId = -1
                    engine.moveX = 0f; engine.moveY = 0f
                    moveKnobX = moveOriginX; moveKnobY = moveOriginY
                }
                if (pid == aimPointerId) {
                    aimPointerId = -1
                    engine.aimX = 0f; engine.aimY = 0f
                    engine.isFiring = false
                    aimKnobX = aimOriginX; aimKnobY = aimOriginY
                }
            }
        }
        return true
    }

    private fun updateMoveKnob(x: Float, y: Float) {
        val dx = x - moveOriginX
        val dy = y - moveOriginY
        val dist = hypot(dx, dy)
        val maxR = 54f
        val clamped = dist.coerceAtMost(maxR)
        val ang = atan2(dy, dx)
        moveKnobX = moveOriginX + cos(ang) * clamped
        moveKnobY = moveOriginY + sin(ang) * clamped
        engine.moveX = (cos(ang) * clamped / maxR).let { if (dist < 6f) 0f else it }
        engine.moveY = (sin(ang) * clamped / maxR).let { if (dist < 6f) 0f else it }
    }

    private fun updateAimKnob(x: Float, y: Float) {
        val dx = x - aimOriginX
        val dy = y - aimOriginY
        val dist = hypot(dx, dy)
        val maxR = 54f
        val clamped = dist.coerceAtMost(maxR)
        val ang = atan2(dy, dx)
        aimKnobX = aimOriginX + cos(ang) * clamped
        aimKnobY = aimOriginY + sin(ang) * clamped
        engine.aimX = if (dist < 8f) 0f else cos(ang) * clamped / maxR
        engine.aimY = if (dist < 8f) 0f else sin(ang) * clamped / maxR
    }
}
