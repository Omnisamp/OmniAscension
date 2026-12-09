package com.salyvn.omniascension.insignia

import com.salyvn.omniascension.config.AscensionConfig
import com.salyvn.omniascension.config.InsigniaDefinition
import com.salyvn.omniascension.config.MilestoneType
import com.salyvn.omniascension.store.AscensionPlayerStore
import com.salyvn.omniascension.util.AttributeUtil
import com.salyvn.omniascension.util.TextUtil
import io.papermc.paper.threadedregions.scheduler.ScheduledTask
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityDeathEvent
import org.bukkit.event.entity.PlayerDeathEvent
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.event.player.PlayerRespawnEvent
import org.bukkit.plugin.java.JavaPlugin
import java.util.UUID
import java.util.concurrent.TimeUnit

class InsigniaModule(
    private val plugin: JavaPlugin,
    private val config: AscensionConfig,
    private val store: AscensionPlayerStore
) : Listener {

    private var playtimeTask: ScheduledTask? = null

    fun start() {
        playtimeTask = Bukkit.getAsyncScheduler().runAtFixedRate(
            plugin,
            { _ -> tickPlaytimeMinute() },
            60L,
            60L,
            TimeUnit.SECONDS
        )
    }

    fun shutdown() {
        playtimeTask?.cancel()
        playtimeTask = null
    }

    fun progressFor(uuid: UUID, def: InsigniaDefinition): Long {
        val profile = store.get(uuid)
        if (profile.unlockedInsignia.contains(def.id)) return def.milestoneTarget
        return when (def.milestoneType) {
            MilestoneType.MOB_KILLS -> profile.milestoneCounters[COUNTER_MOB_KILLS] ?: 0L
            MilestoneType.PLAYER_KILLS -> profile.milestoneCounters[COUNTER_PLAYER_KILLS] ?: 0L
            MilestoneType.PLAYTIME_MINUTES -> profile.milestoneCounters[COUNTER_PLAYTIME_MIN] ?: 0L
            MilestoneType.MANUAL -> 0L
        }
    }

    fun isUnlocked(uuid: UUID, insigniaId: String): Boolean =
        store.get(uuid).unlockedInsignia.contains(insigniaId.lowercase())

    fun isEquipped(uuid: UUID, insigniaId: String): Boolean {
        val profile = store.get(uuid)
        return synchronized(profile.equippedInsignia) {
            profile.equippedInsignia.contains(insigniaId.lowercase())
        }
    }

    fun equippedIds(uuid: UUID): List<String> {
        val profile = store.get(uuid)
        return synchronized(profile.equippedInsignia) { profile.equippedInsignia.toList() }
    }

    fun unlockedCount(uuid: UUID): Int = store.get(uuid).unlockedInsignia.size

    fun unlock(player: Player, insigniaId: String, notify: Boolean = true): Boolean {
        val def = config.insigniaMap[insigniaId.lowercase()] ?: return false
        val profile = store.get(player.uniqueId)
        val added = profile.unlockedInsignia.add(def.id)
        if (added) {
            store.markDirty(player.uniqueId)
            if (notify) {
                player.scheduler.run(plugin, { _ ->
                    if (!player.isOnline) return@run
                    val msg = config.prefix() + config.message("insignia-unlocked")
                        .replace("%name%", def.displayName)
                    player.sendMessage(TextUtil.colorize(msg))
                }, null)
            }
        }
        return added
    }

    fun unlockAll(player: Player): Int {
        var count = 0
        for (def in config.orderedInsignia) {
            if (unlock(player, def.id, notify = false)) count++
        }
        return count
    }

    fun toggleEquip(player: Player, insigniaId: String) {
        if (!config.insigniaEnabled) {
            player.sendMessage(TextUtil.colorize(config.prefix() + config.message("module-disabled").replace("%module%", "insignia")))
            return
        }
        val def = config.insigniaMap[insigniaId.lowercase()] ?: return
        val profile = store.get(player.uniqueId)
        if (!profile.unlockedInsignia.contains(def.id)) {
            val msg = config.prefix() + config.message("insignia-locked").replace("%name%", def.displayName)
            player.sendMessage(TextUtil.colorize(msg))
            return
        }

        val action: String = synchronized(profile.equippedInsignia) {
            if (profile.equippedInsignia.contains(def.id)) {
                profile.equippedInsignia.remove(def.id)
                "unequipped"
            } else if (profile.equippedInsignia.size >= config.insigniaMaxSlots) {
                "full"
            } else {
                profile.equippedInsignia.add(def.id)
                "equipped"
            }
        }

        when (action) {
            "full" -> {
                val msg = config.prefix() + config.message("insignia-slots-full")
                    .replace("%max%", config.insigniaMaxSlots.toString())
                player.sendMessage(TextUtil.colorize(msg))
            }
            "equipped" -> {
                store.markDirty(player.uniqueId)
                refreshPlayer(player)
                val msg = config.prefix() + config.message("insignia-equipped").replace("%name%", def.displayName)
                player.sendMessage(TextUtil.colorize(msg))
            }
            "unequipped" -> {
                store.markDirty(player.uniqueId)
                refreshPlayer(player)
                val msg = config.prefix() + config.message("insignia-unequipped").replace("%name%", def.displayName)
                player.sendMessage(TextUtil.colorize(msg))
            }
        }
    }

    fun refreshPlayer(player: Player) {
        player.scheduler.run(plugin, { _ ->
            if (!player.isOnline) return@run
            AttributeUtil.stripByPrefix(player, MODIFIER_PREFIX)
            if (!config.insigniaEnabled) return@run

            val profile = store.get(player.uniqueId)
            val equipped = synchronized(profile.equippedInsignia) {
                profile.equippedInsignia.retainAll { config.insigniaMap.containsKey(it) }
                while (profile.equippedInsignia.size > config.insigniaMaxSlots) {
                    profile.equippedInsignia.removeAt(profile.equippedInsignia.lastIndex)
                }
                profile.equippedInsignia.toList()
            }

            for (id in equipped) {
                val def = config.insigniaMap[id] ?: continue
                for ((idx, bonus) in def.bonuses.withIndex()) {
                    AttributeUtil.applyModifier(
                        player = player,
                        attributeName = bonus.attribute,
                        keySuffix = "${MODIFIER_PREFIX}${def.id}_${idx}",
                        amount = bonus.amount,
                        operation = AttributeUtil.resolveOperation(bonus.operation),
                        plugin = plugin
                    )
                }
            }
        }, null)
    }

    fun stripAllOnline() {
        for (player in Bukkit.getOnlinePlayers()) {
            player.scheduler.run(plugin, { _ ->
                if (player.isOnline) AttributeUtil.stripByPrefix(player, MODIFIER_PREFIX)
            }, null)
        }
    }

    fun refreshAllOnline() {
        for (player in Bukkit.getOnlinePlayers()) {
            refreshPlayer(player)
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onMobDeath(event: EntityDeathEvent) {
        if (!config.insigniaEnabled) return
        if (event.entity is Player) return
        val killer = event.entity.killer ?: return
        incrementMilestone(killer, COUNTER_MOB_KILLS, MilestoneType.MOB_KILLS)
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onPlayerDeath(event: PlayerDeathEvent) {
        if (!config.insigniaEnabled) return
        val killer = event.entity.killer ?: return
        if (killer.uniqueId == event.entity.uniqueId) return
        incrementMilestone(killer, COUNTER_PLAYER_KILLS, MilestoneType.PLAYER_KILLS)
    }

    @EventHandler
    fun onJoin(event: PlayerJoinEvent) {
        refreshPlayer(event.player)
    }

    @EventHandler
    fun onRespawn(event: PlayerRespawnEvent) {
        refreshPlayer(event.player)
    }

    private fun tickPlaytimeMinute() {
        if (!config.insigniaEnabled) return
        for (player in Bukkit.getOnlinePlayers()) {
            incrementMilestone(player, COUNTER_PLAYTIME_MIN, MilestoneType.PLAYTIME_MINUTES)
        }
    }

    private fun incrementMilestone(player: Player, counterKey: String, type: MilestoneType) {
        val profile = store.get(player.uniqueId)
        val updated = profile.milestoneCounters.merge(counterKey, 1L, Long::plus) ?: 1L
        store.markDirty(player.uniqueId)
        for (def in config.orderedInsignia) {
            if (def.milestoneType == type && updated >= def.milestoneTarget) {
                unlock(player, def.id, notify = true)
            }
        }
    }

    companion object {
        const val MODIFIER_PREFIX = "insignia_"
        const val COUNTER_MOB_KILLS = "mob_kills"
        const val COUNTER_PLAYER_KILLS = "player_kills"
        const val COUNTER_PLAYTIME_MIN = "playtime_minutes"

        fun evaluateMilestoneUnlock(currentCount: Long, target: Long): Boolean =
            target > 0L && currentCount >= target
    }
}
