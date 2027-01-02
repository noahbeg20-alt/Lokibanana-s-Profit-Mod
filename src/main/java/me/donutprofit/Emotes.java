package me.donutprofit;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/**
 * The dances and moves on the emote wheel: how the body stands at each moment. Only you see them.
 *
 * A stance is: right arm (forward, out, forearm forward, forearm out), left arm the same, right leg
 * (forward, out, knee), left leg the same, then hips sideways, hop, spin, body tilt, body lean, somersault.
 * Angles in radians; 0 is hanging straight down, 3.14 is straight up.
 */
public final class Emotes {
    private Emotes() {}

    static final int RF = 0, RO = 1, RBF = 2, RBO = 3, LF = 4, LO = 5, LBF = 6, LBO = 7, RLF = 8, RLO = 9, RK = 10,
            LLF = 11, LLO = 12, LK = 13, SWAY = 14, HOP = 15, SPIN = 16, TILT = 17, LEAN = 18, FLIP = 19, SIZE = 20;

    static final int PER_PAGE = 8;
    static final String[] NAMES = {
            "Floss", "Griddy", "Renegade", "Savage", "The Woah", "Dab", "Say So", "Orange Justice",
            "Shuffle", "Hype", "Sway Wave", "Blinding Lights", "Twerk", "Milly Rock", "Electro", "Sprinkler",
            "Robot", "Moonwalk", "Macarena", "Disco", "Breakdance", "Worm", "Backflip", "Spin",
            "Gangnam", "YMCA", "Carlton", "Running Man", "Chicken", "Shopping Cart", "Lawnmower", "Conga",
            "Wave", "Salute", "Clap", "Bow", "Shrug", "Facepalm", "Point and Laugh", "Take the L",
            "Push Ups", "Jumping Jacks", "Flex", "Meditate", "T-Pose", "Zombie", "Air Guitar", "Victory"};

    static int playing = -1;
    private static long began;
    private static CameraType before;

    /** Beats a minute of each emote's song; every song is eight bars long. */
    private static final int[] TEMPO = {
            172, 143, 150, 120, 100, 140, 102, 143, 143, 143, 115, 171, 153, 143, 128, 108,
            104, 86, 103, 132, 134, 115, 150, 172, 132, 127, 143, 143, 143, 115, 92, 120,
            104, 112, 134, 90, 82, 72, 126, 143, 134, 153, 100, 66, 80, 92, 162, 144};

    private static SimpleSoundInstance song;
    private static long songEnds;

    private static void startSong() {
        stopSong();
        songEnds = System.currentTimeMillis() + Math.round(8 * 4 * 60_000.0 / TEMPO[playing]);
        if (Settings.emoteVolume <= 0) return;
        song = SimpleSoundInstance.forUI(SoundEvent.createVariableRangeEvent(
                Identifier.fromNamespaceAndPath("donutprofit", "emote." + playing)), 1F, Settings.emoteVolume / 100F);
        Minecraft.getInstance().getSoundManager().play(song);
    }

    private static void stopSong() {
        if (song == null) return;
        Minecraft.getInstance().getSoundManager().stop(song);
        song = null;
    }

    static void play(int id) {
        Minecraft mc = Minecraft.getInstance();
        if (playing < 0) before = mc.options.getCameraType();
        playing = id;
        began = System.currentTimeMillis();
        startSong();
        if (mc.options.getCameraType().isFirstPerson()) mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
    }

    static void stop() {
        if (playing < 0) return;
        playing = -1;
        stopSong();
        if (before != null) Minecraft.getInstance().options.setCameraType(before);
    }

    /** Walking off, sneaking or hitting something ends the dance. */
    static void tick(Minecraft mc) {
        if (playing < 0) return;
        if (mc.player == null) {
            stop();
            return;
        }
        var o = mc.options;
        if (o.keyUp.isDown() || o.keyDown.isDown() || o.keyLeft.isDown() || o.keyRight.isDown()
                || o.keyJump.isDown() || o.keyShift.isDown() || o.keyAttack.isDown() || mc.player.hurtTime > 0) stop();
        else if (System.currentTimeMillis() >= songEnds) startSong(); // round again
    }

    /** How you are standing right now, or null when not emoting. */
    public static double[] now() {
        return playing < 0 ? null : stance(playing, (System.currentTimeMillis() - began) / 1000.0);
    }

