package com.salyvn.omniascension.store

import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.inventory.ItemStack
import org.bukkit.plugin.java.JavaPlugin
import java.io.File
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Base64
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class SavedLoadout(
    val slotKey: String,
    val displayName: String,
    val encodedSlots: List<String>,
    val itemCount: Int,
    val savedAt: Long
)

class PlayerAscensionProfile {
    val unlockedInsignia: MutableSet<String> = ConcurrentHashMap.newKeySet()
    val equippedInsignia: MutableList<String> = java.util.Collections.synchronizedList(mutableListOf())
    val milestoneCounters: ConcurrentHashMap<String, Long> = ConcurrentHashMap()

    @Volatile var activePactId: String? = null
    @Volatile var pactSwitchReadyAt: Long = 0L

    val tomeBonuses: ConcurrentHashMap<String, Double> = ConcurrentHashMap()
    val tomeCounts: ConcurrentHashMap<String, Int> = ConcurrentHashMap()

    val loadouts: ConcurrentHashMap<String, SavedLoadout> = ConcurrentHashMap()
}

class AscensionPlayerStore(private val plugin: JavaPlugin) {

    private val cache = ConcurrentHashMap<UUID, PlayerAscensionProfile>()
    private val dirty = ConcurrentHashMap.newKeySet<UUID>()
    private val saveLocks = ConcurrentHashMap<UUID, Any>()
    private val dir = File(plugin.dataFolder, "playerdata").apply { mkdirs() }

    fun get(uuid: UUID): PlayerAscensionProfile = cache.computeIfAbsent(uuid) { load(it) }

    fun markDirty(uuid: UUID) {
        dirty.add(uuid)
    }

    fun save(uuid: UUID) {
        val profile = cache[uuid] ?: return
        synchronized(saveLocks.computeIfAbsent(uuid) { Any() }) {
            val yml = YamlConfiguration()
            yml.set("insignia.unlocked", profile.unlockedInsignia.sorted())
            val equippedCopy = synchronized(profile.equippedInsignia) { profile.equippedInsignia.toList() }
            yml.set("insignia.equipped", equippedCopy)
            for ((counterKey, count) in profile.milestoneCounters) {
                yml.set("milestones.$counterKey", count)
            }
            yml.set("blood-pact.active", profile.activePactId)
            yml.set("blood-pact.switch-ready-at", profile.pactSwitchReadyAt)

            for ((statKey, bonus) in profile.tomeBonuses) {
                yml.set("tomes.bonuses.$statKey", bonus)
            }
            for ((statKey, count) in profile.tomeCounts) {
                yml.set("tomes.counts.$statKey", count)
            }
            for ((slotKey, loadout) in profile.loadouts) {
                val base = "loadouts.$slotKey"
                yml.set("$base.display-name", loadout.displayName)
                yml.set("$base.item-count", loadout.itemCount)
                yml.set("$base.saved-at", loadout.savedAt)
                yml.set("$base.slots", loadout.encodedSlots)
            }
            runCatching { atomicWrite(yml, fileFor(uuid)) }
                .onFailure { plugin.logger.warning("Failed to save OmniAscension data for $uuid: ${it.message}") }
        }
    }

    fun saveAll() {
        val targets = if (dirty.isEmpty()) cache.keys.toList() else dirty.toList()
        for (uuid in targets) {
            save(uuid)
            dirty.remove(uuid)
        }
    }

    fun saveAndUnload(uuid: UUID) {
        if (dirty.remove(uuid) || cache.containsKey(uuid)) {
            save(uuid)
        }
        cache.remove(uuid)
    }

    private fun fileFor(uuid: UUID): File = File(dir, "$uuid.yml")

    private fun load(uuid: UUID): PlayerAscensionProfile {
        val profile = PlayerAscensionProfile()
        val file = fileFor(uuid)
        if (!file.exists()) return profile

        val yml = YamlConfiguration.loadConfiguration(file)
        profile.unlockedInsignia.addAll(yml.getStringList("insignia.unlocked").map { it.lowercase() })
        synchronized(profile.equippedInsignia) {
            profile.equippedInsignia.addAll(yml.getStringList("insignia.equipped").map { it.lowercase() })
        }
        val mileSec = yml.getConfigurationSection("milestones")
        if (mileSec != null) {
            for (k in mileSec.getKeys(false)) {
                profile.milestoneCounters[k.lowercase()] = yml.getLong("milestones.$k", 0L).coerceAtLeast(0L)
            }
        }
        profile.activePactId = yml.getString("blood-pact.active")?.lowercase()?.takeIf { it.isNotBlank() }
        profile.pactSwitchReadyAt = yml.getLong("blood-pact.switch-ready-at", 0L)

        val bonusSec = yml.getConfigurationSection("tomes.bonuses")
        if (bonusSec != null) {
            for (k in bonusSec.getKeys(false)) {
                profile.tomeBonuses[k.lowercase()] = yml.getDouble("tomes.bonuses.$k", 0.0).coerceAtLeast(0.0)
            }
        }
        val countSec = yml.getConfigurationSection("tomes.counts")
        if (countSec != null) {
            for (k in countSec.getKeys(false)) {
                profile.tomeCounts[k.lowercase()] = yml.getInt("tomes.counts.$k", 0).coerceAtLeast(0)
            }
        }

        val loadSec = yml.getConfigurationSection("loadouts")
        if (loadSec != null) {
            for (slotKey in loadSec.getKeys(false)) {
                val base = "loadouts.$slotKey"
                val slots = yml.getStringList("$base.slots")
                val name = yml.getString("$base.display-name", slotKey) ?: slotKey
                val itemCount = yml.getInt("$base.item-count", slots.count { it.isNotEmpty() })
                val savedAt = yml.getLong("$base.saved-at", 0L)
                profile.loadouts[slotKey.lowercase()] = SavedLoadout(
                    slotKey = slotKey.lowercase(),
                    displayName = name,
                    encodedSlots = slots,
                    itemCount = itemCount,
                    savedAt = savedAt
                )
            }
        }
        return profile
    }

    private fun atomicWrite(yml: YamlConfiguration, file: File) {
        val tmp = File(file.parentFile, file.name + ".tmp")
        yml.save(tmp)
        try {
            Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }

    companion object {
        const val LOADOUT_SLOT_COUNT = 41
        private val encoder = Base64.getEncoder()
        private val decoder = Base64.getDecoder()

        fun encodeItems(slots: Array<ItemStack?>): Pair<List<String>, Int> {
            var count = 0
            val list = ArrayList<String>(LOADOUT_SLOT_COUNT)
            for (i in 0 until LOADOUT_SLOT_COUNT) {
                val item = slots.getOrNull(i)
                if (item == null || item.type.isAir) {
                    list.add("")
                } else {
                    list.add(encoder.encodeToString(item.serializeAsBytes()))
                    count++
                }
            }
            return list to count
        }

        fun decodeItems(encoded: List<String>): Array<ItemStack?> {
            val result = arrayOfNulls<ItemStack>(LOADOUT_SLOT_COUNT)
            for (i in 0 until minOf(encoded.size, LOADOUT_SLOT_COUNT)) {
                val raw = encoded[i]
                if (raw.isEmpty()) continue
                result[i] = runCatching { ItemStack.deserializeBytes(decoder.decode(raw)) }.getOrNull()
            }
            return result
        }
    }
}
