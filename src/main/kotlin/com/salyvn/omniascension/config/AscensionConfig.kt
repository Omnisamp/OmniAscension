package com.salyvn.omniascension.config

import org.bukkit.Material
import org.bukkit.Particle
import org.bukkit.Sound
import org.bukkit.configuration.ConfigurationSection
import org.bukkit.plugin.java.JavaPlugin

enum class MilestoneType {
    MOB_KILLS,
    PLAYER_KILLS,
    PLAYTIME_MINUTES,
    MANUAL;

    companion object {
        fun parse(raw: String): MilestoneType =
            runCatching { valueOf(raw.uppercase()) }.getOrDefault(MANUAL)
    }
}

data class StatBonusSpec(
    val attribute: String,
    val amount: Double,
    val operation: String
)

data class InsigniaDefinition(
    val id: String,
    val displayName: String,
    val icon: Material,
    val milestoneType: MilestoneType,
    val milestoneTarget: Long,
    val lore: List<String>,
    val bonuses: List<StatBonusSpec>
)

data class BloodPactDefinition(
    val id: String,
    val displayName: String,
    val icon: Material,
    val maxHealthPenalty: Double,
    val meleeDamageBonus: Double,
    val lifestealPercent: Double,
    val movementSpeedBonus: Double,
    val lore: List<String>
)

enum class RelicAbilityType {
    DASH,
    GROUND_SLAM,
    HEAL,
    LEAP;

    companion object {
        fun parse(raw: String): RelicAbilityType =
            runCatching { valueOf(raw.uppercase()) }.getOrDefault(DASH)
    }
}

data class RelicDefinition(
    val id: String,
    val displayName: String,
    val material: Material,
    val ability: RelicAbilityType,
    val maxCharges: Int,
    val rechargeOnKill: Int,
    val cooldownSeconds: Int,
    val power: Double,
    val radius: Double,
    val healAmount: Double,
    val soundName: String,
    val particleName: String,
    val lore: List<String>
)

data class StatTomeDefinition(
    val id: String,
    val displayName: String,
    val material: Material,
    val statKey: String,
    val attribute: String,
    val amount: Double,
    val cap: Double,
    val operation: String,
    val soundName: String,
    val particleName: String,
    val lore: List<String>
)

data class GuiButtonSpec(
    val slot: Int,
    val material: Material,
    val name: String,
    val lore: List<String>
)

data class AdminModuleToggleSpec(
    val moduleKey: String,
    val slot: Int,
    val enabledMaterial: Material,
    val disabledMaterial: Material,
    val name: String,
    val lore: List<String>
)

class AscensionConfig(private val plugin: JavaPlugin) {

    @Volatile var insigniaEnabled: Boolean = true
    @Volatile var bloodPactsEnabled: Boolean = true
    @Volatile var relicsEnabled: Boolean = true
    @Volatile var statTomesEnabled: Boolean = true
    @Volatile var loadoutsEnabled: Boolean = true

    @Volatile var autosaveIntervalSeconds: Long = 120L

    @Volatile var updateCheckerEnabled: Boolean = true
    @Volatile var modrinthSlug: String = "omniascension"
    @Volatile var spigotResourceId: Int = 0
    @Volatile var notifyOpsOnJoin: Boolean = true

    @Volatile var insigniaMaxSlots: Int = 3
    @Volatile var insigniaMap: Map<String, InsigniaDefinition> = emptyMap()
    @Volatile var orderedInsignia: List<InsigniaDefinition> = emptyList()

    @Volatile var pactSwitchCooldownSeconds: Int = 30
    @Volatile var pactMap: Map<String, BloodPactDefinition> = emptyMap()
    @Volatile var orderedPacts: List<BloodPactDefinition> = emptyList()

    @Volatile var demoRelicId: String = "windstep_charm"
    @Volatile var relicMap: Map<String, RelicDefinition> = emptyMap()
    @Volatile var orderedRelics: List<RelicDefinition> = emptyList()

    @Volatile var demoTomeId: String = "tome_vitality"
    @Volatile var tomeMap: Map<String, StatTomeDefinition> = emptyMap()
    @Volatile var orderedTomes: List<StatTomeDefinition> = emptyList()

