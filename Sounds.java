package me.donutprofit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** Vanilla sounds played when someone pays you. */
final class Sounds {
    static final String[][] ALL = {
            {"Xp Orb", "entity.experience_orb.pickup"},
            {"Level Up", "entity.player.levelup"},
            {"Pling", "block.note_block.pling"},
            {"Bell", "block.note_block.bell"},
            {"Chime", "block.note_block.chime"},
            {"Bit", "block.note_block.bit"},
            {"Harp", "block.note_block.harp"},
            {"Xylophone", "block.note_block.xylophone"},
            {"Amethyst", "block.amethyst_block.chime"},
            {"Town Bell", "block.bell.use"},
            {"Anvil", "block.anvil.land"},
            {"Villager Yes", "entity.villager.yes"},
            {"Trade", "entity.villager.trade"},
            {"Item Pickup", "entity.item.pickup"},
            {"Beacon", "block.beacon.activate"},
            {"Fireworks", "entity.firework_rocket.twinkle"},
            {"Challenge", "ui.toast.challenge_complete"},
            {"Totem", "item.totem.use"},
            {"Enchant", "block.enchantment_table.use"},
            {"Arrow Ding", "entity.arrow.hit_player"},
    };
    static final double[] MINIMUMS = {0, 100e3, 1e6, 5e6, 10e6, 100e6, 500e6, 1e9};

    static void payment(double amount) {
        if (Settings.sound && amount >= MINIMUMS[Settings.soundMin]) play();
    }

    static void play() {
        SoundEvent event = SoundEvent.createVariableRangeEvent(
                Identifier.withDefaultNamespace(ALL[Settings.soundChoice][1]));
        Minecraft.getInstance().getSoundManager()
                .play(SimpleSoundInstance.forUI(event, 1F, Settings.volume / 100F));
    }
}
