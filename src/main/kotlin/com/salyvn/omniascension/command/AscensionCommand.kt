package com.salyvn.omniascension.command

import com.mojang.brigadier.arguments.StringArgumentType
import com.salyvn.omniascension.OmniAscensionPlugin
import com.salyvn.omniascension.util.TextUtil
import io.papermc.paper.command.brigadier.Commands
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents
import org.bukkit.Bukkit
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player

class AscensionCommand(private val plugin: OmniAscensionPlugin) {

    private val validModules = listOf("insignia", "blood-pacts", "relics", "stat-tomes", "loadouts")

    @Suppress("UnstableApiUsage")
    fun register() {
        plugin.lifecycleManager.registerEventHandler(LifecycleEvents.COMMANDS) { event ->
            val root = Commands.literal("ascension")
                .requires { it.sender.hasPermission("omniascension.use") || it.sender.hasPermission("omniascension.admin") }
                .executes { ctx ->
                    val player = requirePlayer(ctx.source.sender) ?: return@executes 1
                    plugin.gui.openHub(player)
                    1
                }
                .then(Commands.literal("insignia").executes { ctx ->
                    val player = requirePlayer(ctx.source.sender) ?: return@executes 1
                    plugin.gui.openInsigniaMenu(player)
                    1
                })
                .then(Commands.literal("pact").executes { ctx ->
                    val player = requirePlayer(ctx.source.sender) ?: return@executes 1
                    plugin.gui.openBloodPactMenu(player)
                    1
                })
                .then(Commands.literal("relics").executes { ctx ->
                    val player = requirePlayer(ctx.source.sender) ?: return@executes 1
                    plugin.gui.openRelicMenu(player)
                    1
                })
                .then(Commands.literal("tomes").executes { ctx ->
                    val player = requirePlayer(ctx.source.sender) ?: return@executes 1
                    plugin.gui.openStatTomeMenu(player)
                    1
                })
                .then(Commands.literal("loadouts").executes { ctx ->
                    val player = requirePlayer(ctx.source.sender) ?: return@executes 1
                    plugin.gui.openLoadoutMenu(player)
                    1
                })
                .then(
                    Commands.literal("admin")
                        .requires { it.sender.hasPermission("omniascension.admin") }
                        .executes { ctx ->
                            val player = requirePlayer(ctx.source.sender) ?: return@executes 1
                            plugin.gui.openAdminMenu(player)
                            1
                        }
                )
                .then(
                    Commands.literal("give")
                        .requires { it.sender.hasPermission("omniascension.admin") }
                        .then(
                            Commands.literal("relic")
                                .then(
                                    Commands.argument("player", StringArgumentType.word())
                                        .then(
                                            Commands.argument("id", StringArgumentType.word())
                                                .suggests { _, b ->
                                                    for (r in plugin.suiteConfig.orderedRelics) b.suggest(r.id)
                                                    b.buildFuture()
                                                }
                                                .executes { ctx ->
                                                    val sender = ctx.source.sender
                                                    val targetName = StringArgumentType.getString(ctx, "player")
                                                    val id = StringArgumentType.getString(ctx, "id")
                                                    val target = Bukkit.getPlayerExact(targetName)
                                                    if (target == null) {
                                                        sendMsg(sender, "player-offline", "%player%" to targetName)
                                                        return@executes 1
                                                    }
                                                    val def = plugin.relics.giveRelic(target, id)
                                                    if (def == null) {
                                                        sendMsg(sender, "relic-unknown", "%id%" to id)
                                                        return@executes 1
                                                    }
                                                    sendMsg(sender, "relic-given", "%name%" to def.displayName, "%player%" to target.name)
                                                    1
                                                }
                                        )
                                )
                        )
                        .then(
                            Commands.literal("tome")
                                .then(
                                    Commands.argument("player", StringArgumentType.word())
                                        .then(
                                            Commands.argument("id", StringArgumentType.word())
                                                .suggests { _, b ->
                                                    for (t in plugin.suiteConfig.orderedTomes) b.suggest(t.id)
                                                    b.buildFuture()
                                                }
                                                .executes { ctx ->
                                                    val sender = ctx.source.sender
                                                    val targetName = StringArgumentType.getString(ctx, "player")
                                                    val id = StringArgumentType.getString(ctx, "id")
                                                    val target = Bukkit.getPlayerExact(targetName)
                                                    if (target == null) {
                                                        sendMsg(sender, "player-offline", "%player%" to targetName)
                                                        return@executes 1
                                                    }
                                                    val def = plugin.statTomes.giveTome(target, id)
                                                    if (def == null) {
                                                        sendMsg(sender, "tome-unknown", "%id%" to id)
                                                        return@executes 1
                                                    }
                                                    sendMsg(sender, "tome-given", "%name%" to def.displayName, "%player%" to target.name)
                                                    1
                                                }
                                        )
                                )
                        )
                )
                .then(
                    Commands.literal("unlock")
                        .requires { it.sender.hasPermission("omniascension.admin") }
                        .then(
                            Commands.argument("player", StringArgumentType.word())
                                .then(
                                    Commands.argument("insignia", StringArgumentType.word())
                                        .suggests { _, b ->
                                            b.suggest("all")
                                            for (ins in plugin.suiteConfig.orderedInsignia) b.suggest(ins.id)
                                            b.buildFuture()
                                        }
                                        .executes { ctx ->
                                            val sender = ctx.source.sender
                                            val targetName = StringArgumentType.getString(ctx, "player")
                                            val id = StringArgumentType.getString(ctx, "insignia").lowercase()
                                            val target = Bukkit.getPlayerExact(targetName)
                                            if (target == null) {
                                                sendMsg(sender, "player-offline", "%player%" to targetName)
                                                return@executes 1
                                            }
                                            if (id == "all") {
                                                plugin.insignia.unlockAll(target)
                                                sendMsg(sender, "insignia-admin-unlocked", "%target%" to "all insignia", "%player%" to target.name)
                                            } else {
                                                val def = plugin.suiteConfig.insigniaMap[id]
                                                if (def == null) {
                                                    sendMsg(sender, "insignia-unknown", "%id%" to id)
                                                    return@executes 1
                                                }
                                                plugin.insignia.unlock(target, id, notify = true)
                                                sendMsg(sender, "insignia-admin-unlocked", "%target%" to def.displayName, "%player%" to target.name)
                                            }
                                            1
                                        }
                                )
                        )
                )
                .then(
                    Commands.literal("toggle")
                        .requires { it.sender.hasPermission("omniascension.admin") }
                        .then(
                            Commands.argument("module", StringArgumentType.word())
                                .suggests { _, b ->
                                    for (m in validModules) b.suggest(m)
                                    b.buildFuture()
                                }
                                .executes { ctx ->
                                    val sender = ctx.source.sender
                                    val moduleKey = StringArgumentType.getString(ctx, "module").lowercase()
                                    if (moduleKey !in validModules) {
                                        sendMsg(sender, "unknown-module", "%module%" to moduleKey)
                                        return@executes 1
                                    }
                                    val next = !plugin.suiteConfig.isModuleEnabled(moduleKey)
                                    plugin.toggleModule(moduleKey, next)
                                    val state = if (next) plugin.suiteConfig.stateEnabledText else plugin.suiteConfig.stateDisabledText
                                    sendMsg(sender, "module-toggled", "%module%" to moduleKey, "%state%" to state)
                                    1
                                }
                        )
                )
                .then(
                    Commands.literal("reload")
                        .requires { it.sender.hasPermission("omniascension.admin") }
                        .executes { ctx ->
                            plugin.reload()
                            sendMsg(ctx.source.sender, "reloaded")
                            1
                        }
                )
                .then(
                    Commands.literal("version")
                        .executes { ctx ->
                            sendMsg(
                                ctx.source.sender,
                                "version-info",
                                "%current%" to plugin.updateChecker.currentVersion,
                                "%status%" to plugin.updateChecker.statusSummary()
                            )
                            1
                        }
                )
                .build()

            event.registrar().register(root, "OmniAscension character build suite", listOf("asc", "omniascension", "build"))
        }
    }

    private fun requirePlayer(sender: CommandSender): Player? {
        val player = sender as? Player
        if (player == null) {
            sendMsg(sender, "player-only")
        }
        return player
    }

    private fun sendMsg(sender: CommandSender, key: String, vararg replacements: Pair<String, String>) {
        var text = plugin.suiteConfig.prefix() + plugin.suiteConfig.message(key)
        for ((k, v) in replacements) text = text.replace(k, v)
        sender.sendMessage(TextUtil.colorize(text))
    }
}
