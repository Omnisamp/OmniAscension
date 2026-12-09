package com.salyvn.omniascension.stattome

import com.salyvn.omniascension.config.AscensionConfig
import com.salyvn.omniascension.config.StatTomeDefinition
import com.salyvn.omniascension.store.AscensionPlayerStore
import com.salyvn.omniascension.util.AttributeUtil
import com.salyvn.omniascension.util.TextUtil
import org.bukkit.Bukkit
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.Action
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.event.player.PlayerRespawnEvent
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType
import org.bukkit.plugin.java.JavaPlugin
import java.util.UUID

class StatTomeModule(
    private val plugin: JavaPlugin,
    private val config: AscensionConfig,
    private val store: AscensionPlayerStore
) : Listener {

    private val tomeIdKey = NamespacedKey(plugin, "tome_id")

    fun createTomeItem(def: StatTomeDefinition): ItemStack {
        val item = ItemStack(def.material, 1)
        val meta = item.itemMeta ?: return item
        meta.displayName(TextUtil.guiComponent(def.displayName))
        val lore = def.lore.map { line ->
            line.replace("%amount%", TextUtil.formatDecimal(def.amount))
                .replace("%cap%", TextUtil.formatDecimal(def.cap))
                .replace("%stat%", def.statKey)
                .replace("%attribute%", def.attribute)
        }
        meta.lore(TextUtil.guiLore(lore))
        meta.persistentDataContainer.set(tomeIdKey, PersistentDataType.STRING, def.id)
        item.itemMeta = meta
        return item
    }

    fun giveTome(target: Player, tomeId: String): StatTomeDefinition? {
        val def = config.tomeMap[tomeId.lowercase()] ?: return null
        val item = createTomeItem(def)
        target.scheduler.run(plugin, { _ ->
            if (!target.isOnline) return@run
            val leftover = target.inventory.addItem(item)
            for (extra in leftover.values) {
                target.world.dropItemNaturally(target.location, extra)
            }
        }, null)
        return def
    }

    fun currentBonus(uuid: UUID, statKey: String): Double =
        store.get(uuid).tomeBonuses[statKey.lowercase()] ?: 0.0

    fun consumedCount(uuid: UUID, statKey: String): Int =
        store.get(uuid).tomeCounts[statKey.lowercase()] ?: 0

    fun totalConsumed(uuid: UUID): Int =
        store.get(uuid).tomeCounts.values.sum()

    fun refreshPlayer(player: Player) {
        player.scheduler.run(plugin, { _ ->
            if (!player.isOnline) return@run
            AttributeUtil.stripByPrefix(player, MODIFIER_PREFIX)
            if (!config.statTomesEnabled) return@run

            val profile = store.get(player.uniqueId)
            val appliedKeys = HashSet<String>()
            for (def in config.orderedTomes) {
                if (!appliedKeys.add(def.statKey)) continue
                val bonus = (profile.tomeBonuses[def.statKey] ?: 0.0).coerceIn(0.0, def.cap)
                if (bonus <= 0.0) continue
                AttributeUtil.applyModifier(
                    player = player,
                    attributeName = def.attribute,
                    keySuffix = "${MODIFIER_PREFIX}${def.statKey}",
                    amount = bonus,
                    operation = AttributeUtil.resolveOperation(def.operation),
                    plugin = plugin
                )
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

    @EventHandler(priority = EventPriority.HIGH)
    fun onConsume(event: PlayerInteractEvent) {
        if (!config.statTomesEnabled) return
        if (event.hand != EquipmentSlot.HAND) return
        if (event.action != Action.RIGHT_CLICK_AIR && event.action != Action.RIGHT_CLICK_BLOCK) return

        val item = event.item ?: return
        val tomeId = item.itemMeta?.persistentDataContainer?.get(tomeIdKey, PersistentDataType.STRING)?.lowercase()
            ?: return
        val def = config.tomeMap[tomeId] ?: return
        val player = event.player
        event.isCancelled = true

        val profile = store.get(player.uniqueId)
        val current = profile.tomeBonuses[def.statKey] ?: 0.0
        val next = applyCappedIncrease(current, def.amount, def.cap)
        if (next == null) {
            val msg = config.prefix() + config.message("tome-capped")
                .replace("%stat%", def.statKey)
                .replace("%cap%", TextUtil.formatDecimal(def.cap))
            player.sendMessage(TextUtil.colorize(msg))
            return
        }

        if (item.amount > 1) {
            item.amount -= 1
        } else {
            player.inventory.setItemInMainHand(null)
        }

        profile.tomeBonuses[def.statKey] = next
        profile.tomeCounts.merge(def.statKey, 1, Int::plus)
        store.markDirty(player.uniqueId)
        refreshPlayer(player)

        val sound = config.parseSound(def.soundName)
        if (sound != null) {
            player.world.playSound(player.location, sound, 1.0f, 1.0f)
        }
        val particle = config.parseParticle(def.particleName)
        if (particle != null) {
            player.world.spawnParticle(particle, player.location.clone().add(0.0, 1.2, 0.0), 16, 0.4, 0.4, 0.4, 0.05)
        }

        val msg = config.prefix() + config.message("tome-consumed")
            .replace("%name%", def.displayName)
            .replace("%stat%", def.statKey)
            .replace("%total%", TextUtil.formatDecimal(next))
            .replace("%cap%", TextUtil.formatDecimal(def.cap))
        player.sendMessage(TextUtil.colorize(msg))
    }

    @EventHandler
    fun onJoin(event: PlayerJoinEvent) {
        refreshPlayer(event.player)
    }

    @EventHandler
    fun onRespawn(event: PlayerRespawnEvent) {
        refreshPlayer(event.player)
    }

    companion object {
        const val MODIFIER_PREFIX = "tome_"

        fun applyCappedIncrease(current: Double, amount: Double, cap: Double): Double? {
            if (current >= cap - 1e-9) return null
            return (current + amount).coerceAtMost(cap)
        }
    }
}
