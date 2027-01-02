package me.donutprofit;

import java.util.HashSet;
import java.util.Set;

/** The sounds of each game, played as the things they belong to happen. */
final class Cue {
    /** warn: it is spotted. move: it is on its way. hit: it lands. after: what follows. Empty for none. */
    private record Set4(String warn, String move, String hit, String after) {}

    private static Set4 c(String warn, String move, String hit, String after) {
        return new Set4(warn, move, hit, after);
    }

    // in the same order as Games.NAMES; games without eliminations use Games.once instead
    private static Set4 of(int game) {
        return switch (game) {
            case 4 -> c("block.note_block.bell", "entity.player.attack.sweep", "entity.player.attack.strong", "entity.generic.small_fall");
            case 10 -> c("entity.tnt.primed", "entity.item.pickup", "entity.generic.explode", "block.fire.extinguish");
            case 11 -> c("entity.blaze.ambient", "entity.ghast.shoot", "entity.generic.explode", "block.fire.ambient");
            case 12 -> c("entity.arrow.shoot", "item.trident.throw", "entity.firework_rocket.blast", "block.wool.fall");
            case 13 -> c("entity.lightning_bolt.thunder", "block.beacon.power_select", "entity.lightning_bolt.impact", "block.fire.extinguish");
            case 14 -> c("entity.ravager.roar", "entity.ravager.step", "entity.iron_golem.attack", "block.sand.fall");
            case 16 -> c("entity.elder_guardian.ambient", "entity.player.swim", "entity.player.splash.high_speed", "entity.player.burp");
            case 17 -> c("block.beacon.ambient", "block.beacon.activate", "entity.enderman.teleport", "block.beacon.deactivate");
            case 18 -> c("block.chain.place", "block.chain.break", "block.anvil.land", "block.anvil.destroy");
            case 19 -> c("entity.phantom.ambient", "item.elytra.flying", "entity.breeze.wind_burst", "entity.generic.big_fall");
            case 20 -> c("block.beacon.power_select", "block.powder_snow.step", "block.glass.break", "block.powder_snow.fall");
            case 21 -> c("block.note_block.bit", "entity.guardian.attack", "block.respawn_anchor.deplete", "block.fire.extinguish");
            case 24 -> c("block.bell.use", "entity.minecart.riding", "entity.generic.explode", "block.grindstone.use");
            case 25 -> c("entity.ravager.step", "entity.ravager.roar", "entity.ravager.attack", "entity.cow.hurt");
            case 26 -> c("block.stone.break", "block.gravel.break", "entity.zombie.break_wooden_door", "block.stone.fall");
            case 27 -> c("block.note_block.didgeridoo", "entity.minecart.inside", "entity.zombie.attack_iron_door", "block.glass.break");
            case 28 -> c("entity.tnt.primed", "entity.minecart.riding", "entity.generic.explode", "block.chain.break");
            case 29 -> c("block.piston.extend", "entity.minecart.inside", "block.honey_block.break", "block.gravel.break");
            case 30 -> c("block.chain.place", "entity.leash_knot.break", "block.anvil.land", "block.note_block.harp");
            case 31 -> c("entity.warden.step", "entity.ender_dragon.growl", "entity.warden.attack_impact", "block.gravel.fall");
            case 32 -> c("block.amethyst_block.chime", "block.glass.break", "block.amethyst_cluster.break", "block.glass.fall");
            case 33 -> c("item.crossbow.loading_end", "item.trident.throw", "item.trident.hit_ground", "item.axe.strip");
            case 34 -> c("entity.iron_golem.step", "entity.iron_golem.attack", "entity.warden.attack_impact", "block.stone.fall");
            case 35 -> c("block.chain.step", "block.chain.break", "entity.zombie.break_wooden_door", "block.barrel.close");
            case 36 -> c("block.note_block.chime", "block.note_block.flute", "block.slime_block.fall", "block.note_block.pling");
            case 37 -> c("entity.zombie.ambient", "entity.zombie.step", "entity.zombie.attack_wooden_door", "entity.zombie.infect");
            case 38 -> c("entity.elder_guardian.ambient", "entity.player.splash.high_speed", "entity.squid.squirt", "ambient.underwater.enter");
            case 39 -> c("block.sand.break", "block.soul_sand.step", "block.mud.break", "block.bubble_column.whirlpool_inside");
            case 40 -> c("block.portal.ambient", "block.portal.trigger", "entity.enderman.teleport", "block.respawn_anchor.deplete");
            case 41 -> c("block.big_dripleaf.tilt_down", "entity.evoker_fangs.attack", "entity.generic.eat", "entity.player.burp");
            case 42 -> c("entity.ender_dragon.flap", "entity.ender_dragon.shoot", "entity.blaze.shoot", "block.fire.ambient");
            case 43 -> c("block.beehive.exit", "entity.bee.loop_aggressive", "entity.bee.sting", "entity.bee.loop");
            case 44 -> c("entity.bat.takeoff", "entity.bat.ambient", "entity.bat.hurt", "entity.bat.takeoff");
            case 45 -> c("entity.fish.swim", "entity.player.swim", "entity.player.splash.high_speed", "entity.generic.eat");
            case 46 -> c("block.bubble_column.upwards_ambient", "block.lava.extinguish", "entity.player.splash.high_speed", "weather.rain");
            case 47 -> c("item.flintandsteel.use", "entity.generic.explode", "entity.zombie.break_wooden_door", "block.stone.fall");
            case 48 -> c("block.grindstone.use", "ui.stonecutter.take_result", "item.axe.strip", "block.wood.break");
            case 49 -> c("entity.firework_rocket.launch", "entity.firework_rocket.shoot", "entity.firework_rocket.large_blast", "entity.firework_rocket.twinkle");
            default -> null;
        };
    }

    private static final Set<Long> PLAYED = new HashSet<>();

    static void clear() {
        PLAYED.clear();
    }

    /** tau is how many real seconds it is past the hit of elimination number k. */
    static void play(int game, int k, double tau) {
        Set4 s = of(game);
        if (s == null) return;
        double lead = Acts.lead(game);
        if (tau >= -lead && tau < -0.6) once(k, 0, s.warn, 0.8F);
        else if (tau >= -0.6 && tau < -0.05) once(k, 1, s.move, 0.75F);
        else if (tau >= 0 && tau < 0.35) once(k, 2, s.hit, 1F);
        else if (tau >= 0.45 && tau < 1.0) once(k, 3, s.after, 0.6F);
    }

    private static void once(int k, int stage, String id, float volume) {
        if (id.isEmpty() || !PLAYED.add(k * 4L + stage)) return;
        // no two quite the same
        Games.sfx(id, 0.9F + Math.floorMod(k * 37 + stage * 11, 22) / 100F, volume);
    }
}
