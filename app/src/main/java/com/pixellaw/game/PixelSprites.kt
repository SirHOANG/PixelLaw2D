package com.pixellaw.game

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF

/**
 * Generates crisp nearest-neighbor 16x16 / 24x24 pixel art bitmaps at startup.
 * Zero external image bloat — keeps APK ultra-tiny while looking true retro pixel!
 */
object PixelSprites {
    private val tileCache = HashMap<TileType, Bitmap>()
    private val itemCache = HashMap<ItemType, Bitmap>()
    private var initialized = false

    val pixelPaint = Paint().apply {
        isFilterBitmap = false
        isAntiAlias = false
        isDither = false
    }

    fun init() {
        if (initialized) return
        initialized = true
        for (t in TileType.values()) {
            tileCache[t] = buildTileBitmap(t)
        }
        for (i in ItemType.values()) {
            itemCache[i] = buildItemBitmap(i)
        }
    }

    fun tile(type: TileType): Bitmap {
        if (!initialized) init()
        return tileCache[type]!!
    }

    fun item(type: ItemType): Bitmap {
        if (!initialized) init()
        return itemCache[type]!!
    }

    private fun bmp(w: Int = 16, h: Int = 16): Bitmap =
        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)

    private fun p(c: Canvas, x: Int, y: Int, color: Int, w: Int = 1, h: Int = 1) {
        val pt = Paint().apply { this.color = color; isAntiAlias = false }
        c.drawRect(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat(), pt)
    }

    private fun fill(c: Canvas, color: Int) = c.drawColor(color)

    private fun buildTileBitmap(t: TileType): Bitmap {
        val b = bmp(16, 16)
        val c = Canvas(b)
        when (t) {
            TileType.GRASS -> {
                fill(c, 0xFF3E8E4B.toInt())
                p(c, 2, 3, 0xFF4CA859.toInt(), 2, 1)
                p(c, 10, 6, 0xFF34783F.toInt(), 2, 2)
                p(c, 5, 11, 0xFF4CA859.toInt(), 3, 1)
                p(c, 13, 13, 0xFF34783F.toInt(), 2, 1)
                p(c, 7, 2, 0xFF56BD62.toInt(), 1, 2)
                p(c, 1, 13, 0xFF56BD62.toInt(), 1, 1)
            }
            TileType.GRASS_FLOWER -> {
                c.drawBitmap(buildTileBitmap(TileType.GRASS), 0f, 0f, null)
                p(c, 4, 5, 0xFFFDE047.toInt(), 2, 2)
                p(c, 5, 6, 0xFFF59E0B.toInt(), 1, 1)
                p(c, 11, 10, 0xFFF472B6.toInt(), 2, 2)
                p(c, 12, 11, 0xFFFFFFFF.toInt(), 1, 1)
            }
            TileType.PATH -> {
                fill(c, 0xFFB89262.toInt())
                p(c, 1, 2, 0xFFCBA675.toInt(), 4, 3)
                p(c, 9, 4, 0xFFA27C4E.toInt(), 4, 3)
                p(c, 3, 10, 0xFFA27C4E.toInt(), 5, 3)
                p(c, 11, 11, 0xFFCBA675.toInt(), 3, 2)
            }
            TileType.ASPHALT -> {
                fill(c, 0xFF334155.toInt())
                p(c, 2, 3, 0xFF3B4B61.toInt(), 2, 1)
                p(c, 10, 9, 0xFF283444.toInt(), 2, 2)
                p(c, 5, 13, 0xFF3B4B61.toInt(), 3, 1)
            }
            TileType.ASPHALT_HLINE -> {
                c.drawBitmap(buildTileBitmap(TileType.ASPHALT), 0f, 0f, null)
                p(c, 0, 7, 0xFFFACC15.toInt(), 6, 2)
                p(c, 9, 7, 0xFFFACC15.toInt(), 6, 2)
            }
            TileType.ASPHALT_VLINE -> {
                c.drawBitmap(buildTileBitmap(TileType.ASPHALT), 0f, 0f, null)
                p(c, 7, 0, 0xFFFACC15.toInt(), 2, 6)
                p(c, 7, 9, 0xFFFACC15.toInt(), 2, 6)
            }
            TileType.PARKING -> {
                fill(c, 0xFF475569.toInt())
                p(c, 0, 0, 0xFFE2E8F0.toInt(), 1, 16)
                p(c, 15, 0, 0xFFE2E8F0.toInt(), 1, 16)
                p(c, 0, 0, 0xFFE2E8F0.toInt(), 16, 1)
                p(c, 6, 12, 0xFF64748B.toInt(), 4, 2)
            }
            TileType.SAND -> {
                fill(c, 0xFFE6C884.toInt())
                p(c, 2, 4, 0xFFD4B26C.toInt(), 4, 1)
                p(c, 9, 10, 0xFFF3DAA0.toInt(), 5, 1)
                p(c, 5, 13, 0xFFD4B26C.toInt(), 3, 1)
            }
            TileType.WATER -> {
                fill(c, 0xFF1D74B5.toInt())
                p(c, 1, 4, 0xFF3898DE.toInt(), 6, 1)
                p(c, 7, 9, 0xFF3898DE.toInt(), 7, 1)
                p(c, 3, 13, 0xFF60B5F5.toInt(), 4, 1)
                p(c, 10, 3, 0xFF155B90.toInt(), 4, 1)
            }
            TileType.WOOD_FLOOR -> {
                fill(c, 0xFF9C6639.toInt())
                for (y in 0 until 16 step 4) {
                    p(c, 0, y, 0xFF754925.toInt(), 16, 1)
                    p(c, (y * 3) % 14, y + 1, 0xFF754925.toInt(), 1, 3)
                }
                p(c, 3, 2, 0xFFB07847.toInt(), 4, 1)
                p(c, 9, 10, 0xFFB07847.toInt(), 4, 1)
            }
            TileType.POLICE_FLOOR -> {
                fill(c, 0xFFCBD5E1.toInt())
                p(c, 0, 0, 0xFF94A3B8.toInt(), 8, 8)
                p(c, 8, 8, 0xFF94A3B8.toInt(), 8, 8)
                p(c, 1, 1, 0xFFAEBCCA.toInt(), 6, 1)
                p(c, 9, 9, 0xFFAEBCCA.toInt(), 6, 1)
            }
            TileType.STONE_FLOOR -> {
                fill(c, 0xFF6B7280.toInt())
                p(c, 0, 0, 0xFF555B66.toInt(), 16, 1)
                p(c, 0, 8, 0xFF555B66.toInt(), 16, 1)
                p(c, 7, 0, 0xFF555B66.toInt(), 1, 8)
                p(c, 14, 8, 0xFF555B66.toInt(), 1, 8)
            }
            TileType.MINE_FLOOR -> {
                fill(c, 0xFF3F3D46.toInt())
                p(c, 2, 3, 0xFF4F4C58.toInt(), 3, 2)
                p(c, 10, 10, 0xFF2E2C33.toInt(), 4, 2)
                p(c, 5, 13, 0xFF4F4C58.toInt(), 2, 1)
            }
            TileType.LAVA -> {
                fill(c, 0xFFDC2626.toInt())
                p(c, 2, 2, 0xFFF97316.toInt(), 5, 4)
                p(c, 8, 7, 0xFFFACC15.toInt(), 5, 3)
                p(c, 1, 11, 0xFFF97316.toInt(), 6, 3)
                p(c, 11, 1, 0xFF991B1B.toInt(), 4, 4)
            }
            TileType.FARMLAND -> {
                fill(c, 0xFF5C3A21.toInt())
                for (y in 2 until 16 step 4) {
                    p(c, 0, y, 0xFF452A16.toInt(), 16, 2)
                }
            }
            TileType.CROP_GROWING -> {
                c.drawBitmap(buildTileBitmap(TileType.FARMLAND), 0f, 0f, null)
                p(c, 3, 5, 0xFF22C55E.toInt(), 2, 3)
                p(c, 10, 4, 0xFF22C55E.toInt(), 2, 3)
                p(c, 6, 10, 0xFF4ADE80.toInt(), 2, 3)
            }
            TileType.CROP_RIPE -> {
                c.drawBitmap(buildTileBitmap(TileType.FARMLAND), 0f, 0f, null)
                p(c, 2, 2, 0xFFFACC15.toInt(), 3, 6)
                p(c, 6, 4, 0xFFEAB308.toInt(), 3, 7)
                p(c, 11, 2, 0xFFFDE047.toInt(), 3, 7)
                p(c, 3, 10, 0xFFCA8A04.toInt(), 2, 4)
                p(c, 10, 10, 0xFFCA8A04.toInt(), 2, 4)
            }
            TileType.WOOD_WALL -> {
                fill(c, 0xFF6B4226.toInt())
                p(c, 0, 0, 0xFF8B5A2B.toInt(), 16, 10)
                p(c, 0, 10, 0xFF4F2F19.toInt(), 16, 6)
                p(c, 0, 0, 0xFFA47148.toInt(), 16, 2)
                p(c, 5, 2, 0xFF5D371F.toInt(), 1, 14)
                p(c, 11, 2, 0xFF5D371F.toInt(), 1, 14)
            }
            TileType.STONE_WALL -> {
                fill(c, 0xFF4B5563.toInt())
                p(c, 0, 0, 0xFF9CA3AF.toInt(), 16, 3)
                p(c, 0, 3, 0xFF6B7280.toInt(), 16, 7)
                p(c, 0, 10, 0xFF374151.toInt(), 16, 6)
                p(c, 0, 6, 0xFF374151.toInt(), 16, 1)
                p(c, 7, 3, 0xFF374151.toInt(), 1, 7)
                p(c, 3, 10, 0xFF1F2937.toInt(), 1, 6)
                p(c, 11, 10, 0xFF1F2937.toInt(), 1, 6)
            }
            TileType.BRICK_WALL -> {
                fill(c, 0xFF7F1D1D.toInt())
                p(c, 0, 0, 0xFFB91C1C.toInt(), 16, 3)
                p(c, 0, 3, 0xFF991B1B.toInt(), 16, 13)
                p(c, 0, 7, 0xFFD6D3D1.toInt(), 16, 1)
                p(c, 0, 12, 0xFFD6D3D1.toInt(), 16, 1)
                p(c, 7, 3, 0xFFD6D3D1.toInt(), 1, 4)
                p(c, 3, 8, 0xFFD6D3D1.toInt(), 1, 4)
                p(c, 12, 8, 0xFFD6D3D1.toInt(), 1, 4)
            }
            TileType.RAIDER_WALL -> {
                fill(c, 0xFF1E1B24.toInt())
                p(c, 0, 0, 0xFF4C1D33.toInt(), 16, 3)
                p(c, 0, 3, 0xFF2E222E.toInt(), 16, 8)
                p(c, 2, 5, 0xFFEF4444.toInt(), 2, 2)
                p(c, 12, 5, 0xFFEF4444.toInt(), 2, 2)
                p(c, 0, 11, 0xFF14111A.toInt(), 16, 5)
            }
            TileType.POLICE_WALL -> {
                fill(c, 0xFF1E3A8A.toInt())
                p(c, 0, 0, 0xFF3B82F6.toInt(), 16, 3)
                p(c, 0, 3, 0xFF1E40AF.toInt(), 16, 7)
                p(c, 0, 7, 0xFF60A5FA.toInt(), 16, 2)
                p(c, 0, 10, 0xFF172554.toInt(), 16, 6)
            }
            TileType.FENCE -> {
                c.drawBitmap(buildTileBitmap(TileType.GRASS), 0f, 0f, null)
                p(c, 1, 4, 0xFF92400E.toInt(), 3, 10)
                p(c, 12, 4, 0xFF92400E.toInt(), 3, 10)
                p(c, 0, 6, 0xFFB45309.toInt(), 16, 2)
                p(c, 0, 10, 0xFFB45309.toInt(), 16, 2)
            }
            TileType.TREE -> {
                c.drawBitmap(buildTileBitmap(TileType.GRASS), 0f, 0f, null)
                p(c, 6, 10, 0xFF6D4C2C.toInt(), 4, 5)
                p(c, 2, 3, 0xFF166534.toInt(), 12, 8)
                p(c, 3, 1, 0xFF15803D.toInt(), 10, 8)
                p(c, 4, 2, 0xFF22C55E.toInt(), 6, 4)
                p(c, 5, 2, 0xFF4ADE80.toInt(), 2, 2)
            }
            TileType.ROCK -> {
                c.drawBitmap(buildTileBitmap(TileType.MINE_FLOOR), 0f, 0f, null)
                p(c, 2, 3, 0xFF4B5563.toInt(), 12, 10)
                p(c, 3, 2, 0xFF6B7280.toInt(), 10, 8)
                p(c, 4, 3, 0xFF9CA3AF.toInt(), 5, 3)
            }
            TileType.COAL_ORE -> {
                c.drawBitmap(buildTileBitmap(TileType.ROCK), 0f, 0f, null)
                p(c, 4, 5, 0xFF111827.toInt(), 3, 3)
                p(c, 10, 7, 0xFF111827.toInt(), 3, 3)
                p(c, 6, 10, 0xFF1F2937.toInt(), 2, 2)
            }
            TileType.IRON_ORE -> {
                c.drawBitmap(buildTileBitmap(TileType.ROCK), 0f, 0f, null)
                p(c, 4, 5, 0xFFD6B99B.toInt(), 3, 2)
                p(c, 9, 6, 0xFFE8C9A8.toInt(), 3, 3)
                p(c, 5, 10, 0xFFD6B99B.toInt(), 3, 2)
            }
            TileType.GOLD_ORE -> {
                c.drawBitmap(buildTileBitmap(TileType.ROCK), 0f, 0f, null)
                p(c, 4, 4, 0xFFFACC15.toInt(), 3, 3)
                p(c, 10, 8, 0xFFF59E0B.toInt(), 3, 3)
                p(c, 5, 10, 0xFFFDE047.toInt(), 2, 2)
            }
            TileType.DIAMOND_ORE -> {
                c.drawBitmap(buildTileBitmap(TileType.ROCK), 0f, 0f, null)
                p(c, 4, 4, 0xFF22D3EE.toInt(), 3, 3)
                p(c, 5, 5, 0xFFCFFAFE.toInt(), 1, 1)
                p(c, 9, 8, 0xFF06B6D4.toInt(), 3, 3)
                p(c, 10, 9, 0xFFFFFFFF.toInt(), 1, 1)
                p(c, 5, 10, 0xFF67E8F9.toInt(), 2, 2)
            }
            TileType.TITANIUM_ORE -> {
                c.drawBitmap(buildTileBitmap(TileType.ROCK), 0f, 0f, null)
                p(c, 4, 4, 0xFFA855F7.toInt(), 3, 3)
                p(c, 5, 5, 0xFFF3E8FF.toInt(), 1, 1)
                p(c, 9, 7, 0xFFEC4899.toInt(), 3, 3)
                p(c, 5, 10, 0xFFC084FC.toInt(), 3, 2)
            }
            TileType.CHEST -> {
                c.drawBitmap(buildTileBitmap(TileType.WOOD_FLOOR), 0f, 0f, null)
                p(c, 2, 4, 0xFF451A03.toInt(), 12, 10)
                p(c, 3, 5, 0xFFB45309.toInt(), 10, 8)
                p(c, 3, 8, 0xFF451A03.toInt(), 10, 1)
                p(c, 7, 7, 0xFFFACC15.toInt(), 2, 3)
            }
            TileType.RAIDER_VAULT -> {
                c.drawBitmap(buildTileBitmap(TileType.STONE_FLOOR), 0f, 0f, null)
                p(c, 1, 3, 0xFF1F2937.toInt(), 14, 11)
                p(c, 2, 4, 0xFF7C3AED.toInt(), 12, 9)
                p(c, 2, 8, 0xFFFACC15.toInt(), 12, 1)
                p(c, 7, 6, 0xFF22D3EE.toInt(), 2, 4)
            }
            TileType.DVR_BOX -> {
                c.drawBitmap(buildTileBitmap(TileType.STONE_FLOOR), 0f, 0f, null)
                p(c, 2, 4, 0xFF111827.toInt(), 12, 9)
                p(c, 3, 5, 0xFF374151.toInt(), 10, 7)
                p(c, 4, 7, 0xFFEF4444.toInt(), 2, 2)
                p(c, 7, 7, 0xFF22C55E.toInt(), 2, 2)
                p(c, 10, 7, 0xFF3B82F6.toInt(), 2, 2)
            }
            TileType.OUTFIT_RACK -> {
                c.drawBitmap(buildTileBitmap(TileType.WOOD_FLOOR), 0f, 0f, null)
                p(c, 2, 2, 0xFFD97706.toInt(), 12, 2)
                p(c, 3, 4, 0xFFEF4444.toInt(), 3, 8)
                p(c, 7, 4, 0xFF1E293B.toInt(), 3, 8)
                p(c, 11, 4, 0xFF16A34A.toInt(), 3, 8)
            }
            TileType.WORKBENCH -> {
                c.drawBitmap(buildTileBitmap(TileType.WOOD_FLOOR), 0f, 0f, null)
                p(c, 1, 3, 0xFF78350F.toInt(), 14, 10)
                p(c, 2, 4, 0xFFB45309.toInt(), 12, 6)
                p(c, 4, 5, 0xFF94A3B8.toInt(), 5, 2)
                p(c, 10, 6, 0xFF22D3EE.toInt(), 3, 3)
            }
            TileType.TORCH -> {
                c.drawBitmap(buildTileBitmap(TileType.WOOD_FLOOR), 0f, 0f, null)
                p(c, 7, 7, 0xFF78350F.toInt(), 2, 6)
                p(c, 6, 3, 0xFFF97316.toInt(), 4, 4)
                p(c, 7, 4, 0xFFFDE047.toInt(), 2, 2)
            }
            TileType.KINGDOM_BANNER -> {
                c.drawBitmap(buildTileBitmap(TileType.GRASS), 0f, 0f, null)
                p(c, 4, 1, 0xFF78350F.toInt(), 2, 14)
                p(c, 6, 2, 0xFF3B82F6.toInt(), 8, 6)
                p(c, 8, 3, 0xFFFACC15.toInt(), 4, 4)
            }
            TileType.MINE_ENTRANCE -> {
                fill(c, 0xFF3F3D46.toInt())
                p(c, 2, 2, 0xFF09090B.toInt(), 12, 12)
                p(c, 1, 1, 0xFF92400E.toInt(), 14, 2)
                p(c, 1, 13, 0xFF92400E.toInt(), 14, 2)
                for (y in 4..11 step 3) {
                    p(c, 4, y, 0xFFD97706.toInt(), 8, 1)
                }
            }
            TileType.MINE_EXIT -> {
                fill(c, 0xFF3F3D46.toInt())
                p(c, 2, 2, 0xFF38BDF8.toInt(), 12, 12)
                p(c, 4, 4, 0xFFBAE6FD.toInt(), 8, 8)
                for (y in 4..11 step 3) {
                    p(c, 4, y, 0xFF92400E.toInt(), 8, 1)
                }
            }
            TileType.BOSS_ALTAR -> {
                fill(c, 0xFF1E1B4B.toInt())
                p(c, 2, 2, 0xFF581C87.toInt(), 12, 12)
                p(c, 4, 4, 0xFFA855F7.toInt(), 8, 8)
                p(c, 6, 6, 0xFFFDE047.toInt(), 4, 4)
            }
            TileType.SHOP_COUNTER -> {
                c.drawBitmap(buildTileBitmap(TileType.WOOD_FLOOR), 0f, 0f, null)
                p(c, 0, 3, 0xFF16A34A.toInt(), 16, 10)
                p(c, 0, 3, 0xFF4ADE80.toInt(), 16, 2)
                p(c, 6, 6, 0xFFFACC15.toInt(), 4, 4)
            }
            TileType.DOOR -> {
                c.drawBitmap(buildTileBitmap(TileType.WOOD_FLOOR), 0f, 0f, null)
                p(c, 2, 1, 0xFF78350F.toInt(), 12, 14)
                p(c, 10, 8, 0xFFFACC15.toInt(), 2, 2)
            }
            TileType.SPIKE_TRAP -> {
                c.drawBitmap(buildTileBitmap(TileType.STONE_FLOOR), 0f, 0f, null)
                p(c, 3, 3, 0xFFEF4444.toInt(), 2, 2)
                p(c, 11, 3, 0xFFEF4444.toInt(), 2, 2)
                p(c, 7, 7, 0xFFE2E8F0.toInt(), 2, 2)
                p(c, 3, 11, 0xFFEF4444.toInt(), 2, 2)
                p(c, 11, 11, 0xFFEF4444.toInt(), 2, 2)
            }
            TileType.FIRE_BLOCK -> {
                c.drawBitmap(buildTileBitmap(TileType.GRASS), 0f, 0f, null)
                p(c, 4, 4, 0xFFEA580C.toInt(), 8, 9)
                p(c, 6, 2, 0xFFFACC15.toInt(), 4, 7)
            }
        }
        return b
    }

    private fun buildItemBitmap(item: ItemType): Bitmap {
        val b = bmp(16, 16)
        val c = Canvas(b)
        when (item) {
            ItemType.WOOD -> { p(c, 2, 5, 0xFF8B5A2B.toInt(), 12, 6); p(c, 2, 5, 0xFFB07847.toInt(), 12, 2) }
            ItemType.STONE -> { p(c, 3, 4, 0xFF6B7280.toInt(), 10, 8); p(c, 4, 5, 0xFF9CA3AF.toInt(), 5, 3) }
            ItemType.WOOD_WALL -> { p(c, 2, 2, 0xFF8B5A2B.toInt(), 12, 12); p(c, 2, 8, 0xFF4F2F19.toInt(), 12, 1) }
            ItemType.STONE_WALL -> { p(c, 2, 2, 0xFF6B7280.toInt(), 12, 12); p(c, 2, 2, 0xFF9CA3AF.toInt(), 12, 3) }
            ItemType.FENCE -> { p(c, 3, 3, 0xFF92400E.toInt(), 2, 10); p(c, 11, 3, 0xFF92400E.toInt(), 2, 10); p(c, 2, 6, 0xFFB45309.toInt(), 12, 2) }
            ItemType.WOOD_FLOOR -> { p(c, 2, 4, 0xFF9C6639.toInt(), 12, 8); p(c, 2, 8, 0xFF754925.toInt(), 12, 1) }
            ItemType.TORCH -> { p(c, 7, 6, 0xFF78350F.toInt(), 2, 8); p(c, 5, 2, 0xFFF97316.toInt(), 6, 5); p(c, 7, 3, 0xFFFDE047.toInt(), 2, 2) }
            ItemType.CHEST -> { p(c, 2, 4, 0xFFB45309.toInt(), 12, 9); p(c, 7, 7, 0xFFFACC15.toInt(), 2, 3) }
            ItemType.FARMLAND -> { p(c, 2, 4, 0xFF5C3A21.toInt(), 12, 8); p(c, 2, 7, 0xFF452A16.toInt(), 12, 2) }
            ItemType.BANNER -> { p(c, 3, 2, 0xFF78350F.toInt(), 2, 13); p(c, 5, 2, 0xFF3B82F6.toInt(), 9, 7); p(c, 8, 4, 0xFFFACC15.toInt(), 3, 3) }
            ItemType.COAL -> { p(c, 4, 4, 0xFF111827.toInt(), 8, 8); p(c, 5, 5, 0xFF374151.toInt(), 3, 2) }
            ItemType.IRON -> { p(c, 3, 5, 0xFFD6D3D1.toInt(), 10, 6); p(c, 4, 6, 0xFFFFFFFF.toInt(), 4, 2) }
            ItemType.GOLD -> { p(c, 3, 5, 0xFFF59E0B.toInt(), 10, 6); p(c, 4, 6, 0xFFFDE047.toInt(), 4, 2) }
            ItemType.DIAMOND -> { p(c, 6, 2, 0xFF22D3EE.toInt(), 4, 12); p(c, 3, 5, 0xFF06B6D4.toInt(), 10, 6); p(c, 6, 5, 0xFFFFFFFF.toInt(), 2, 2) }
            ItemType.TITANIUM -> { p(c, 3, 4, 0xFFA855F7.toInt(), 10, 8); p(c, 5, 5, 0xFFF3E8FF.toInt(), 3, 2) }
            ItemType.ENERGY_CORE -> { p(c, 4, 4, 0xFF06B6D4.toInt(), 8, 8); p(c, 6, 6, 0xFFFDE047.toInt(), 4, 4) }
            ItemType.DRAGON_SCALE -> { p(c, 4, 3, 0xFF9333EA.toInt(), 8, 10); p(c, 6, 5, 0xFFEC4899.toInt(), 4, 5) }
            ItemType.AMMO -> { p(c, 4, 6, 0xFF92400E.toInt(), 8, 7); p(c, 5, 3, 0xFFFACC15.toInt(), 2, 4); p(c, 9, 3, 0xFFFACC15.toInt(), 2, 4) }
            ItemType.WEAPON_PART -> { p(c, 2, 6, 0xFF64748B.toInt(), 12, 4); p(c, 9, 4, 0xFF38BDF8.toInt(), 3, 8) }
            ItemType.WIRE_CUTTERS -> { p(c, 4, 4, 0xFFEF4444.toInt(), 3, 8); p(c, 9, 4, 0xFFEF4444.toInt(), 3, 8); p(c, 5, 2, 0xFFCBD5E1.toInt(), 6, 4) }
            ItemType.WINDOW_BREAKER -> { p(c, 7, 6, 0xFF92400E.toInt(), 2, 8); p(c, 3, 3, 0xFF38BDF8.toInt(), 10, 4) }
            ItemType.MASK -> { p(c, 2, 5, 0xFF0F172A.toInt(), 12, 7); p(c, 4, 7, 0xFFE2E8F0.toInt(), 3, 2); p(c, 9, 7, 0xFFE2E8F0.toInt(), 3, 2) }
            ItemType.OUTFIT_PACK -> { p(c, 3, 3, 0xFF16A34A.toInt(), 10, 10); p(c, 6, 3, 0xFFFACC15.toInt(), 4, 2) }
            ItemType.SEEDS -> { p(c, 4, 5, 0xFF84CC16.toInt(), 2, 3); p(c, 9, 4, 0xFF65A30D.toInt(), 2, 3); p(c, 6, 9, 0xFFA3E635.toInt(), 3, 3) }
            ItemType.WHEAT -> { p(c, 6, 2, 0xFFFACC15.toInt(), 4, 11); p(c, 4, 4, 0xFFEAB308.toInt(), 2, 4) }
            ItemType.BREAD -> { p(c, 2, 6, 0xFFD97706.toInt(), 12, 6); p(c, 4, 4, 0xFFF59E0B.toInt(), 8, 3) }
            ItemType.MEDKIT -> { p(c, 2, 4, 0xFFFFFFFF.toInt(), 12, 9); p(c, 7, 5, 0xFFEF4444.toInt(), 2, 7); p(c, 5, 7, 0xFFEF4444.toInt(), 6, 2) }
            ItemType.COUPON -> { p(c, 2, 4, 0xFFF472B6.toInt(), 12, 8); p(c, 4, 6, 0xFFFFFFFF.toInt(), 8, 2) }
            ItemType.CASH -> { p(c, 2, 5, 0xFF16A34A.toInt(), 12, 7); p(c, 6, 6, 0xFF86EFAC.toInt(), 4, 5) }
        }
        return b
    }

    /** Draw a crisp pixel character right onto the game canvas. */
    fun drawCharacter(
        canvas: Canvas,
        x: Float,
        y: Float,
        bodyColor: Int,
        headColor: Int,
        hatColor: Int? = null,
        scale: Float = 1f,
        hitFlash: Boolean = false,
        facingAngle: Float = 0f,
        isKaren: Boolean = false,
        isGuardian: Boolean = false,
        isBoss: Boolean = false,
        isDragon: Boolean = false,
        isAnimal: Boolean = false,
        animalKind: NpcRole? = null,
        crouching: Boolean = false
    ) {
        val pt = Paint().apply { isAntiAlias = false }
        canvas.save()
        canvas.translate(x, y)
        val s = scale * (if (crouching) 0.85f else 1f)
        canvas.scale(s, s)

        // Ground shadow
        pt.color = 0x55000000
        canvas.drawOval(RectF(-10f, 6f, 10f, 13f), pt)

        if (isDragon) {
            // Pixel Elder Dragon!
            val flap = ((System.currentTimeMillis() / 160) % 2L == 0L)
            val wy = if (flap) -10f else -2f
            pt.color = if (hitFlash) Color.WHITE else 0xFF4C1D95.toInt()
            canvas.drawRect(-30f, wy, -10f, wy + 16f, pt)
            canvas.drawRect(10f, wy, 30f, wy + 16f, pt)
            pt.color = if (hitFlash) Color.WHITE else 0xFF1E1B4B.toInt()
            canvas.drawRect(-12f, -14f, 12f, 12f, pt)
            pt.color = 0xFFEC4899.toInt()
            canvas.drawRect(-7f, -10f, -3f, -6f, pt)
            canvas.drawRect(3f, -10f, 7f, -6f, pt)
            pt.color = 0xFFA855F7.toInt()
            canvas.drawRect(-6f, 10f, 6f, 20f, pt)
            canvas.restore()
            return
        }

        if (isAnimal) {
            if (animalKind == NpcRole.COW) {
                pt.color = if (hitFlash) Color.WHITE else 0xFFF1F5F9.toInt()
                canvas.drawRect(-11f, -6f, 11f, 8f, pt)
                pt.color = 0xFF1F2937.toInt()
                canvas.drawRect(-8f, -4f, -2f, 2f, pt)
                canvas.drawRect(3f, 0f, 9f, 5f, pt)
                pt.color = 0xFFFCA5A5.toInt()
                canvas.drawRect(7f, -4f, 12f, 4f, pt)
            } else {
                // Chicken
                pt.color = if (hitFlash) Color.WHITE else 0xFFFFFFFF.toInt()
                canvas.drawRect(-6f, -5f, 6f, 6f, pt)
                pt.color = 0xFFF59E0B.toInt()
                canvas.drawRect(4f, -2f, 8f, 2f, pt)
                pt.color = 0xFFEF4444.toInt()
                canvas.drawRect(-2f, -8f, 2f, -5f, pt)
            }
            canvas.restore()
            return
        }

        // Torso
        pt.color = if (hitFlash) Color.WHITE else bodyColor
        val w = if (isBoss) 11f else if (isGuardian) 10f else 8f
        canvas.drawRect(-w, -4f, w, 9f, pt)

        // Outline
        pt.color = 0xFF0F172A.toInt()
        canvas.drawRect(-w, 7f, w, 9f, pt)

        // Head
        pt.color = if (hitFlash) Color.WHITE else headColor
        canvas.drawRect(-6f, -15f, 6f, -3f, pt)

        // Eyes facing slightly in angle direction
        val ex = (kotlin.math.cos(facingAngle) * 2.2f).toInt()
        pt.color = if (isKaren) 0xFF0F172A.toInt() else 0xFF111827.toInt()
        if (isKaren) {
            // Iconic Karen sunglasses!
            canvas.drawRect(-5f + ex * 0.4f, -11f, 5f + ex * 0.4f, -7f, pt)
            pt.color = 0xFF38BDF8.toInt()
            canvas.drawRect(-4f + ex * 0.4f, -10f, -1f + ex * 0.4f, -8f, pt)
            canvas.drawRect(1f + ex * 0.4f, -10f, 4f + ex * 0.4f, -8f, pt)
        } else if (isGuardian) {
            // Visor helmet
            pt.color = 0xFF38BDF8.toInt()
            canvas.drawRect(-5f, -11f, 5f, -7f, pt)
        } else {
            canvas.drawRect(-3f + ex * 0.5f, -10f, -1f + ex * 0.5f, -8f, pt)
            canvas.drawRect(1f + ex * 0.5f, -10f, 3f + ex * 0.5f, -8f, pt)
        }

        // Hat / hair
        if (hatColor != null && !hitFlash) {
            pt.color = hatColor
            if (isKaren) {
                // Karen blonde bob cut
                canvas.drawRect(-7f, -17f, 7f, -12f, pt)
                canvas.drawRect(-7f, -13f, -5f, -6f, pt)
                canvas.drawRect(5f, -13f, 7f, -6f, pt)
            } else {
                canvas.drawRect(-7f, -18f, 7f, -13f, pt)
            }
        }
        if (isBoss && !hitFlash) {
            // Crown/aura accent for Mafia Bosses
            pt.color = 0xFFFACC15.toInt()
            canvas.drawRect(-5f, -21f, 5f, -18f, pt)
        }
        canvas.restore()
    }

    /** Draw a top-down pixel vehicle sprite. */
    fun drawVehicle(canvas: Canvas, v: VehicleEntity) {
        val pt = Paint().apply { isAntiAlias = false }
        canvas.save()
        canvas.translate(v.x, v.y)
        canvas.rotate(Math.toDegrees(v.angle.toDouble()).toFloat() + 90f)

        val hw = v.kind.width / 2f
        val hh = v.kind.height / 2f
        val bodyCol = v.colorOverride ?: v.kind.color

        // Drop shadow
        pt.color = 0x66000000
        canvas.drawRoundRect(RectF(-hw + 3f, -hh + 4f, hw + 3f, hh + 4f), 4f, 4f, pt)

        // Wheels
        pt.color = 0xFF0F172A.toInt()
        canvas.drawRect(-hw - 2f, -hh + 5f, -hw + 2f, -hh + 13f, pt)
        canvas.drawRect(hw - 2f, -hh + 5f, hw + 2f, -hh + 13f, pt)
        canvas.drawRect(-hw - 2f, hh - 13f, -hw + 2f, hh - 5f, pt)
        canvas.drawRect(hw - 2f, hh - 13f, hw + 2f, hh - 5f, pt)

        // Body
        pt.color = bodyCol
        canvas.drawRoundRect(RectF(-hw, -hh, hw, hh), 5f, 5f, pt)
        pt.color = 0xFF0F172A.toInt()
        pt.style = Paint.Style.STROKE
        pt.strokeWidth = 2f
        canvas.drawRoundRect(RectF(-hw, -hh, hw, hh), 5f, 5f, pt)
        pt.style = Paint.Style.FILL

        // Windshield & roof
        if (v.kind == VehicleKind.VOLTX_EV) {
            // Iconic VoltX panoramic glass roof + cyan EV trim
            pt.color = if (v.windowBroken) 0xFF475569.toInt() else 0xFF0EA5E9.toInt()
            canvas.drawRect(-hw + 3f, -hh + 10f, hw - 3f, hh - 10f, pt)
            // EV logo stripe
            pt.color = if (v.lockTrapActive && ((System.currentTimeMillis() / 120) % 2L == 0L)) 0xFFEF4444.toInt() else 0xFF38BDF8.toInt()
            canvas.drawRect(-hw + 4f, -hh + 2f, hw - 4f, -hh + 5f, pt)
            // Cracked window visual
            if (v.windowIntegrity < 99f && !v.windowBroken) {
                pt.color = 0xFFFFFFFF.toInt()
                canvas.drawLine(-hw + 3f, -4f, -hw + 10f, 3f, pt)
                canvas.drawLine(-hw + 4f, 4f, -hw + 9f, -5f, pt)
            }
        } else if (v.kind == VehicleKind.POLICE) {
            pt.color = 0xFFFFFFFF.toInt()
            canvas.drawRect(-hw + 2f, -hh + 12f, hw - 2f, hh - 12f, pt)
            val blink = ((System.currentTimeMillis() / 140) % 2L == 0L)
            pt.color = if (blink) 0xFFEF4444.toInt() else 0xFF3B82F6.toInt()
            canvas.drawRect(-hw + 3f, -3f, 0f, 3f, pt)
            pt.color = if (blink) 0xFF3B82F6.toInt() else 0xFFEF4444.toInt()
            canvas.drawRect(0f, -3f, hw - 3f, 3f, pt)
        } else if (v.kind != VehicleKind.BIKE) {
            pt.color = 0xFF1E293B.toInt()
            canvas.drawRect(-hw + 4f, -hh + 9f, hw - 4f, -hh + 16f, pt)
            canvas.drawRect(-hw + 4f, hh - 14f, hw - 4f, hh - 9f, pt)
        }

        // Headlights
        pt.color = 0xFFFDE047.toInt()
        canvas.drawRect(-hw + 3f, -hh, -hw + 7f, -hh + 3f, pt)
        canvas.drawRect(hw - 7f, -hh, hw - 3f, -hh + 3f, pt)

        canvas.restore()
    }
}
