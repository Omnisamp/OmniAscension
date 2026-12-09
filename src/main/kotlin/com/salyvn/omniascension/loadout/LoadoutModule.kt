package com.salyvn.omniascension.loadout

import com.salyvn.omniascension.config.AscensionConfig
import com.salyvn.omniascension.store.AscensionPlayerStore
import com.salyvn.omniascension.store.SavedLoadout
import com.salyvn.omniascension.util.TextUtil
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityDamageByEntityEvent
import org.bukkit.inventory.ItemStack
import org.bukkit.plugin.java.JavaPlugin
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class LoadoutModule(
    private val plugin: JavaPlugin,
    private val config: AscensionConfig,
    private val store: AscensionPlayerStore
) : Listener {

    private val combatUntil = ConcurrentHashMap<UUID, Long>()
    private val swapCooldownUntil = ConcurrentHashMap<UUID, Long>()

    fun loadoutSlotKey(index: Int): String = "preset_${index + 1}"

    fun loadoutDisplayName(index: Int): String = "Loadout ${index + 1}"

    fun getLoadout(uuid: UUID, index: Int): SavedLoadout? =
        store.get(uuid).loadouts[loadoutSlotKey(index)]

    fun savedCount(uuid: UUID): Int = store.get(uuid).loadouts.size

    fun saveLoadout(player: Player, index: Int) {
        if (!config.loadoutsEnabled) {
            player.sendMessage(TextUtil.colorize(config.prefix() + config.message("module-disabled").replace("%module%", "loadouts")))
            return
        }
        val slotKey = loadoutSlotKey(index)
        val display = loadoutDisplayName(index)
        val snapshot = captureFullInventory(player)
        val (encoded, count) = AscensionPlayerStore.encodeItems(snapshot)
        store.get(player.uniqueId).loadouts[slotKey] = SavedLoadout(
            slotKey = slotKey,
            displayName = display,
            encodedSlots = encoded,
            itemCount = count,
            savedAt = System.currentTimeMillis()
        )
        store.markDirty(player.uniqueId)
        val msg = config.prefix() + config.message("loadout-saved").replace("%slot%", display)
        player.sendMessage(TextUtil.colorize(msg))
    }

    fun equipLoadout(player: Player, index: Int) {
        if (!config.loadoutsEnabled) {
            player.sendMessage(TextUtil.colorize(config.prefix() + config.message("module-disabled").replace("%module%", "loadouts")))
            return
        }
        val slotKey = loadoutSlotKey(index)
        val display = loadoutDisplayName(index)
        val saved = store.get(player.uniqueId).loadouts[slotKey]
        if (saved == null) {
            val msg = config.prefix() + config.message("loadout-empty").replace("%slot%", display)
            player.sendMessage(TextUtil.colorize(msg))
            return
        }

        val now = System.currentTimeMillis()
        if (!player.hasPermission("omniascension.admin")) {
            val combatEnd = combatUntil[player.uniqueId] ?: 0L
            if (now < combatEnd) {
                val secs = ((combatEnd - now) / 1000L + 1L).coerceAtLeast(1L)
                val msg = config.prefix() + config.message("loadout-combat-locked").replace("%seconds%", secs.toString())
                player.sendMessage(TextUtil.colorize(msg))
                return
            }
            val cdEnd = swapCooldownUntil[player.uniqueId] ?: 0L
            if (now < cdEnd) {
                val secs = ((cdEnd - now) / 1000L + 1L).coerceAtLeast(1L)
                val msg = config.prefix() + config.message("loadout-cooldown").replace("%seconds%", secs.toString())
                player.sendMessage(TextUtil.colorize(msg))
                return
            }
        }

        val decoded = AscensionPlayerStore.decodeItems(saved.encodedSlots)
        swapCooldownUntil[player.uniqueId] = now + config.loadoutSwapCooldownSeconds * 1000L

        player.scheduler.run(plugin, { _ ->
            if (!player.isOnline) return@run
            applyFullInventory(player, decoded)
            val msg = config.prefix() + config.message("loadout-equipped").replace("%slot%", display)
            player.sendMessage(TextUtil.colorize(msg))
        }, null)
    }

    fun deleteLoadout(player: Player, index: Int) {
        val slotKey = loadoutSlotKey(index)
        val display = loadoutDisplayName(index)
        val removed = store.get(player.uniqueId).loadouts.remove(slotKey) != null
        if (removed) {
            store.markDirty(player.uniqueId)
            val msg = config.prefix() + config.message("loadout-deleted").replace("%slot%", display)
            player.sendMessage(TextUtil.colorize(msg))
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onCombatDamage(event: EntityDamageByEntityEvent) {
        if (!config.loadoutsEnabled || config.loadoutCombatLockSeconds <= 0) return
        val lockUntil = System.currentTimeMillis() + config.loadoutCombatLockSeconds * 1000L
        (event.entity as? Player)?.let { combatUntil[it.uniqueId] = lockUntil }
        (event.damager as? Player)?.let { combatUntil[it.uniqueId] = lockUntil }
    }

    private fun captureFullInventory(player: Player): Array<ItemStack?> {
        val inv = player.inventory
        val storage = inv.storageContents
        val armor = inv.armorContents
        val offhand = inv.itemInOffHand
        val combined = arrayOfNulls<ItemStack>(AscensionPlayerStore.LOADOUT_SLOT_COUNT)
        for (i in 0 until 36) {
            combined[i] = storage.getOrNull(i)?.clone()
        }
        for (i in 0 until 4) {
            combined[36 + i] = armor.getOrNull(i)?.clone()
        }
        combined[40] = if (offhand.type.isAir) null else offhand.clone()
        return combined
    }

    private fun applyFullInventory(player: Player, slots: Array<ItemStack?>) {
        val inv = player.inventory
        val storage = arrayOfNulls<ItemStack>(36)
        val armor = arrayOfNulls<ItemStack>(4)
        for (i in 0 until 36) {
            storage[i] = slots.getOrNull(i)?.clone()
        }
        for (i in 0 until 4) {
            armor[i] = slots.getOrNull(36 + i)?.clone()
        }
        inv.storageContents = storage
        inv.armorContents = armor
        inv.setItemInOffHand(slots.getOrNull(40)?.clone())
        player.updateInventory()
    }
}
