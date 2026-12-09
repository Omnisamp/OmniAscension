package com.salyvn.omniascension.gui

import com.salyvn.omniascension.OmniAscensionPlugin
import com.salyvn.omniascension.config.AscensionConfig
import com.salyvn.omniascension.config.GuiButtonSpec
import com.salyvn.omniascension.util.TextUtil
import net.kyori.adventure.text.Component
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.inventory.ClickType
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.InventoryHolder
import org.bukkit.inventory.ItemStack

class AscensionGuiModule(
    private val plugin: OmniAscensionPlugin,
    private val config: AscensionConfig
) : Listener {

    private sealed class AscensionHolder : InventoryHolder {
        lateinit var backing: Inventory
        override fun getInventory(): Inventory = backing
    }

    private class HubHolder : AscensionHolder()
    private class InsigniaHolder(val slotToId: Map<Int, String>) : AscensionHolder()
    private class BloodPactHolder(val slotToId: Map<Int, String>) : AscensionHolder()
    private class RelicHolder(val slotToId: Map<Int, String>) : AscensionHolder()
    private class StatTomeHolder : AscensionHolder()
    private class LoadoutHolder(val slotToIndex: Map<Int, Int>) : AscensionHolder()
    private class AdminHolder : AscensionHolder()

    fun openHub(player: Player) {
        val holder = HubHolder()
        val inv = Bukkit.createInventory(holder, config.hubSize, TextUtil.colorize(config.hubTitle))
        holder.backing = inv
        fillBackground(inv)

        val uuid = player.uniqueId
        val equippedCount = plugin.insignia.equippedIds(uuid).size
        val unlockedCount = plugin.insignia.unlockedCount(uuid)
        val activePactName = plugin.bloodPacts.activePact(uuid)?.displayName ?: "&7None"
        val tomeTotal = plugin.statTomes.totalConsumed(uuid)
        val loadoutCount = plugin.loadouts.savedCount(uuid)

        placeFormattedButton(
            inv,
            config.hubInsigniaButton,
            "%equipped%" to equippedCount.toString(),
            "%max_slots%" to config.insigniaMaxSlots.toString(),
            "%unlocked%" to unlockedCount.toString()
        )
        placeFormattedButton(
            inv,
            config.hubPactButton,
            "%active_pact%" to activePactName
        )
        placeFormattedButton(
            inv,
            config.hubRelicButton,
            "%relic_count%" to config.orderedRelics.size.toString()
        )
        placeFormattedButton(
            inv,
            config.hubTomeButton,
            "%tome_total%" to tomeTotal.toString()
        )
        placeFormattedButton(
            inv,
            config.hubLoadoutButton,
            "%loadout_count%" to loadoutCount.toString(),
            "%max_loadouts%" to config.loadoutMaxSlots.toString()
        )

        if (player.hasPermission("omniascension.admin")) {
            placeFormattedButton(inv, config.hubAdminButton)
        }
        placeFormattedButton(inv, config.hubCloseButton)
        player.openInventory(inv)
    }

    fun openInsigniaMenu(player: Player) {
        val uuid = player.uniqueId
        val equipped = plugin.insignia.equippedIds(uuid)
        val title = config.insigniaMenuTitle
            .replace("%equipped%", equipped.size.toString())
            .replace("%max_slots%", config.insigniaMaxSlots.toString())
        val slotToId = HashMap<Int, String>()
        val holder = InsigniaHolder(slotToId)
        val inv = Bukkit.createInventory(holder, config.insigniaMenuSize, TextUtil.colorize(title))
        holder.backing = inv
        fillBackground(inv)

        for ((index, def) in config.orderedInsignia.withIndex()) {
            val slot = config.insigniaMenuSlots.getOrNull(index) ?: break
            if (slot !in 0 until inv.size) continue
            slotToId[slot] = def.id
            val isEq = equipped.contains(def.id)
            val isUnl = plugin.insignia.isUnlocked(uuid, def.id)
            val progress = plugin.insignia.progressFor(uuid, def)
            val statusLine = when {
                isEq -> config.insigniaStatusEquipped
                isUnl -> config.insigniaStatusUnlocked
                else -> config.insigniaStatusLocked
                    .replace("%progress%", progress.toString())
                    .replace("%target%", def.milestoneTarget.toString())
            }
            val lore = def.lore + listOf("", statusLine)
            inv.setItem(slot, buildItem(def.icon, def.displayName, lore))
        }
        placeBackButton(inv, config.insigniaMenuBackSlot)
        player.openInventory(inv)
    }

    fun openBloodPactMenu(player: Player) {
        val activeId = plugin.bloodPacts.activePact(player.uniqueId)?.id
        val slotToId = HashMap<Int, String>()
        val holder = BloodPactHolder(slotToId)
        val inv = Bukkit.createInventory(holder, config.pactMenuSize, TextUtil.colorize(config.pactMenuTitle))
        holder.backing = inv
        fillBackground(inv)

        for ((index, def) in config.orderedPacts.withIndex()) {
            val slot = config.pactMenuSlots.getOrNull(index) ?: break
            if (slot !in 0 until inv.size) continue
            slotToId[slot] = def.id
            val status = if (def.id == activeId) config.pactStatusActive else config.pactStatusAvailable
            inv.setItem(slot, buildItem(def.icon, def.displayName, def.lore + listOf("", status)))
        }
        placeFormattedButton(inv, config.pactRevokeButton)
        placeBackButton(inv, config.pactMenuBackSlot)
        player.openInventory(inv)
    }

    fun openRelicMenu(player: Player) {
        val isAdmin = player.hasPermission("omniascension.admin")
        val slotToId = HashMap<Int, String>()
        val holder = RelicHolder(slotToId)
        val inv = Bukkit.createInventory(holder, config.relicMenuSize, TextUtil.colorize(config.relicMenuTitle))
        holder.backing = inv
        fillBackground(inv)

        for ((index, def) in config.orderedRelics.withIndex()) {
            val slot = config.relicMenuSlots.getOrNull(index) ?: break
            if (slot !in 0 until inv.size) continue
            slotToId[slot] = def.id
            val baseLore = def.lore.map { line ->
                line.replace("%charges%", def.maxCharges.toString())
                    .replace("%max_charges%", def.maxCharges.toString())
                    .replace("%cooldown%", def.cooldownSeconds.toString())
                    .replace("%recharge%", def.rechargeOnKill.toString())
                    .replace("%power%", TextUtil.formatDecimal(def.power))
                    .replace("%radius%", TextUtil.formatDecimal(def.radius))
                    .replace("%heal%", TextUtil.formatDecimal(def.healAmount))
            }
            val finalLore = if (isAdmin) baseLore + listOf("", config.relicAdminHint) else baseLore
            inv.setItem(slot, buildItem(def.material, def.displayName, finalLore))
        }
        placeBackButton(inv, config.relicMenuBackSlot)
        player.openInventory(inv)
    }

    fun openStatTomeMenu(player: Player) {
        val holder = StatTomeHolder()
        val inv = Bukkit.createInventory(holder, config.tomeMenuSize, TextUtil.colorize(config.tomeMenuTitle))
        holder.backing = inv
        fillBackground(inv)

        val uuid = player.uniqueId
        for ((index, def) in config.orderedTomes.withIndex()) {
            val slot = config.tomeMenuSlots.getOrNull(index) ?: break
            if (slot !in 0 until inv.size) continue
            val current = plugin.statTomes.currentBonus(uuid, def.statKey)
            val count = plugin.statTomes.consumedCount(uuid, def.statKey)
            val lore = config.tomeEntryLore.map { line ->
                line.replace("%attribute%", def.attribute)
                    .replace("%current%", TextUtil.formatDecimal(current))
                    .replace("%cap%", TextUtil.formatDecimal(def.cap))
                    .replace("%count%", count.toString())
            }
            inv.setItem(slot, buildItem(def.material, def.displayName, lore))
        }
        placeBackButton(inv, config.tomeMenuBackSlot)
        player.openInventory(inv)
    }

    fun openLoadoutMenu(player: Player) {
        val slotToIndex = HashMap<Int, Int>()
        val holder = LoadoutHolder(slotToIndex)
        val inv = Bukkit.createInventory(holder, config.loadoutMenuSize, TextUtil.colorize(config.loadoutMenuTitle))
        holder.backing = inv
        fillBackground(inv)

        val uuid = player.uniqueId
        val max = config.loadoutMaxSlots
        for (index in 0 until max) {
            val slot = config.loadoutMenuSlots.getOrNull(index) ?: break
            if (slot !in 0 until inv.size) continue
            slotToIndex[slot] = index
            val saved = plugin.loadouts.getLoadout(uuid, index)
            val icon = config.loadoutSlotIcons.getOrNull(index) ?: Material.IRON_CHESTPLATE
            val name = "&e${plugin.loadouts.loadoutDisplayName(index)}"
            val lore = if (saved != null) {
                config.loadoutSavedLore.map { it.replace("%items%", saved.itemCount.toString()) }
            } else {
                config.loadoutEmptyLore
            }
            inv.setItem(slot, buildItem(icon, name, lore))
        }
        placeBackButton(inv, config.loadoutMenuBackSlot)
        player.openInventory(inv)
    }

    fun openAdminMenu(player: Player) {
        val holder = AdminHolder()
        val inv = Bukkit.createInventory(holder, config.adminGuiSize, TextUtil.colorize(config.adminGuiTitle))
        holder.backing = inv
        fillBackground(inv)

        for ((moduleKey, spec) in config.adminModuleButtons) {
            if (spec.slot !in 0 until inv.size) continue
            val enabled = config.isModuleEnabled(moduleKey)
            val mat = if (enabled) spec.enabledMaterial else spec.disabledMaterial
            val stateText = if (enabled) config.stateEnabledText else config.stateDisabledText
            val lore = spec.lore.map { it.replace("%state%", stateText) }
            inv.setItem(spec.slot, buildItem(mat, spec.name, lore))
        }

        placeFormattedButton(inv, config.adminGrantRelicButton)
        placeFormattedButton(inv, config.adminGrantTomeButton)
        placeFormattedButton(inv, config.adminUnlockInsigniaButton)
        placeFormattedButton(inv, config.adminReloadButton)
        placeFormattedButton(inv, config.adminBackButton)
        player.openInventory(inv)
    }

    @EventHandler
    fun onInventoryClick(event: InventoryClickEvent) {
        val holder = event.view.topInventory.holder as? AscensionHolder ?: return
        event.isCancelled = true

        val player = event.whoClicked as? Player ?: return
        if (event.clickedInventory != event.view.topInventory) return
        val slot = event.slot

        when (holder) {
            is HubHolder -> handleHubClick(player, slot)
            is InsigniaHolder -> {
                if (slot == config.insigniaMenuBackSlot) {
                    openHub(player)
                    return
                }
                val id = holder.slotToId[slot] ?: return
                plugin.insignia.toggleEquip(player, id)
                openInsigniaMenu(player)
            }
            is BloodPactHolder -> {
                if (slot == config.pactMenuBackSlot) {
                    openHub(player)
                    return
                }
                if (slot == config.pactRevokeButton.slot) {
                    plugin.bloodPacts.revokePact(player)
                    openBloodPactMenu(player)
                    return
                }
                val id = holder.slotToId[slot] ?: return
                plugin.bloodPacts.bindPact(player, id)
                openBloodPactMenu(player)
            }
            is RelicHolder -> {
                if (slot == config.relicMenuBackSlot) {
                    openHub(player)
                    return
                }
                if (player.hasPermission("omniascension.admin")) {
                    val id = holder.slotToId[slot] ?: return
                    val def = plugin.relics.giveRelic(player, id)
                    if (def != null) {
                        val msg = config.prefix() + config.message("relic-given")
                            .replace("%name%", def.displayName)
                            .replace("%player%", player.name)
                        player.sendMessage(TextUtil.colorize(msg))
                    }
                }
            }
            is StatTomeHolder -> {
                if (slot == config.tomeMenuBackSlot) openHub(player)
            }
            is LoadoutHolder -> {
                if (slot == config.loadoutMenuBackSlot) {
                    openHub(player)
                    return
                }
                val idx = holder.slotToIndex[slot] ?: return
                when (event.click) {
                    ClickType.LEFT -> {
                        player.closeInventory()
                        plugin.loadouts.equipLoadout(player, idx)
                    }
                    ClickType.RIGHT -> {
                        plugin.loadouts.saveLoadout(player, idx)
                        openLoadoutMenu(player)
                    }
                    ClickType.SHIFT_RIGHT -> {
                        plugin.loadouts.deleteLoadout(player, idx)
                        openLoadoutMenu(player)
                    }
                    else -> {}
                }
            }
            is AdminHolder -> handleAdminClick(player, slot)
        }
    }

    private fun handleHubClick(player: Player, slot: Int) {
        when (slot) {
            config.hubInsigniaButton.slot -> openInsigniaMenu(player)
            config.hubPactButton.slot -> openBloodPactMenu(player)
            config.hubRelicButton.slot -> openRelicMenu(player)
            config.hubTomeButton.slot -> openStatTomeMenu(player)
            config.hubLoadoutButton.slot -> openLoadoutMenu(player)
            config.hubAdminButton.slot -> {
                if (player.hasPermission("omniascension.admin")) openAdminMenu(player)
            }
            config.hubCloseButton.slot -> player.closeInventory()
        }
    }

    private fun handleAdminClick(player: Player, slot: Int) {
        if (!player.hasPermission("omniascension.admin")) {
            player.closeInventory()
            player.sendMessage(TextUtil.colorize(config.prefix() + config.message("no-permission")))
            return
        }

        for ((moduleKey, spec) in config.adminModuleButtons) {
            if (slot == spec.slot) {
                val next = !config.isModuleEnabled(moduleKey)
                plugin.toggleModule(moduleKey, next)
                val stateText = if (next) config.stateEnabledText else config.stateDisabledText
                val msg = config.prefix() + config.message("module-toggled")
                    .replace("%module%", moduleKey)
                    .replace("%state%", stateText)
                player.sendMessage(TextUtil.colorize(msg))
                openAdminMenu(player)
                return
            }
        }

        when (slot) {
            config.adminGrantRelicButton.slot -> {
                val id = config.demoRelicId
                val def = plugin.relics.giveRelic(player, id)
                    ?: config.orderedRelics.firstOrNull()?.let { plugin.relics.giveRelic(player, it.id) }
                if (def != null) {
                    val msg = config.prefix() + config.message("relic-given")
                        .replace("%name%", def.displayName)
                        .replace("%player%", player.name)
                    player.sendMessage(TextUtil.colorize(msg))
                }
            }
            config.adminGrantTomeButton.slot -> {
                val id = config.demoTomeId
                val def = plugin.statTomes.giveTome(player, id)
                    ?: config.orderedTomes.firstOrNull()?.let { plugin.statTomes.giveTome(player, it.id) }
                if (def != null) {
                    val msg = config.prefix() + config.message("tome-given")
                        .replace("%name%", def.displayName)
                        .replace("%player%", player.name)
                    player.sendMessage(TextUtil.colorize(msg))
                }
            }
            config.adminUnlockInsigniaButton.slot -> {
                plugin.insignia.unlockAll(player)
                val msg = config.prefix() + config.message("insignia-admin-unlocked")
                    .replace("%target%", "all insignia")
                    .replace("%player%", player.name)
                player.sendMessage(TextUtil.colorize(msg))
            }
            config.adminReloadButton.slot -> {
                plugin.reload()
                player.sendMessage(TextUtil.colorize(config.prefix() + config.message("reloaded")))
                openAdminMenu(player)
            }
            config.adminBackButton.slot -> openHub(player)
        }
    }

    private fun fillBackground(inv: Inventory) {
        val filler = ItemStack(config.fillerMaterial)
        val meta = filler.itemMeta
        if (meta != null) {
            meta.displayName(Component.empty())
            filler.itemMeta = meta
        }
        for (i in 0 until inv.size) inv.setItem(i, filler)
    }

    private fun placeBackButton(inv: Inventory, slot: Int) {
        if (slot !in 0 until inv.size) return
        val back = config.adminBackButton
        inv.setItem(slot, buildItem(back.material, back.name, back.lore))
    }

    private fun placeFormattedButton(inv: Inventory, spec: GuiButtonSpec, vararg replacements: Pair<String, String>) {
        if (spec.slot !in 0 until inv.size) return
        val lore = spec.lore.map { raw ->
            var line = raw
            for ((k, v) in replacements) line = line.replace(k, v)
            line
        }
        inv.setItem(spec.slot, buildItem(spec.material, spec.name, lore))
    }

    private fun buildItem(material: Material, name: String, lore: List<String>): ItemStack {
        val item = ItemStack(material)
        val meta = item.itemMeta ?: return item
        meta.displayName(TextUtil.guiComponent(name))
        if (lore.isNotEmpty()) meta.lore(TextUtil.guiLore(lore))
        item.itemMeta = meta
        return item
    }
}
