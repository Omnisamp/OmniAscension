package com.salyvn.omniascension.hook

import com.salyvn.omniascension.OmniAscensionPlugin
import com.salyvn.omniascension.util.TextUtil
import me.clip.placeholderapi.expansion.PlaceholderExpansion
import org.bukkit.OfflinePlayer

class AscensionPlaceholderExpansion(
    private val plugin: OmniAscensionPlugin
) : PlaceholderExpansion() {

    override fun getIdentifier(): String = "omniascension"

    override fun getAuthor(): String = "SalyVn"

    override fun getVersion(): String = plugin.pluginMeta.version

    override fun persist(): Boolean = true

    override fun onRequest(player: OfflinePlayer?, params: String): String {
        val uuid = player?.uniqueId ?: return ""
        return when (params.lowercase()) {
            "insignia_equipped" -> plugin.insignia.equippedIds(uuid).size.toString()
            "insignia_unlocked" -> plugin.insignia.unlockedCount(uuid).toString()
            "pact" -> plugin.bloodPacts.activePact(uuid)?.let { TextUtil.strip(it.displayName) } ?: "None"
            "tome_total" -> plugin.statTomes.totalConsumed(uuid).toString()
            "loadout_count" -> plugin.loadouts.savedCount(uuid).toString()
            else -> ""
        }
    }
}
