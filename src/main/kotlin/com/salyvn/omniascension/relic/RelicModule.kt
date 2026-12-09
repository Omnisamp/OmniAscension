package com.salyvn.omniascension.relic

import com.salyvn.omniascension.config.AscensionConfig
import com.salyvn.omniascension.config.RelicAbilityType
import com.salyvn.omniascension.config.RelicDefinition
import com.salyvn.omniascension.util.TextUtil
import org.bukkit.NamespacedKey
import org.bukkit.attribute.Attribute
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.Action
import org.bukkit.event.entity.EntityDamageEvent
import org.bukkit.event.entity.EntityDeathEvent
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType
import org.bukkit.plugin.java.JavaPlugin
import org.bukkit.util.Vector
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class RelicModule(
    private val plugin: JavaPlugin,
    private val config: AscensionConfig
) : Listener {

    private val relicIdKey = NamespacedKey(plugin, "relic_id")
    private val relicChargesKey = NamespacedKey(plugin, "relic_charges")

    private val cooldowns = ConcurrentHashMap<String, Long>()
    private val leapSafeUntil = ConcurrentHashMap<UUID, Long>()

    fun createRelicItem(def: RelicDefinition, charges: Int = def.maxCharges): ItemStack {
        val item = ItemStack(def.material, 1)
        updateRelicMeta(item, def, charges.coerceIn(0, def.maxCharges))
        return item
    }

    fun giveRelic(target: Player, relicId: String): RelicDefinition? {
        val def = config.relicMap[relicId.lowercase()] ?: return null
        val item = createRelicItem(def, def.maxCharges)
        target.scheduler.run(plugin, { _ ->
            if (!target.isOnline) return@run
            val leftover = target.inventory.addItem(item)
            for (extra in leftover.values) {
                target.world.dropItemNaturally(target.location, extra)
            }
        }, null)
        return def
    }

    fun readRelicId(item: ItemStack?): String? {
        if (item == null || item.type.isAir) return null
        val meta = item.itemMeta ?: return null
        return meta.persistentDataContainer.get(relicIdKey, PersistentDataType.STRING)?.lowercase()
    }

    @EventHandler(priority = EventPriority.HIGH)
    fun onRightClick(event: PlayerInteractEvent) {
        if (!config.relicsEnabled) return
        if (event.hand != EquipmentSlot.HAND) return
        if (event.action != Action.RIGHT_CLICK_AIR && event.action != Action.RIGHT_CLICK_BLOCK) return

        val item = event.item ?: return
        val relicId = readRelicId(item) ?: return
        val def = config.relicMap[relicId] ?: return
        val player = event.player
        event.isCancelled = true

        val now = System.currentTimeMillis()
        val cdKey = "${player.uniqueId}:${def.id}"
        val readyAt = cooldowns[cdKey] ?: 0L
        if (now < readyAt) {
            val secs = ((readyAt - now) / 1000L + 1L).coerceAtLeast(1L)
            val msg = config.prefix() + config.message("relic-cooldown")
                .replace("%name%", def.displayName)
                .replace("%seconds%", secs.toString())
            player.sendMessage(TextUtil.colorize(msg))
            return
        }

        val currentCharges = item.itemMeta?.persistentDataContainer?.get(relicChargesKey, PersistentDataType.INTEGER)
            ?: def.maxCharges
        if (currentCharges <= 0) {
            val msg = config.prefix() + config.message("relic-empty").replace("%name%", def.displayName)
            player.sendMessage(TextUtil.colorize(msg))
            return
        }

        val nextCharges = consumeCharge(currentCharges, def.maxCharges)
        updateRelicMeta(item, def, nextCharges)
        cooldowns[cdKey] = now + def.cooldownSeconds * 1000L

        executeAbility(player, def)

        val msg = config.prefix() + config.message("relic-activated")
            .replace("%name%", def.displayName)
            .replace("%charges%", nextCharges.toString())
            .replace("%max%", def.maxCharges.toString())
        player.sendMessage(TextUtil.colorize(msg))
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onEntityKill(event: EntityDeathEvent) {
        if (!config.relicsEnabled) return
        val killer = event.entity.killer ?: return
        for (slot in 0 until killer.inventory.size) {
            val item = killer.inventory.getItem(slot) ?: continue
            val relicId = readRelicId(item) ?: continue
            val def = config.relicMap[relicId] ?: continue
            if (def.rechargeOnKill <= 0) continue
            val current = item.itemMeta?.persistentDataContainer?.get(relicChargesKey, PersistentDataType.INTEGER) ?: 0
            val recharged = rechargeCharges(current, def.rechargeOnKill, def.maxCharges)
            if (recharged != current) {
                updateRelicMeta(item, def, recharged)
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onFallDamage(event: EntityDamageEvent) {
        if (event.cause != EntityDamageEvent.DamageCause.FALL) return
        val player = event.entity as? Player ?: return
        val until = leapSafeUntil[player.uniqueId] ?: return
        if (System.currentTimeMillis() <= until) {
            event.isCancelled = true
            leapSafeUntil.remove(player.uniqueId)
        }
    }

    private fun executeAbility(player: Player, def: RelicDefinition) {
        val loc = player.location
        val world = player.world
        when (def.ability) {
            RelicAbilityType.DASH -> {
                val dir = loc.direction.normalize().multiply(def.power).add(Vector(0.0, 0.22, 0.0))
                player.velocity = dir
            }
            RelicAbilityType.GROUND_SLAM -> {
                val r = def.radius.coerceAtLeast(1.0)
                for (entity in player.getNearbyEntities(r, r, r)) {
                    val target = entity as? LivingEntity ?: continue
                    if (target.uniqueId == player.uniqueId) continue
                    target.damage(def.power.coerceAtLeast(0.5), player)
                    val push = target.location.toVector().subtract(loc.toVector()).normalize().multiply(0.75)
                    push.y = 0.45
                    target.velocity = push
                }
            }
            RelicAbilityType.HEAL -> {
                val maxHp = player.getAttribute(Attribute.MAX_HEALTH)?.value ?: 20.0
                player.health = (player.health + def.healAmount).coerceAtMost(maxHp)
            }
            RelicAbilityType.LEAP -> {
                val dir = loc.direction.normalize().multiply(def.power * 0.65)
                dir.y = (def.power * 0.62).coerceIn(0.5, 1.8)
                player.velocity = dir
                leapSafeUntil[player.uniqueId] = System.currentTimeMillis() + 5000L
            }
        }

        val sound = config.parseSound(def.soundName)
        if (sound != null) {
            world.playSound(loc, sound, 1.0f, 1.0f)
        }
        val particle = config.parseParticle(def.particleName)
        if (particle != null) {
            world.spawnParticle(particle, loc.clone().add(0.0, 1.0, 0.0), 18, 0.45, 0.35, 0.45, 0.04)
        }
    }

    private fun updateRelicMeta(item: ItemStack, def: RelicDefinition, charges: Int) {
        val meta = item.itemMeta ?: return
        meta.displayName(TextUtil.guiComponent(def.displayName))
        val formattedLore = def.lore.map { line ->
            line.replace("%charges%", charges.toString())
                .replace("%max_charges%", def.maxCharges.toString())
                .replace("%cooldown%", def.cooldownSeconds.toString())
                .replace("%recharge%", def.rechargeOnKill.toString())
                .replace("%power%", TextUtil.formatDecimal(def.power))
                .replace("%radius%", TextUtil.formatDecimal(def.radius))
                .replace("%heal%", TextUtil.formatDecimal(def.healAmount))
        }
        meta.lore(TextUtil.guiLore(formattedLore))
        meta.persistentDataContainer.set(relicIdKey, PersistentDataType.STRING, def.id)
        meta.persistentDataContainer.set(relicChargesKey, PersistentDataType.INTEGER, charges)
        item.itemMeta = meta
    }

    companion object {
        fun consumeCharge(current: Int, maxCharges: Int): Int =
            (current.coerceAtMost(maxCharges) - 1).coerceAtLeast(0)

        fun rechargeCharges(current: Int, delta: Int, maxCharges: Int): Int =
            (current + delta.coerceAtLeast(0)).coerceIn(0, maxCharges)
    }
}
