package com.example.mininghelper;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.network.chat.Component;

import java.time.ZonedDateTime;

/** /mh ... (client-side only, never sent to the server). Rename "mh" below if you like. */
public final class Commands {
    private static final String ROOT = "mh";

    public static void register(CommandDispatcher<FabricClientCommandSource> d) {
        d.register(ClientCommands.literal(ROOT)
                .executes(c -> {
                    Trackers.openNextTick(() -> new SettingsScreen(null));
                    return 1;
                })
                .then(ClientCommands.literal("help").executes(c -> help(c)))
                .then(ClientCommands.literal("debug").executes(c -> {
                    for (String s : Trackers.debug(net.minecraft.client.Minecraft.getInstance())) say(c, s);
                    return 1;
                }))
                .then(ClientCommands.literal("loadout")
                        .then(ClientCommands.argument("number", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 12))
                                .executes(c -> {
                                    int n = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "number");
                                    Trackers.setLoadout(n);
                                    return say(c, "Loadout set to " + n + ".");
                                })))
                .then(ClientCommands.literal("timer")
                        .then(ClientCommands.literal("stop").executes(c -> {
                            Timers.clearTimers();
                            return say(c, "All timers stopped.");
                        }))
                        .then(ClientCommands.argument("duration", StringArgumentType.greedyString())
                                .executes(c -> {
                                    String arg = StringArgumentType.getString(c, "duration");
                                    long ms = Timers.parseDuration(arg);
                                    if (ms <= 0) return say(c, "Use e.g. /mh timer 5m, 1h30m or 90s");
                                    int id = Timers.addTimer(ms);
                                    return say(c, "Timer " + id + " started: " + Timers.fmt(ms));
                                })))
                .then(ClientCommands.literal("stopwatch")
                        .then(ClientCommands.literal("start").executes(c -> { Timers.swStart(); return say(c, "Stopwatch started."); }))
                        .then(ClientCommands.literal("stop").executes(c -> { Timers.swStop(); return say(c, "Stopwatch stopped."); }))
                        .then(ClientCommands.literal("reset").executes(c -> { Timers.swReset(); return say(c, "Stopwatch reset."); })))
                .then(ClientCommands.literal("alarm")
                        .then(ClientCommands.literal("remove").executes(c -> {
                            Timers.clearAlarms();
                            return say(c, "All alarms removed.");
                        }))
                        .then(ClientCommands.argument("time", StringArgumentType.word())
                                .executes(c -> {
                                    String arg = StringArgumentType.getString(c, "time");
                                    long at = Timers.parseAlarm(arg);
                                    if (at < 0) return say(c, "Use 24h time, e.g. /mh alarm 14:30");
                                    Timers.addAlarm(arg, at);
                                    return say(c, "Alarm set for " + arg + " (in "
                                            + Timers.fmt(at - System.currentTimeMillis()) + ")");
                                })))
                .then(ClientCommands.literal("profit")
                        .executes(c -> {
                            for (String[] r : Profit.rows(System.currentTimeMillis())) say(c, (r[0] + " " + r[1]).trim());
                            return 1;
                        })
                        .then(ClientCommands.literal("start").executes(c -> {
                            Profit.startWindow();
                            return say(c, "Timed profit started. Use /mh profit stop to see coins per hour.");
                        }))
                        .then(ClientCommands.literal("stop").executes(c -> say(c, Profit.stopWindow())))
                        .then(ClientCommands.literal("reset").executes(c -> {
                            Profit.resetSession();
                            return say(c, "Profit session reset.");
                        })))
                .then(ClientCommands.literal("powder")
                        .then(ClientCommands.literal("reset").executes(c -> {
                            Powder.reset();
                            return say(c, "Powder totals reset.");
                        })))
                .then(ClientCommands.literal("deploy")
                        .then(ClientCommands.argument("name", StringArgumentType.greedyString())
                                .executes(c -> {
                                    String label = Deployables.startManual(StringArgumentType.getString(c, "name"));
                                    if (label == null) return say(c, "Unknown deployable. Known: "
                                            + String.join(", ", Config.get().deployables));
                                    return say(c, label + " timer started.");
                                })))
                .then(ClientCommands.literal("list").executes(c -> {
                    var lines = Timers.lines(System.currentTimeMillis());
                    if (lines.isEmpty()) return say(c, "Nothing running.");
                    for (String s : lines) say(c, s);
                    return 1;
                }))
                .then(ClientCommands.literal("hud").executes(c -> {
                    Trackers.openNextTick(() -> new HudEditScreen(null));
                    return 1;
                }))
                .then(ClientCommands.literal("settings").executes(c -> {
                    Trackers.openNextTick(() -> new SettingsScreen(null));
                    return 1;
                })));
    }

    private static int say(CommandContext<FabricClientCommandSource> c, String msg) {
        c.getSource().sendFeedback(Component.literal(msg));
        return 1;
    }

    private static int help(CommandContext<FabricClientCommandSource> c) {
        say(c, "/mh timer <5m | 1h30m | 90s>  |  /mh timer stop");
        say(c, "/mh stopwatch <start | stop | reset>");
        say(c, "/mh alarm <HH:mm>  |  /mh alarm remove");
        say(c, "/mh profit [start | stop | reset]  |  /mh powder reset");
        say(c, "/mh deploy will-o-wisp  |  /mh loadout <n>  |  /mh debug");
        say(c, "/mh list  |  /mh hud  |  /mh settings");
        return 1;
    }

    private Commands() { }
}