    @Volatile var loadoutMaxSlots: Int = 5
    @Volatile var loadoutSwapCooldownSeconds: Int = 5
    @Volatile var loadoutCombatLockSeconds: Int = 8
    @Volatile var loadoutSlotIcons: List<Material> = emptyList()

    @Volatile var fillerMaterial: Material = Material.GRAY_STAINED_GLASS_PANE
    @Volatile var stateEnabledText: String = "&aENABLED"
    @Volatile var stateDisabledText: String = "&cDISABLED"

    @Volatile var hubTitle: String = "&8OmniAscension - Character Build Hub"
    @Volatile var hubSize: Int = 27
    @Volatile var hubInsigniaButton: GuiButtonSpec = defaultButton(10, Material.NETHER_STAR, "&6Insignia Slots")
    @Volatile var hubPactButton: GuiButtonSpec = defaultButton(11, Material.REDSTONE, "&cBlood Pact Altar")
    @Volatile var hubRelicButton: GuiButtonSpec = defaultButton(13, Material.BLAZE_POWDER, "&bRelic Armory")
    @Volatile var hubTomeButton: GuiButtonSpec = defaultButton(15, Material.ENCHANTED_BOOK, "&aStat Tome Ledger")
    @Volatile var hubLoadoutButton: GuiButtonSpec = defaultButton(16, Material.ARMOR_STAND, "&e1-Click Loadouts")
    @Volatile var hubAdminButton: GuiButtonSpec = defaultButton(22, Material.COMPARATOR, "&dAdmin Controls")
    @Volatile var hubCloseButton: GuiButtonSpec = defaultButton(26, Material.BARRIER, "&cClose")

    @Volatile var insigniaMenuTitle: String = "&8Insignia Slots (%equipped%/%max_slots%)"
    @Volatile var insigniaMenuSize: Int = 27
    @Volatile var insigniaMenuSlots: List<Int> = listOf(10, 11, 12, 13, 14, 15, 16)
    @Volatile var insigniaMenuBackSlot: Int = 22
    @Volatile var insigniaStatusEquipped: String = "&aEQUIPPED &7(Click to unequip)"
    @Volatile var insigniaStatusUnlocked: String = "&eUNLOCKED &7(Click to equip)"
    @Volatile var insigniaStatusLocked: String = "&cLOCKED &7(Progress: %progress%/%target%)"

    @Volatile var pactMenuTitle: String = "&8Blood Pact Altar"
    @Volatile var pactMenuSize: Int = 27
    @Volatile var pactMenuSlots: List<Int> = listOf(11, 13, 15)
    @Volatile var pactRevokeButton: GuiButtonSpec = defaultButton(20, Material.MILK_BUCKET, "&fRevoke Active Pact")
    @Volatile var pactMenuBackSlot: Int = 22
    @Volatile var pactStatusActive: String = "&aACTIVE PACT"
    @Volatile var pactStatusAvailable: String = "&eClick to bind this pact"

    @Volatile var relicMenuTitle: String = "&8Relic Armory"
    @Volatile var relicMenuSize: Int = 27
    @Volatile var relicMenuSlots: List<Int> = listOf(10, 12, 14, 16)
    @Volatile var relicMenuBackSlot: Int = 22
    @Volatile var relicAdminHint: String = "&dAdmin: Click to claim a demo copy"

    @Volatile var tomeMenuTitle: String = "&8Stat Tome Ledger"
    @Volatile var tomeMenuSize: Int = 27
    @Volatile var tomeMenuSlots: List<Int> = listOf(10, 12, 14, 16)
    @Volatile var tomeMenuBackSlot: Int = 22
    @Volatile var tomeEntryLore: List<String> = listOf(
        "&7Attribute: &f%attribute%",
        "&7Current Bonus: &a+%current% &7/ &f+%cap%",
        "&7Tomes Consumed: &f%count%"
    )

    @Volatile var loadoutMenuTitle: String = "&81-Click Gear Loadouts"
    @Volatile var loadoutMenuSize: Int = 27
    @Volatile var loadoutMenuSlots: List<Int> = listOf(11, 12, 13, 14, 15)
    @Volatile var loadoutMenuBackSlot: Int = 22
    @Volatile var loadoutSavedLore: List<String> = listOf(
        "&7Items Stored: &f%items% &7/ 41 slots",
        "&aLeft-Click: &fEquip this loadout",
        "&eRight-Click: &fOverwrite with current gear",
        "&cShift-Right-Click: &fDelete preset"
    )
    @Volatile var loadoutEmptyLore: List<String> = listOf(
        "&7Empty preset slot.",
        "&eRight-Click: &fSave current 41-slot gear here"
    )