    private static double sin(double a) {
        return Math.sin(a);
    }

    /** -1 or 1, but sliding quickly between the two instead of jumping. */
    private static double snap(double a) {
        return Math.max(-1, Math.min(1, Math.sin(a) * 2.6));
    }

    private static void arm(double[] p, int side, double forward, double out, double bendForward, double bendOut) {
        int at = side < 0 ? RF : LF;
        p[at] = forward;
        p[at + 1] = out;
        p[at + 2] = bendForward;
        p[at + 3] = bendOut;
    }

    private static void arms(double[] p, double forward, double out, double bendForward, double bendOut) {
        arm(p, -1, forward, out, bendForward, bendOut);
        arm(p, 1, forward, out, bendForward, bendOut);
    }

    private static void leg(double[] p, int side, double forward, double out, double knee) {
        int at = side < 0 ? RLF : LLF;
        p[at] = forward;
        p[at + 1] = out;
        p[at + 2] = knee;
    }

    private static void legs(double[] p, double forward, double out, double knee) {
        leg(p, -1, forward, out, knee);
        leg(p, 1, forward, out, knee);
    }

    static double[] stance(int id, double t) {
        double[] p = new double[SIZE];
        arms(p, 0, 0.12, 0.1, 0);
        legs(p, 0, 0.04, 0);
        double w = t * 7.5, s = sin(w), q = snap(w), h = Math.abs(s), slow = sin(t * 3);
        switch (id) {
            case 0 -> { // floss: straight arms one way, hips the other, swapping front and back
                double side = snap(t * 9), front = snap(t * 4.5 + 0.8);
                arm(p, -1, front * 0.5, side * 0.75, 0, 0);
                arm(p, 1, front * 0.5, -side * 0.75, 0, 0);
                p[SWAY] = side * 2.2;
                p[TILT] = -side * 0.08;
            }
            case 1 -> { // griddy: heel taps with the arms pumping, hands to the eyes now and then
                boolean eyes = t % 4 > 2.6;
                if (eyes) arms(p, 1.5, 0.5, 1.4, -0.9);
                else {
                    arm(p, -1, s * 0.9, 0.25, 1.2, 0);
                    arm(p, 1, -s * 0.9, 0.25, 1.2, 0);
                }
                leg(p, -1, Math.max(0, s) * 0.9, 0.1, Math.max(0, s) * 0.3);
                leg(p, 1, Math.max(0, -s) * 0.9, 0.1, Math.max(0, -s) * 0.3);
                p[HOP] = h * 1.6;
                p[LEAN] = 0.15;
            }
            case 2 -> { // renegade: punch across, punch out, hands to hips
                int step = (int) (t * 5) % 6;
                if (step == 0) arms(p, 1.5, 0.1, 0, 0);
                else if (step == 1) arms(p, 1.5, -0.5, 1.4, 0);
                else if (step == 2) {
                    arm(p, -1, 0, 1.57, 0, 0);
                    arm(p, 1, 1.57, 0, 0, 0);
                } else if (step == 3) arms(p, 0, 0.9, 0.4, -1.9);
                else if (step == 4) {
                    arm(p, -1, 2.9, 0.3, 0, 0);
                    arm(p, 1, 0, 0.9, 0.3, -1.8);
                } else arms(p, 1.2, 0.2, 1.6, 0);
                p[SWAY] = q * 1.2;
                legs(p, 0, 0.18, h * 0.3);
            }
            case 3 -> { // savage: low knees, arms rolling
                int step = (int) (t * 4) % 4;
                legs(p, 0.45 + h * 0.2, 0.25, 0.9 + h * 0.3);
                if (step < 2) {
                    arm(p, -1, 1.4, -0.3 + step * 0.8, 1.2, 0);
                    arm(p, 1, 0.4, 1.2, 1.5, -0.8);
                } else {
                    arms(p, 1.5, 0.6 - (step - 2) * 0.9, 0.5, 0);
                }
                p[TILT] = q * 0.12;
                p[SWAY] = q * 1.4;
            }
            case 4 -> { // the woah: fists circle, then a hard stop
                double c = t % 1.2, spin = c < 0.7 ? c * 9 : 6.3;
                arm(p, -1, 1.4 + sin(spin) * 0.45, 0.25 + Math.cos(spin) * 0.35, 1.0, -0.5);
                arm(p, 1, 1.4 - sin(spin) * 0.45, 0.25 - Math.cos(spin) * 0.35, 1.0, -0.5);
                legs(p, 0.2, 0.2, 0.4);
                p[TILT] = c > 0.7 ? 0.18 : 0;
            }
            case 5 -> { // dab
                double in = Math.min(1, t * 4);
                arm(p, -1, 0.3 * in, 2.1 * in, 0, 0);
                arm(p, 1, 1.9 * in, -0.9 * in, 0.9 * in, 0);
                p[LEAN] = 0.28 * in;
                p[TILT] = -0.22 * in;
                legs(p, 0, 0.2, 0.15);
            }
            case 6 -> { // say so
                int step = (int) (t * 3.4) % 4;
                if (step == 0) arms(p, 2.9, 0.35, 0, -0.6);
                else if (step == 1) arms(p, 1.5, 0.9, 1.3, -1.4);
                else if (step == 2) arms(p, 0.3, 1.3, 0.2, 0.3);
                else arms(p, 1.5, -0.4, 1.2, 0);
                p[SWAY] = snap(t * 5.3) * 1.8;
                legs(p, 0.1, 0.12, h * 0.25);
            }
            case 7 -> { // orange justice: arms swing across, knees knock
                arm(p, -1, 0.35, q * 1.1, 0.2, q * 0.4);
                arm(p, 1, 0.35, -q * 1.1, 0.2, -q * 0.4);
                leg(p, -1, 0.2, q * 0.28, 0.5 + h * 0.4);
                leg(p, 1, 0.2, -q * 0.28, 0.5 + h * 0.4);
                p[SWAY] = -q * 1.6;
                p[HOP] = h * 1.2;
            }
            case 8 -> { // shuffle
                arm(p, -1, s * 0.8, 0.5, 1.3, 0);
                arm(p, 1, -s * 0.8, 0.5, 1.3, 0);
                leg(p, -1, s * 0.7, 0.15, Math.max(0, -s) * 1.2);
                leg(p, 1, -s * 0.7, 0.15, Math.max(0, s) * 1.2);
                p[HOP] = h * 1.8;
                p[SWAY] = slow * 2.4;
            }
            case 9 -> { // hype: fast side hops with swinging arms
                arms(p, 0.5, 0, 1.0, 0);
                p[RO] = q * 0.9;
                p[LO] = -q * 0.9;
                leg(p, -1, 0, 0.1 + Math.max(0, q) * 0.5, 0);
                leg(p, 1, 0, 0.1 + Math.max(0, -q) * 0.5, 0);
                p[SWAY] = q * 2.5;
                p[HOP] = h * 2.2;
            }
            case 10 -> { // a wave going through both arms
                arm(p, -1, 0, 1.57, 0, sin(t * 6) * 0.9);
                arm(p, 1, 0, 1.57, 0, sin(t * 6 + 2) * 0.9);
                p[TILT] = sin(t * 6 + 1) * 0.12;
            }
            case 11 -> { // blinding lights: running on the spot with pumping fists
                arm(p, -1, 0.4 + s * 0.9, 0.15, 1.6, 0);
                arm(p, 1, 0.4 - s * 0.9, 0.15, 1.6, 0);
                leg(p, -1, Math.max(0, s) * 1.2, 0.05, Math.max(0, s) * 1.7);
                leg(p, 1, Math.max(0, -s) * 1.2, 0.05, Math.max(0, -s) * 1.7);
                p[HOP] = h * 1.5;
                p[SPIN] = snap(t * 1.6) * 0.7;
            }
            case 12 -> { // twerk
                legs(p, 0.75, 0.35, 1.5);
                arms(p, 0.8, 0.35, 0.3, -0.4);
                p[LEAN] = 0.55 + sin(t * 16) * 0.22;
                p[HOP] = Math.abs(sin(t * 16)) * 0.7;
            }
            case 13 -> { // milly rock
                arm(p, -1, 1.1 + sin(w) * 0.4, q * 0.8, 0.8, 0);
                arm(p, 1, 1.1 + Math.cos(w) * 0.4, q * 0.8, 0.8, 0);
                p[SWAY] = -q * 1.8;
                legs(p, 0.15, 0.2, h * 0.5);
            }
            case 14 -> { // electro: chopping hands and quick feet
                arm(p, -1, 1.57 + snap(t * 11) * 0.8, 0.3, 0.6, 0);
                arm(p, 1, 1.57 - snap(t * 11) * 0.8, 0.3, 0.6, 0);
                leg(p, -1, 0, 0.1 + Math.max(0, snap(t * 11)) * 0.45, 0);
                leg(p, 1, 0, 0.1 + Math.max(0, -snap(t * 11)) * 0.45, 0);
                p[HOP] = Math.abs(sin(t * 11)) * 1.4;
            }
            case 15 -> { // sprinkler
                double sweep = (t * 0.9) % 1;
                arm(p, -1, 2.3, 0.6, 0.2, -2.6);
                arm(p, 1, 1.57, 0, 0, 0);
                p[SPIN] = (sweep < 0.75 ? sweep / 0.75 : 1 - (sweep - 0.75) * 4) * 1.8 - 0.9
                        + Math.abs(sin(t * 18)) * 0.08;
                legs(p, 0, 0.15, h * 0.3);
            }
            case 16 -> { // robot: sharp, stiff steps
                int step = (int) (t * 2.6) % 4;
                arm(p, -1, step % 2 == 0 ? 1.57 : 0, 0.15, step < 2 ? 0 : 1.57, 0);
                arm(p, 1, step % 2 == 1 ? 1.57 : 0, 0.15, step < 2 ? 1.57 : 0, 0);
                p[SPIN] = (step - 1.5) * 0.22;
                p[TILT] = step % 2 == 0 ? 0.06 : -0.06;
            }
            case 17 -> { // moonwalk
                double a = sin(t * 4.5);
                leg(p, -1, a * 0.5, 0.03, Math.max(0, a) * 0.9);
                leg(p, 1, -a * 0.5, 0.03, Math.max(0, -a) * 0.9);
                arms(p, 0.3, 0.2, 0.5, 0);
                p[SPIN] = 1.57;
                p[LEAN] = 0.18;
            }
            case 18 -> { // macarena
                int step = (int) (t * 2.4) % 8;
                arm(p, -1, 1.57, 0.1, 0, 0);
                if (step == 0) arm(p, 1, 0, 0.12, 0, 0);
                else arm(p, 1, 1.57, 0.1, 0, 0);
                if (step == 2 || step == 3) arm(p, -1, 1.3, -0.35, 1.3, -0.8);
                if (step == 3) arm(p, 1, 1.3, -0.35, 1.3, -0.8);
                if (step == 4 || step == 5) arm(p, -1, 0.3, 2.3, 0.2, -2.6);
                if (step == 5) arm(p, 1, 0.3, 2.3, 0.2, -2.6);
                if (step >= 6) arms(p, 0.2, 0.2, 0.3, -1.1);
                p[SWAY] = sin(t * 7.5) * 1.4;
            }
            case 19 -> { // disco point
                boolean up = (int) (t * 2.2) % 2 == 0;
                arm(p, -1, up ? 0.4 : 0.9, up ? 2.5 : -0.5, 0, 0);
                arm(p, 1, 0, 0.9, 0.3, -1.9);
                p[SWAY] = up ? -1.8 : 1.8;
                leg(p, -1, 0, up ? 0.3 : 0.05, 0);
                leg(p, 1, 0, up ? 0.05 : 0.3, 0);
            }
            case 20 -> { // breakdance: upside down and spinning
                p[FLIP] = 3.14159;
                p[SPIN] = t * 7;
                arms(p, 3.0, 0.5, 0, 0);
                leg(p, -1, 0.3, 0.9, 0.3);
                leg(p, 1, -0.3, 0.9, 0.3);
            }
            case 21 -> { // worm
                p[FLIP] = 1.5 + sin(t * 6) * 0.25;
                arms(p, 2.4, 0.2, 0.6 + sin(t * 6) * 0.6, 0);
                legs(p, sin(t * 6 + 2) * 0.5, 0.05, 0.4 + sin(t * 6 + 2) * 0.4);
                p[HOP] = Math.max(0, sin(t * 6 + 1)) * 3;
            }
            case 22 -> { // backflip, again and again
                double c = t % 1.6, air = Math.max(0, Math.min(1, (c - 0.3) / 0.8));
                p[FLIP] = -air * 6.283;
                p[HOP] = sin(air * 3.14159) * 17;
                double crouch = c < 0.3 ? c / 0.3 : c > 1.1 ? Math.max(0, 1 - (c - 1.1) * 3) : 0;
                legs(p, crouch * 0.7 + sin(air * 3.14159) * 1.6, 0.05, crouch * 1.4 + sin(air * 3.14159) * 2.1);
                arms(p, sin(air * 3.14159) * 2.2, 0.2, 0.2, 0);
            }
            case 23 -> { // spin
                p[SPIN] = t * 9;
                arms(p, 0, 1.57, 0, 0);
                p[HOP] = Math.abs(sin(t * 4.5)) * 2;
            }
            case 24 -> { // gangnam: riding the horse
                boolean lasso = t % 6 > 3;
                if (lasso) {
                    arm(p, -1, 2.7 + sin(t * 10) * 0.35, 0.4 + Math.cos(t * 10) * 0.35, 0.3, 0);
                    arm(p, 1, 0.8, 0.2, 1.2, -0.5);
                } else arms(p, 1.1 + h * 0.35, -0.25, 0.7, 0);
                leg(p, -1, 0.35, 0.35, 0.8 + Math.max(0, s) * 0.8);
                leg(p, 1, 0.35, 0.35, 0.8 + Math.max(0, -s) * 0.8);
                p[HOP] = h * 2;
            }
            case 25 -> { // Y M C A
                int step = (int) (t * 1.7) % 4;
                if (step == 0) arms(p, 0, 2.55, 0, 0);
                else if (step == 1) arms(p, 0, 1.9, 0, 1.9);
                else if (step == 2) {
                    arm(p, -1, 0.2, 2.5, 0, 1.2);
                    arm(p, 1, 1.4, -0.4, 0.8, 0);
                } else arms(p, 0, 2.6, 0, 1.0);
                p[HOP] = h * 1.2;
            }
            case 26 -> { // carlton
                arms(p, 0.5, q * 0.55, 0.4, 0);
                p[LO] = -q * 0.55;
                p[SWAY] = q * 2;
                p[TILT] = q * 0.12;
                leg(p, -1, 0, 0.12, Math.max(0, q) * 0.6);
                leg(p, 1, 0, 0.12, Math.max(0, -q) * 0.6);
            }
            case 27 -> { // running man
                leg(p, -1, Math.max(0, s) * 1.1 - Math.max(0, -s) * 0.5, 0.04, Math.max(0, s) * 1.6);
                leg(p, 1, Math.max(0, -s) * 1.1 - Math.max(0, s) * 0.5, 0.04, Math.max(0, -s) * 1.6);
                arms(p, 0.5 + h * 0.9, 0.1, 1.5, 0);
                p[HOP] = h * 1.4;
                p[LEAN] = 0.12;
            }
            case 28 -> { // chicken
                arms(p, 0, 0.5 + h * 0.8, 0.3, -2.3);
                legs(p, 0.35, 0.15, 0.8 + h * 0.3);
                p[LEAN] = 0.2 + q * 0.12;
                p[TILT] = q * 0.08;
            }
            case 29 -> { // shopping cart: push, then grab and drop in
                boolean grab = t % 3 > 2;
                arms(p, 1.5, 0.12, 0, 0);
                if (grab) arm(p, -1, 1.5 + s * 0.8, 0.9, 0.6, 0);
                leg(p, -1, s * 0.4, 0.04, Math.max(0, s) * 0.6);
                leg(p, 1, -s * 0.4, 0.04, Math.max(0, -s) * 0.6);
                p[SWAY] = slow * 1.5;
            }
            case 30 -> { // lawnmower
                double pull = t % 1.3 < 0.4 ? (t % 1.3) / 0.4 : Math.max(0, 1 - (t % 1.3 - 0.4) * 2);
                arm(p, -1, 0.9 - pull * 1.5, 0.2 + pull * 0.4, 0.2 + pull * 1.5, 0);
                arm(p, 1, 1.0, -0.2, 0.3, 0);
                legs(p, 0.3, 0.25, 0.6);
                p[LEAN] = 0.5 - pull * 0.5;
            }
            case 31 -> { // conga
                arms(p, 1.57, 0.1, 0, 0);
                int beat = (int) (t * 4) % 4;
                if (beat == 3) leg(p, (int) (t) % 2 == 0 ? -1 : 1, 0, 0.9, 0.1);
                p[SWAY] = sin(t * 6) * 2.2;
                p[HOP] = h * 0.8;
            }
            case 32 -> arm(p, -1, 0.1, 2.6, 0, sin(t * 8) * 0.55); // wave
            case 33 -> arm(p, -1, 0.5, 1.5, 1.6, 0.9); // salute
            case 34 -> { // clap
                double gap = Math.abs(sin(t * 7));
                arms(p, 1.35, -0.45 + gap * 0.6, 0.5, -0.2);
                p[HOP] = gap * 0.6;
            }
            case 35 -> { // bow
                double down = Math.min(1, Math.max(0, sin(t * 1.8) * 1.4));
                p[LEAN] = down * 1.1;
                arm(p, -1, 0.9, -0.5 * down, 1.2 * down, 0);
                arm(p, 1, -0.4 * down, 0.5 * down, 0, 0);
            }
            case 36 -> { // shrug
                double up = Math.min(1, t * 3);
                arms(p, 0.35 * up, 0.55 * up, 1.1 * up, 0.75 * up);
                p[HOP] = 0;
                p[TILT] = sin(t * 2) * 0.1;
            }
            case 37 -> { // facepalm
                arm(p, -1, 1.45, -0.1, 1.75, -0.35);
                p[LEAN] = 0.22;
                p[TILT] = sin(t * 2.5) * 0.07;
            }
            case 38 -> { // point and laugh
                arm(p, -1, 1.57, -0.05, 0, 0);
                arm(p, 1, 0.7, -0.35, 1.2, 0);
                p[LEAN] = 0.12 + h * 0.16;
                p[HOP] = h * 0.9;
            }
            case 39 -> { // take the L
                arm(p, -1, 1.1, 0.2, 2.0, -0.6);
                arm(p, 1, 0, 0.8, 0.2, -1.6);
                leg(p, -1, 0, Math.max(0, s) * 1.1, Math.max(0, s) * 0.4);
                leg(p, 1, 0, Math.max(0, -s) * 1.1, Math.max(0, -s) * 0.4);
                p[HOP] = h * 2.4;
            }
            case 40 -> { // push ups
                double d = (sin(t * 3.5) + 1) / 2;
                p[FLIP] = 1.35 + d * 0.15;
                arms(p, 1.45, 0.2 + d * 0.9, -d * 0.1, -d * 1.1);
                legs(p, 0, 0.1, 0);
                p[HOP] = -d * 2;
            }
            case 41 -> { // jumping jacks
                double d = (1 - Math.cos(t * 8)) / 2;
                arms(p, 0, 0.2 + d * 2.6, 0, 0);
                legs(p, 0, d * 0.45, 0);
                p[HOP] = h * 1.5;
            }
            case 42 -> { // flex
                boolean other = t % 2.4 > 1.2;
                arms(p, 0, 1.57, 0.1, 1.5 + (other ? 0.25 : 0));
                p[SPIN] = other ? 0.5 : -0.5;
                legs(p, 0, 0.2, 0.1);
            }
            case 43 -> { // meditate: floating cross-legged
                legs(p, 1.5, 0.75, 2.4);
                arms(p, 0.55, 0.55, 0.7, -0.35);
                p[HOP] = 3 + sin(t * 2) * 1.5;
            }
            case 44 -> arms(p, 0, 1.57, 0, 0); // T-pose
            case 45 -> { // zombie
                arms(p, 1.5 + sin(t * 2.4) * 0.12, 0.12, 0.1, 0);
                p[TILT] = sin(t * 2.4) * 0.16;
                leg(p, -1, sin(t * 2.4) * 0.35, 0.08, 0.1);
                leg(p, 1, -sin(t * 2.4) * 0.35, 0.08, 0.1);
                p[LEAN] = 0.14;
            }
            case 46 -> { // air guitar
                arm(p, -1, 0.5, -0.1, 0.9 + sin(t * 17) * 0.35, -0.3);
                arm(p, 1, 0.9, 1.0, 0.7, 0.2);
                legs(p, 0.2, 0.35, 0.5);
                p[LEAN] = -0.18;
                p[HOP] = h * 0.8;
            }
            default -> { // victory
                arms(p, 0.25, 2.5 + h * 0.4, 0, 0);
                p[HOP] = Math.abs(sin(t * 6)) * 5;
                legs(p, h * 0.3, 0.15, h * 0.7);
            }
        }
        return p;
    }
}
