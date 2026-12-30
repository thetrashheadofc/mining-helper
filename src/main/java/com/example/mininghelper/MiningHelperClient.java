package com.example.mininghelper;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.resources.Identifier;

/**
 * Display-only. Reads chat, the tab list, the scoreboard, nearby name holograms and item tooltips;
 * draws text and plays a sound. It never sends clicks, packets or inputs.
 */
public class MiningHelperClient implements ClientModInitializer {
    public static final String MOD_ID = "mininghelper";

    @Override
    public void onInitializeClient() {
        Config.load();
        Profit.load();
        OreSounds.register();

        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) Trackers.onChat(message);
        });

        ClientTickEvents.END_CLIENT_TICK.register(Trackers::tick);

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(MOD_ID, "hud"), HudRenderer::render);

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) -> Commands.register(dispatcher));

        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
            if (Config.get().enchantChroma) EnchantChroma.apply(lines);
        });
    }
}