    @Volatile var adminGuiTitle: String = "&8OmniAscension - Admin Controls"
    @Volatile var adminGuiSize: Int = 36
    @Volatile var adminModuleButtons: Map<String, AdminModuleToggleSpec> = emptyMap()
    @Volatile var adminGrantRelicButton: GuiButtonSpec = defaultButton(20, Material.FEATHER, "&bGrant Demo Relic")
    @Volatile var adminGrantTomeButton: GuiButtonSpec = defaultButton(21, Material.ENCHANTED_BOOK, "&aGrant Demo Stat Tome")
    @Volatile var adminUnlockInsigniaButton: GuiButtonSpec = defaultButton(22, Material.NETHER_STAR, "&6Unlock All Insignia")
    @Volatile var adminReloadButton: GuiButtonSpec = defaultButton(24, Material.REPEATER, "&eReload Configuration")
    @Volatile var adminBackButton: GuiButtonSpec = defaultButton(31, Material.ARROW, "&fBack to Hub")

    @Volatile private var messages: Map<String, String> = emptyMap()

    fun load() {
        plugin.reloadConfig()
        val cfg = plugin.config

        insigniaEnabled = cfg.getBoolean("modules.insignia", true)
        bloodPactsEnabled = cfg.getBoolean("modules.blood-pacts", true)
        relicsEnabled = cfg.getBoolean("modules.relics", true)
        statTomesEnabled = cfg.getBoolean("modules.stat-tomes", true)
        loadoutsEnabled = cfg.getBoolean("modules.loadouts", true)

        autosaveIntervalSeconds = cfg.getLong("autosave-interval-seconds", 120L).coerceAtLeast(15L)

        updateCheckerEnabled = cfg.getBoolean("update-checker.enabled", true)
        modrinthSlug = cfg.getString("update-checker.modrinth-slug", "omniascension") ?: "omniascension"
        spigotResourceId = cfg.getInt("update-checker.spigot-resource-id", 0)
        notifyOpsOnJoin = cfg.getBoolean("update-checker.notify-ops-on-join", true)

        loadInsignia(cfg.getConfigurationSection("insignia"))
        loadBloodPacts(cfg.getConfigurationSection("blood-pacts"))
        loadRelics(cfg.getConfigurationSection("relics"))
        loadStatTomes(cfg.getConfigurationSection("stat-tomes"))
        loadLoadouts(cfg.getConfigurationSection("loadouts"))
        loadGui(cfg.getConfigurationSection("gui"))
        loadMessages(cfg.getConfigurationSection("messages"))
    }

    fun isModuleEnabled(moduleKey: String): Boolean = when (moduleKey.lowercase()) {
        "insignia" -> insigniaEnabled
        "blood-pacts" -> bloodPactsEnabled
        "relics" -> relicsEnabled
        "stat-tomes" -> statTomesEnabled
        "loadouts" -> loadoutsEnabled
        else -> false
    }

    fun setModuleEnabled(moduleKey: String, enabled: Boolean) {
        when (moduleKey.lowercase()) {
            "insignia" -> insigniaEnabled = enabled
            "blood-pacts" -> bloodPactsEnabled = enabled
            "relics" -> relicsEnabled = enabled
            "stat-tomes" -> statTomesEnabled = enabled
            "loadouts" -> loadoutsEnabled = enabled
            else -> return
        }
        plugin.config.set("modules.${moduleKey.lowercase()}", enabled)
        plugin.saveConfig()
    }

    fun prefix(): String = messages["prefix"] ?: "&8[&6OmniAscension&8] &r"

    fun message(key: String, fallback: String = "&7[$key]"): String = messages[key] ?: fallback

    fun parseMaterial(name: String?, fallback: Material): Material {
        if (name.isNullOrBlank()) return fallback
        return Material.matchMaterial(name.trim().uppercase()) ?: fallback
    }

