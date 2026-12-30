package com.example.mininghelper;

import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Locale;

/**
 * Plays a sound when you finish breaking a gemstone (stained glass) or a Dwarven ore.
 * Uses built-in Minecraft sounds (layered), so no extra files are needed.
 */
public final class OreSounds {
    private static BlockPos pos;
    private static BlockState state;
    private static int type;   // 1 = gemstone, 2 = ore
    private static int age;

    public static void register() {
        AttackBlockCallback.EVENT.register((player, level, hand, p, direction) -> {
            BlockState s = level.getBlockState(p);
            int t = classify(s);
            if (t != 0) {
                pos = p.immutable();
                state = s;
                type = t;
                age = 0;
            }
            return InteractionResult.PASS;
        });
    }

    private static int classify(BlockState s) {
        Config c = Config.get();
        String path = BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath().toLowerCase(Locale.ROOT);
        if (c.gemSound && path.contains("stained_glass")) return 1;
        if (c.oreSound && (path.contains("prismarine") || path.endsWith("_wool")
                || path.contains("polished_diorite") || path.endsWith("_ore"))) return 2;
        return 0;
    }

    /** Called every tick: if the block we were mining is gone, play the sound once. */
    public static void tick(Minecraft mc) {
        if (pos == null || mc.level == null) return;
        BlockState now = mc.level.getBlockState(pos);
        if (now.getBlock() != state.getBlock()) {
            if (type == 1) playGem();
            else playOre();
            pos = null;
        } else if (++age > 200) {
            pos = null; // gave up (stopped mining)
        }
    }

    private static void playGem() {
        play("block.amethyst_block.chime", 1.4f, 0.9f);
        play("block.amethyst_block.chime", 1.9f, 0.7f);
        play("entity.experience_orb.pickup", 1.7f, 0.35f);
    }

    private static void playOre() {
        play("block.note_block.bell", 1.3f, 0.6f);
    }

    private static void play(String path, float pitch, float volume) {
        SoundEvent ev = SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace(path));
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ev, pitch, volume));
    }

    private OreSounds() { }
}
