package com.pixellaw.game

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Ultra-lightweight JSON auto-save manager using built-in org.json (zero extra deps).
 */
object SaveManager {
    private const val FILE_NAME = "pixellaw_save.json"

    fun save(context: Context, engine: GameEngine) {
        try {
            val root = JSONObject()
            root.put("cash", engine.cash)
            root.put("hp", engine.playerHp)
            root.put("hunger", engine.playerHunger)
            root.put("profileScore", engine.profileScore)
            root.put("outfit", engine.outfit.name)
            root.put("wearingMask", engine.wearingMask)
            root.put("day", engine.dayNumber)
            root.put("playerX", engine.playerX)
            root.put("playerY", engine.playerY)
            root.put("layer", engine.currentLayer.name)

            val bagObj = JSONObject()
            for ((item, count) in engine.inventory) {
                if (count > 0L) bagObj.put(item.name, count)
            }
            root.put("inventory", bagObj)

            val cwArr = JSONArray()
            for (cw in engine.customWeapons) {
                cwArr.put(JSONObject().apply {
                    put("id", cw.id)
                    put("name", cw.name)
                    put("frame", cw.frame.name)
                    put("barrel", cw.barrel.name)
                    put("element", cw.element.name)
                })
            }
            root.put("customWeapons", cwArr)

            val achArr = JSONArray()
            for (a in engine.unlockedAchievements) achArr.put(a)
            root.put("achievements", achArr)

            val placedArr = JSONArray()
            for (y in 0 until engine.overworld.height) {
                for (x in 0 until engine.overworld.width) {
                    val t = engine.overworld.tiles[y][x]
                    if (t.playerPlaced) {
                        placedArr.put(JSONObject().apply {
                            put("x", x); put("y", y); put("t", t.type.name)
                        })
                    }
                }
            }
            root.put("placed", placedArr)

            File(context.filesDir, FILE_NAME).writeText(root.toString())
        } catch (_: Throwable) {
            // Silently ignore save failures
        }
    }

    fun load(context: Context, engine: GameEngine) {
        try {
            val f = File(context.filesDir, FILE_NAME)
            if (!f.exists()) return
            val root = JSONObject(f.readText())
            engine.cash = root.optLong("cash", engine.cash)
            engine.playerHp = root.optInt("hp", engine.playerHp).coerceIn(1, engine.playerMaxHp)
            engine.playerHunger = root.optDouble("hunger", engine.playerHunger.toDouble()).toFloat().coerceIn(5f, 100f)
            engine.profileScore = root.optInt("profileScore", 0)
            engine.outfit = runCatching { OutfitStyle.valueOf(root.getString("outfit")) }.getOrDefault(OutfitStyle.CASUAL)
            engine.wearingMask = root.optBoolean("wearingMask", false)
            engine.dayNumber = root.optInt("day", 1)

            val bagObj = root.optJSONObject("inventory")
            if (bagObj != null) {
                engine.inventory.clear()
                val keys = bagObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val item = runCatching { ItemType.valueOf(k) }.getOrNull() ?: continue
                    engine.inventory[item] = bagObj.getLong(k)
                }
            }

            val cwArr = root.optJSONArray("customWeapons")
            if (cwArr != null) {
                engine.customWeapons.clear()
                for (i in 0 until cwArr.length()) {
                    val o = cwArr.getJSONObject(i)
                    engine.customWeapons.add(
                        CustomWeapon(
                            id = o.getString("id"),
                            name = o.getString("name"),
                            frame = ForgeFrame.valueOf(o.getString("frame")),
                            barrel = ForgeBarrel.valueOf(o.getString("barrel")),
                            element = ForgeElement.valueOf(o.getString("element"))
                        )
                    )
                }
            }

            val achArr = root.optJSONArray("achievements")
            if (achArr != null) {
                for (i in 0 until achArr.length()) {
                    engine.unlockedAchievements.add(achArr.getString(i))
                }
            }

            val placedArr = root.optJSONArray("placed")
            if (placedArr != null) {
                for (i in 0 until placedArr.length()) {
                    val o = placedArr.getJSONObject(i)
                    val x = o.getInt("x")
                    val y = o.getInt("y")
                    val t = runCatching { TileType.valueOf(o.getString("t")) }.getOrNull() ?: continue
                    engine.overworld.set(x, y, t, playerPlaced = true)
                }
            }
        } catch (_: Throwable) {
            // Keep fresh world if save is corrupted
        }
    }
}