    fun parseSound(name: String?): Sound? {
        if (name.isNullOrBlank()) return null
        val key = org.bukkit.NamespacedKey.minecraft(name.trim().lowercase().replace('_', '.'))
        val byKey = org.bukkit.Registry.SOUNDS.get(key)
        if (byKey != null) return byKey
        val rawKey = org.bukkit.NamespacedKey.minecraft(name.trim().lowercase())
        return org.bukkit.Registry.SOUNDS.get(rawKey)
    }

    fun parseParticle(name: String?): Particle? {
        if (name.isNullOrBlank()) return null
        return runCatching { Particle.valueOf(name.trim().uppercase()) }.getOrNull()
    }

    private fun loadInsignia(sec: ConfigurationSection?) {
        insigniaMaxSlots = (sec?.getInt("max-slots", 3) ?: 3).coerceIn(1, 9)
        val entriesSec = sec?.getConfigurationSection("entries")
        val list = mutableListOf<InsigniaDefinition>()
        if (entriesSec != null) {
            for (id in entriesSec.getKeys(false)) {
                val e = entriesSec.getConfigurationSection(id) ?: continue
                val bonuses = e.getMapList("bonuses").mapNotNull { m ->
                    val attr = m["attribute"]?.toString() ?: return@mapNotNull null
                    val amt = (m["amount"] as? Number)?.toDouble() ?: return@mapNotNull null
                    val op = m["operation"]?.toString() ?: "ADD_NUMBER"
                    StatBonusSpec(attr, amt, op)
                }
                list.add(
                    InsigniaDefinition(
                        id = id.lowercase(),
                        displayName = e.getString("display-name", id) ?: id,
                        icon = parseMaterial(e.getString("icon"), Material.NETHER_STAR),
                        milestoneType = MilestoneType.parse(e.getString("milestone-type", "MANUAL") ?: "MANUAL"),
                        milestoneTarget = e.getLong("milestone-target", 1L).coerceAtLeast(1L),
                        lore = e.getStringList("lore"),
                        bonuses = bonuses
                    )
                )
            }
        }
        orderedInsignia = list
        insigniaMap = list.associateBy { it.id }
    }

    private fun loadBloodPacts(sec: ConfigurationSection?) {
        pactSwitchCooldownSeconds = (sec?.getInt("switch-cooldown-seconds", 30) ?: 30).coerceAtLeast(0)
        val pactsSec = sec?.getConfigurationSection("pacts")
        val list = mutableListOf<BloodPactDefinition>()
        if (pactsSec != null) {
            for (id in pactsSec.getKeys(false)) {
                val e = pactsSec.getConfigurationSection(id) ?: continue
                list.add(
                    BloodPactDefinition(
                        id = id.lowercase(),
                        displayName = e.getString("display-name", id) ?: id,
                        icon = parseMaterial(e.getString("icon"), Material.REDSTONE),
                        maxHealthPenalty = e.getDouble("max-health-penalty", 4.0).coerceAtLeast(0.0),
                        meleeDamageBonus = e.getDouble("melee-damage-bonus", 2.0),
                        lifestealPercent = e.getDouble("lifesteal-percent", 0.1).coerceIn(0.0, 1.0),
                        movementSpeedBonus = e.getDouble("movement-speed-bonus", 0.0),
                        lore = e.getStringList("lore")
                    )
                )
            }
        }
        orderedPacts = list
        pactMap = list.associateBy { it.id }
    }

    private fun loadRelics(sec: ConfigurationSection?) {
        demoRelicId = (sec?.getString("demo-relic-id", "windstep_charm") ?: "windstep_charm").lowercase()
        val entriesSec = sec?.getConfigurationSection("entries")
        val list = mutableListOf<RelicDefinition>()
        if (entriesSec != null) {
            for (id in entriesSec.getKeys(false)) {
                val e = entriesSec.getConfigurationSection(id) ?: continue
                list.add(
                    RelicDefinition(
                        id = id.lowercase(),
                        displayName = e.getString("display-name", id) ?: id,
                        material = parseMaterial(e.getString("material"), Material.BLAZE_ROD),
                        ability = RelicAbilityType.parse(e.getString("ability", "DASH") ?: "DASH"),
                        maxCharges = e.getInt("max-charges", 3).coerceAtLeast(1),
                        rechargeOnKill = e.getInt("recharge-on-kill", 1).coerceAtLeast(0),
                        cooldownSeconds = e.getInt("cooldown-seconds", 5).coerceAtLeast(0),
                        power = e.getDouble("power", 1.5),
                        radius = e.getDouble("radius", 4.0).coerceAtLeast(0.0),
                        healAmount = e.getDouble("heal-amount", 6.0).coerceAtLeast(0.0),
                        soundName = e.getString("sound", "ENTITY_EXPERIENCE_ORB_PICKUP") ?: "",
                        particleName = e.getString("particle", "CLOUD") ?: "",
                        lore = e.getStringList("lore")
                    )
                )
            }
        }
        orderedRelics = list
        relicMap = list.associateBy { it.id }
    }

