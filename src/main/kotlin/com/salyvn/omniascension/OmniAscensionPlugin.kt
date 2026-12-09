package com.salyvn.omniascension

import com.salyvn.omniascension.bloodpact.BloodPactModule
import com.salyvn.omniascension.command.AscensionCommand
import com.salyvn.omniascension.config.AscensionConfig
import com.salyvn.omniascension.gui.AscensionGuiModule
import com.salyvn.omniascension.hook.AscensionPlaceholderExpansion
import com.salyvn.omniascension.insignia.InsigniaModule
import com.salyvn.omniascension.loadout.LoadoutModule
import com.salyvn.omniascension.relic.RelicModule
import com.salyvn.omniascension.stattome.StatTomeModule
import com.salyvn.omniascension.store.AscensionPlayerStore
import com.salyvn.omniascension.update.UpdateChecker
import io.papermc.paper.threadedregions.scheduler.ScheduledTask
import org.bukkit.Bukkit
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerQuitEvent
import org.bukkit.plugin.java.JavaPlugin
import java.util.concurrent.TimeUnit

class OmniAscensionPlugin : JavaPlugin(), Listener {

    lateinit var suiteConfig: AscensionConfig
        private set
    lateinit var playerStore: AscensionPlayerStore
        private set
    lateinit var insignia: InsigniaModule
        private set
    lateinit var bloodPacts: BloodPactModule
        private set
    lateinit var relics: RelicModule
        private set
    lateinit var statTomes: StatTomeModule
        private set
    lateinit var loadouts: LoadoutModule
        private set
    lateinit var gui: AscensionGuiModule
        private set
    lateinit var updateChecker: UpdateChecker
        private set

    private var autosaveTask: ScheduledTask? = null

    override fun onEnable() {
        saveDefaultConfig()
        suiteConfig = AscensionConfig(this)
        suiteConfig.load()

        playerStore = AscensionPlayerStore(this)
        insignia = InsigniaModule(this, suiteConfig, playerStore)
        bloodPacts = BloodPactModule(this, suiteConfig, playerStore)
        relics = RelicModule(this, suiteConfig)
        statTomes = StatTomeModule(this, suiteConfig, playerStore)
        loadouts = LoadoutModule(this, suiteConfig, playerStore)
        gui = AscensionGuiModule(this, suiteConfig)
        updateChecker = UpdateChecker(this, suiteConfig)

        insignia.start()
        startAutosave()

        val pm = server.pluginManager
        pm.registerEvents(this, this)
        pm.registerEvents(insignia, this)
        pm.registerEvents(bloodPacts, this)
        pm.registerEvents(relics, this)
        pm.registerEvents(statTomes, this)
        pm.registerEvents(loadouts, this)
        pm.registerEvents(gui, this)
        pm.registerEvents(updateChecker, this)

        registerPlaceholders()
        AscensionCommand(this).register()
        updateChecker.checkAsync()

        logger.info(
            "OmniAscension v${pluginMeta.version} enabled: " +
                "${suiteConfig.orderedInsignia.size} insignia, " +
                "${suiteConfig.orderedPacts.size} blood pacts, " +
                "${suiteConfig.orderedRelics.size} relics, " +
                "${suiteConfig.orderedTomes.size} stat tomes."
        )
    }

    override fun onDisable() {
        autosaveTask?.cancel()
        autosaveTask = null
        if (::insignia.isInitialized) insignia.shutdown()
        if (::playerStore.isInitialized) playerStore.saveAll()
        logger.info("OmniAscension disabled.")
    }

    @EventHandler
    fun onQuit(event: PlayerQuitEvent) {
        val uuid = event.player.uniqueId
        Bukkit.getAsyncScheduler().runNow(this) { _ ->
            playerStore.saveAndUnload(uuid)
        }
    }

    fun reload() {
        suiteConfig.load()
        insignia.refreshAllOnline()
        bloodPacts.refreshAllOnline()
        statTomes.refreshAllOnline()
        logger.info("OmniAscension reloaded.")
    }

    fun toggleModule(moduleKey: String, enabled: Boolean) {
        suiteConfig.setModuleEnabled(moduleKey, enabled)
        when (moduleKey.lowercase()) {
            "insignia" -> if (enabled) insignia.refreshAllOnline() else insignia.stripAllOnline()
            "blood-pacts" -> if (enabled) bloodPacts.refreshAllOnline() else bloodPacts.stripAllOnline()
            "stat-tomes" -> if (enabled) statTomes.refreshAllOnline() else statTomes.stripAllOnline()
        }
    }

    private fun startAutosave() {
        val period = suiteConfig.autosaveIntervalSeconds
        autosaveTask = Bukkit.getAsyncScheduler().runAtFixedRate(
            this,
            { _ -> playerStore.saveAll() },
            period,
            period,
            TimeUnit.SECONDS
        )
    }

    private fun registerPlaceholders() {
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") == null) return
        runCatching {
            AscensionPlaceholderExpansion(this).register()
            logger.info("Registered PlaceholderAPI expansion 'omniascension'.")
        }.onFailure {
            logger.warning("Failed to register PlaceholderAPI expansion: ${it.message}")
        }
    }
}
