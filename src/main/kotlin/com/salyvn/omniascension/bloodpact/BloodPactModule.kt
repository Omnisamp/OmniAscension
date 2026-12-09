package com.salyvn.omniascension.bloodpact

import com.salyvn.omniascension.config.AscensionConfig
import com.salyvn.omniascension.config.BloodPactDefinition
import com.salyvn.omniascension.store.AscensionPlayerStore
import com.salyvn.omniascension.util.AttributeUtil
import com.salyvn.omniascension.util.TextUtil
import org.bukkit.Bukkit
import org.bukkit.attribute.Attribute
import org.bukkit.attribute.AttributeModifier
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityDamageByEntityEvent
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.event.player.PlayerRespawnEvent
import org.bukkit.plugin.java.JavaPlugin
import java.util.UUID

class BloodPactModule(
    private val plugin: JavaPlugin,
    private val config: AscensionConfig,
    private val store: AscensionPlayerStore
) : Listener {

    fun activePact(uuid: UUID): BloodPactDefinition? {
        if (!config.bloodPactsEnabled) return null
        val id = store.get(uuid).activePactId ?: return null
        return config.pactMap[id]
    }

    fun bindPact(player: Player, pactId: String) {
        if (!config.bloodPactsEnabled) {
            player.sendMessage(TextUtil.colorize(config.prefix() + config.message("module-disabled").replace("%module%", "blood-pacts")))
            return
        }
        val def = config.pactMap[pactId.lowercase()] ?: return
        val profile = store.get(player.uniqueId)
        val now = System.currentTimeMillis()
        if (profile.activePactId == def.id) {
            revokePact(player)
            return
        }
        if (now < profile.pactSwitchReadyAt && !player.hasPermission("omniascension.admin")) {
            val remaining = ((profile.pactSwitchReadyAt - now) / 1000L + 1L).coerceAtLeast(1L)
            val msg = config.prefix() + config.message("pact-cooldown").replace("%seconds%", remaining.toString())
            player.sendMessage(TextUtil.colorize(msg))
            return
        }
        profile.activePactId = def.id
        profile.pactSwitchReadyAt = now + config.pactSwitchCooldownSeconds * 1000L
        store.markDirty(player.uniqueId)
        refreshPlayer(player)
        val msg = config.prefix() + config.message("pact-bound").replace("%name%", def.displayName)
        player.sendMessage(TextUtil.colorize(msg))
    }

    fun revokePact(player: Player) {
        val profile = store.get(player.uniqueId)
        if (profile.activePactId == null) {
            player.sendMessage(TextUtil.colorize(config.prefix() + config.message("pact-none")))
            return
        }
        profile.activePactId = null
        store.markDirty(player.uniqueId)
        refreshPlayer(player)
        player.sendMessage(TextUtil.colorize(config.prefix() + config.message("pact-revoked")))
    }

    fun refreshPlayer(player: Player) {
        player.scheduler.run(plugin, { _ ->
            if (!player.isOnline) return@run
            AttributeUtil.stripByPrefix(player, MODIFIER_PREFIX)
            val pact = activePact(player.uniqueId) ?: return@run

            val baseMaxHealth = player.getAttribute(Attribute.MAX_HEALTH)?.baseValue ?: 20.0
            val safePenalty = clampHealthPenalty(baseMaxHealth, pact.maxHealthPenalty)
            if (safePenalty > 0.0) {
                AttributeUtil.applyModifier(
                    player = player,
                    attributeName = "max_health",
                    keySuffix = "${MODIFIER_PREFIX}max_health",
                    amount = -safePenalty,
                    operation = AttributeModifier.Operation.ADD_NUMBER,
                    plugin = plugin
                )
            }
            if (pact.meleeDamageBonus != 0.0) {
                AttributeUtil.applyModifier(
                    player = player,
                    attributeName = "attack_damage",
                    keySuffix = "${MODIFIER_PREFIX}attack_damage",
                    amount = pact.meleeDamageBonus,
                    operation = AttributeModifier.Operation.ADD_NUMBER,
                    plugin = plugin
                )
            }
            if (pact.movementSpeedBonus != 0.0) {
                AttributeUtil.applyModifier(
                    player = player,
                    attributeName = "movement_speed",
                    keySuffix = "${MODIFIER_PREFIX}movement_speed",
                    amount = pact.movementSpeedBonus,
                    operation = AttributeModifier.Operation.ADD_SCALAR,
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

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onMeleeHit(event: EntityDamageByEntityEvent) {
        if (!config.bloodPactsEnabled) return
        val attacker = event.damager as? Player ?: return
        val pact = activePact(attacker.uniqueId) ?: return
        if (pact.lifestealPercent <= 0.0 || event.finalDamage <= 0.0) return

        val maxHp = attacker.getAttribute(Attribute.MAX_HEALTH)?.value ?: return
        val healed = calculateLifestealHealth(attacker.health, maxHp, event.finalDamage, pact.lifestealPercent)
        if (healed > attacker.health) {
            attacker.health = healed
        }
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
        const val MODIFIER_PREFIX = "pact_"

        fun clampHealthPenalty(baseMaxHealth: Double, requestedPenalty: Double): Double {
            val maxAllowed = (baseMaxHealth - 2.0).coerceAtLeast(0.0)
            return requestedPenalty.coerceIn(0.0, maxAllowed)
        }

        fun calculateLifestealHealth(
            currentHealth: Double,
            maxHealth: Double,
            finalDamage: Double,
            lifestealPercent: Double
        ): Double {
            if (finalDamage <= 0.0 || lifestealPercent <= 0.0) return currentHealth
            val gain = finalDamage * lifestealPercent.coerceIn(0.0, 1.0)
            return (currentHealth + gain).coerceAtMost(maxHealth)
        }
    }
}