    private fun loadStatTomes(sec: ConfigurationSection?) {
        demoTomeId = (sec?.getString("demo-tome-id", "tome_vitality") ?: "tome_vitality").lowercase()
        val entriesSec = sec?.getConfigurationSection("entries")
        val list = mutableListOf<StatTomeDefinition>()
        if (entriesSec != null) {
            for (id in entriesSec.getKeys(false)) {
                val e = entriesSec.getConfigurationSection(id) ?: continue
                list.add(
                    StatTomeDefinition(
                        id = id.lowercase(),
                        displayName = e.getString("display-name", id) ?: id,
                        material = parseMaterial(e.getString("material"), Material.BOOK),
                        statKey = (e.getString("stat-key", id) ?: id).lowercase(),
                        attribute = e.getString("attribute", "max_health") ?: "max_health",
                        amount = e.getDouble("amount", 1.0).coerceAtLeast(0.01),
                        cap = e.getDouble("cap", 10.0).coerceAtLeast(0.01),
                        operation = e.getString("operation", "ADD_NUMBER") ?: "ADD_NUMBER",
                        soundName = e.getString("sound", "ENTITY_PLAYER_LEVELUP") ?: "",
                        particleName = e.getString("particle", "ENCHANT") ?: "",
                        lore = e.getStringList("lore")
                    )
                )
            }
        }
        orderedTomes = list
        tomeMap = list.associateBy { it.id }
    }

    private fun loadLoadouts(sec: ConfigurationSection?) {
        loadoutMaxSlots = (sec?.getInt("max-slots", 5) ?: 5).coerceIn(1, 9)
        loadoutSwapCooldownSeconds = (sec?.getInt("swap-cooldown-seconds", 5) ?: 5).coerceAtLeast(0)
        loadoutCombatLockSeconds = (sec?.getInt("combat-lock-seconds", 8) ?: 8).coerceAtLeast(0)
        val rawIcons = sec?.getStringList("slot-icons").orEmpty()
        loadoutSlotIcons = if (rawIcons.isEmpty()) {
            listOf(Material.IRON_CHESTPLATE, Material.DIAMOND_CHESTPLATE, Material.NETHERITE_CHESTPLATE)
        } else {
            rawIcons.map { parseMaterial(it, Material.IRON_CHESTPLATE) }
        }
    }

    private fun loadGui(sec: ConfigurationSection?) {
        fillerMaterial = parseMaterial(sec?.getString("filler-material"), Material.GRAY_STAINED_GLASS_PANE)
        stateEnabledText = sec?.getString("state-enabled", "&aENABLED") ?: "&aENABLED"
        stateDisabledText = sec?.getString("state-disabled", "&cDISABLED") ?: "&cDISABLED"

        val hub = sec?.getConfigurationSection("hub")
        hubTitle = hub?.getString("title", "&8OmniAscension - Character Build Hub") ?: "&8OmniAscension - Character Build Hub"
        hubSize = sanitizeSize(hub?.getInt("size", 27) ?: 27)
        val hb = hub?.getConfigurationSection("buttons")
        hubInsigniaButton = readButton(hb?.getConfigurationSection("insignia"), 10, Material.NETHER_STAR, "&6Insignia Slots")
        hubPactButton = readButton(hb?.getConfigurationSection("blood-pacts"), 11, Material.REDSTONE, "&cBlood Pact Altar")
        hubRelicButton = readButton(hb?.getConfigurationSection("relics"), 13, Material.BLAZE_POWDER, "&bRelic Armory")
        hubTomeButton = readButton(hb?.getConfigurationSection("stat-tomes"), 15, Material.ENCHANTED_BOOK, "&aStat Tome Ledger")
        hubLoadoutButton = readButton(hb?.getConfigurationSection("loadouts"), 16, Material.ARMOR_STAND, "&e1-Click Loadouts")
        hubAdminButton = readButton(hb?.getConfigurationSection("admin-shortcut"), 22, Material.COMPARATOR, "&dAdmin Controls")
        hubCloseButton = readButton(hb?.getConfigurationSection("close"), 26, Material.BARRIER, "&cClose")

        val ins = sec?.getConfigurationSection("insignia-menu")
        insigniaMenuTitle = ins?.getString("title", "&8Insignia Slots (%equipped%/%max_slots%)") ?: "&8Insignia Slots"
        insigniaMenuSize = sanitizeSize(ins?.getInt("size", 27) ?: 27)
        insigniaMenuSlots = ins?.getIntegerList("content-slots")?.takeIf { it.isNotEmpty() } ?: listOf(10, 11, 12, 13, 14, 15, 16)
        insigniaMenuBackSlot = ins?.getInt("back-slot", 22) ?: 22
        insigniaStatusEquipped = ins?.getString("status-equipped", "&aEQUIPPED &7(Click to unequip)") ?: "&aEQUIPPED"
        insigniaStatusUnlocked = ins?.getString("status-unlocked", "&eUNLOCKED &7(Click to equip)") ?: "&eUNLOCKED"
        insigniaStatusLocked = ins?.getString("status-locked", "&cLOCKED &7(Progress: %progress%/%target%)") ?: "&cLOCKED"

        val pm = sec?.getConfigurationSection("blood-pact-menu")
        pactMenuTitle = pm?.getString("title", "&8Blood Pact Altar") ?: "&8Blood Pact Altar"
        pactMenuSize = sanitizeSize(pm?.getInt("size", 27) ?: 27)
        pactMenuSlots = pm?.getIntegerList("content-slots")?.takeIf { it.isNotEmpty() } ?: listOf(11, 13, 15)
        pactRevokeButton = GuiButtonSpec(
            slot = pm?.getInt("revoke-slot", 20) ?: 20,
            material = parseMaterial(pm?.getString("revoke-material"), Material.MILK_BUCKET),
            name = pm?.getString("revoke-name", "&fRevoke Active Pact") ?: "&fRevoke Active Pact",
            lore = pm?.getStringList("revoke-lore").orEmpty()
        )
        pactMenuBackSlot = pm?.getInt("back-slot", 22) ?: 22
        pactStatusActive = pm?.getString("status-active", "&aACTIVE PACT") ?: "&aACTIVE PACT"
        pactStatusAvailable = pm?.getString("status-available", "&eClick to bind this pact") ?: "&eClick to bind"

        val rm = sec?.getConfigurationSection("relic-menu")
        relicMenuTitle = rm?.getString("title", "&8Relic Armory") ?: "&8Relic Armory"
        relicMenuSize = sanitizeSize(rm?.getInt("size", 27) ?: 27)
        relicMenuSlots = rm?.getIntegerList("content-slots")?.takeIf { it.isNotEmpty() } ?: listOf(10, 12, 14, 16)
        relicMenuBackSlot = rm?.getInt("back-slot", 22) ?: 22
        relicAdminHint = rm?.getString("admin-hint", "&dAdmin: Click to claim a demo copy") ?: "&dAdmin: Click to claim"

        val tm = sec?.getConfigurationSection("stat-tome-menu")
        tomeMenuTitle = tm?.getString("title", "&8Stat Tome Ledger") ?: "&8Stat Tome Ledger"
        tomeMenuSize = sanitizeSize(tm?.getInt("size", 27) ?: 27)
        tomeMenuSlots = tm?.getIntegerList("content-slots")?.takeIf { it.isNotEmpty() } ?: listOf(10, 12, 14, 16)
        tomeMenuBackSlot = tm?.getInt("back-slot", 22) ?: 22
        tomeEntryLore = tm?.getStringList("entry-lore")?.takeIf { it.isNotEmpty() } ?: listOf(
            "&7Attribute: &f%attribute%",
            "&7Current Bonus: &a+%current% &7/ &f+%cap%",
            "&7Tomes Consumed: &f%count%"
        )

        val lm = sec?.getConfigurationSection("loadout-menu")
        loadoutMenuTitle = lm?.getString("title", "&81-Click Gear Loadouts") ?: "&81-Click Gear Loadouts"
        loadoutMenuSize = sanitizeSize(lm?.getInt("size", 27) ?: 27)
        loadoutMenuSlots = lm?.getIntegerList("content-slots")?.takeIf { it.isNotEmpty() } ?: listOf(11, 12, 13, 14, 15)
        loadoutMenuBackSlot = lm?.getInt("back-slot", 22) ?: 22
        loadoutSavedLore = lm?.getStringList("saved-lore")?.takeIf { it.isNotEmpty() } ?: listOf(
            "&7Items Stored: &f%items% &7/ 41 slots",
            "&aLeft-Click: &fEquip this loadout",
            "&eRight-Click: &fOverwrite with current gear",
            "&cShift-Right-Click: &fDelete preset"
        )
        loadoutEmptyLore = lm?.getStringList("empty-lore")?.takeIf { it.isNotEmpty() } ?: listOf(
            "&7Empty preset slot.",
            "&eRight-Click: &fSave current 41-slot gear here"
        )

        val admin = sec?.getConfigurationSection("admin")
        adminGuiTitle = admin?.getString("title", "&8OmniAscension - Admin Controls") ?: "&8OmniAscension - Admin Controls"
        adminGuiSize = sanitizeSize(admin?.getInt("size", 36) ?: 36)
        val modMap = LinkedHashMap<String, AdminModuleToggleSpec>()
        val modSec = admin?.getConfigurationSection("modules")
        if (modSec != null) {
            for (key in modSec.getKeys(false)) {
                val m = modSec.getConfigurationSection(key) ?: continue
                modMap[key.lowercase()] = AdminModuleToggleSpec(
                    moduleKey = key.lowercase(),
                    slot = m.getInt("slot", 10),
                    enabledMaterial = parseMaterial(m.getString("enabled-material"), Material.LIME_DYE),
                    disabledMaterial = parseMaterial(m.getString("disabled-material"), Material.GRAY_DYE),
                    name = m.getString("name", key) ?: key,
                    lore = m.getStringList("lore")
                )
            }
        }
        adminModuleButtons = modMap

        val ab = admin?.getConfigurationSection("buttons")
        adminGrantRelicButton = readButton(ab?.getConfigurationSection("grant-relic"), 20, Material.FEATHER, "&bGrant Demo Relic")
        adminGrantTomeButton = readButton(ab?.getConfigurationSection("grant-tome"), 21, Material.ENCHANTED_BOOK, "&aGrant Demo Stat Tome")
        adminUnlockInsigniaButton = readButton(ab?.getConfigurationSection("unlock-insignia"), 22, Material.NETHER_STAR, "&6Unlock All Insignia")
        adminReloadButton = readButton(ab?.getConfigurationSection("reload"), 24, Material.REPEATER, "&eReload Configuration")
        adminBackButton = readButton(ab?.getConfigurationSection("back"), 31, Material.ARROW, "&fBack to Hub")
    }

    private fun loadMessages(sec: ConfigurationSection?) {
        val map = mutableMapOf<String, String>()
        if (sec != null) {
            for (key in sec.getKeys(false)) {
                map[key] = sec.getString(key) ?: ""
            }
        }
        messages = map
    }

    private fun readButton(sec: ConfigurationSection?, defSlot: Int, defMat: Material, defName: String): GuiButtonSpec =
        GuiButtonSpec(
            slot = sec?.getInt("slot", defSlot) ?: defSlot,
            material = parseMaterial(sec?.getString("material"), defMat),
            name = sec?.getString("name", defName) ?: defName,
            lore = sec?.getStringList("lore").orEmpty()
        )

    private fun sanitizeSize(raw: Int): Int {
        val clamped = raw.coerceIn(9, 54)
        return ((clamped + 8) / 9) * 9
    }

    private fun defaultButton(slot: Int, mat: Material, name: String) = GuiButtonSpec(slot, mat, name, emptyList())
}
