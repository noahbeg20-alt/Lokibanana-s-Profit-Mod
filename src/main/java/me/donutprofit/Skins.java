package me.donutprofit;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.InteractionHand;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.Arrays;
import java.util.ArrayList;
import com.mojang.math.Axis;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * 210 goofy characters. The one you wear is a 3D model that walks; the sheet of pictures of them,
 * sixteen across and four to each, is for the Skins tab.
 * The one picked is worn by your own player, which only you can see.
 */
public final class Skins {
    static final String[] NAMES = {
            "Tom the Tomato", "Benny Banana", "Pete the Pickle", "Olly Onion",
            "Carl Carrot", "Brock Oli", "Mel Melon", "Polly Pineapple",
            "Sally Strawberry", "Lenny Lemon", "Gary Grape", "Andy Avocado",
            "Chilli Charlie", "Pumpkin Pat", "Eggbert", "Fried Freddie",
            "Toasty Tim", "Cheesy Chaz", "Pizza Pablo", "Donny Donut",
            "Cookie Chris", "Cara Cupcake", "Corny Colin", "Frank Furter",
            "Burger Bob", "Tony Taco", "Sushi Sue", "Milky Mike",
            "Sid Soda", "Bella Boba", "Izzy Ice Cream", "Max Mallow",
            "Jess Jelly", "Murray Mushroom", "Cactus Jack", "Potato Phil",
            "Cobby Corn", "Rocky Rock", "Clive Cloud", "Sunny Sam",
            "Luna Moon", "Stu Star", "Gus Ghost", "Sol Slime",
            "Ken Cone", "Rita Roll", "Sonny Sock", "Barry Bin",
            "Rick Brick", "Lou Bulb",
            "Pip the Pea", "Bolt the Robot", "Ninja Nico", "Astro Ava", "Percy Penguin", "Freddo Frog", "Derek Duck", "Barney Bear", "Mittens Cat", "Bamboo Bo", "Zed the Alien", "Skully", "Wally Wizard", "Sir Kev", "Shaun Shark", "Chilly the Snowman", "Dex Dino", "Bo Bunny", "Axel Axolotl", "Buzz Bee",
            "Pop the Popcorn",
            "Pretzel Pete",
            "Waffle Walter",
            "Flip the Pancakes",
            "Sir Sausage Roll",
            "Nacho Nate",
            "Dumpling Dot",
            "Ramen Ray",
            "Curly Fry Carl",
            "Lolly Lola",
            "Candy Cane Kane",
            "Gummy Gabe",
            "Honey Hal",
            "Garlic Gary",
            "Ginger Ginny",
            "Peach Pia",
            "Cherry Twins",
            "Dragonfruit Drew",
            "Coconut Coco",
            "Radish Rae",
            "Cabbage Cass",
            "Aubergine Abe",
            "Pepper Pru",
            "Apple Annie",
            "Jam Jar Jo",
            "Soup Can Sam",
            "Sprinkle Sue",
            "Finn the Fox",
            "Wilma Wolf",
            "Kofi Koala",
            "Manny Monkey",
            "Ellie Elephant",
            "Gina Giraffe",
            "Zara Zebra",
            "Tiger Tess",
            "Leo the Lion",
            "Polly Pig",
            "Moo Maureen",
            "Shaggy Sheep",
            "Hugo Hippo",
            "Rhino Rex",
            "Olive Owl",
            "Percy Parrot",
            "Flora Flamingo",
            "Toby Toucan",
            "Pierre Peacock",
            "Chick Charlie",
            "Otto Otter",
            "Rocco Raccoon",
            "Sal Skunk",
            "Harriet Hedgehog",
            "Sunny Squirrel",
            "Mole Morris",
            "Vera Vampire Bat",
            "Lulu Ladybird",
            "Dizzy Dragonfly",
            "Snail Sheldon",
            "Crunch the Croc",
            "Olly Octopus",
            "Clawdia Crab",
            "Puff the Pufferfish",
            "Stripey Stu Fish",
            "Wally Walrus",
            "Sloth Sammy",
            "Tellie Tom",
            "Gamer Gus Console",
            "Booker Brains",
            "Dice Denny",
            "Gift Gwen",
            "Lunchbox Lou",
            "Battery Bo",
            "Phone Fiona",
            "Toaster Terry",
            "Micro Mike",
            "Teapot Tilly",
            "Mug Morgan",
            "Candle Cathy",
            "Lava Lamp Larry",
            "Bucket Bill",
            "Bowling Bo",
            "Football Fran",
            "Hoops Harry",
            "Yoyo Yasmin",
            "Magnet Max",
            "Crayon Craig",
            "Pencil Penny",
            "Scissors Sean",
            "Key Keith",
            "Padlock Pam",
            "Clock Cleo",
            "Umbrella Uma",
            "Tyre Tyrone",
            "Traffic Tia",
            "Hydrant Hank",
            "Snow Globe Gil",
            "Anchor Angus",
            "Cardboard Carly",
            "Daisy Dee",
            "Rosie Rose",
            "Stumpy Steve",
            "Twiggy Tree",
            "Pine Cone Pip",
            "Leafy Len",
            "Raindrop Remy",
            "Flame Fin",
            "Snowflake Sia",
            "Volcano Vic",
            "Saturn Sal",
            "Earthy Ernie",
            "Rocket Ruby",
            "UFO Ulla",
            "Rainbow Ray",
            "Chef Chico",
            "Pirate Percy",
            "Farmer Fay",
            "Doctor Dee",
            "Builder Buzz",
            "Surfer Skye",
            "Detective Dot",
            "Rockstar Rio",
            "Granny Grace",
            "Grandpa Gus",
            "Princess Posy",
            "King Crispin",
            "Mime Milo",
            "Clown Coco",
            "Viking Vera",
            "Samurai Suki",
            "Cowboy Clint",
            "Elf Eli",
            "Mermaid Marina",
            "Zombie Zed",
            "Mummy Mags",
            "Bolty Ben",
            "Devil Dex",
            "Angel Amy",
            "Yeti Yuri",
            "Gobby Goblin",
            "Fuzzball Fizz",
            "Totem Toro"};
    static final int WIDE = 128, TALL = 144, FEET = 138, ROWS = 18; // one picture, and where its shoes touch the ground
    static final Identifier SHEET = Identifier.fromNamespaceAndPath("donutprofit", "textures/gui/skins.png");
    static final Identifier SHEET2 = Identifier.fromNamespaceAndPath("donutprofit", "textures/gui/skins2.png");
    private static final int FIRST_MORE = 70;
    private static final int PER_PAGE = 10;
    private static int page;
    private static final int[] WALK = {0, 1, 2, 1};

    /** Picture 0 to 3; 1 is standing still. */
    static void blit(GuiGraphics g, int who, int frame, int x, int y, int w, int h) {
        boolean more = who >= FIRST_MORE; // the newer ones have a sheet of their own
        int n = (more ? who - FIRST_MORE : who) * 4 + frame;
        int rows = more ? ((NAMES.length - FIRST_MORE) * 4 + 15) / 16 : ROWS;
        g.blit(RenderPipelines.GUI_TEXTURED, more ? SHEET2 : SHEET, x, y, n % 16 * WIDE, n / 16 * TALL, w, h,
                WIDE, TALL, 16 * WIDE, rows * TALL);
    }

    static void page(MenuScreen m, GuiGraphics g, Font font, int x, int y, int w, int bottom) {
        int pages = (NAMES.length + PER_PAGE - 1) / PER_PAGE;
        int jump = 22, third = (w - 16 - jump * 2) / 3;
        m.button(g, x, y, third, "Wearing: " + (Settings.wearing ? "On" : "Off"), Settings.wearing, () -> {
            Settings.wearing = !Settings.wearing;
            Settings.save();
        });
        int at = x + third + 4;
        m.button(g, at, y, jump, "<<", false, () -> page = Math.floorMod(page - 5, pages));
        m.button(g, at + jump + 4, y, third, "< Back", false, () -> page = (page + pages - 1) % pages);
        m.button(g, at + jump + third + 8, y, third, "Next " + (page + 1) + "/" + pages + " >", false,
                () -> page = (page + 1) % pages);
        m.button(g, at + jump + third * 2 + 12, y, jump, ">>", false, () -> page = Math.floorMod(page + 5, pages));

        int top = y + 18, cellW = (w - 16) / 5, cellH = (bottom - top - 4) / 2;
        long time = System.currentTimeMillis();
        for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < NAMES.length; i++) {
            int who = page * PER_PAGE + i;
            int cx = x + i % 5 * (cellW + 4), cy = top + i / 5 * (cellH + 4);
            boolean picked = Settings.wearing && Settings.character == who;
            m.tile(g, cx, cy, cellW, cellH, picked, () -> {
                Settings.character = who;
                Settings.wearing = true;
                Settings.save();
            });
            int tall = cellH - 12, wide = tall * WIDE / TALL;
            if (wide > cellW - 4) {
                wide = cellW - 4;
                tall = wide * TALL / WIDE;
            }
            blit(g, who, picked ? WALK[(int) (time / 150 % 4)] : 1, cx + (cellW - wide) / 2, cy + 2, wide, tall);
            String name = NAMES[who];
            float fit = Math.min(0.75F, (cellW - 4) / (float) font.width(name));
            g.pose().pushMatrix();
            g.pose().translate(cx + cellW / 2F, cy + cellH - 9);
            g.pose().scale(fit, fit);
            g.drawCenteredString(font, name, 0, 0, picked ? 0xFFFFD23F : Ui.TEXT);
            g.pose().popMatrix();
        }
    }

    /** How big each one is next to the rest: the pea is tiny. */
    static float size(int who) {
        return NAMES[who].equals("Pip the Pea") ? 0.45F : 1F;
    }

    // ---------- the 3D character you wear ----------

    private static final float BLOCKS = 1.8F / 31F; // one unit of a character, in blocks: about as tall as a player
    private static final float WHITE_U = 15.5F / 16F, WHITE_V = (ROWS - 0.5F) / ROWS; // a white patch on the sheet

    /** A four-cornered piece: corners and the way each faces, as x y z nx ny nz, and a colour for each corner. */
    private record Quad(float[] v, int[] color) {}

    /** What the walking arms and legs need to know about a character. */
    private record Shape(List<Quad> body, int main, int limb, int shoe, double armOut, double armHigh, double hip,
                         double faceY) {}

    private static final Shape[] SHAPES = new Shape[NAMES.length];

    private static final ItemStackRenderState[] HELD = {new ItemStackRenderState(), new ItemStackRenderState()};

    /** The colour of a piece of armour, or 0 for nothing there. */
    private static int metal(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        String id = stack.getItem().getDescriptionId();
        if (id.contains("netherite")) return 0xFF4E454C;
        if (id.contains("diamond")) return 0xFF4FE0D6;
        if (id.contains("golden")) return 0xFFFFD53E;
        if (id.contains("iron")) return 0xFFDCE0E4;
        if (id.contains("chainmail")) return 0xFF8C929C;
        if (id.contains("copper")) return 0xFFD9804E;
        if (id.contains("leather")) return 0xFFA86A3C;
        return id.contains("turtle_helmet") ? 0xFF43A650 : 0;
    }

    /** How far the body reaches sideways, back and front at one height: {half width, back, front}. */
    private static double[] reach(Shape s, double y) {
        for (double near = 1.2; near < 8; near += 1.2) {
            double wide = 0, back = 99, front = -99;
            for (Quad q : s.body()) {
                for (int i = 0; i < 24; i += 6) {
                    if (Math.abs(q.v()[i + 1] - y) > near) continue;
                    wide = Math.max(wide, Math.abs(q.v()[i]));
                    back = Math.min(back, q.v()[i + 2]);
                    front = Math.max(front, q.v()[i + 2]);
                }
            }
            if (wide > 0) return new double[]{Math.min(wide, s.armOut() + 0.7), back, front}; // wings don't count
        }
        return new double[]{2, -2, 2};
    }

    /** A point on a squared-off ring round the body, a little outside it. Angle 0 is straight ahead. */
    private static double[] ring(Shape s, double y, double a) {
        double[] r = reach(s, y);
        double sin = Math.sin(a), cos = Math.cos(a), mid = (r[1] + r[2]) / 2, deep = (r[2] - r[1]) / 2;
        return new double[]{Math.signum(sin) * Math.pow(Math.abs(sin), 0.7) * (r[0] + 0.5), y,
                mid + Math.signum(cos) * Math.pow(Math.abs(cos), 0.7) * (deep + 0.5)};
    }

    /** Armour shaped to this body from y0 up to y1. open leaves the front clear, for a face to look out. */
    private static void plate(List<Quad> o, Shape s, int color, double y0, double y1, double open) {
        int rows = Math.max(1, (int) Math.ceil((y1 - y0) / 1.5)), round = 24;
        for (int j = 0; j < rows; j++) {
            double low = y0 + (y1 - y0) * j / rows, high = y0 + (y1 - y0) * (j + 1) / rows;
            int shade = j == 0 ? dim(color, 0.7) : j == rows - 1 ? color : dim(color, 0.9);
            for (int k = 0; k < round; k++) {
                double a = -Math.PI + k * Math.PI * 2 / round, b = a + Math.PI * 2 / round;
                if (Math.abs((a + b) / 2) < open) continue;
                double[] na = {Math.sin(a), 0, Math.cos(a)}, nb = {Math.sin(b), 0, Math.cos(b)};
                quad(o, shade, new double[][]{ring(s, low, a), ring(s, low, b), ring(s, high, b), ring(s, high, a)},
                        new double[][]{na, nb, nb, na});
            }
        }
    }

    /** The helmet and chestplate, fitted to whatever shape the body is. */
    private static void armour(List<Quad> o, Shape s, int helmet, int chest) {
        double hip = s.hip() + 2.5;
        if (chest != 0) plate(o, s, chest, hip - 0.5, Math.max(hip + 3.5, s.faceY() - 5), 0);
        if (helmet == 0) return;
        double top = s.faceY(), wide = reach(s, s.faceY())[0];
        while (top < 40 && reach(s, top + 1)[0] > wide * 0.45 && top(s) > top + 1) top++;
        double brow = Math.min(s.faceY() + 3, top - 0.5);
        plate(o, s, helmet, s.faceY() - 2.5, brow, 1.25);
        plate(o, s, helmet, brow, top, 0);
        double[] up = {0, 1, 0};
        double[] r = reach(s, top), peak = {0, top + 1, (r[1] + r[2]) / 2};
        for (int k = 0; k < 24; k++) { // closed over on top
            double a = k * Math.PI / 12, b = (k + 1) * Math.PI / 12;
            quad(o, helmet, new double[][]{ring(s, top, a), ring(s, top, b), peak, peak},
                    new double[][]{up, up, up, up});
        }
    }

    private static boolean onFoot(net.minecraft.client.player.LocalPlayer player) {
        return !player.isFallFlying() && !player.isSwimming();
    }

    /** Where your name goes: above the head of the skin you are wearing. */
    public static float nameHeight(float normal) {
        if (!Settings.wearing) return normal;
        return Math.max(normal, (float) (top(shape(Settings.character)) * BLOCKS * size(Settings.character)));
    }

    /** Draws the character where your own player would be. True if it did, so the player should not be drawn. */
    public static boolean wear(LivingEntityRenderState state, PoseStack pose, SubmitNodeCollector out,
                               CameraRenderState camera) {
        var player = Minecraft.getInstance().player;
        if (!Settings.wearing || player == null || player.isInvisible()) return false;
        if (!(state instanceof AvatarRenderState avatar) || avatar.id != player.getId()) return false;

        Shape shape = shape(Settings.character);
        double walk = Math.min(1, state.walkAnimationSpeed * 1.1), step = state.walkAnimationPos * 0.6662;
        // how far into swimming and into gliding, 0 to 1, read from your own player
        float partial = Math.max(0F, Math.min(1F, state.ageInTicks - player.tickCount));
        double fly = 0;
        if (player.isFallFlying()) {
            double t = player.getFallFlyingTicks() + partial;
            fly = Math.max(0, Math.min(1, t * t / 100));
        }
        double swim = fly > 0 ? 0 : player.getSwimAmount(partial);
        boolean tread = fly == 0 && swim == 0 && player.isInWater() && !player.onGround();
        boolean wings = player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA);
        float punch = player.getAttackAnim(partial);
        boolean crouch = player.isCrouching() && fly == 0 && swim == 0;
        int mainSide = player.getMainArm() == HumanoidArm.RIGHT ? -1 : 1;
        int punchSide = player.swingingArm == InteractionHand.OFF_HAND ? -mainSide : mainSide;
        int[] armour = {metal(player.getItemBySlot(EquipmentSlot.HEAD)), metal(player.getItemBySlot(EquipmentSlot.CHEST)),
                metal(player.getItemBySlot(EquipmentSlot.LEGS)), metal(player.getItemBySlot(EquipmentSlot.FEET))};
        ItemStack[] held = {mainSide < 0 ? player.getMainHandItem() : player.getOffhandItem(),
                mainSide < 0 ? player.getOffhandItem() : player.getMainHandItem()}; // right hand, left hand
        double[][] wrists = new double[2][];
        double[] emote = onFoot(player) ? Emotes.now() : null;
        List<Quad> quads = figure(shape, step, walk, state.ageInTicks, swim, fly, wings, tread, punch, punchSide,
                armour, new boolean[]{!held[0].isEmpty(), !held[1].isEmpty()}, wrists, crouch, emote);
        int light = state.lightCoords;

        pose.pushPose();
        if (player.isCrouching()) pose.translate(0F, 0.125F, 0F); // the game sinks a sneaking player; we bend instead
        pose.mulPose(Axis.YP.rotationDegrees(-state.bodyRot)); // face the way you face
        float big = size(Settings.character);
        if (emote != null) { // hops, spins and somersaults move the whole character
            float middle = top(shape) * BLOCKS * big / 2F;
            double turned = emote[Emotes.FLIP];
            float deep = 0.3F; // half as thick as the body, so lying down rests on the floor
            double[][] thick = bulk(shape);
            for (int i = 0; i < 80; i++) deep = (float) Math.max(deep, Math.max(thick[1][i], -thick[2][i]) * BLOCKS * big);
            pose.translate(0F, (float) (emote[Emotes.HOP] * BLOCKS * big), 0F);
            pose.mulPose(Axis.YP.rotation((float) emote[Emotes.SPIN]));
            if (turned != 0) { // over about the middle, kept off the floor
                pose.translate(0F, (float) (middle - (middle - Math.min(deep, middle)) * Math.abs(Math.sin(turned))), 0F);
                pose.mulPose(Axis.XP.rotation((float) turned));
                pose.translate(0F, -middle, 0F);
            }
        }
        double flat = Math.max(swim, fly);
        if (flat > 0) { // tip over about the middle, head first, following where you look
            double look = fly > 0 || player.isInWater() ? player.getXRot() : 0;
            float middle = top(shape) * BLOCKS * big / 2F;
            pose.translate(0F, (float) (middle + (0.35 - middle) * flat), 0F);
            pose.mulPose(Axis.XP.rotationDegrees((float) (flat * (90 + look))));
            pose.translate(0F, -middle, 0F);
        }
        for (int i = 0; i < 2; i++) { // whatever you are holding, in the character's own hands
            if (held[i].isEmpty() || wrists[i] == null) continue;
            double[] w = wrists[i];
            Minecraft.getInstance().getItemModelResolver().updateForTopItem(HELD[i], held[i],
                    i == 0 ? ItemDisplayContext.THIRD_PERSON_RIGHT_HAND : ItemDisplayContext.THIRD_PERSON_LEFT_HAND,
                    player.level(), player, player.getId() + i);
            pose.pushPose();
            pose.translate((float) (w[0] * BLOCKS * big), (float) (w[1] * BLOCKS * big), (float) (w[2] * BLOCKS * big));
            pose.mulPose(Axis.XP.rotationDegrees((float) -Math.toDegrees(w[3]))); // along the forearm
            float grip = 0.5F + big / 2F; // a little one still gets to see what it holds
            pose.scale(grip, grip, grip);
            pose.mulPose(Axis.XP.rotationDegrees(180F)); // then held just as your own arm would
            pose.mulPose(Axis.XP.rotationDegrees(-90F));
            pose.mulPose(Axis.YP.rotationDegrees(180F));
            pose.translate(0F, 0.125F, -0.06F);
            HELD[i].submit(pose, out, light, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
        }
        pose.scale(BLOCKS * big, BLOCKS * big, BLOCKS * big);
        out.submitCustomGeometry(pose, RenderTypes.entityCutoutNoCull(SHEET), (at, buffer) -> {
            for (Quad q : quads) {
                for (int i = 0; i < 24; i += 6) corner(buffer, at, q.v(), i, q.color()[i / 6], light);
            }
        });
        pose.popPose();
        return true;
    }

    /**
     * The character's arm where yours would be in first person. side is -1 for the right arm, 1 for the
     * left. True if it drew one, so your own arm should not be drawn.
     */
    public static boolean hand(PoseStack pose, SubmitNodeCollector out, int light, int side) {
        if (!Settings.wearing) return false;
        Shape s = shape(Settings.character);
        // measured in skin pixels, where the game's own arm hangs: from the shoulder at y 0 down to y 12
        double x = side * 5.6;
        List<Quad> quads = new ArrayList<>();
        ellipsoid(quads, s.main(), side * 5, 0, 0, 2.4, 2.4, 2.4, 8, 14); // a shoulder in the body's colour
        tube(quads, s.limb(), 12, new double[][]{{side * 5, 0.5, 0, 1.5}, {x, 4.5, 0.5, 1.3}, {x, 8.5, 0, 1.15}});
        tube(quads, s.shoe(), 14, new double[][]{{x, 7.4, 0, 1.6}, {x, 8.6, 0, 1.6}}); // wristband
        List<Quad> glove = new ArrayList<>();
        hand(glove, s.limb(), 0, 0, 0, side);
        for (Quad q : glove) { // hang it from the wrist, a size up
            float[] v = q.v().clone();
            for (int i = 0; i < 24; i += 6) {
                v[i] = (float) (x + v[i] * 1.5);
                v[i + 1] = (float) (8.8 - v[i + 1] * 1.5);
                v[i + 2] *= 1.5F;
            }
            quads.add(new Quad(v, q.color()));
        }

        pose.pushPose();
        pose.scale(1F / 16, 1F / 16, 1F / 16);
        out.submitCustomGeometry(pose, RenderTypes.entityCutoutNoCull(SHEET), (at, buffer) -> {
            for (Quad q : quads) {
                for (int i = 0; i < 24; i += 6) corner(buffer, at, q.v(), i, q.color()[i / 6], light);
            }
        });
        pose.popPose();
        return true;
    }

    /** Flat coloured pieces, for capes and wings. */
    static void flat(PoseStack pose, SubmitNodeCollector out, int light, List<WearShapes.Piece> pieces) {
        out.submitCustomGeometry(pose, RenderTypes.entityCutoutNoCull(SHEET), (at, buffer) -> {
            float[] v = new float[6];
            for (WearShapes.Piece p : pieces) {
                for (int i = 0; i < 4; i++) {
                    System.arraycopy(p.v(), i * 3, v, 0, 3);
                    v[5] = -1;
                    corner(buffer, at, v, 0, p.color(), p.glow() ? 0xF000F0 : light);
                }
            }
        });
    }

    private static void corner(VertexConsumer buffer, PoseStack.Pose at, float[] v, int i, int color, int light) {
        buffer.addVertex(at, v[i], v[i + 1], v[i + 2]).setColor(color).setUv(WHITE_U, WHITE_V)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(at, v[i + 3], v[i + 4], v[i + 5]);
    }

    /** The whole character at one moment: the body swaying over two jointed legs, arms swinging against them. */
    private static List<Quad> figure(Shape s, double step, double walk, double age, double swim, double fly,
                                     boolean wings, boolean tread, float punch, int punchSide, int[] armour,
                                     boolean[] holding, double[][] wrists, boolean crouch, double[] emote) {
        double flat = Math.max(swim, fly);
        List<Quad> limbs = new ArrayList<>();
        double hip = s.hip() + 2.5, leg = (hip - 1.6) / 2, low = 99;
        double[][] legs = new double[2][];
        for (int i = 0; i < 2; i++) {
            double q = step + i * Math.PI;
            double swing = Math.sin(q) * 0.62 * walk, bend = Math.max(0, Math.cos(q)) * 1.15 * walk;
            // swimming: quick flutter kicks. Gliding: legs straight out behind
            double kick = age * 0.75 + i * Math.PI;
            swing = swing * (1 - flat) + swim * Math.sin(kick) * 0.5 + fly * (i == 0 ? -0.04 : 0.04);
            bend = bend * (1 - flat) + swim * (0.2 + 0.2 * Math.cos(kick));
            if (crouch) { // knees forward, shins back
                swing = swing * 0.6 + 0.75;
                bend += 1.4;
            }
            double spread = 0;
            if (emote != null) {
                int from = i == 0 ? Emotes.RLF : Emotes.LLF;
                swing = emote[from];
                spread = emote[from + 1];
                bend = emote[from + 2];
            }
            double kneeY = hip - leg * Math.cos(swing) * Math.cos(spread), kneeZ = leg * Math.sin(swing);
            double footY = kneeY - leg * Math.cos(swing - bend) * Math.cos(spread),
                    footZ = kneeZ + leg * Math.sin(swing - bend);
            if (tread) { // pedalling under the water
                swing = Math.sin(age * 0.3 + i * Math.PI) * 0.6;
                bend = 0.6 + 0.4 * Math.cos(age * 0.3 + i * Math.PI);
                kneeY = hip - leg * Math.cos(swing);
                kneeZ = leg * Math.sin(swing);
                footY = kneeY - leg * Math.cos(swing - bend);
                footZ = kneeZ + leg * Math.sin(swing - bend);
            }
            low = Math.min(low, footY);
            legs[i] = new double[]{kneeY, kneeZ, footY, footZ, (i == 0 ? -1 : 1) * leg * Math.sin(spread)};
        }
        double drop = tread ? 0 : (low - 1.75) * (1 - flat); // so the lower shoe is always on the ground
        double shift = emote == null ? 0 : emote[Emotes.SWAY];
        double[][] bulk = emote == null ? null : bulk(s); // how big the body is, so limbs go round it
        int shoe = s.shoe(), skin = s.limb(), white = 0xFFF4F2EE;
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? -1 : 1;
            double x = side * 3.2;
            double out = legs[i][4];
            double[] hipAt = {x + shift, hip + 1 - drop, 0},
                    knee = {x + shift * 0.5 + out, legs[i][0] - drop, legs[i][1]},
                    ankle = {x + out * 2, legs[i][2] - drop, legs[i][3]};
            if (emote != null && knee[2] > 1.5) { // kicks and sitting: legs come out in front of the body
                outside(bulk, knee, i == 0 ? -1 : 1, drop, s.armOut() + 8);
                outside(bulk, ankle, i == 0 ? -1 : 1, drop, s.armOut() + 8);
            }
            tube(limbs, skin, 10, new double[][]{at(hipAt, 1.3), between(hipAt, knee, 0.5, 1.08), at(knee, 0.92)});
            tube(limbs, skin, 10, new double[][]{at(knee, 0.92), between(knee, ankle, 0.35, 1.04), at(ankle, 0.74)});
            tube(limbs, white, 10, new double[][]{between(knee, ankle, 0.72, 0.98), at(ankle, 0.96)}); // sock
            tube(limbs, shoe, 10, new double[][]{between(knee, ankle, 0.75, 1.02), between(knee, ankle, 0.8, 1.02)});
            if (armour[2] != 0) { // leggings
                tube(limbs, armour[2], 12, new double[][]{at(hipAt, 1.65), between(hipAt, knee, 0.5, 1.45), at(knee, 1.3)});
                tube(limbs, dim(armour[2], 0.85), 12, new double[][]{at(knee, 1.3), between(knee, ankle, 0.6, 1.15)});
                ellipsoid(limbs, armour[2], knee[0], knee[1], knee[2] + 0.5, 1.15, 1.15, 1.0, 6, 10);
            }
            double ax = ankle[0], ay = ankle[1], az = ankle[2];
            ellipsoid(limbs, shoe, ax, ay + 0.05, az + 0.35, 1.75, 1.45, 2.0, 8, 12);
            ellipsoid(limbs, shoe, ax, ay - 0.3, az + 2.0, 1.85, 1.2, 2.1, 8, 14);
            ellipsoid(limbs, 0xFFF0EEE8, ax, ay - 0.52, az + 3.1, 1.55, 0.9, 1.15, 6, 12); // toe cap
            if (armour[3] != 0) { // boots over the shoes
                tube(limbs, armour[3], 12, new double[][]{between(knee, ankle, 0.55, 1.35), at(ankle, 1.45)});
                ellipsoid(limbs, armour[3], ax, ay + 0.1, az + 0.9, 2.2, 1.7, 3.0, 8, 14);
                ellipsoid(limbs, dim(armour[3], 0.65), ax, ay - 1.25, az + 1.35, 2.3, 0.6, 3.6, 5, 14);
            }
            ellipsoid(limbs, dim(shoe, 0.6), ax, ay + 1.0, az + 0.3, 1.2, 0.5, 1.3, 6, 10); // collar
            ellipsoid(limbs, 0xFFE4E2DC, ax, ay - 1.15, az + 1.35, 2.02, 0.55, 3.35, 6, 14); // sole
            ellipsoid(limbs, 0xFF4A4A52, ax, ay - 1.5, az + 1.35, 1.85, 0.28, 3.1, 4, 12);
            for (int k = 0; k < 3; k++) { // laces
                double zz = az + 1.25 + k * 0.7, yy = ay + 1.02 - k * 0.2;
                tube(limbs, 0xFFFFFFFF, 5, new double[][]{{ax - 0.95, yy - 0.28, zz, 0.17}, {ax, yy, zz + 0.15, 0.19},
                        {ax + 0.95, yy - 0.28, zz, 0.17}});
            }
            for (int sx = -1; sx <= 1; sx += 2) { // stripes
                ellipsoid(limbs, 0xFFFFFFFF, ax + sx * 1.75, ay - 0.35, az + 1.2, 0.18, 0.42, 1.5, 4, 8);
            }
        }
        double breath = Math.sin(age * 0.09) * 0.22 * (1 - walk);
        double stoop = crouch ? 0.5 : 0; // leaning over, shoulders going with it
        double shoulderUp = hip + (s.armHigh() - hip) * Math.cos(stoop) - s.armHigh();
        double shoulderOn = (s.armHigh() - hip) * Math.sin(stoop);
        for (int side = -1; side <= 1; side += 2) {
            double q = step + (side > 0 ? 0 : Math.PI);
            double swing = Math.sin(q) * 0.7 * walk, bend = 0.25 + 0.45 * walk, up = 5;
            if (swim > 0) { // front crawl: each arm goes right round, over the head and back down
                double stroke = (age * 0.32 + (side > 0 ? 0 : Math.PI)) % (Math.PI * 2);
                if (stroke > Math.PI) stroke -= Math.PI * 2;
                double mix = swim < 1 ? swim : 1;
                swing = swing * (1 - mix) + stroke * mix;
                bend = bend * (1 - mix) + 0.25 * mix;
            }
            if (tread) { // arms sweeping in front to stay up
                swing = 0.9 + Math.sin(age * 0.3) * 0.35;
                bend = 0.7 + Math.cos(age * 0.3) * 0.35;
            }
            swing = swing * (1 - fly) - 0.12 * fly; // gliding: arms back along the sides
            bend = bend * (1 - fly) + 0.05 * fly;
            boolean full = holding[side < 0 ? 0 : 1];
            if (full) { // just as your own player holds things: a straight arm, a little forward
                swing = swing * 0.5 + 0.314;
                bend = 0;
            }
            if (punch > 0 && side == punchSide) { // draw back, then throw it forward
                double thrown = Math.sin(Math.sqrt(punch) * Math.PI), back = Math.sin(punch * Math.PI);
                swing += (1.7 - swing) * thrown;
                bend = bend * (1 - thrown) + 0.1 * thrown + (1 - thrown) * back * 0.9;
            }
            double shoulder = s.armHigh() + shoulderUp + breath - drop;
            double[] top = {side * (s.armOut() - 1), shoulder, shoulderOn};
            double out1 = 0.49, out2 = 0.14, forward2 = swing + bend; // how far the arm stands off the side
            if (emote != null) {
                int from = side < 0 ? Emotes.RF : Emotes.LF;
                swing = emote[from];
                out1 = emote[from + 1] + 0.3;
                forward2 = swing + emote[from + 2];
                out2 = emote[from + 1] + emote[from + 3] + 0.14;
                double tilt = emote[Emotes.TILT], tip = emote[Emotes.LEAN], high = s.armHigh() - hip;
                double px = top[0] * Math.cos(tilt) - high * Math.sin(tilt) * -1, py = high * Math.cos(tilt) + top[0] * Math.sin(tilt) * -1;
                top = new double[]{px + shift, hip + py * Math.cos(tip) - drop + breath, py * Math.sin(tip)};
            }
            double reach1 = Math.cos(out1), reach2 = Math.cos(out2);
            double[] elbow = {top[0] + side * up * 0.8 * Math.sin(out1) + side * 1.2, top[1] - up * reach1 * Math.cos(swing),
                    top[2] + up * reach1 * Math.sin(swing)};
            if (emote != null) elbow[0] = top[0] + side * up * Math.sin(out1);
            double[] wrist = {elbow[0] + side * (emote == null ? 0.7 : up * Math.sin(out2)),
                    elbow[1] - up * reach2 * Math.cos(forward2), elbow[2] + up * reach2 * Math.sin(forward2)};
            if (emote != null) { // big round bodies would swallow the arm, so it bends out round them
                double tilt = emote[Emotes.TILT], tip = emote[Emotes.LEAN];
                for (double[] joint : new double[][]{elbow, wrist}) {
                    // look at the joint as if the body were standing straight, then lean it back again
                    double up2 = joint[1] - hip + drop, y1 = up2 * Math.cos(tip) + joint[2] * Math.sin(tip);
                    double z = joint[2] * Math.cos(tip) - up2 * Math.sin(tip), x1 = joint[0] - shift;
                    double[] still = {x1 * Math.cos(tilt) - y1 * Math.sin(tilt),
                            x1 * Math.sin(tilt) + y1 * Math.cos(tilt) + hip - drop, z};
                    outside(bulk, still, side, drop, s.armOut() + 8);
                    double rx = still[0], ry = still[1] - hip + drop;
                    double bx = rx * Math.cos(tilt) + ry * Math.sin(tilt), by = ry * Math.cos(tilt) - rx * Math.sin(tilt);
                    joint[0] = bx + shift;
                    joint[1] = by * Math.cos(tip) - still[2] * Math.sin(tip) + hip - drop;
                    joint[2] = by * Math.sin(tip) + still[2] * Math.cos(tip);
                }
            }
            ellipsoid(limbs, skin, top[0], top[1], top[2], 1.4, 1.4, 1.4, 7, 12);
            tube(limbs, skin, 10, new double[][]{at(top, 1.18), between(top, elbow, 0.5, 0.98), at(elbow, 0.82)});
            tube(limbs, skin, 10, new double[][]{at(elbow, 0.82), between(elbow, wrist, 0.4, 0.92), at(wrist, 0.66)});
            ellipsoid(limbs, skin, elbow[0], elbow[1], elbow[2], 0.92, 0.92, 0.92, 6, 10);
            tube(limbs, white, 10, new double[][]{between(elbow, wrist, 0.86, 0.98), between(elbow, wrist, 1.02, 1.12)});
            hand(limbs, skin, wrist[0], wrist[1], wrist[2], side);
            wrists[side < 0 ? 0 : 1] = new double[]{wrist[0], wrist[1], wrist[2], swing + bend};
            if (armour[1] != 0) { // shoulder guards and sleeves
                ellipsoid(limbs, armour[1], top[0], top[1] + 0.2, top[2], 2.1, 1.9, 2.1, 8, 14);
                tube(limbs, dim(armour[1], 0.9), 12, new double[][]{at(top, 1.5), between(top, elbow, 0.85, 1.25)});
            }
        }

        double roll = Math.sin(step) * 0.07 * walk, lean = 0.06 * walk + stoop; // the body sways about the hips
        if (emote != null) {
            roll = -emote[Emotes.TILT];
            lean = emote[Emotes.LEAN];
        }
        double cr = Math.cos(roll), sr = Math.sin(roll), cl = Math.cos(lean), sl = Math.sin(lean);
        List<Quad> all = new ArrayList<>(s.body().size() + limbs.size());
        List<Quad> trunk = s.body();
        if (armour[0] != 0 || armour[1] != 0) { // sways with the body, being on it
            trunk = new ArrayList<>(trunk);
            armour(trunk, s, armour[0], armour[1]);
        }
        for (Quad quad : trunk) {
            float[] v = quad.v(), moved = new float[24];
            for (int i = 0; i < 24; i += 6) {
                double x = v[i], y = v[i + 1] + breath - hip, z = v[i + 2];
                double x1 = x * cr - y * sr, y1 = x * sr + y * cr;
                moved[i] = (float) (x1 + shift);
                moved[i + 1] = (float) (y1 * cl - z * sl + hip - drop);
                moved[i + 2] = (float) (y1 * sl + z * cl);
                double nx = v[i + 3] * cr - v[i + 4] * sr, ny = v[i + 3] * sr + v[i + 4] * cr, nz = v[i + 5];
                moved[i + 3] = (float) nx;
                moved[i + 4] = (float) (ny * cl - nz * sl);
                moved[i + 5] = (float) (ny * sl + nz * cl);
            }
            all.add(new Quad(moved, quad.color()));
        }
        all.addAll(limbs);
        if (wings) elytra(all, s, drop, fly);
        return all;
    }

    /** For each slice of height: how far the body reaches sideways, in front and behind. */
    private static double[][] bulk(Shape s) {
        double[][] out = new double[3][80];
        for (Quad q : s.body()) {
            for (int i = 0; i < 24; i += 6) {
                int at = Math.max(0, Math.min(79, (int) q.v()[i + 1] + 16));
                out[0][at] = Math.max(out[0][at], Math.abs(q.v()[i]));
                out[1][at] = Math.max(out[1][at], q.v()[i + 2]);
                out[2][at] = Math.min(out[2][at], q.v()[i + 2]);
            }
        }
        return out;
    }

    /** Moves a joint that has ended up inside the body to just outside it. */
    private static void outside(double[][] bulk, double[] p, int side, double drop, double widest) {
        double wide = 0, front = 0, back = 0;
        int mid = (int) (p[1] + drop) + 16;
        for (int at = Math.max(0, mid - 1); at <= Math.min(79, mid + 1); at++) {
            wide = Math.max(wide, bulk[0][at]);
            front = Math.max(front, bulk[1][at]);
            back = Math.min(back, bulk[2][at]);
        }
        if (wide == 0 || Math.abs(p[0]) > wide + 1 || p[2] > front + 1 || p[2] < back - 1) return; // already clear
        if (p[2] > 1.5) p[2] = front + 1.3;
        else if (p[2] < -1.5) p[2] = back - 1.3;
        else p[0] = side * Math.min(wide + 1.3, widest);
    }

    /** Two elytra wings on the back: folded down when walking, spread wide when gliding. */
    private static void elytra(List<Quad> out, Shape s, double drop, double open) {
        double high = s.armHigh() + 1.5, back = 0;
        for (Quad q : s.body()) { // sit just behind whatever shape the back is at shoulder height
            for (int i = 0; i < 24; i += 6) {
                if (Math.abs(q.v()[i]) < 3 && Math.abs(q.v()[i + 1] - s.armHigh()) < 3) back = Math.min(back, q.v()[i + 2]);
            }
        }
        double angle = 0.22 + 1.15 * open, cos = Math.cos(angle), sin = Math.sin(angle), size = 1.15 + 0.35 * open;
        // outline of one wing: across from the spine, and down from the shoulder
        double[][] outline = {{0, 0}, {4.6, -0.6}, {5.8, -7}, {3.8, -14.5}, {1.6, -11}, {-0.4, -5}};
        int[][] faces = {{0, 1, 2, 5}, {5, 2, 3, 4}};
        for (int side = -1; side <= 1; side += 2) {
            for (int f = 0; f < 2; f++) {
                float[] v = new float[24];
                for (int c = 0; c < 4; c++) {
                    double u = outline[faces[f][c]][0] * size, d = outline[faces[f][c]][1] * size;
                    v[c * 6] = (float) (side * (0.8 + u * cos - d * sin));
                    v[c * 6 + 1] = (float) (high - drop + u * sin + d * cos);
                    v[c * 6 + 2] = (float) (back - 0.5 - c % 3 * 0.1);
                    v[c * 6 + 5] = -1;
                }
                int shade = f == 0 ? 0xFF9A9AB4 : 0xFF6E6E88;
                out.add(new Quad(v, new int[]{shade, shade, dim(shade, 0.8), dim(shade, 0.8)}));
            }
        }
    }

    /** The highest point of a character. */
    private static float top(Shape s) {
        float high = 0;
        for (Quad q : s.body()) {
            for (int i = 1; i < 24; i += 6) high = Math.max(high, q.v()[i]);
        }
        return high;
    }

    // ---------- building the shapes ----------

    private static int color(String hex) {
        return 0xFF000000 | Integer.parseInt(hex, 16);
    }

    // gloss, mottle, grain size, bump, ridges, freckle colour, freckle amount; in the same order as NAMES
    private static final double[][] MATERIAL = {
            {0.55, 0.14, 0.35, 0.05, 6, 0xffb070, 0.04}, {0.25, 0.16, 0.5, 0.06, 5, 0x7a5216, 0.07}, {0.4, 0.34, 0.8, 0.6, 8, 0xc8e06a, 0.06},
            {0.4, 0.16, 0.3, 0.05, 14, 0, 0}, {0.15, 0.2, 0.8, 0.3, 0, 0xb4560c, 0.12}, {0.12, 0.3, 0.75, 0.45, 0, 0, 0},
            {0.3, 0.14, 0.6, 0.05, 0, 0, 0}, {0.2, 0.24, 0.9, 0.35, 0, 0, 0}, {0.5, 0.12, 0.6, 0.15, 0, 0, 0},
            {0.35, 0.14, 1.3, 0.28, 0, 0, 0}, {0.5, 0.08, 0.5, 0, 0, 0, 0}, {0.22, 0.3, 1, 0.25, 0, 0, 0},
            {0.65, 0.1, 0.3, 0.06, 4, 0, 0}, {0.3, 0.18, 0.4, 0.1, 0, 0, 0}, {0.3, 0.07, 1.4, 0.03, 0, 0xc8a880, 0.08},
            {0.35, 0.14, 0.5, 0.25, 0, 0, 0}, {0.08, 0.34, 0.42, 0.3, 0, 0x6e3a14, 0.16}, {0.22, 0.12, 0.5, 0.12, 0, 0, 0},
            {0.18, 0.3, 0.55, 0.25, 0, 0xb8501c, 0.12}, {0.4, 0.14, 0.5, 0.18, 0, 0, 0}, {0.08, 0.34, 0.42, 0.3, 0, 0x6e3a14, 0.16},
            {0.25, 0.1, 0.5, 0.2, 12, 0, 0}, {0.14, 0.09, 0.35, 0.22, 0, 0, 0}, {0.35, 0.2, 0.5, 0.08, 0, 0x8a3018, 0.1},
            {0.08, 0.34, 0.42, 0.3, 0, 0x6e3a14, 0.16}, {0.08, 0.34, 0.42, 0.3, 0, 0x6e3a14, 0.16}, {0.35, 0.12, 1.6, 0.2, 0, 0, 0},
            {0.65, 0.05, 0.25, 0, 0, 0, 0}, {0.65, 0.05, 0.25, 0, 0, 0, 0}, {0.5, 0.08, 0.5, 0, 0, 0, 0},
            {0.18, 0.12, 0.6, 0.35, 0, 0x5a3a20, 0.06}, {0.14, 0.09, 0.35, 0.22, 0, 0, 0}, {0.6, 0.06, 0.4, 0, 0, 0, 0},
            {0.22, 0.14, 0.6, 0.1, 0, 0, 0}, {0.18, 0.2, 0.7, 0.15, 10, 0, 0}, {0.06, 0.3, 0.45, 0.6, 0, 0x6a4420, 0.12},
            {0.35, 0.12, 0.8, 0.08, 0, 0, 0}, {0.04, 0.34, 0.5, 0.75, 0, 0x4a3a30, 0.14}, {0.06, 0.06, 0.25, 0.5, 0, 0, 0},
            {0.2, 0.2, 0.4, 0.15, 0, 0, 0}, {0.1, 0.2, 0.45, 0.35, 0, 0xb89c50, 0.16}, {0.65, 0.05, 0.25, 0, 0, 0, 0},
            {0.2, 0.08, 0.25, 0.12, 0, 0, 0}, {0.75, 0.12, 0.3, 0.2, 0, 0, 0}, {0.4, 0.08, 0.5, 0, 0, 0, 0},
            {0.02, 0.1, 2.2, 0.06, 0, 0, 0}, {0.03, 0.22, 1.5, 0.1, 0, 0, 0}, {0.55, 0.16, 0.5, 0.05, 16, 0, 0},
            {0.04, 0.34, 0.5, 0.75, 0, 0x4a3a30, 0.14}, {0.85, 0.05, 0.3, 0, 0, 0, 0},
            {0.35, 0.06, 0.4, 0, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.08, 0.12, 1.1, 0.08, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.35, 0.06, 0.4, 0, 0, 0, 0},
            {0.35, 0.06, 0.4, 0, 0, 0, 0},
            {0.35, 0.06, 0.4, 0, 0, 0, 0},
            {0.04, 0.2, 1.8, 0.3, 0, 0, 0},
            {0.04, 0.2, 1.8, 0.3, 0, 0, 0},
            {0.04, 0.2, 1.8, 0.3, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.35, 0.06, 0.4, 0, 0, 0, 0},
            {0.08, 0.12, 1.1, 0.08, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.35, 0.06, 0.4, 0, 0, 0, 0},
            {0.35, 0.06, 0.4, 0, 0, 0, 0},
            {0.35, 0.06, 0.4, 0, 0, 0, 0},
            {0.04, 0.2, 1.8, 0.3, 0, 0, 0},
            {0.35, 0.06, 0.4, 0, 0, 0, 0},
            {0.04, 0.2, 1.8, 0.3, 0, 0, 0},
            {0.12, 0.12, 1.1, 0.08, 0, 0, 0},
            {0.18, 0.14, 0.6, 0.1, 0, 5913120, 0.1},
            {0.12, 0.12, 1.1, 0.08, 0, 0, 0},
            {0.12, 0.12, 1.1, 0.08, 0, 0, 0},
            {0.08, 0.34, 0.42, 0.3, 0, 7223828, 0.14},
            {0.08, 0.34, 0.42, 0.3, 0, 7223828, 0.14},
            {0.5, 0.08, 0.5, 0, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.08, 0.34, 0.42, 0.3, 0, 7223828, 0.14},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.5, 0.08, 0.5, 0, 0, 0, 0},
            {0.18, 0.14, 0.6, 0.1, 0, 5913120, 0.1},
            {0.04, 0.2, 1.8, 0.3, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.5, 0.08, 0.5, 0, 0, 0, 0},
            {0.04, 0.2, 1.8, 0.3, 0, 0, 0},
            {0.5, 0.08, 0.5, 0, 0, 0, 0},
            {0.12, 0.12, 1.1, 0.08, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.9, 0.1, 0.25, 0, 0, 0, 0},
            {0.12, 0.12, 1.1, 0.08, 0, 0, 0},
            {0.04, 0.2, 1.8, 0.3, 0, 0, 0},
            {0.04, 0.2, 1.8, 0.3, 0, 0, 0},
            {0.04, 0.2, 1.8, 0.3, 0, 0, 0},
            {0.04, 0.2, 1.8, 0.3, 0, 0, 0},
            {0.22, 0.06, 0.5, 0, 0, 0, 0},
            {0.12, 0.12, 1.1, 0.08, 0, 0, 0},
            {0.12, 0.12, 1.1, 0.08, 0, 0, 0},
            {0.04, 0.2, 1.8, 0.3, 0, 0, 0},
            {0.04, 0.2, 1.8, 0.3, 0, 0, 0},
            {0.22, 0.06, 0.5, 0, 0, 0, 0},
            {0.22, 0.06, 0.5, 0, 0, 0, 0},
            {0.04, 0.2, 1.8, 0.3, 0, 0, 0},
            {0.22, 0.06, 0.5, 0, 0, 0, 0},
            {0.05, 0.34, 0.5, 0.7, 0, 4864560, 0.14},
            {0.04, 0.2, 1.8, 0.3, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.5, 0.08, 0.5, 0, 0, 0, 0},
            {0.5, 0.08, 0.5, 0, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.04, 0.2, 1.8, 0.3, 0, 0, 0},
            {0.04, 0.2, 1.8, 0.3, 0, 0, 0},
            {0.04, 0.2, 1.8, 0.3, 0, 0, 0},
            {0.04, 0.2, 1.8, 0.3, 0, 0, 0},
            {0.12, 0.12, 1.1, 0.08, 0, 0, 0},
            {0.04, 0.2, 1.8, 0.3, 0, 0, 0},
            {0.04, 0.2, 1.8, 0.3, 0, 0, 0},
            {0.04, 0.2, 1.8, 0.3, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.22, 0.06, 0.5, 0, 0, 0, 0},
            {0.35, 0.14, 1.3, 0.28, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.35, 0.14, 1.3, 0.28, 0, 0, 0},
            {0.35, 0.14, 1.3, 0.28, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.22, 0.06, 0.5, 0, 0, 0, 0},
            {0.04, 0.2, 1.8, 0.3, 0, 0, 0},
            {0.15, 0.3, 0.4, 0.15, 18, 5911576, 0.06},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.12, 0.12, 1.1, 0.08, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.9, 0.1, 0.25, 0, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.9, 0.1, 0.25, 0, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.5, 0.08, 0.5, 0, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.9, 0.1, 0.25, 0, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.18, 0.14, 0.6, 0.1, 0, 5913120, 0.1},
            {0.35, 0.14, 1.3, 0.28, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.12, 0.12, 1.1, 0.08, 0, 0, 0},
            {0.15, 0.3, 0.4, 0.15, 18, 5911576, 0.06},
            {0.9, 0.1, 0.25, 0, 0, 0, 0},
            {0.9, 0.1, 0.25, 0, 0, 0, 0},
            {0.9, 0.1, 0.25, 0, 0, 0, 0},
            {0.9, 0.1, 0.25, 0, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.12, 0.12, 1.1, 0.08, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.9, 0.1, 0.25, 0, 0, 0, 0},
            {0.12, 0.12, 1.1, 0.08, 0, 0, 0},
            {0.04, 0.2, 1.8, 0.3, 0, 0, 0},
            {0.12, 0.12, 1.1, 0.08, 0, 0, 0},
            {0.15, 0.3, 0.4, 0.15, 18, 5911576, 0.06},
            {0.04, 0.2, 1.8, 0.3, 0, 0, 0},
            {0.08, 0.34, 0.42, 0.3, 0, 7223828, 0.14},
            {0.12, 0.12, 1.1, 0.08, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.05, 0.34, 0.5, 0.7, 0, 4864560, 0.14},
            {0.5, 0.08, 0.5, 0, 0, 0, 0},
            {0.5, 0.08, 0.5, 0, 0, 0, 0},
            {0.9, 0.1, 0.25, 0, 0, 0, 0},
            {0.9, 0.1, 0.25, 0, 0, 0, 0},
            {0.8, 0.05, 0.3, 0, 0, 0, 0},
            {0.22, 0.06, 0.5, 0, 0, 0, 0},
            {0.22, 0.06, 0.5, 0, 0, 0, 0},
            {0.22, 0.06, 0.5, 0, 0, 0, 0},
            {0.22, 0.06, 0.5, 0, 0, 0, 0},
            {0.22, 0.06, 0.5, 0, 0, 0, 0},
            {0.22, 0.06, 0.5, 0, 0, 0, 0},
            {0.22, 0.06, 0.5, 0, 0, 0, 0},
            {0.22, 0.06, 0.5, 0, 0, 0, 0},
            {0.22, 0.06, 0.5, 0, 0, 0, 0},
            {0.22, 0.06, 0.5, 0, 0, 0, 0},
            {0.22, 0.06, 0.5, 0, 0, 0, 0},
            {0.22, 0.06, 0.5, 0, 0, 0, 0},
            {0.22, 0.06, 0.5, 0, 0, 0, 0},
            {0.22, 0.06, 0.5, 0, 0, 0, 0},
            {0.22, 0.06, 0.5, 0, 0, 0, 0},
            {0.22, 0.06, 0.5, 0, 0, 0, 0},
            {0.22, 0.06, 0.5, 0, 0, 0, 0},
            {0.22, 0.06, 0.5, 0, 0, 0, 0},
            {0.22, 0.06, 0.5, 0, 0, 0, 0},
            {0.22, 0.06, 0.5, 0, 0, 0, 0},
            {0.12, 0.12, 1.1, 0.08, 0, 0, 0},
            {0.22, 0.06, 0.5, 0, 0, 0, 0},
            {0.22, 0.06, 0.5, 0, 0, 0, 0},
            {0.22, 0.06, 0.5, 0, 0, 0, 0},
            {0.04, 0.2, 1.8, 0.3, 0, 0, 0},
            {0.22, 0.06, 0.5, 0, 0, 0, 0},
            {0.04, 0.2, 1.8, 0.3, 0, 0, 0},
            {0.15, 0.3, 0.4, 0.15, 18, 5911576, 0.06}};

    private static double[] at(double[] p, double radius) {
        return new double[]{p[0], p[1], p[2], radius};
    }

    private static double[] between(double[] a, double[] b, double f, double radius) {
        return new double[]{a[0] + (b[0] - a[0]) * f, a[1] + (b[1] - a[1]) * f, a[2] + (b[2] - a[2]) * f, radius};
    }

    private static int dim(int color, double light) {
        int r = (int) ((color >> 16 & 255) * light), gr = (int) ((color >> 8 & 255) * light);
        return 0xFF000000 | r << 16 | gr << 8 | (int) ((color & 255) * light);
    }

    /** A gloved hand: a palm, four jointed fingers and a thumb, hanging from the wrist. */
    private static void hand(List<Quad> o, int skin, double x, double y, double z, int side) {
        ellipsoid(o, skin, x, y - 0.75, z, 1.45, 1.55, 1.05, 8, 14);
        double[][] fingers = {{-1.05, 1.35}, {-0.35, 1.7}, {0.35, 1.65}, {1.05, 1.25}};
        for (double[] f : fingers) {
            double bx = x + side * f[0] * 0.95;
            tube(o, skin, 6, new double[][]{{bx, y - 1.4, z, 0.44}, {bx + side * f[0] * 0.18, y - 1.7 - f[1] * 0.55,
                    z + 0.2, 0.4}, {bx + side * f[0] * 0.26, y - 1.7 - f[1], z + 0.65, 0.34}});
        }
        tube(o, skin, 8, new double[][]{{x - side * 1.0, y - 0.35, z + 0.35, 0.6},
                {x - side * 2.05, y - 1.05, z + 0.85, 0.48}, {x - side * 2.25, y - 1.9, z + 1.1, 0.36}});
    }

    private static double hash(int x, int y, int z) {
        int h = x * 374761393 + y * 668265263 + z * 1440662683;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 0xffff) / 65535.0;
    }

    private static double noise(double x, double y, double z) {
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y), iz = (int) Math.floor(z);
        double fx = x - ix, fy = y - iy, fz = z - iz;
        fx = fx * fx * (3 - 2 * fx);
        fy = fy * fy * (3 - 2 * fy);
        fz = fz * fz * (3 - 2 * fz);
        double a = mixed(mixed(hash(ix, iy, iz), hash(ix + 1, iy, iz), fx),
                mixed(hash(ix, iy + 1, iz), hash(ix + 1, iy + 1, iz), fx), fy);
        double b = mixed(mixed(hash(ix, iy, iz + 1), hash(ix + 1, iy, iz + 1), fx),
                mixed(hash(ix, iy + 1, iz + 1), hash(ix + 1, iy + 1, iz + 1), fx), fy);
        return mixed(a, b, fz);
    }

    private static double mixed(double a, double b, double f) {
        return a + (b - a) * f;
    }

    /** One piece of a body as written in DATA: its kind, colour and numbers. */
    private record Part(char kind, int color, double[] n) {
        boolean inside(double x, double y, double z) {
            if (kind == 'E') {
                double a = (x - n[0]) / n[3], b = (y - n[1]) / n[4], c = (z - n[2]) / n[5];
                return a * a + b * b + c * c < 1;
            }
            if (kind == 'B') return Math.abs(x - n[0]) < n[3] && Math.abs(y - n[1]) < n[4] && Math.abs(z - n[2]) < n[5];
            if (kind != 'L') return false;
            for (int i = 3; i + 3 < n.length; i += 2) {
                double y0 = n[i], r0 = n[i + 1], y1 = n[i + 2], r1 = n[i + 3];
                if (y0 == y1 || y < Math.min(y0, y1) || y > Math.max(y0, y1)) continue;
                double r = r0 + (r1 - r0) * (y - y0) / (y1 - y0), dx = x - n[0], dz = (z - n[1]) / n[2];
                return dx * dx + dz * dz < r * r;
            }
            return false;
        }
    }

    /**
     * Gives every corner of the body its own colour: the grain of the skin, bumps and ridges, freckles, shade
     * where pieces meet and toward the feet, and a shine from above.
     */
    private static void finish(List<Quad> o, int[] owner, List<Part> parts, int who) {
        double[] m = MATERIAL[who]; // gloss, mottle, grain size, bump, ridges, freckle colour, freckle amount
        double gloss = m[0], mottle = m[1], grain = m[2], bump = m[3], amount = m[6];
        int ridges = (int) m[4], freckle = (int) m[5];
        double lowest = 99, highest = -99;
        for (Quad q : o) {
            for (int i = 1; i < 24; i += 6) {
                lowest = Math.min(lowest, q.v()[i]);
                highest = Math.max(highest, q.v()[i]);
            }
        }
        double len = Math.sqrt(0.4 * 0.4 + 0.6 * 0.6 + 0.7 * 0.7);
        for (int k = 0; k < o.size(); k++) {
            Quad q = o.get(k);
            int part = owner[k];
            int base = q.color()[0];
            for (int c = 0; c < 4; c++) {
                int i = c * 6;
                float[] v = q.v();
                double x = v[i], y = v[i + 1], z = v[i + 2], nx = v[i + 3], ny = v[i + 4], nz = v[i + 5];
                double a = noise(x * grain + 11, y * grain + 5, z * grain + 3);
                double b = noise(x * grain * 2.7, y * grain * 2.7 + 9, z * grain * 2.7);
                double tone = a * 0.65 + b * 0.35 - 0.5, push = bump * (b - 0.5) * 1.4, ridge = 0;
                if (ridges > 0) {
                    ridge = Math.cos(Math.atan2(x, z) * ridges);
                    push += 0.22 * ridge;
                }
                double light = 1 + mottle * tone * 2.2 + 0.05 * ridge;
                double r = (base >> 16 & 255) / 255.0 * light, gr = (base >> 8 & 255) / 255.0 * light,
                        bl = (base & 255) / 255.0 * light;
                if (amount > 0 && noise(x * 1.9 + 40, y * 1.9, z * 1.9 + 17) > 1 - amount * 2.2) {
                    r = r * 0.25 + (freckle >> 16 & 255) / 255.0 * 0.75;
                    gr = gr * 0.25 + (freckle >> 8 & 255) / 255.0 * 0.75;
                    bl = bl * 0.25 + (freckle & 255) / 255.0 * 0.75;
                }
                double shade = 0.74 + 0.32 * (y - lowest) / Math.max(1, highest - lowest);
                for (int j = 0; j < parts.size(); j++) {
                    if (j != part && parts.get(j).inside(x + nx * 1.1, y + ny * 1.1, z + nz * 1.1)) {
                        shade *= 0.68;
                        break;
                    }
                }
                if (who == 7) { // the pineapple's criss-cross skin
                    double turn = Math.atan2(x, z) * 7, u = Math.abs(Math.sin(turn + y * 1.25)),
                            w = Math.abs(Math.sin(turn - y * 1.25));
                    if ((base & 0xFFFFFF) == 0xF0BC30 && Math.min(u, w) < 0.24) shade *= 0.62;
                }
                if (who == 1 && (base & 0xFFFFFF) == 0xF6D23A && (y > 28.6 || x < -4.4)) { // the banana's ripe ends
                    r = r * 0.45 + 106 / 255.0 * 0.55;
                    gr = gr * 0.45 + 68 / 255.0 * 0.55;
                    bl = bl * 0.45 + 22 / 255.0 * 0.55;
                }
                r *= shade;
                gr *= shade;
                bl *= shade * (1 + 0.08 * Math.max(0, -ny));
                double shine = Math.pow(Math.max(0, (-nx * 0.4 + ny * 0.6 + nz * 0.7) / len), 18) * gloss;
                q.color()[c] = 0xFF000000 | channel(r + (1 - r) * shine) << 16 | channel(gr + (1 - gr) * shine) << 8
                        | channel(bl + (1 - bl) * shine);
                v[i] = (float) (x + nx * push);
                v[i + 1] = (float) (y + ny * push);
                v[i + 2] = (float) (z + nz * push);
            }
        }
    }

    private static int channel(double v) {
        return (int) (Math.max(0, Math.min(1, v)) * 255);
    }

    private static Shape shape(int who) {
        if (SHAPES[who] != null) return SHAPES[who];
        String[] data = DATA[who].split(";");
        String[] h = data[0].split(" ");
        List<Part> parts = new ArrayList<>();
        List<Quad> o = new ArrayList<>();
        List<Integer> owners = new ArrayList<>();
        for (int i = 1; i < data.length; i++) {
            String[] w = data[i].split(" ");
            double[] n = new double[w.length - 2];
            for (int k = 0; k < n.length; k++) n[k] = Double.parseDouble(w[k + 2]);
            int c = color(w[1]);
            parts.add(new Part(w[0].charAt(0), c, n));
            switch (w[0]) {
                case "E" -> {
                    double big = Math.max(n[3], Math.max(n[4], n[5]));
                    ellipsoid(o, c, n[0], n[1], n[2], n[3], n[4], n[5], big > 6 ? 18 : big > 3 ? 12 : 8,
                            big > 6 ? 28 : big > 3 ? 18 : 12);
                }
                case "B" -> fineBox(o, c, n);
                case "L" -> lathe(o, c, fine(n));
                case "T" -> {
                    List<double[]> points = new ArrayList<>();
                    for (int k = 0; k < n.length / 4; k++) {
                        double[] next = Arrays.copyOfRange(n, k * 4, k * 4 + 4);
                        if (k > 0) {
                            double[] from = points.get(points.size() - 1);
                            int steps = (int) Math.ceil(Math.sqrt(Math.pow(next[0] - from[0], 2)
                                    + Math.pow(next[1] - from[1], 2) + Math.pow(next[2] - from[2], 2)) / 1.6);
                            for (int m = 1; m < steps; m++) {
                                double[] mid = between(from, next, m / (double) steps,
                                        mixed(from[3], next[3], m / (double) steps));
                                points.add(mid);
                            }
                        }
                        points.add(next);
                    }
                    tube(o, c, 12, points.toArray(new double[0][]));
                }
                default -> extrude(o, c, n);
            }
            while (owners.size() < o.size()) owners.add(i - 1);
        }
        int[] owner = new int[owners.size()];
        for (int i = 0; i < owner.length; i++) owner[i] = owners.get(i);
        finish(o, owner, parts, who);
        int limb = color(h[1]);
        face(o, h[6], Double.parseDouble(h[7]), Double.parseDouble(h[8]), Double.parseDouble(h[9]),
                Double.parseDouble(h[10]), limb);
        return SHAPES[who] = new Shape(o, parts.get(0).color(), limb, color(h[2]), Double.parseDouble(h[3]),
                Double.parseDouble(h[4]), Double.parseDouble(h[5]), Double.parseDouble(h[7]));
    }

    /** A box cut into small squares, so colour can change across it. */
    private static void fineBox(List<Quad> o, int color, double[] n) {
        double[] mid = {n[0], n[1], n[2]}, half = {n[3], n[4], n[5]};
        for (int axis = 0; axis < 3; axis++) {
            for (int s = -1; s <= 1; s += 2) {
                int u = (axis + 1) % 3, w = (axis + 2) % 3;
                int across = Math.max(1, (int) (2 * half[u] / 1.8)), down = Math.max(1, (int) (2 * half[w] / 1.8));
                double[] normal = new double[3];
                normal[axis] = s;
                for (int i = 0; i < across; i++) {
                    for (int j = 0; j < down; j++) {
                        double[][] p = new double[4][];
                        int[][] round = {{0, 0}, {1, 0}, {1, 1}, {0, 1}};
                        for (int k = 0; k < 4; k++) {
                            p[k] = mid.clone();
                            p[k][axis] += s * half[axis];
                            p[k][u] += -half[u] + 2 * half[u] * (i + round[k][0]) / across;
                            p[k][w] += -half[w] + 2 * half[w] * (j + round[k][1]) / down;
                        }
                        quad(o, color, p, new double[][]{normal, normal, normal, normal});
                    }
                }
            }
        }
    }

    /** The same turned shape with its long sides cut into short steps. */
    private static double[] fine(double[] n) {
        List<Double> out = new ArrayList<>(List.of(n[0], n[1], n[2], n[3], n[4]));
        for (int i = 3; i + 3 < n.length; i += 2) {
            double y0 = n[i], r0 = n[i + 1], y1 = n[i + 2], r1 = n[i + 3];
            int steps = Math.max(1, (int) Math.ceil(Math.hypot(y1 - y0, r1 - r0) / 1.6));
            for (int k = 1; k <= steps; k++) {
                out.add(y0 + (y1 - y0) * k / steps);
                out.add(r0 + (r1 - r0) * k / steps);
            }
        }
        return out.stream().mapToDouble(Double::doubleValue).toArray();
    }

    private static void lips(List<Quad> o, int color, double radius, double[][] points) {
        double[][] p = new double[points.length][];
        for (int i = 0; i < p.length; i++) p[i] = at(points[i], radius);
        tube(o, color, 8, p);
    }

    /** Eyes with lids and lashes, brows, cheeks, a nose, lips and teeth. */
    private static void face(List<Quad> o, String kind, double y, double z, double gap, double s, int lid) {
        double my = y - s - 2.2;
        int dark = color("2a1c18"), white = color("ffffff");
        if (kind.equals("none")) return; // its face is built from pieces
        if (kind.equals("cute")) {
            for (int side = -1; side <= 1; side += 2) {
                double x = side * gap;
                ellipsoid(o, color("140c10"), x, y, z + 0.2, s * 0.72, s * 0.9, s * 0.45, 9, 16);
                ellipsoid(o, white, x - s * 0.22, y + s * 0.35, z + s * 0.5 + 0.2, s * 0.26, s * 0.28, 0.15, 5, 10);
                ellipsoid(o, white, x + s * 0.2, y - s * 0.35, z + s * 0.48 + 0.2, s * 0.12, s * 0.12, 0.1, 4, 8);
                ellipsoid(o, color("ff8ca0"), x + side * s * 0.9, y - s * 1.1, z - 0.1, s * 0.5, s * 0.28, 0.4, 5, 10);
            }
            lips(o, color("5a1c28"), 0.28, new double[][]{{-1.2, y - s * 0.95, z + 0.4}, {-0.4, y - s * 1.3, z + 0.65},
                    {0.4, y - s * 1.3, z + 0.65}, {1.2, y - s * 0.95, z + 0.4}});
            return;
        }
        for (int side = -1; side <= 1; side += 2) {
            double x = side * gap;
            if (kind.equals("shades")) {
                ellipsoid(o, color("101016"), x, y, z + 0.75, s * 1.2, s * 0.85, 0.65, 8, 16);
                ellipsoid(o, color("2c3c66"), x, y + 0.1, z + 1.15, s * 0.98, s * 0.64, 0.36, 7, 14);
                ellipsoid(o, color("a8c8ff"), x - s * 0.45, y + s * 0.32, z + 1.5, s * 0.34, s * 0.1, 0.1, 4, 8);
                ellipsoid(o, white, x - s * 0.62, y + s * 0.1, z + 1.5, s * 0.1, s * 0.08, 0.08, 4, 6);
                tube(o, color("101016"), 6, new double[][]{{x + side * s * 1.1, y + 0.2, z + 0.8, 0.24},
                        {x + side * (s * 1.4 + 1), y + 0.1, z - 1.6, 0.2}});
                tube(o, dark, 6, new double[][]{{x - side * s * 0.9, y + s * 1.15, z + 0.9, 0.28},
                        {x, y + s * 1.4, z + 1.15, 0.42}, {x + side * s, y + s * 1.2, z + 0.8, 0.22}});
                continue;
            }
            double r = s * (kind.equals("crazy") ? side > 0 ? 1.15 : 0.84 : 1), ix = x - side * 0.25;
            String[] iris = switch (kind) {
                case "crazy" -> new String[]{"245c30", "58b060"};
                case "angry" -> new String[]{"5a1c10", "b04c28"};
                case "sleepy" -> new String[]{"3c2414", "8c6038"};
                default -> new String[]{"1e4c80", "4a90d0"};
            };
            ellipsoid(o, color("3a2824"), x, y, z - 0.18, r * 1.08, r * 1.14, r * 0.62, 9, 16); // the socket
            ellipsoid(o, color("f4f2ee"), x, y, z, r * 0.95, r * 1.04, r * 0.75, 10, 18);
            ellipsoid(o, color(iris[0]), ix, y - 0.12, z + r * 0.66, r * 0.58, r * 0.58, r * 0.2, 6, 14);
            ellipsoid(o, color(iris[1]), ix, y - 0.2, z + r * 0.76, r * 0.43, r * 0.41, r * 0.15, 6, 12);
            ellipsoid(o, color("0a070a"), ix, y - 0.12, z + r * 0.87, r * 0.25, r * 0.27, r * 0.1, 5, 10);
            ellipsoid(o, white, ix - r * 0.2, y + r * 0.18, z + r * 0.97, r * 0.14, r * 0.14, r * 0.07, 4, 8);
            ellipsoid(o, white, ix + r * 0.16, y - r * 0.24, z + r * 0.95, r * 0.06, r * 0.06, r * 0.04, 3, 6);
            double drop = switch (kind) {
                case "angry" -> 0.5;
                case "sleepy" -> 0.2;
                case "crazy" -> 1.0;
                default -> 0.86;
            };
            boolean angry = kind.equals("angry");
            arc(o, lid, x, y + r * drop * 0.55, z, r, side, angry, r * 0.5, r * 0.24, r * 0.86); // top eyelid
            arc(o, dark, x, y + r * drop * 0.55 - r * 0.15, z, r, side, angry, r * 0.48, r * 0.08, r * 0.97); // lashes
            arc(o, lid, x, y - r * 0.82, z, r, side, angry, -r * 0.2, r * 0.15, r * 0.62);
            double by = switch (kind) {
                case "angry" -> 1.15;
                case "sleepy" -> 1.32;
                case "crazy" -> side > 0 ? 1.62 : 1.35;
                default -> 1.5;
            };
            double inner = angry ? -0.55 : kind.equals("sleepy") ? 0.2 : kind.equals("crazy") ? 0.25 * side : 0;
            tube(o, dark, 6, new double[][]{{x - side * r * 0.85, y + r * (by + inner), z + r * 0.5, r * 0.14},
                    {x, y + r * (by + 0.22 + inner * 0.4), z + r * 0.66, r * 0.24},
                    {x + side * r * 0.95, y + r * by, z + r * 0.3, r * 0.1}});
            ellipsoid(o, color("e8707e"), x + side * r * 1.05, y - r * 1.25, z - 0.25, r * 0.5, r * 0.3, 0.42, 6, 10);
        }
        ellipsoid(o, lid, 0, y - s * 0.9, z + 0.55, s * 0.36, s * 0.31, s * 0.5, 7, 12); // nose
        ellipsoid(o, white, -s * 0.1, y - s * 0.8, z + 0.55 + s * 0.44, s * 0.08, s * 0.07, 0.08, 3, 6);
        int lip = color("7c2430"), mouth = color("2c0a10");
        if (kind.equals("shades")) {
            lips(o, lip, 0.34, new double[][]{{-2.1, my + 0.1, z + 0.35}, {-1, my - 0.45, z + 0.75},
                    {0.4, my - 0.5, z + 0.85}, {1.6, my, z + 0.75}, {2.4, my + 0.8, z + 0.35}});
            lips(o, color("b85060"), 0.2, new double[][]{{-1, my - 0.95, z + 0.55}, {0.4, my - 1.05, z + 0.65},
                    {1.4, my - 0.6, z + 0.5}});
        } else if (kind.equals("sleepy")) {
            ellipsoid(o, lip, 0, my, z + 0.25, 1.25, 1.4, 0.55, 7, 14);
            ellipsoid(o, mouth, 0, my, z + 0.55, 0.85, 1.0, 0.35, 6, 12);
            ellipsoid(o, color("d86070"), 0, my - 0.55, z + 0.7, 0.6, 0.38, 0.22, 4, 8);
        } else {
            boolean angry = kind.equals("angry");
            double w = 2.7, top = my + 0.75, low = my - (angry ? 1.05 : 1.35);
            ellipsoid(o, mouth, 0, my - 0.1, z + 0.1, w, angry ? 1.15 : 1.4, 0.62, 9, 18);
            if (kind.equals("crazy")) {
                ellipsoid(o, color("e06478"), 0.8, my - 1.35, z + 0.75, 1.15, 1.55, 0.45, 7, 12);
                tube(o, color("b03c54"), 5, new double[][]{{0.8, my - 0.7, z + 1.15, 0.13}, {0.85, my - 2.2, z + 1.1, 0.08}});
            } else {
                ellipsoid(o, color("d85868"), 0, my - 0.75, z + 0.5, 1.45, 0.55, 0.28, 5, 10);
            }
            for (int i = -2; i <= 2; i++) { // teeth, one by one
                double tx = i * 0.82;
                ellipsoid(o, color("f8f4e8"), tx, top - 0.12 - 0.05 * i * i, z + 0.72 - 0.05 * i * i, 0.39, 0.46, 0.2, 4, 8);
                if (angry) {
                    ellipsoid(o, color("f0ead8"), tx, low + 0.4 + 0.04 * i * i, z + 0.72 - 0.05 * i * i, 0.39, 0.42, 0.2, 4, 8);
                }
            }
            double bend = angry ? -0.55 : 0.35;
            lips(o, lip, 0.28, new double[][]{{-w, my + bend * 1.4, z + 0.35}, {-w * 0.55, top, z + 0.78},
                    {0, top + 0.12, z + 0.9}, {w * 0.55, top, z + 0.78}, {w, my + bend * 1.4, z + 0.35}});
            lips(o, lip, 0.33, new double[][]{{-w, my + bend * 1.4, z + 0.35}, {-w * 0.55, low + 0.2, z + 0.74},
                    {0, low - 0.05, z + 0.86}, {w * 0.55, low + 0.2, z + 0.74}, {w, my + bend * 1.4, z + 0.35}});
        }
    }

    /** A curved line over or under an eye. */
    private static void arc(List<Quad> o, int color, double x, double yy, double z, double r, int side,
                            boolean slant, double lift, double radius, double forward) {
        double[][] p = new double[7][];
        for (int i = 0; i < 7; i++) {
            double t = -1 + i / 3.0, tilt = slant ? -side * t * 0.34 * r : 0;
            p[i] = new double[]{x + t * r * 0.98, yy + lift * (1 - t * t) + tilt, z + forward * (1 - 0.55 * t * t),
                    radius * (1 - 0.45 * Math.abs(t))};
        }
        tube(o, color, 6, p);
    }

    private static double[] unit(double x, double y, double z) {
        double len = Math.sqrt(x * x + y * y + z * z);
        return len > 1e-9 ? new double[]{x / len, y / len, z / len} : new double[]{0, 1, 0};
    }

    /** Four points {x, y, z} and the four ways they face. */
    private static void quad(List<Quad> o, int color, double[][] p, double[][] n) {
        float[] v = new float[24];
        for (int i = 0; i < 4; i++) {
            for (int k = 0; k < 3; k++) {
                v[i * 6 + k] = (float) p[i][k];
                v[i * 6 + 3 + k] = (float) n[i][k];
            }
        }
        o.add(new Quad(v, new int[]{color, color, color, color}));
    }

    private static void ellipsoid(List<Quad> o, int color, double x, double y, double z, double rx, double ry,
                                  double rz, int stacks, int slices) {
        for (int i = 0; i < stacks; i++) {
            for (int j = 0; j < slices; j++) {
                int[][] at = {{i, j}, {i, j + 1}, {i + 1, j + 1}, {i + 1, j}};
                double[][] p = new double[4][], n = new double[4][];
                for (int k = 0; k < 4; k++) {
                    double a = -Math.PI / 2 + Math.PI * at[k][0] / stacks, b = 2 * Math.PI * at[k][1] / slices;
                    double dx = Math.cos(a) * Math.sin(b), dy = Math.sin(a), dz = Math.cos(a) * Math.cos(b);
                    p[k] = new double[]{x + dx * rx, y + dy * ry, z + dz * rz};
                    n[k] = unit(dx / rx, dy / ry, dz / rz);
                }
                quad(o, color, p, n);
            }
        }
    }

    private static void box(List<Quad> o, int color, double x, double y, double z, double hx, double hy, double hz) {
        double[] mid = {x, y, z}, half = {hx, hy, hz};
        int[][] round = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
        for (int axis = 0; axis < 3; axis++) {
            for (int s = -1; s <= 1; s += 2) {
                int u = (axis + 1) % 3, w = (axis + 2) % 3;
                double[][] p = new double[4][], n = new double[4][];
                for (int k = 0; k < 4; k++) {
                    p[k] = mid.clone();
                    p[k][axis] += s * half[axis];
                    p[k][u] += round[k][0] * half[u];
                    p[k][w] += round[k][1] * half[w];
                    n[k] = new double[3];
                    n[k][axis] = s;
                }
                quad(o, color, p, n);
            }
        }
    }

    /** A shape turned round its middle. n: x, z, how flat front to back, then pairs of height and radius. */
    private static void lathe(List<Quad> o, int color, double[] n) {
        double x = n[0], z = n[1], flat = n[2];
        int count = (n.length - 3) / 2;
        double[][] seg = new double[count - 1][];
        for (int i = 0; i < count - 1; i++) {
            seg[i] = unit(n[5 + i * 2] - n[3 + i * 2], -(n[6 + i * 2] - n[4 + i * 2]), 0);
        }
        int slices = 28;
        for (int s = 0; s < count - 1; s++) {
            for (int j = 0; j < slices; j++) {
                int[][] at = {{s, j}, {s, j + 1}, {s + 1, j + 1}, {s + 1, j}};
                double[][] p = new double[4][], normal = new double[4][];
                for (int k = 0; k < 4; k++) {
                    int point = at[k][0], other = point == s ? s - 1 : s + 1;
                    double[] face = seg[s];
                    if (other >= 0 && other < seg.length && seg[s][0] * seg[other][0] + seg[s][1] * seg[other][1] > 0.6) {
                        face = unit(seg[s][0] + seg[other][0], seg[s][1] + seg[other][1], 0); // a gentle bend
                    }
                    double y = n[3 + point * 2], r = n[4 + point * 2], a = 2 * Math.PI * at[k][1] / slices;
                    p[k] = new double[]{x + Math.sin(a) * r, y, z + Math.cos(a) * r * flat};
                    normal[k] = unit(Math.sin(a) * face[0], face[1], Math.cos(a) * face[0] / flat);
                }
                quad(o, color, p, normal);
            }
        }
    }

    /** A bendy rounded tube through points {x, y, z, radius}. */
    private static void tube(List<Quad> o, int color, int slices, double[][] points) {
        int count = points.length;
        double[][][] ring = new double[count][slices][], out = new double[count][slices][];
        for (int i = 0; i < count; i++) {
            double[] a = points[Math.max(i - 1, 0)], b = points[Math.min(i + 1, count - 1)];
            double[] t = unit(b[0] - a[0], b[1] - a[1], b[2] - a[2]);
            boolean deep = Math.abs(t[2]) > 0.9;
            double rx = deep ? 1 : 0, rz = deep ? 0 : 1;
            double[] u = unit(t[1] * rz, t[2] * rx - t[0] * rz, -t[1] * rx);
            double[] w = {t[1] * u[2] - t[2] * u[1], t[2] * u[0] - t[0] * u[2], t[0] * u[1] - t[1] * u[0]};
            for (int j = 0; j < slices; j++) {
                double angle = 2 * Math.PI * j / slices, c = Math.cos(angle), s = Math.sin(angle);
                out[i][j] = new double[]{u[0] * c + w[0] * s, u[1] * c + w[1] * s, u[2] * c + w[2] * s};
                ring[i][j] = new double[3];
                for (int k = 0; k < 3; k++) ring[i][j][k] = points[i][k] + out[i][j][k] * points[i][3];
            }
        }
        for (int i = 0; i + 1 < count; i++) {
            for (int j = 0; j < slices; j++) {
                int m = (j + 1) % slices;
                quad(o, color, new double[][]{ring[i][j], ring[i][m], ring[i + 1][m], ring[i + 1][j]},
                        new double[][]{out[i][j], out[i][m], out[i + 1][m], out[i + 1][j]});
            }
        }
        for (int i : new int[]{0, count - 1}) { // rounded ends
            double r = points[i][3];
            if (r > 0.3) ellipsoid(o, color, points[i][0], points[i][1], points[i][2], r, r, r, 6, slices);
        }
    }

    /** A flat cut-out made thick. n: back, front, then the outline as x y pairs. */
    private static void extrude(List<Quad> o, int color, double[] n) {
        double back = n[0], front = n[1], cx = 0, cy = 0;
        int count = (n.length - 2) / 2;
        for (int i = 0; i < count; i++) {
            cx += n[2 + i * 2] / count;
            cy += n[3 + i * 2] / count;
        }
        double[] f = {0, 0, 1}, b = {0, 0, -1};
        for (int i = 0; i < count; i++) {
            int j = (i + 1) % count;
            double ax = n[2 + i * 2], ay = n[3 + i * 2], bx = n[2 + j * 2], by = n[3 + j * 2];
            quad(o, color, new double[][]{{cx, cy, front}, {ax, ay, front}, {bx, by, front}, {bx, by, front}},
                    new double[][]{f, f, f, f});
            quad(o, color, new double[][]{{cx, cy, back}, {ax, ay, back}, {bx, by, back}, {bx, by, back}},
                    new double[][]{b, b, b, b});
            double[] side = unit(by - ay, ax - bx, 0);
            if (side[0] * ((ax + bx) / 2 - cx) + side[1] * ((ay + by) / 2 - cy) < 0) side = unit(-side[0], -side[1], 0);
            quad(o, color, new double[][]{{ax, ay, back}, {bx, by, back}, {bx, by, front}, {ax, ay, front}},
                    new double[][]{side, side, side, side});
        }
    }

    /** Each character: its limb and shoe colours, arm and hip places and face, then the shapes of its body. */
    private static final String[] DATA = {
            "H e03426 d83838 9.6 18 9 happy 19 9 3 2.2;E e03426 0 18 0 10 9.4 9.4;T 3f9a3c 0 27.2 0 1.7 3.6 27.8 0 1.1 6 26.4 0 0.25;T 3f9a3c 0 27.2 0 1.7 1.8 27.8 3.12 1.1 3 26.4 5.2 0.25;T 3f9a3c 0 27.2 0 1.7 -1.8 27.8 3.12 1.1 -3 26.4 5.2 0.25;T 3f9a3c 0 27.2 0 1.7 -3.6 27.8 0 1.1 -6 26.4 0 0.25;T 3f9a3c 0 27.2 0 1.7 -1.8 27.8 -3.12 1.1 -3 26.4 -5.2 0.25;T 3f9a3c 0 27.2 0 1.7 1.8 27.8 -3.12 1.1 3 26.4 -5.2 0.25;T 5c7a2a 0 27 0 1 0.4 29.4 0 0.8 1.4 30.6 0 0.6",
            "H e0bc2c 3c6ee6 6.5 18 9 shades 21 7.4 2.4 1.9;T f6d23a -1 30.5 0 1.2 1.6 28 0 2.6 3.6 22 0 4.3 3.2 16 0 4.8 0.6 11.5 0 4 -4 9.6 0 2.2 -6 9.6 0 0.9;T 7a4a28 -1.2 30.4 0 1 -2.2 32 0 0.9",
            "H 648c30 d83838 6 19 9 crazy 22 5.8 2.6 2;L 648c30 0 0 1 8 0 9 3.6 12 5.8 19 6.2 26 5.6 29.5 3.4 30.5 0;E 4a6e24 2.18 27.21 2.09 0.7 0.7 0.7;E 4a6e24 -4.74 24.22 1.62 0.7 0.7 0.7;E 4a6e24 -3.7 25.34 2.51 0.7 0.7 0.7;E 4a6e24 -4.94 17.27 -3.23 0.7 0.7 0.7;E 4a6e24 5.38 19.57 -2.63 0.7 0.7 0.7;E 4a6e24 -5.7 16.03 0.06 0.7 0.7 0.7;E 4a6e24 -0.99 26.39 3.63 0.7 0.7 0.7;E 4a6e24 -4.92 13.58 -0.32 0.7 0.7 0.7;E 4a6e24 -4.86 22.9 2.5 0.7 0.7 0.7;E 4a6e24 5.25 14.64 -0.94 0.7 0.7 0.7;E 4a6e24 5.46 21.74 1.77 0.7 0.7 0.7;E 4a6e24 -1.78 9.97 0.58 0.7 0.7 0.7;E 4a6e24 0.46 10.72 -2.91 0.7 0.7 0.7;E 4a6e24 -0.45 9.58 -0.62 0.7 0.7 0.7;E 4a6e24 1.11 19.65 -5.88 0.7 0.7 0.7;E 4a6e24 3.19 26.57 1.72 0.7 0.7 0.7;E 4a6e24 -4.07 24.76 -2.49 0.7 0.7 0.7;E 4a6e24 3.18 12.87 3.3 0.7 0.7 0.7;E 4a6e24 -0.09 9.79 -1.46 0.7 0.7 0.7;E 4a6e24 0.32 21.54 -5.77 0.7 0.7 0.7;E 4a6e24 -5.45 20.56 -2.3 0.7 0.7 0.7;E 4a6e24 0.77 22.94 -5.4 0.7 0.7 0.7",
            "H c884b8 d83838 9.6 17 9 sleepy 18 9.4 3 2.2;L c884b8 0 0 1 8 0 9.5 5 13 9.2 18 10 23 7.6 26.5 3.6 29 1.4 30 0;T 78be46 0 29 0 0.8 -2.6 33 0 0.3;T 78be46 0 29 0 0.8 0.4 34 0 0.3;T 78be46 0 29 0 0.8 2.8 32.4 0 0.3",
            "H f28420 d83838 5.6 20 8 angry 22 5.9 2.5 2;L f28420 0 0 1 6 0 7 1.2 13 3.6 20 5.8 26 7 28 6 29 0;T 3f9a3c 0 28 0 1 -2.8 32 0 1.1 -5.6 34 0 0.3;T 3f9a3c 0 28 0 1 0 32 0 1.1 0 34 0 0.3;T 3f9a3c 0 28 0 1 2.8 32 0 1.1 5.6 34 0 0.3;E be5a14 -2 13 3.6 0.5 0.6 0.3;E be5a14 2.4 16 4.4 0.5 0.6 0.3;E be5a14 -1 10 2.4 0.5 0.6 0.3",
            "H 96c85a d83838 3.6 16 9 happy 16 3.9 2 1.6;L 96c85a 0 0 1 8 0 9 3.4 16 3.8 22 5 23 0;E 378a37 -6 24 0 4.8 4.8 4.8;E 378a37 6 24 0 4.8 4.8 4.8;E 378a37 -3 28 1 5 5 5;E 378a37 3 28 -1 5 5 5;E 378a37 0 25 -3 6 6 6;E 378a37 0 29 2 4 4 4;E 378a37 -5 27 -3 4 4 4;E 378a37 5 27 3 3.6 3.6 3.6;E 378a37 0 24 2 4 4 4",
            "H ea4250 3c6ee6 7 17 9 happy 19.5 3.1 2.6 2;X ea4250 -3 3 -11 11 11 11 0 31;X 3c963c -3.4 3.4 -12 8.6 12 8.6 11 11 -11 11;X e1f0c8 -3.5 3.5 -11.2 10.6 11.2 10.6 11 11.4 -11 11.4;E 281414 0 26.5 3 0.75 0.9 0.45;E 281414 -4 15 3 0.75 0.9 0.45;E 281414 4 15 3 0.75 0.9 0.45;E 281414 -6.5 13 3 0.75 0.9 0.45;E 281414 6.5 13 3 0.75 0.9 0.45;E 281414 0 13 3 0.75 0.9 0.45",
            "H f0bc30 d83838 7.6 17 9 shades 20 7.8 3 2.2;L f0bc30 0 0 1 8 0 9 4.5 12 7 19 7.8 24 6.6 26.5 4 27 0;E b47c18 2.05 10.71 -4.47 0.75 0.75 0.75;E b47c18 -5.65 22.5 2.65 0.75 0.75 0.75;E b47c18 -2.76 25.37 2.38 0.75 0.75 0.75;E b47c18 -3.56 25.05 -2 0.75 0.75 0.75;E b47c18 -2.54 10.16 3.51 0.75 0.75 0.75;E b47c18 -0.9 23.47 -5.54 0.75 0.75 0.75;E b47c18 0.77 10.99 5.12 0.75 0.75 0.75;E b47c18 2.52 22.82 5.5 0.75 0.75 0.75;E b47c18 -4.36 11.98 -4.01 0.75 0.75 0.75;E b47c18 4.59 18.34 5.89 0.75 0.75 0.75;E b47c18 6.74 19.86 2.65 0.75 0.75 0.75;E b47c18 -0.89 22.95 -5.9 0.75 0.75 0.75;E b47c18 -3.99 10.74 -2.94 0.75 0.75 0.75;E b47c18 -5.81 21.7 3.21 0.75 0.75 0.75;E b47c18 -5.68 18.24 4.86 0.75 0.75 0.75;E b47c18 2.38 14.58 -6.69 0.75 0.75 0.75;E b47c18 6.94 14.97 -1.91 0.75 0.75 0.75;E b47c18 -0.63 22.17 -6.38 0.75 0.75 0.75;E b47c18 -3.68 10.47 2.89 0.75 0.75 0.75;E b47c18 0.37 26.49 -0.04 0.75 0.75 0.75;E b47c18 -6.28 22.35 -0.65 0.75 0.75 0.75;E b47c18 4.34 23.62 -3.39 0.75 0.75 0.75;E b47c18 -4.57 24.59 -0.69 0.75 0.75 0.75;E b47c18 -4.79 16.48 -5.71 0.75 0.75 0.75;E b47c18 1.01 24.67 -4.42 0.75 0.75 0.75;E b47c18 6.76 13.71 0.73 0.75 0.75 0.75;E b47c18 -7.24 15.19 0.41 0.75 0.75 0.75;E b47c18 -3.05 11.58 -4.76 0.75 0.75 0.75;E b47c18 -3.44 9.61 -1.1 0.75 0.75 0.75;E b47c18 2.54 24.4 4.09 0.75 0.75 0.75;E b47c18 7.31 18.64 -1.36 0.75 0.75 0.75;E b47c18 5.97 13.49 3.09 0.75 0.75 0.75;E b47c18 -3.23 18.94 -6.66 0.75 0.75 0.75;E b47c18 5.07 16.43 -5.45 0.75 0.75 0.75;T 3f9a3c 0 26 0 1.5 0 32 4 0.9 0 35 7 0.15;T 3f9a3c 0 26 0 1.5 3.13 28.2 2.49 0.9 5.47 31.2 4.36 0.15;T 3f9a3c 0 26 0 1.5 3.9 31.25 -0.89 0.9 6.82 34.25 -1.56 0.15;T 3f9a3c 0 26 0 1.5 1.74 29.55 -3.6 0.9 3.04 32.55 -6.31 0.15;T 3f9a3c 0 26 0 1.5 -1.74 29.55 -3.6 0.9 -3.04 32.55 -6.31 0.15;T 3f9a3c 0 26 0 1.5 -3.9 31.25 -0.89 0.9 -6.82 34.25 -1.56 0.15;T 3f9a3c 0 26 0 1.5 -3.13 28.2 2.49 0.9 -5.47 31.2 4.36 0.15;T 3f9a3c 0 26 0 1.4 0 35 0 0.2",
            "H ec2c42 fa78be 9 19 9 happy 20 8.9 3 2.2;L ec2c42 0 0 1 7 0 8.4 2.4 13 6.4 19 9.4 23 9 26 6 27 0;E ffeb96 5.32 11.8 1.09 0.55 0.55 0.55;E ffeb96 -6.45 13.22 -2.45 0.55 0.55 0.55;E ffeb96 -7.86 17.16 -3.37 0.55 0.55 0.55;E ffeb96 8.53 18.54 -0.91 0.55 0.55 0.55;E ffeb96 -1.89 13.83 -7.09 0.55 0.55 0.55;E ffeb96 -5.06 23.8 -3.09 0.55 0.55 0.55;E ffeb96 8.42 16.37 0.21 0.55 0.55 0.55;E ffeb96 7.75 20.54 -2.53 0.55 0.55 0.55;E ffeb96 -5.94 16.18 5.91 0.55 0.55 0.55;E ffeb96 5.6 18.82 6.47 0.55 0.55 0.55;E ffeb96 -7.71 20.59 -2.61 0.55 0.55 0.55;E ffeb96 -7.84 19.21 3.29 0.55 0.55 0.55;E ffeb96 -3.28 10.61 0.19 0.55 0.55 0.55;E ffeb96 -0.28 25.06 4.04 0.55 0.55 0.55;E ffeb96 1.45 25.75 -1.54 0.55 0.55 0.55;E ffeb96 -6.42 21.77 4.04 0.55 0.55 0.55;E ffeb96 -2.19 10.58 2.34 0.55 0.55 0.55;E ffeb96 -8.14 20.1 1.6 0.55 0.55 0.55;E ffeb96 -7.41 18.26 -4.36 0.55 0.55 0.55;E ffeb96 2.76 11.09 -3.34 0.55 0.55 0.55;E ffeb96 2.39 21.63 -7.28 0.55 0.55 0.55;E ffeb96 -5.02 21.08 -6.15 0.55 0.55 0.55;E ffeb96 6.78 13.28 1.51 0.55 0.55 0.55;E ffeb96 -5.14 24.41 -0.11 0.55 0.55 0.55;E ffeb96 -1.32 12.35 5.94 0.55 0.55 0.55;E ffeb96 4.15 21.87 6.28 0.55 0.55 0.55;E ffeb96 2.78 13.27 -6.36 0.55 0.55 0.55;E ffeb96 -3.19 23.08 -5.82 0.55 0.55 0.55;T 3f9a3c 0 26.6 0 1.7 4.5 27.2 0 1.1 7.5 25.8 0 0.25;T 3f9a3c 0 26.6 0 1.7 2.81 27.2 3.52 1.1 4.68 25.8 5.86 0.25;T 3f9a3c 0 26.6 0 1.7 -1 27.2 4.39 1.1 -1.67 25.8 7.31 0.25;T 3f9a3c 0 26.6 0 1.7 -4.05 27.2 1.95 1.1 -6.76 25.8 3.25 0.25;T 3f9a3c 0 26.6 0 1.7 -4.05 27.2 -1.95 1.1 -6.76 25.8 -3.25 0.25;T 3f9a3c 0 26.6 0 1.7 -1 27.2 -4.39 1.1 -1.67 25.8 -7.31 0.25;T 3f9a3c 0 26.6 0 1.7 2.81 27.2 -3.52 1.1 4.68 25.8 -5.86 0.25",
            "H fce246 d83838 10 16 9 sleepy 19 8.1 3 2.2;E fce246 0 18 0 10.5 8 8.5;E fce246 -10.5 18 0 2 1.8 1.8;E fce246 10.5 18 0 2 1.8 1.8;T 3f9a3c 0 25.6 0 0.6 3 28.4 0 2 6 28.6 0 0.2",
            "H 8446b2 d83838 8.4 19 10 crazy 20 7.6 2.6 2;E 8446b2 -5 26 0 3.7 3.7 3.7;E 8446b2 0 27 -1 3.7 3.7 3.7;E 8446b2 5 26 0 3.7 3.7 3.7;E 8446b2 -6.4 21 0 3.7 3.7 3.7;E 8446b2 6.4 21 0 3.7 3.7 3.7;E 8446b2 -3 23 3 3.7 3.7 3.7;E 8446b2 3 23 3 3.7 3.7 3.7;E 8446b2 0 23 -3.6 3.7 3.7 3.7;E 8446b2 -4 17 2 3.7 3.7 3.7;E 8446b2 4 17 2 3.7 3.7 3.7;E 8446b2 0 19 4 3.7 3.7 3.7;E 8446b2 -2.6 13 1 3.7 3.7 3.7;E 8446b2 2.6 13 1 3.7 3.7 3.7;E 8446b2 0 10.6 0 3.7 3.7 3.7;E 8446b2 0 16 -3 3.7 3.7 3.7;E 8446b2 -4 21 -3 3.7 3.7 3.7;E 8446b2 4 21 -3 3.7 3.7 3.7;E 8446b2 0 19 1 5.5 6 5;T 5c7a2a 0 28 0 1 0.4 30.4 0 0.8 1.4 31.6 0 0.6",
            "H 9ab850 d83838 7.6 18 9 happy 23 5.4 2.2 1.8;L 466e2d 0 0 0.72 7 0 8.2 6 13 9.4 18 8.4 23 5.8 28 4.6 30.5 2.6 31 0;L d0e078 0 1.5 0.72 8.4 0 9.4 5 13 7.8 18 6.8 23 4.4 28 3.2 29.6 0;E 8a5428 0 13.5 6 3.8 3.8 2.6",
            "H d6241e d83838 5.6 18 10 angry 23 5.4 2.4 1.9;T d6241e 0 27 0 5 0 22 0 5.6 0.6 16 0 4.6 2 11.4 0 3 5 8.4 0 1.6 8 8.4 0 0.4;E 3f9a3c 0 29.6 0 4.4 2 4.4;T 5c7a2a 0 30 0 1 0.4 32.4 0 0.8 1.4 33.6 0 0.6",
            "H f07c1c d83838 10 18 9 crazy 19 9.2 3 2.2;E f07c1c -5 18 0 5.4 8.6 5.8;E f07c1c 5 18 0 5.4 8.6 5.8;E f07c1c -2.6 18 3 5.4 8.6 5.8;E f07c1c 2.6 18 3 5.4 8.6 5.8;E f07c1c -2.6 18 -3 5.4 8.6 5.8;E f07c1c 2.6 18 -3 5.4 8.6 5.8;E f07c1c 0 18 3.4 5.4 8.6 5.8;E f07c1c 0 18 -3.4 5.4 8.6 5.8;T 7a5a2a 0 26 0 1 0.4 28.4 0 0.8 1.4 29.6 0 0.6",
            "H e8dcc0 d83838 8.4 17 9 happy 20 8.9 3 2.2;L faeed6 0 0 1 8 0 9 5 13 8.6 18 9 23 7.6 28 4.6 31 2 31.6 0;T 221820 -6 26 5.09 0.35 -4 24.6 6.88 0.35 -2 26.4 7.75 0.35 0 24.4 8.02 0.35 2 26.4 7.75 0.35 4 24.6 6.88 0.35 6 26 5.09 0.35",
            "H f8f6ee d83838 9.6 18 9 happy 20 6.4 2.7 2;X c8862c -2.6 0.8 -7 8.4 -11 13.4 -10 18.6 -12.4 23.6 -6.6 29.6 0 28.4 5.4 31.4 11 26 10.2 20.4 12 14 6.4 8.4 0 10;X fdfbf4 -2 1.6 -6 9.4 -9.8 13.6 -8.8 18.4 -11 23.2 -6 28.4 0 27.2 5 30 9.8 25.4 9 20.2 10.8 14.2 5.8 9.4 0 11;E ffb80e 0 19 1.8 7.4 7.4 4.4;E ffd64a -2.6 22.6 5 2.6 1.9 1",
            "H e8b25c d83838 10 17 9 happy 19 4 3 2.2;X b4681e -3 2.8 -8.4 8 8.4 8 8.8 22 11 25 10.4 29 6 31.4 0 30.4 -6 31.4 -10.4 29 -11 25 -8.8 22;X f8d890 -2.6 3.4 -7 9.5 7 9.5 7.4 22.4 9.4 25.4 9 28 5.6 29.8 0 28.8 -5.6 29.8 -9 28 -9.4 25.4 -7.4 22.4;E eab052 0 15.5 3.1 5.8 4.6 0.5;B ffe04a 3.4 26 3.9 2.7 2 0.8;E ffe04a 4.9 23.4 3.6 0.8 1.9 0.6;E fff4a8 2.4 27 4.8 1 0.5 0.3",
            "H e0b020 d83838 11 16 9 happy 18 5.2 2.8 2;X ffcc2c -5 5 -11 9 11 9 11 28 -11 16;E d09614 -7 12 5 1.4 1.68 0.84;E d09614 7 12 5 1.4 1.68 0.84;E d09614 7 25 5 1.4 1.68 0.84;E d09614 -6 17 5 1.4 1.68 0.84;E d09614 1 11 5 1.4 1.68 0.84",
            "H e0a830 d83838 7 20 8 crazy 20 2.2 2.6 2;X ffc846 -2 2 0 8 11 27 -11 27;T c47c34 -11 28 0 2.4 0 29.4 0 2.6 11 28 0 2.4;E c83024 -6 25 2 2 2 0.9;E c83024 6 24.6 2 2 2 0.9;E c83024 -1 14 2 2 2 0.9;E c83024 2 26 2 2 2 0.9",
            "H c08440 d83838 10.4 18 9 happy 25.6 5.2 2.4 1.8;T d69650 6.8 19 0 4.2 6.39 21.33 0 4.2 5.21 23.37 0 4.2 3.4 24.89 0 4.2 1.18 25.7 0 4.2 -1.18 25.7 0 4.2 -3.4 24.89 0 4.2 -5.21 23.37 0 4.2 -6.39 21.33 0 4.2 -6.8 19 0 4.2 -6.39 16.67 0 4.2 -5.21 14.63 0 4.2 -3.4 13.11 0 4.2 -1.18 12.3 0 4.2 1.18 12.3 0 4.2 3.4 13.11 0 4.2 5.21 14.63 0 4.2 6.39 16.67 0 4.2 6.8 19 0 4.2;T ff70b2 6.8 19 1.2 3.9 6.39 21.33 1.2 3.9 5.21 23.37 1.2 3.9 3.4 24.89 1.2 3.9 1.18 25.7 1.2 3.9 -1.18 25.7 1.2 3.9 -3.4 24.89 1.2 3.9 -5.21 23.37 1.2 3.9 -6.39 21.33 1.2 3.9 -6.8 19 1.2 3.9 -6.39 16.67 1.2 3.9 -5.21 14.63 1.2 3.9 -3.4 13.11 1.2 3.9 -1.18 12.3 1.2 3.9 1.18 12.3 1.2 3.9 3.4 13.11 1.2 3.9 5.21 14.63 1.2 3.9 6.39 16.67 1.2 3.9 6.8 19 1.2 3.9;T ff5050 6 19 5.1 0.4 6.9 19.5 5.1 0.4;T 50c8ff 4.23 24.33 5.1 0.4 5.13 24.83 5.1 0.4;T ffffff -5.42 21.56 5.1 0.4 -4.52 22.06 5.1 0.4;T 78e678 -6.1 15.99 5.1 0.4 -5.2 16.49 5.1 0.4;T ff5050 -1.6 11.57 5.1 0.4 -0.7 12.07 5.1 0.4;T 50c8ff 3.81 14.36 5.1 0.4 4.71 14.86 5.1 0.4;T ffe63c 6.8 19.11 5.1 0.4 7.7 19.61 5.1 0.4;T ff5050 -6.2 21.8 5.1 0.4 -5.3 22.3 5.1 0.4;T 50c8ff -6.76 15.52 5.1 0.4 -5.86 16.02 5.1 0.4;T ffe63c -1.17 13.11 5.1 0.4 -0.27 13.61 5.1 0.4;T ffffff 4.4 13.82 5.1 0.4 5.3 14.32 5.1 0.4;T 78e678 7.6 19.26 5.1 0.4 8.5 19.76 5.1 0.4",
            "H b07c40 d83838 10 18 9 angry 20 4.6 2.8 2.1;E ce9654 0 19 0 10.4 10.4 4.6;E 7a4a28 -6 25 3.6 1.7 1.7 1;E 7a4a28 4 26.4 3.4 1.4 1.4 1;E 7a4a28 7.4 17 3.4 1.5 1.5 1;E 7a4a28 -7 15 3.2 1.4 1.4 1;E 7a4a28 3 11.6 3.6 1.6 1.6 1;E 7a4a28 -2 28 2.2 1 1 1",
            "H e87cac d83838 7.6 15 9 happy 21.5 8.4 2.6 1.9;L ff96c4 0 0 1 17 0 17.5 9.4 21 8.6 23 6.4 26 5.4 28 3 30 0;L 5abedc 0 0 1 8 0 8.2 5.6 18 8 18.5 0;E d8322c 0 31 0 2.4 2.4 2.4;E fff08c 3.13 18.36 -0.02 0.6 0.6 0.6;E fff08c -3.03 23.43 -7.8 0.6 0.6 0.6;E fff08c 1.65 24.59 -7.79 0.6 0.6 0.6;E fff08c 6 19.96 2.93 0.6 0.6 0.6;E fff08c -2.42 19.16 -4.81 0.6 0.6 0.6;E fff08c -7.24 25.44 -1.19 0.6 0.6 0.6;E fff08c 5.29 19.12 -0.01 0.6 0.6 0.6;E fff08c -3.09 24.6 -7.33 0.6 0.6 0.6;E fff08c -1.88 23.68 -8.11 0.6 0.6 0.6;E fff08c 5.83 23.63 5.96 0.6 0.6 0.6;E fff08c 5.08 19.91 -4.22 0.6 0.6 0.6;E fff08c -1.48 26.25 6.21 0.6 0.6 0.6;E fff08c -4.85 20.53 -5.46 0.6 0.6 0.6;E fff08c -7.62 21.15 -1.72 0.6 0.6 0.6",
            "H e8c878 3c6ee6 6.4 16 9 crazy 16 6.9 2.4 2;L f4f0e8 0 0 1 8 0 8.2 4.6 22 7.8 22.4 0;T d8322c 1.88 8.6 4.53 0.9 2.98 22 7.21 1.3;T d8322c 4.53 8.6 1.88 0.9 7.21 22 2.98 1.3;T d8322c 4.53 8.6 -1.88 0.9 7.21 22 -2.98 1.3;T d8322c 1.88 8.6 -4.53 0.9 2.98 22 -7.21 1.3;T d8322c -1.88 8.6 -4.53 0.9 -2.98 22 -7.21 1.3;T d8322c -4.53 8.6 -1.88 0.9 -7.21 22 -2.98 1.3;T d8322c -4.53 8.6 1.88 0.9 -7.21 22 2.98 1.3;T d8322c -1.88 8.6 4.53 0.9 -2.98 22 7.21 1.3;E ffeca8 -5 23 2 2.7 2.7 2.7;E ffeca8 0 23.4 4 2.7 2.7 2.7;E ffeca8 5 23 1 2.7 2.7 2.7;E ffeca8 -3 25.6 -2 2.7 2.7 2.7;E ffeca8 3 25.8 2 2.7 2.7 2.7;E ffeca8 0 24 -4 2.7 2.7 2.7;E ffeca8 -5 23 -3 2.7 2.7 2.7;E ffeca8 5 23 -3 2.7 2.7 2.7;E ffeca8 0 27.4 0 2.7 2.7 2.7",
            "H b84430 d83838 7.6 18 9 shades 22 4.9 2.2 1.8;T ce4e34 0 11 0 4.6 0 29 0 4.6;T deaa5c -4.6 11.5 -1.6 3.6 -4.8 23 -1.6 3.6;T deaa5c 4.6 11.5 -1.6 3.6 4.8 23 -1.6 3.6;E deaa5c 0 11 -1 6.6 3.4 5;T f8d438 -2 30 4 0.5 1.6 27.6 4.6 0.6 -2 26 4.9 0.6;T f8d438 -2 17 4.9 0.6 2 15 4.9 0.6 -2 13 4.9 0.6",
            "H c88438 d83838 9.8 15 9 sleepy 21 9 2.6 1.9;L da9442 0 0 1 9 0 9.4 8.6 12.4 9.4 13 0;L 6c4124 0 0 1 13 0 13.2 10.2 15.6 10.2 16 0;X f8d438 -8 8 -9 16 9 16 9 16.8 -9 16.8;E 60be42 8.6 17.2 0 2.6 1 2.6;E 60be42 7.45 17.2 4.3 2.6 1 2.6;E 60be42 4.3 17.2 7.45 2.6 1 2.6;E 60be42 0 17.2 8.6 2.6 1 2.6;E 60be42 -4.3 17.2 7.45 2.6 1 2.6;E 60be42 -7.45 17.2 4.3 2.6 1 2.6;E 60be42 -8.6 17.2 0 2.6 1 2.6;E 60be42 -7.45 17.2 -4.3 2.6 1 2.6;E 60be42 -4.3 17.2 -7.45 2.6 1 2.6;E 60be42 -0 17.2 -8.6 2.6 1 2.6;E 60be42 4.3 17.2 -7.45 2.6 1 2.6;E 60be42 7.45 17.2 -4.3 2.6 1 2.6;L e8a448 0 0 1 17.6 0 17.8 9.6 22 9 25.6 6.4 27.6 0;E fff4c8 -4.09 17.44 -1.27 0.55 0.55 0.55;E fff4c8 2.77 27.04 0.72 0.55 0.55 0.55;E fff4c8 -3.63 18.52 4.92 0.55 0.55 0.55;E fff4c8 6.33 22.71 -4.78 0.55 0.55 0.55;E fff4c8 -4.09 26.61 0.87 0.55 0.55 0.55;E fff4c8 -6.64 21.78 -4.46 0.55 0.55 0.55;E fff4c8 -4.71 19.54 -5.34 0.55 0.55 0.55;E fff4c8 5.46 21.58 -5.81 0.55 0.55 0.55;E fff4c8 1.74 24.38 -6.97 0.55 0.55 0.55;E fff4c8 -2 16.85 -1.35 0.55 0.55 0.55;E fff4c8 -8 22.09 -0.23 0.55 0.55 0.55;E fff4c8 -2.1 17.13 -2.73 0.55 0.55 0.55",
            "H d8a838 d83838 10.6 16 9 happy 16.4 4.3 2.8 2;X f4c44c -4.2 -2 -11 19 -9 13 -4 9.4 4 9.4 9 13 11 19 6 22 -6 22;X f4c44c 2 4.2 -11 19 -9 13 -4 9.4 4 9.4 9 13 11 19 6 21 -6 21;B 7a4a28 0 17 0 8.4 4 2;E 60be42 -7 22.6 0 2.8 2.4 2.4;E 60be42 -3.5 22.6 0 2.8 2.4 2.4;E 60be42 0 22.6 0 2.8 2.4 2.4;E 60be42 3.5 22.6 0 2.8 2.4 2.4;E 60be42 7 22.6 0 2.8 2.4 2.4;E d8322c -5 23.6 1 1.8 1.8 1.8;E d8322c 1.8 23.6 1 1.8 1.8 1.8;E d8322c 5.6 23.6 1 1.8 1.8 1.8",
            "H e4e0d4 d83838 8 16 9 happy 17.5 6.5 2.8 2.1;L f8f6ee 0 0 0.8 8 0 8.6 6.8 11 8 21 8 23 6.4 23.4 0;L 1c3426 0 0 0.8 9.4 0 9.6 8.25 12.6 8.25 12.8 0;T fa805c -7 23 0 3.4 -3 25.4 0 4 3 25.4 0 4 7 23 0 3.4;T ffd6c4 -5 28.6 1.5 0.45 -3 26 4 0.45;T ffd6c4 -1 28.6 1.5 0.45 1 26 4 0.45;T ffd6c4 3 28.6 1.5 0.45 5 26 4 0.45",
            "H c4d0e0 4682e6 7 18 9 happy 20 5.2 2.8 2.1;B ecf2fa 0 17 0 7 9 5;X ecf2fa -5 5 -7 26 7 26 3 30.6 -3 30.6;B 4682e6 0 31.4 0 3.4 1 1.2;B 4682e6 0 11 0 7.15 2.4 5.15",
            "H 1e8aa4 d83838 7.4 18 9 shades 21 7.4 2.8 2;L 26aac8 0 0 1 8 0 8.4 6 10 7.4 26 7.4 27.6 6 28 0;L c8ced6 0 0 1 28 0 28.1 5.6 29 5.6 29.1 0;B 808690 0 29.4 1 1.2 0.35 2.2;L f4f0e8 0 0 1 12 0 12.2 7.55 14.4 7.55 14.6 0",
            "H c09870 9664e6 6.8 17 9 happy 19.5 7.2 2.6 2;L deb48c 0 0 1 8 0 8.2 5.4 25 8 25.4 0;L ff8cbe 0 0 1 25 0 25.2 8.6 27 8.4 28 5 28.4 0;T 785adc 1 27 0 1.1 3.6 35 0 1.1;E 3a221c 0 10 5.5 1.3 1.3 1.3;E 3a221c 3.23 10 4.45 1.3 1.3 1.3;E 3a221c 5.23 10 1.7 1.3 1.3 1.3;E 3a221c 5.23 10 -1.7 1.3 1.3 1.3;E 3a221c 3.23 10 -4.45 1.3 1.3 1.3;E 3a221c 0 10 -5.5 1.3 1.3 1.3;E 3a221c -3.23 10 -4.45 1.3 1.3 1.3;E 3a221c -5.23 10 -1.7 1.3 1.3 1.3;E 3a221c -5.23 10 1.7 1.3 1.3 1.3;E 3a221c -3.23 10 4.45 1.3 1.3 1.3;E 3a221c 2.3 12.6 5.43 1.3 1.3 1.3;E 3a221c 5.05 12.6 3.05 1.3 1.3 1.3;E 3a221c 5.88 12.6 -0.51 1.3 1.3 1.3;E 3a221c 4.46 12.6 -3.86 1.3 1.3 1.3;E 3a221c 1.34 12.6 -5.75 1.3 1.3 1.3;E 3a221c -2.3 12.6 -5.43 1.3 1.3 1.3;E 3a221c -5.05 12.6 -3.05 1.3 1.3 1.3;E 3a221c -5.88 12.6 0.51 1.3 1.3 1.3;E 3a221c -4.46 12.6 3.86 1.3 1.3 1.3;E 3a221c -1.34 12.6 5.75 1.3 1.3 1.3",
            "H 74c4a8 d83838 8 19 8 crazy 23.4 8.2 2.8 2;E 92e2c4 0 22 0 8.6 6.6 8.6;E 92e2c4 0 28.6 0 5.6 4.6 5.6;L dca050 0 0 1 7 0 8 1.6 19 6.8 19.4 0;E d8322c 2 33.4 0 1.8 1.8 1.8;E 92e2c4 2.57 18.4 6.08 2.4 2.8 2.4;E 92e2c4 6.12 18.4 2.48 2.4 2.8 2.4;E 92e2c4 6.08 18.4 -2.57 2.4 2.8 2.4;E 92e2c4 2.48 18.4 -6.12 2.4 2.8 2.4;E 92e2c4 -2.57 18.4 -6.08 2.4 2.8 2.4;E 92e2c4 -6.12 18.4 -2.48 2.4 2.8 2.4;E 92e2c4 -6.08 18.4 2.57 2.4 2.8 2.4;E 92e2c4 -2.48 18.4 6.12 2.4 2.8 2.4",
            "H dcc8cc d83838 7.8 17 9 sleepy 19.4 8 2.8 2;L fcecf0 0 0 1 9 0 9.4 6.4 11 8 25 8 26.6 6.4 27 0;T 7a4a28 3 27 0 0.7 8 34 0 0.6;E ffa0b4 -5 16 6.4 1.5 1 0.6;E ffa0b4 5 16 6.4 1.5 1 0.6",
            "H 78d250 d83838 7.8 17 9 happy 19 7.5 2.7 2.1;L 78d250 0 0 1 8 0 8.2 11 10 10.4 15 8 21 7.4 25 6 27.4 3.4 28 0;E d8322c 0 29.4 0 2.4 2.4 2.4;T 5c7a2a 0 30.6 0 1 0.4 33 0 0.8 1.4 34.2 0 0.6",
            "H d8c49c d83838 5.4 16 9 happy 15 5.6 2.2 1.7;L f0dcb4 0 0 1 8 0 8.4 5 12 5.8 21 4.8 22 0;L d8322c 0 0 1 19 0 19.2 11 21 11.2 25 9 28.6 5.4 30 0;E f4f0e8 -6 26 5.2 2.2 1.54 2.2;E f4f0e8 3 28.4 4.4 1.7 1.19 1.7;E f4f0e8 8 23.6 5 2 1.4 2;E f4f0e8 -1 23 9.6 1.3 0.91 1.3;E f4f0e8 0 29.4 -3 2 1.4 2;E f4f0e8 -9 23 -3 1.8 1.26 1.8;E f4f0e8 7 26 -5 2 1.4 2",
            "H 40a054 7a4a28 5.2 15 9 shades 23 5.4 2.4 1.8;L 40a054 0 0 1 8 0 8.4 5 27 5.4 30 3.6 31 0;T 40a054 -5 17 0 2.4 -9 18 0 2.4 -9.4 24 0 2.4;T 40a054 5 19 0 2.4 9 20 0 2.4 9.4 26 0 2.4;E ff6eaa 1.8 31.8 0 1.5 1 1.5;E ff6eaa 0.56 31.8 1.71 1.5 1 1.5;E ff6eaa -1.46 31.8 1.06 1.5 1 1.5;E ff6eaa -1.46 31.8 -1.06 1.5 1 1.5;E ff6eaa 0.56 31.8 -1.71 1.5 1 1.5;E f8d438 0 32.4 0 1.2 1.2 1.2;E e6f5c8 1.76 24.41 -4.28 0.35 0.35 0.35;E e6f5c8 -0.45 24.98 4.39 0.35 0.35 0.35;E e6f5c8 2.17 28.02 0.96 0.35 0.35 0.35;E e6f5c8 2.48 20.46 -4.84 0.35 0.35 0.35;E e6f5c8 -4.26 22.47 -2.92 0.35 0.35 0.35;E e6f5c8 2.74 24.06 3.87 0.35 0.35 0.35;E e6f5c8 -0.09 27.37 -3.01 0.35 0.35 0.35;E e6f5c8 -5.18 19.94 1.78 0.35 0.35 0.35;E e6f5c8 -3.69 11.74 0.82 0.35 0.35 0.35;E e6f5c8 -3.09 26.87 1.41 0.35 0.35 0.35;E e6f5c8 -0.69 27.93 -2.38 0.35 0.35 0.35;E e6f5c8 -1.33 11.71 3.52 0.35 0.35 0.35;E e6f5c8 -3.65 16.88 3.95 0.35 0.35 0.35;E e6f5c8 5.09 18.21 2.05 0.35 0.35 0.35;E e6f5c8 0.33 10.22 2.61 0.35 0.35 0.35;E e6f5c8 5.35 16.71 -0.08 0.35 0.35 0.35;E e6f5c8 -3.8 11.99 -0.99 0.35 0.35 0.35;E e6f5c8 4.12 13.38 1.92 0.35 0.35 0.35;E e6f5c8 4.71 19.85 2.8 0.35 0.35 0.35;E e6f5c8 3.88 12.92 2 0.35 0.35 0.35;E e6f5c8 -5.33 21.22 0.57 0.35 0.35 0.35;E e6f5c8 -2.47 10.08 -0.28 0.35 0.35 0.35;E e6f5c8 -2.25 19.98 -4.99 0.35 0.35 0.35;E e6f5c8 2.48 10.44 -1.38 0.35 0.35 0.35;E e6f5c8 -1.08 25.34 -4.11 0.35 0.35 0.35;E e6f5c8 -1.61 27.35 -2.56 0.35 0.35 0.35;E e6f5c8 -5.23 21.17 -1.22 0.35 0.35 0.35;E e6f5c8 3.65 11.68 0.84 0.35 0.35 0.35;E e6f5c8 2.21 25.26 -3.68 0.35 0.35 0.35;E e6f5c8 3.46 15.02 -3.67 0.35 0.35 0.35",
            "H c49258 5a5a64 9 17 9 sleepy 21 6.8 2.9 2.1;E c49258 -1 21 0 8.4 9.4 7;E c49258 1 15 0 9.4 8 7.4;E 825a30 0.03 25.37 -4.87 0.6 0.6 0.6;E 825a30 -5.69 14.77 -5.07 0.6 0.6 0.6;E 825a30 0.38 27.38 -2.48 0.6 0.6 0.6;E 825a30 -6.44 23.65 2.96 0.6 0.6 0.6;E 825a30 1.01 8.07 -0.22 0.6 0.6 0.6;E 825a30 3.96 9.5 -2.08 0.6 0.6 0.6;E 825a30 -5.81 13.62 -4.5 0.6 0.6 0.6;E 825a30 -1.61 8.38 1.48 0.6 0.6 0.6;E 825a30 0.56 17.26 -7.17 0.6 0.6 0.6;E 825a30 -8.77 17.12 1.48 0.6 0.6 0.6;E 825a30 -7.33 15.46 -3.75 0.6 0.6 0.6;E 825a30 -4.67 24.8 -3.73 0.6 0.6 0.6;E 825a30 -0.28 26.34 -3.96 0.6 0.6 0.6;E 825a30 -5.93 24.52 2.71 0.6 0.6 0.6",
            "H e0b828 d83838 6.4 15 9 happy 21.6 5.5 2.2 1.8;L f0c428 0 0 1 9 0 10 4.4 20 5.4 27 4 30.6 0;E ffe258 0 16 5.2 1.25 1.25 1.25;E ffe258 2.6 16 4.5 1.25 1.25 1.25;E ffe258 4.5 16 2.6 1.25 1.25 1.25;E ffe258 5.2 16 0 1.25 1.25 1.25;E ffe258 4.5 16 -2.6 1.25 1.25 1.25;E ffe258 2.6 16 -4.5 1.25 1.25 1.25;E ffe258 0 16 -5.2 1.25 1.25 1.25;E ffe258 -2.6 16 -4.5 1.25 1.25 1.25;E ffe258 -4.5 16 -2.6 1.25 1.25 1.25;E ffe258 -5.2 16 -0 1.25 1.25 1.25;E ffe258 -4.5 16 2.6 1.25 1.25 1.25;E ffe258 -2.6 16 4.5 1.25 1.25 1.25;E ffe258 1.49 18.4 5.19 1.25 1.25 1.25;E ffe258 3.89 18.4 3.75 1.25 1.25 1.25;E ffe258 5.24 18.4 1.3 1.25 1.25 1.25;E ffe258 5.19 18.4 -1.49 1.25 1.25 1.25;E ffe258 3.75 18.4 -3.89 1.25 1.25 1.25;E ffe258 1.3 18.4 -5.24 1.25 1.25 1.25;E ffe258 -1.49 18.4 -5.19 1.25 1.25 1.25;E ffe258 -3.89 18.4 -3.75 1.25 1.25 1.25;E ffe258 -5.24 18.4 -1.3 1.25 1.25 1.25;E ffe258 -5.19 18.4 1.49 1.25 1.25 1.25;E ffe258 -3.75 18.4 3.89 1.25 1.25 1.25;E ffe258 -1.3 18.4 5.24 1.25 1.25 1.25;E ffe258 0 25.6 4.6 1.25 1.25 1.25;E ffe258 2.3 25.6 3.98 1.25 1.25 1.25;E ffe258 3.98 25.6 2.3 1.25 1.25 1.25;E ffe258 4.6 25.6 0 1.25 1.25 1.25;E ffe258 3.98 25.6 -2.3 1.25 1.25 1.25;E ffe258 2.3 25.6 -3.98 1.25 1.25 1.25;E ffe258 0 25.6 -4.6 1.25 1.25 1.25;E ffe258 -2.3 25.6 -3.98 1.25 1.25 1.25;E ffe258 -3.98 25.6 -2.3 1.25 1.25 1.25;E ffe258 -4.6 25.6 -0 1.25 1.25 1.25;E ffe258 -3.98 25.6 2.3 1.25 1.25 1.25;E ffe258 -2.3 25.6 3.98 1.25 1.25 1.25;E ffe258 0.88 28 3.08 1.25 1.25 1.25;E ffe258 2.3 28 2.22 1.25 1.25 1.25;E ffe258 3.11 28 0.77 1.25 1.25 1.25;E ffe258 3.08 28 -0.88 1.25 1.25 1.25;E ffe258 2.22 28 -2.3 1.25 1.25 1.25;E ffe258 0.77 28 -3.11 1.25 1.25 1.25;E ffe258 -0.88 28 -3.08 1.25 1.25 1.25;E ffe258 -2.3 28 -2.22 1.25 1.25 1.25;E ffe258 -3.11 28 -0.77 1.25 1.25 1.25;E ffe258 -3.08 28 0.88 1.25 1.25 1.25;E ffe258 -2.22 28 2.3 1.25 1.25 1.25;E ffe258 -0.77 28 3.11 1.25 1.25 1.25;T 6eb43c 0 9 2 3 -6 14 2 2.6 -7.4 22 1 0.3;T 6eb43c 0 9 2 3 6 14 2 2.6 7.4 22 1 0.3;T 6eb43c 0 9 -2 3 0 16 -5.6 3 0 23 -5.4 0.3",
            "H 848692 50505f 9.4 17 9 angry 19 6.4 3 2.1;X 8a8c96 -6 5.6 -9 10.6 -11.4 19 -7.6 26 -1 28.4 7.4 26.4 11 19.4 9.2 10.4 2 8 -4.4 8.4;E 777984 -8.2 14 1 4 4.6 5.4;E 9a9ca6 8 22.4 0 4 4.4 5.4;E 7c7e88 7.4 12.4 0 4.2 4 5;E 9a9ca6 -6.4 23.4 -1 4.6 4.2 5;E 4f9a38 -2 27.4 0.5 5.6 1.8 5;E 66b848 2.6 27 3 3 1.3 3;E 5cac42 -5.4 25.8 4.4 2.2 1.1 1.8;T 40d8e8 5.5 24 -1 1.7 9.4 31.6 -1.5 0.1;T 70ecf6 7 22 0 1.3 12 26.8 0 0.1;T 40d8e8 -6.5 24 -1 1.2 -9.6 29.6 -1.5 0.1",
            "H c8d4e8 5aa0f0 10 16 10 sleepy 19 8.2 2.8 2;E e8f2ff -7 17 0 5.4 5.4 5.4;E e8f2ff 7 17 0 5.4 5.4 5.4;E e8f2ff -3 23 0 6.4 6.4 6.4;E e8f2ff 4 22 0 6 6 6;E e8f2ff 0 17 1 7.4 7.4 7.4;E e8f2ff 0 17 -2 7 7 7;E e8f2ff 9 20 0 3.6 3.6 3.6;E e8f2ff -9 20 0 3.4 3.4 3.4",
            "H f0a820 f0781e 8.4 17 10 shades 21 6.1 2.8 2;E ffce24 0 20 0 8.4 8.4 6;T ff8c1e 7 20 -1 2 12.6 20 -1 0.2;T ff8c1e 5.66 24.11 -1 2 10.19 27.41 -1 0.2;T ff8c1e 2.16 26.66 -1 2 3.89 31.98 -1 0.2;T ff8c1e -2.16 26.66 -1 2 -3.89 31.98 -1 0.2;T ff8c1e -5.66 24.11 -1 2 -10.19 27.41 -1 0.2;T ff8c1e -7 20 -1 2 -12.6 20 -1 0.2;T ff8c1e -5.66 15.89 -1 2 -10.19 12.59 -1 0.2;T ff8c1e -2.16 13.34 -1 2 -3.89 8.02 -1 0.2;T ff8c1e 2.16 13.34 -1 2 3.89 8.02 -1 0.2;T ff8c1e 5.66 15.89 -1 2 10.19 12.59 -1 0.2",
            "H e8d070 9664e6 9 18 9 sleepy 20.4 4.9 1.9 1.6;T ffec96 4.7 26.75 0 0.6 1 27.8 0 2.6 -3.24 26.39 0 4 -5.95 22.67 0 4.8 -6.15 17.98 0 5 -3.76 14.02 0 4.8 0.36 12.23 0 4 4.7 13.25 0 2.6 7.53 16.34 0 0.6;E e2c86e -7 22 4.6 1.2 1.44 0.72;E e2c86e -2 13.4 4.4 1.2 1.44 0.72;E e2c86e -6 16 4.8 1.2 1.44 0.72",
            "H e4bc20 3c6ee6 8 18 9 happy 20.6 3.2 2.4 1.9;X ffda30 -3 3 0 33.5 4 25.5 12.84 24.17 6.47 17.9 7.94 9.08 0 13.2 -7.94 9.08 -6.47 17.9 -12.84 24.17 -4 25.5",
            "H c8c4e0 7864b4 8.2 18 9 crazy 22 8.5 3 2.2;L eeecfc 0 0 1 9 0 9.2 9 14 8.2 22 8.6 27 6.4 30 3 30.6 0;E eeecfc 0 9.6 7 2.8 2.6 2.8;E eeecfc 4.95 9.6 4.95 2.8 2.6 2.8;E eeecfc 7 9.6 0 2.8 2.6 2.8;E eeecfc 4.95 9.6 -4.95 2.8 2.6 2.8;E eeecfc 0 9.6 -7 2.8 2.6 2.8;E eeecfc -4.95 9.6 -4.95 2.8 2.6 2.8;E eeecfc -7 9.6 -0 2.8 2.6 2.8;E eeecfc -4.95 9.6 4.95 2.8 2.6 2.8",
            "H 34b4a0 6e50dc 9.8 15 9 happy 17.4 9.2 3 2.2;L 46d6be 0 0 1 8 0 8.4 10 12 11 17 9 22 7.4 26 4 29 2 31 0;E b4faf0 -4 21 6 1.4 1.8 1;E b4faf0 5 13 9 1 1 0.8",
            "H d85c14 d83838 5 18 9 angry 20 5 2.1 1.8;L f8701e 0 0 1 9 0 9.2 7.6 30 2 31 0;B f06418 0 8.8 0 9 1 8;L f4f0e8 0 0 1 13 0 13.1 6.75 16 5.95 16.1 0;L f4f0e8 0 0 1 23.6 0 23.7 3.95 26.4 3.25 26.5 0",
            "H cfc8bc 64b4f0 8.6 17 9 crazy 20 8.5 3 2.2;L f4f0e8 0 0 1 9 0 9.2 8.6 26.8 8.6 27 0;L e4ded2 0 0 1 27 0 27.05 7.4 27.4 7.4 27.45 0;L a06e3c 0 0 1 27.4 0 27.5 3 27.9 3 28 0;X f4f0e8 5 6.4 6 25 11 23 11 11 9.4 12.4 7.8 11 6 12.4",
            "H 4668c0 fad63c 5.8 18 9 happy 21.4 6 2.4 1.9;T 5a82e6 0 30 0 6 0 17 0 6 1 13 1 6 4 11 2 5.4 8 11 2.6 4.6;T f4f0e8 0 27.6 0 6.2 0 26 0 6.2;T f4f0e8 0 30.6 0 6.25 0 29.4 0 6.25;E fa5a5a 10 11 2.8 3.6 4.2 4",
            "H 5a6c78 46505a 7.8 18 9 angry 19 7.9 2.9 2.1;L 8296a0 0 0 1 8 0 8.2 6.6 25 8.4 25.2 0;L a0b2bc 0 0 1 25 0 25.2 9.4 27 9.2 28.4 4 29 0;B a0b2bc 0 29.8 0 2.6 0.9 1.2;T fad63c 5 26 3 0.8 8 30 3 1.6 10.6 31 3 0.2;T 5a6c78 5.58 10 -4.06 0.55 6.71 23 -4.88 0.55;T 5a6c78 -5.58 10 -4.06 0.55 -6.71 23 -4.88 0.55;T 5a6c78 0.01 10 -6.9 0.55 0.01 23 -8.3 0.55;T 5a6c78 6.65 10 1.85 0.55 8 23 2.22 0.55;T 5a6c78 -6.65 10 1.85 0.55 -8 23 2.22 0.55",
            "H b8432f f0be28 11 18 9 shades 19 5.5 3 2.2;B be4c38 0 18 0 11 8 5;B ecd2b6 0 13 0 11.15 0.4 5.15;B ecd2b6 0 23 0 11.15 0.4 5.15;B ecd2b6 -5.5 25.4 0 0.4 2.5 5.15;B ecd2b6 5.5 25.4 0 0.4 2.5 5.15;B ecd2b6 -7 10.6 0 0.4 2.5 5.15;B ecd2b6 7 10.6 0 0.4 2.5 5.15;B ecd2b6 -8.4 18 0 0.4 5 5.15;B ecd2b6 8.4 18 0 0.4 5 5.15;E ca5a44 -6.6 26.8 0 3 1.6 3;E ca5a44 0 26.8 0 3 1.6 3;E ca5a44 6.6 26.8 0 3 1.6 3",
            "H dcd060 d83838 6.4 19 9 happy 23 8.7 2.8 2.1;L fff078 0 0 1 12 0 12.4 4 17 6 22 9 27 7.8 30.4 4.4 31.4 0;L a0aab8 0 0 1 7.6 0 8 3.4 9 4.2 13 4.2 13.4 0;L 5f697a 0 0 1 9.4 0 9.5 4.4 10.2 4.4 10.3 0;L 5f697a 0 0 1 11.4 0 11.5 4.4 12.2 4.4 12.3 0",
            "H 7cc840 3c6ee6 8.6 16 9 cute 19 8.6 3.4 2.5;E 86d24a 0 18 0 9.4 9.4 9.2;T 4f9a2c 0 27 0 1 1.5 30 0 0.7 4 30.5 0 0.4;E 6cc03a 5 30.2 0 2.6 1 1.6",
            "H 8a94a8 e04040 8 17 9 none 23 6.4 2.6 1.7;B b8c2d4 0 15 0 7 6 4.5;B d4dcea 0 26 0 7.5 5 6;B 5a6478 0 21 0 3 1.5 3;T 8a94a8 0 31 0 0.6 0 35 0 0.5;E ff3030 0 36 0 1.5 1.5 1.5;E ffd23f -3 15 4.6 1.2 1.2 1.2;E 40e060 0 15 4.6 1.2 1.2 1.2;E 40b0ff 3 15 4.6 1.2 1.2 1.2;E 5a6478 -8 26 0 1.4 2.4 2.4;E 5a6478 8 26 0 1.4 2.4 2.4;E 182030 0 26 4.8 6 3.2 1.4;E 40e0ff -2.8 26.6 6.1 1.5 1.5 0.5;E 40e0ff 2.8 26.6 6.1 1.5 1.5 0.5;E ff5050 0 23.9 6.1 3 0.5 0.5",
            "H 262630 16161c 6 17 9 cute 24 6.6 2.4 1.6;L 262630 0 0 0.85 9 3 11 6 18 6.5 20 4;E 262630 0 25 0 7.4 7 7;E f0c8a0 0 24.4 3.2 5.6 2.4 4.2;B d02838 0 28.4 0 7.3 0.9 6.9;T d02838 -3 28.4 -6.5 1 -8 27 -9 0.9 -12 28 -10 0.4;B d02838 0 13 0 6.3 0.9 5.6;T c0c8d8 -7 9 -6 0.6 7 25 -6 0.6",
            "H e8ecf4 6a7488 8 17 9 cute 24.5 8 2.8 1.9;L e8ecf4 0 0 0.8 9 4 11 7 18 7.4 20 5;E e8ecf4 0 25.5 -1 8.6 8.4 7.8;E f0c8a0 0 24.8 1.5 6.6 6.4 6.4;T ff8a20 -7 19 3 0.8 0 18 6 0.8 7 19 3 0.8;B 8a94a8 0 16 -6 5 5 2;E ff3030 -2.5 15 6 1 1 1;E 40b0ff 2.5 15 6 1 1 1;B ff8a20 0 11.5 0 7 0.8 5.8",
            "H 1c2030 f59a20 8 17 9 cute 23.5 7.2 2.6 1.9;L 1c2030 0 0 0.85 8 3 10 8 16 9 22 7.6 28 6 31 2;E f4f6fa 0 16 3.4 6.6 7.6 5;E f59a20 0 20.6 8 2.4 1.1 2.6",
            "H 56b83c 2e7d22 8.6 16 9 none 19 8.6 3.6 2;E 62c844 0 17 0 9.6 8.4 8;E 62c844 -4.5 25 1 3.8 3.8 3.8;E 62c844 4.5 25 1 3.8 3.8 3.8;E ffffff -4.5 25.4 3.6 2.4 2.4 2.4;E ffffff 4.5 25.4 3.6 2.4 2.4 2.4;E 101010 -4.5 25.4 5.6 1.2 1.2 1.2;E 101010 4.5 25.4 5.6 1.2 1.2 1.2;E d6f0a8 0 13.5 4.6 6 5 4;E 2a1010 0 18.4 7.6 4.6 0.7 0.8;E ff8ca0 -6 19.6 6.2 1.4 0.9 0.8;E ff8ca0 6 19.6 6.2 1.4 0.9 0.8",
            "H ffd630 f57a20 8 16 9 cute 25 6 2.4 1.7;E ffd630 0 15 0 8.4 7 7.6;E ffd630 0 25 1 6.4 6.4 6.4;E f59a20 0 22.8 7.6 3 1.1 2.8;T ffd630 0 16 -7 2.4 0 19 -10 0.6;T e8b820 0 31 1 0.6 1.5 34 0 0.3",
            "H 9a6030 6a3c1c 8.6 17 9 cute 25 6.8 2.6 1.8;E 9a6030 0 15 0 8.6 8 7;E 9a6030 0 26 0 7.6 7 6.6;E 9a6030 -6 32 0 2.6 2.6 2.6;E 9a6030 6 32 0 2.6 2.6 2.6;E d8a878 -6 32 1.6 1.5 1.5 1.5;E d8a878 6 32 1.6 1.5 1.5 1.5;E d8a878 0 23 5.6 3.2 2.4 2;E 201008 0 24 7.6 1.1 0.8 0.8;E d8a878 0 14 4.4 5 5.4 3.4",
            "H f0a040 ffffff 8 17 9 cute 25 6.6 2.8 2;E f0a040 0 15 0 7.4 7.4 6;E f0a040 0 26 0 8 6.8 6.6;X f0a040 -1.5 1.5 -7.5 29 -6 36 -2 32;X f0a040 -1.5 1.5 7.5 29 6 36 2 32;E e86a90 0 23.6 6.8 0.9 0.7 0.6;T ffffff -2 23 6.2 0.15 -9 24 5 0.1;T ffffff 2 23 6.2 0.15 9 24 5 0.1;E fff0dc 0 14 3.6 4.4 5 3;T f0a040 0 11 -5 1.4 5 12 -9 1.3 8 20 -8 1.1 6 24 -7 0.9",
            "H 202024 101014 9 17 9 cute 25 7 3 1.8;E f4f4f0 0 15 0 8.8 8 7.2;E f4f4f0 0 26 0 8 7.2 6.8;E 202024 -6.4 32 0 2.8 2.8 2.8;E 202024 6.4 32 0 2.8 2.8 2.8;E 202024 -3 25.2 5.2 2.6 3 1.6;E 202024 3 25.2 5.2 2.6 3 1.6;E 202024 0 22.6 6.8 1.1 0.8 0.7;E 202024 0 18 0 9 2 7.4",
            "H 8ce878 7040d0 5 15 9 cute 24 7.6 3.4 2.8;L 7040d0 0 0 0.8 9 3 11 5 17 4.6 18 2;E 8ce878 0 25 0 9 8 7.4;T 8ce878 -3 31 0 0.6 -7 37 0 0.4;T 8ce878 3 31 0 0.6 7 37 0 0.4;E ff60d0 -7 37.4 0 1.4 1.4 1.4;E ff60d0 7 37.4 0 1.4 1.4 1.4",
            "H e8e4d4 6a6460 7 17 9 none 26 6 2.6 1.8;E ece8d8 0 26 0 7 6.6 6;B ece8d8 0 20.6 1 4 1.6 3.6;T ece8d8 0 19 0 1.2 0 10 0 1.2;T ece8d8 -5 17 1 0.8 0 17.6 3 0.8 5 17 1 0.8;T ece8d8 -5 14.5 1 0.8 0 15 3 0.8 5 14.5 1 0.8;T ece8d8 -4 12 1 0.8 0 12.5 2.6 0.8 4 12 1 0.8;B ece8d8 0 10 0 4.4 1.4 2.4;T ece8d8 -7 18 0 0.9 7 18 0 0.9;E 201820 -2.6 26.8 5.2 2 2.3 1;E 201820 2.6 26.8 5.2 2 2.3 1;E 201820 0 23.8 5.8 0.9 1 0.6;E 201820 0 20.8 4.4 3 0.45 0.5",
            "H 5a38b0 40207a 6.4 17 9 cute 23 5.6 2.4 1.6;L 5a38b0 0 0 0.85 7 8 9 7.6 19 4.4 20 2;E f0c8a0 0 23.6 0 5.6 5 5.2;T f4f4f4 0 19.5 4.6 3 0 15 6 2 0 10 6 0.4;L 5a38b0 0 0 1 26.6 10 27.6 9.6 28 5.6 34 3 40 0.4;E ffd23f 0 31 4.4 1.2 1.2 1.2;E ffd23f -2 35 2.2 0.7 0.7 0.7;E ffd23f 6 13 5.4 0.9 0.9 0.9;E ffd23f -5 15 4.6 0.7 0.7 0.7;T 8a5a2a 9 6 3 0.6 9 28 3 0.5;E 60e0ff 9 30 3 1.8 1.8 1.8",
            "H a8b0c0 6a7080 8 17 9 none 24 6.4 2.4 1.5;L b8c0d0 0 0 0.8 9 4 11 6.6 17 7.6 20 5;L c8d0e0 0 0 1 20 5.6 22 6.4 28 6.4 31 4 32 0.5;B 202430 0 24 5.6 4.6 2.2 0.8;T d02838 0 32 0 1.4 0 36 -2 2 0 34 -8 0.8;B d02838 0 15 5.6 1.2 3.6 0.5;B d02838 0 16 5.7 3.4 1 0.5;E ffd23f 0 11.4 5.4 1.4 1.4 1.4;E ffe040 -2 24.2 6.4 1 0.7 0.4;E ffe040 2 24.2 6.4 1 0.7 0.4",
            "H 6a8cb0 3a5878 7.6 16 9 crazy 24 6.4 3 1.8;L 6a8cb0 0 0 0.8 8 2.4 11 6.6 18 8.6 25 7.4 31 4 35 0.6;E eef2f6 0 15 2.6 6 7.6 4.6;X 567898 -1 1 -1 30 1.5 40 5 30;T 6a8cb0 0 12 -5 2.4 0 8 -10 1 0 12 -13 0.5;T 6a8cb0 0 8 -10 1 0 3 -13 0.4",
            "H 6a4424 202028 7 17 9 cute 27 5 2 1.4;E f6faff 0 13 0 8 7 7.4;E f6faff 0 20.5 0 6.2 5 5.8;E f6faff 0 27 0 5 4.8 4.8;T f57a20 0 26 4.6 1 0 25.6 9 0.2;L 202028 0 0 1 31 5.4 31.8 5.2 32 3.6 37 3.6 37.4 0.4;T d02838 -5 23.4 2 1.2 0 23 5.4 1.2 5 23.4 2 1.2 3 23.4 -4 1.2 -3 23.4 -4 1.2 -5 23.4 2 1.2;T d02838 3 23 5 1 4 17 7 0.9;E 202028 0 19 6 0.8 0.8 0.8;E 202028 0 16 6 0.8 0.8 0.8;E 202028 0 13 7.2 0.8 0.8 0.8",
            "H 4aa858 e8a020 7.6 16 9 cute 25 8 2.6 1.7;E 52b860 0 15 0 7.6 7.6 7;E 52b860 0 25 1.4 6.4 6 6.6;E 52b860 0 23 6 4.6 3.4 3;T 52b860 0 13 -5 3.4 0 9 -11 2 0 9 -16 0.4;E d8e890 0 14 3.8 5 6 3.6;X ffa030 -0.7 0.7 -1 30 1 35 3 30;E ffa030 0 26 -5.6 1 2.4 1.6;E ffa030 0 20 -7 1 2.4 1.6;E ffa030 0 15 -8 1 2.2 1.6",
            "H f2eef2 f080a8 7.4 16 9 cute 23 6.4 2.6 1.9;E f2eef2 0 14 0 7 6.6 6;E f2eef2 0 23.5 0 7 6.4 6;T f2eef2 -3 28 0 2.2 -4.4 34 0 2.4 -5 40 0 1;T f2eef2 3 28 0 2.2 4.4 34 0 2.4 5 40 0 1;T f8b0c8 -3.2 29 1.6 0.9 -4.6 37 1.9 0.8;T f8b0c8 3.2 29 1.6 0.9 4.6 37 1.9 0.8;E f080a8 0 21.6 6.2 0.9 0.7 0.6;E ffffff 0 11 -6.4 2.8 2.8 2.8",
            "H ffa8c0 e86a90 8.4 16 9 cute 23 7 3.6 1.9;L ffa8c0 0 0 0.8 8 2.4 10 6 16 6 19 4;E ffa8c0 0 23 0 9 6.6 6.6;T f0608c -7 20.4 0 1.2 -12 18.6 0 0.6;T f0608c -7 23.0 0 1.2 -12 23.0 0 0.6;T f0608c -7 25.6 0 1.2 -12 27.4 0 0.6;T f0608c 7 20.4 0 1.2 12 18.6 0 0.6;T f0608c 7 23.0 0 1.2 12 23.0 0 0.6;T f0608c 7 25.6 0 1.2 12 27.4 0 0.6;E ffd0dc 0 13 3.4 4 4.6 2.6;T ffa8c0 0 11 -4 2 0 8 -10 0.6",
            "H 282420 282420 8 16 9 cute 23 7.4 3 2;E ffcc20 0 18 0 8.2 9.6 7.4;L 282420 0 0 0.9 12 7.2 14 8.4;L 282420 0 0 0.9 16 8.5 18 8.6;T 282420 -2.5 27 0 0.5 -5 33 1 0.4;T 282420 2.5 27 0 0.5 5 33 1 0.4;E 282420 -5 33.4 1 1.3 1.3 1.3;E 282420 5 33.4 1 1.3 1.3 1.3;E d8f0ff -9 23 -6 6 4 0.6;E d8f0ff 9 23 -6 6 4 0.6;T 282420 0 11 -5 1.4 0 8 -9 0.2",
            "H d8323a d83838 7.79 16.03 8 crazy 16.76 5.75 2.9 2.6;L d8323a 0 0 0.8 8 6 22 8.6 22.6 0;B f4f2ee -6.8 15 0 0.8 6.8 7.1;B f4f2ee -3.4 15 0 0.8 6.8 7.1;B f4f2ee 0 15 0 0.8 6.8 7.1;B f4f2ee 3.4 15 0 0.8 6.8 7.1;B f4f2ee 6.8 15 0 0.8 6.8 7.1;E ffeeb8 -5 23 0 3 3 3;E ffeeb8 0 24.5 0 3.6 3.6 3.6;E ffeeb8 5 23 0 3 3 3;E ffeeb8 -2.5 27 0 2.8 2.8 2.8;E ffeeb8 2.8 26.6 0 2.9 2.9 2.9;E ffeeb8 0 23 0 3.4 3.4 3.4",
            "H b87a34 d83838 7.26 17.6 11 happy 18.2 3.57 2.9 2.6;E b87a34 0 17 0 7 6 4;T b87a34 -5 12 1 2.8 -10 19 1 2.8 -7 28 1 2.8 0 24 1 2.8 7 28 1 2.8 10 19 1 2.8 5 12 1 2.8;E f4f2ee -4.07 19 2.77 0.6 0.6 0.36;E f4f2ee 2.5 21 2.48 0.6 0.6 0.36;E f4f2ee -1.3 13 2.76 0.6 0.6 0.36;E f4f2ee 4.12 14 2.35 0.6 0.6 0.36;E f4f2ee 0.65 22 2.09 0.6 0.6 0.36",
            "H dca448 d83838 9.3 19 10 sleepy 20.8 3.05 2.9 2.6;B dca448 0 19 0 9 9 3.4;B b87c2c -6 19 3.4 0.5 8.4 0.4;B b87c2c 0 13 3.4 8.4 0.5 0.4;B b87c2c -2 19 3.4 0.5 8.4 0.4;B b87c2c 0 17 3.4 8.4 0.5 0.4;B b87c2c 2 19 3.4 0.5 8.4 0.4;B b87c2c 0 21 3.4 8.4 0.5 0.4;B b87c2c 6 19 3.4 0.5 8.4 0.4;B b87c2c 0 25 3.4 8.4 0.5 0.4;E fff0a0 3 27.6 1 3 1.4 3",
            "H e0a454 d83838 9.16 18.79 9 happy 19.68 8.71 2.9 2.6;L e0a454 0 0 1 9 7 11 9 12.6 7.6;L e0a454 0 0 1 12.4 7.6 13.4 9.4 15 9.2 16 7.4;L d49648 0 0 1 16 7.6 17 9.4 18.6 9.2 19.6 7.4;L e0a454 0 0 1 19.6 7.6 20.6 9.4 22.2 9.2 23.2 7.4;L e0a454 0 0 1 23.2 7.6 24.2 9.4 25.8 9.2 26.8 7.4;L a85a18 0 0 1 25.6 8 27.4 8.2 28 5 28.2 0;B ffe27a 0 29 0 2 0.9 2;T a85a18 6 27 5 1.2 7.4 21 6.6 0.6",
            "H d89838 d83838 8.26 19 8 sleepy 20 6.51 2.9 2.6;E d89838 0 18 0 8 10 7;T a86a20 -4 23 4 0.7 4 24.6 4 0.7;T a86a20 -4 26 4 0.7 4 27.6 4 0.7;E c0604a 0 28 0 3 1.6 3",
            "H f0b834 3fa64a 6.35 17.55 9 crazy 21 2.25 2.9 2.6;X f0b834 -2.6 2.6 -11 27 11 27 0 6;E ff8a1c -6 25 2.6 1.6 1.2 0.5;E ff8a1c 5 26 2.6 1.6 1.2 0.5;E ff8a1c -2 14 2.6 1.6 1.2 0.5;E ff8a1c 3 18 2.6 1.6 1.2 0.5;E ff8a1c 0 24 2.6 1.6 1.2 0.5;E 3f9a3c -7 26 2.8 1 1 0.5;E d8322c 7 25 2.8 1.2 1.2 0.5",
            "H f2e4c4 c03030 8.68 17.35 8 cute 18 7.65 2.9 2.6;L f2e4c4 0 0 0.85 8 4 10 9 15 9.6 20 7 23.6 3.4 25 1.6;E f2e4c4 0 26 0 2 2 2;T dcc89c -2 23 2 0.4 -0.6 25.6 1 0.3;T dcc89c 2 23 2 0.4 0.6 25.6 1 0.3",
            "H c8303a d83838 9.34 16.25 8 happy 17 8.82 2.9 2.6;L c8303a 0 0 1 8 4 10 6 16 9 22 10 23 9.4;L e8c060 0 0 1 22 9 23.4 8 24 0;E f4f2ee -4 24.4 1 2.8 1 2.4;E ffb020 -4 25.2 1 1.3 0.7 1.2;E 2f7a34 3 24.6 -1 3 0.5 2;T caa060 4 22 2 0.5 11 31 3 0.5;T caa060 6 22 0 0.5 13 30 1 0.5;L f4f2ee 0 0 1 12.2 7.25 13.8 8.05",
            "H c83030 e8b020 7.29 14.93 8 crazy 15.56 4.63 2.9 2.6;L c83030 0 0 0.7 8 5.6 20 8 20.6 0;T f6c648 -4.2 19 -2 1.3 -6 23 -2.4 1.3 -7.2 29 -2.6 1.2;T f6c648 -2.1 19 0 1.3 -3 23 0 1.3 -3.6 32 0 1.2;T f6c648 0 19 2 1.3 0 23 2.4 1.3 0 28 2.6 1.2;T f6c648 2.1 19 -2 1.3 3 23 -2.4 1.3 3.6 33 -2.6 1.2;T f6c648 4.2 19 0 1.3 6 23 0 1.3 7.2 30 0 1.2;T f6c648 -3.15 19 2 1.3 -4.5 23 2.4 1.3 -5.4 27 2.6 1.2;T f6c648 3.15 19 -2 1.3 4.5 23 -2.4 1.3 5.4 27 -2.6 1.2;B ffd23f 0 13 0 4 2 6",
            "H f4f0e8 f070a0 9.69 19 10 happy 22 4.2 2.9 2.6;E ff5a8a 0 21 0 9.6 9.6 3.6;E fff0f4 0 21 1.59 7 7 2.2;E ff5a8a 0 21 1.81 4.6 4.6 2.2;E fff0f4 0 21 1.98 2.4 2.4 2.2;T f4f0e8 0 12 -1 1.4 0 6 -3 1.4",
            "H f4f2ee d83838 5.3 17.9 8 shades 20 4.65 2.2 2.1;L f4f2ee 0 0 1 8 5 24 5 26 4;T f4f2ee 0 25 0 4 2 30.4 0 3.4 7 31 0 3 9.6 27 0 2.6;L d8222c 0 0 1 8.95 5.15 11.05 5.15;L d8222c 0 0 1 13.45 5.15 15.55 5.15;L d8222c 0 0 1 17.95 5.15 20.05 5.15;L d8222c 0 0 1 22.45 5.15 24.55 4.88",
            "H 34c860 d83838 6.25 19 7.4 cute 24 5.23 2.9 2.2;E 34c860 0 15 0 7 7.6 5.6;E 34c860 0 24.6 0 7 6.4 5.6;E 34c860 -5 30 0 2.6 2.6 1.6;E 2aa84e -5 30 1.2 1.43 1.43 0.7;E 34c860 5 30 0 2.6 2.6 1.6;E 2aa84e 5 30 1.2 1.43 1.43 0.7",
            "H e89818 d83838 9.7 17.35 8 sleepy 20 9.05 2.9 2.6;L e89818 0 0 1 8 6 11 9.4 21 9.4 24 6.4 25 6.4;L c8a878 0 0 1 24.6 7 28 7 28.4 0;B fff0c8 0 14 8.4 5 3 1.2;L 8a5a20 0 0 1 24.7 6.55 25.7 0.15",
            "H f2ece0 d83838 8.34 19 8 shades 21.8 8.63 2.9 2.6;L f2ece0 0 0 1 8 5 11 9 16 9.6 21 7 25 3.2 28 1.4 31 0.8;T d8ccc0 -7.73 10 2.07 0.35 -9.37 16 2.51 0.35 -1.16 28 0.31 0.3;T d8ccc0 -5.14 10 6.13 0.35 -6.24 16 7.43 0.35 -0.77 28 0.92 0.3;T d8ccc0 5.14 10 6.13 0.35 6.24 16 7.43 0.35 0.77 28 0.92 0.3;T d8ccc0 7.73 10 2.07 0.35 9.37 16 2.51 0.35 1.16 28 0.31 0.3;T d8ccc0 5.14 10 -6.13 0.35 6.24 16 -7.43 0.35 0.77 28 -0.92 0.3;T d8ccc0 -5.14 10 -6.13 0.35 -6.24 16 -7.43 0.35 -0.77 28 -0.92 0.3",
            "H c87c38 d83838 5.22 19 8 happy 25 3.6 2.9 2.1;E c87c38 0 24 0 7 6.4 4;E c87c38 0 15 0 6 7 3.6;T c87c38 -5 18 0 2.6 -11 21 0 2.4;T c87c38 5 18 0 2.6 11 21 0 2.4;E f4f2ee 0 16 3.6 0.9 0.9 0.6;E f4f2ee 0 13 3.6 0.9 0.9 0.6;T f4f2ee -9 21 2 0.4 -8 19 2.4 0.4;T f4f2ee 9 21 2 0.4 8 19 2.4 0.4;E f070a0 -2.4 19 4 2.2 1.5 0.9;E f070a0 2.4 19 4 2.2 1.5 0.9;E f070a0 0 19 4.3 0.9 0.9 0.9",
            "H ff9a6a d83838 10.26 18.38 8.7 cute 19.26 7.26 2.9 2.6;E ff9a6a -2.4 17.5 0 7.6 8.8 8.2;E ff8a78 2.4 17.5 0 7.6 8.8 8.2;T 7a4a28 0 25.4 0 1 1.2 29 0 0.7;T 3f9a3c 0.4 27.6 0 0.4 3.4 29.6 0 1.5 6.8 29 0 0.2",
            "H c81830 d83838 7.66 15.72 7.8 crazy 17 6.37 2.9 2.3;E c81830 0 15 0 7.4 7.2 7;E c81830 8.6 23 -2 4.4 4.4 4.2;T 5a8a2a 0 21 0 0.8 2 28 0 0.7 6 33 -1 0.7 8.6 27 -2 0.7;T 3f9a3c 0.4 32.4 0 0.4 3 34.4 0 1.5 6 33.8 0 0.2",
            "H e02878 d83838 8.86 19 8 angry 20 8.08 2.9 2.6;E e02878 0 18 0 8.6 10 8.6;T 7ac83c -7.4 14 0 1.6 -10.6 17.6 0 0.2;T 7ac83c -7.29 23 1.22 1.6 -10.44 26.6 1.63 0.2;T 7ac83c 7.4 17 0 1.6 10.6 20.6 0 0.2;T 7ac83c 7.29 25 -1.22 1.6 10.44 28.6 -1.63 0.2;T 7ac83c -5.67 19 -4.5 1.6 -8.12 22.6 -6.04 0.2;T 7ac83c 4.76 13 -5.36 1.6 6.81 16.6 -7.2 0.2;T 7ac83c 5.23 27 4.95 1.6 7.5 30.6 6.65 0.2;T 7ac83c -5.23 28 4.95 1.6 -7.5 31.6 6.65 0.2;T 7ac83c 0 28.6 7 1.6 0 32.2 9.4 0.2",
            "H 6a4426 3fa64a 9.65 18.54 8.2 shades 19.48 8.86 2.9 2.6;E 6a4426 0 17.6 0 9.4 9.4 9.4;L f4f0e4 0 0 1 25 6.4 26.4 5.4 26.8 0;T f4d030 1 26 0 0.5 6 35 0 0.5;E ff5a8a 6 35 0 2.6 0.6 2.6",
            "H e0305a d83838 9.03 17.35 9 happy 19 8.05 2.9 2.6;L e0305a 0 0 1 8 1.4 11 6.4 16 9 21 8 24 4.4 25 0;T e8a0b0 0 8.6 0 0.9 -1 6 -2 0.3;T 4aa040 0 24 0 0.8 -3.6 30 0 1.6 -6 34 0 0.4;T 4aa040 0 24 0 0.8 0 33 0 1.6 0 37 0 0.4;T 4aa040 0 24 0 0.8 3.6 29 0 1.6 6 33 0 0.4",
            "H a8d470 d83838 11 18.9 9 happy 20 8.42 2.9 2.6;E a8d470 0 18 0 9 9 9;E 8cc058 -7.4 15 -1 4 8 7;E 78ac48 -8 21 -3 3.2 7 6;E 8cc058 7.4 15 -1 4 8 7;E 78ac48 8 21 -3 3.2 7 6;E 8cc058 0 11 1 8 3.6 8.4",
            "H 4a2466 d83838 7.38 19 8 shades 19 8.58 2.9 2.6;L 4a2466 0 0 1 8 4 10 8.4 15 9 20 6.6 25 5 29 3.4 30.4 0;L 4a8a34 0 0 1 28 3.8 30.4 3.4 31 0;T 4a8a34 0 30.4 0 1 2.4 34 0 0.7;T 4a8a34 -1.5 29 3 1 -3.4 26 4.6 0.3;T 4a8a34 1.5 29 3 1 3.4 26 4.6 0.3",
            "H e8b420 3c6ee6 9.6 17.9 8 crazy 18.8 8 2.9 2.6;E e8b420 -3.6 17 0 5.6 9 5.6;E e8b420 3.6 17 0 5.6 9 5.6;E e8b420 0 17 2.6 5.6 9 5.6;E e8b420 0 17 -2.6 5.6 9 5.6;T 3a7a28 0 25.4 0 1 2 29 0 0.7",
            "H d42430 d83838 9.65 18.08 8.4 happy 20 9.32 2.9 2.6;L d42430 0 0 1 8.4 3 10 7 16 9 22 10 25 8 26 4 25 0;T 7a4a28 0 25.4 0 1 1.2 29 0 0.7;T 3f9a3c 0.4 28 0 0.4 3.6 30 0 1.5 7.2 29.4 0 0.2",
            "H b81c38 d83838 8.7 16.8 8 happy 17.6 8.05 2.9 2.6;L b81c38 0 0 1 8 7 9 8.4 22 8.4 24 6.6;L d8a8a0 0 0 1 24 6.8 25.4 6.8;L e84848 0 0 1 25.4 7.6 28 7.4 28.4 0;B f4f2ee -4 28.5 0 0.9 0.15 6.4;B f4f2ee 0 28.5 0 0.9 0.15 6.4;B f4f2ee 4 28.5 0 0.9 0.15 6.4;B f8f0d8 0 12.4 8 4.4 2.4 0.6",
            "H b8c0cc d83838 8.3 17.9 8 crazy 20 7.65 2.9 2.6;L b8c0cc 0 0 1 8 8 26 8;L c83030 0 0 1 10 8.2 17 8.2;L f4f0e4 0 0 1 17 8.2 23 8.2;L d8dce4 0 0 1 8 8.5 9.4 8.5;L d8dce4 0 0 1 24.6 8.5 26 8.5;L 9aa0ac 0 0 1 26 6 26.6 0",
            "H e8b060 d83838 8.97 19 8 cute 21 8.16 2.9 2.6;L e8b060 0 0 1 8 4 20 8.6 21 0;E ff9ac8 0 22 0 9.6 7 8.6;T 3ac8e0 -6.13 25 4.76 0.5 -5.74 26 5.01 0.5;T ffe040 2.74 27 6.95 0.5 4.01 28 7.33 0.5;T ffffff 6.55 23 4.24 0.5 8.21 24 4.47 0.5;T 7ad040 -2.74 28 6.95 0.5 -2.01 29 7.33 0.5;T 3ac8e0 -7.25 21 3.13 0.5 -6.98 22 3.3 0.5;T ffe040 7.52 20 2.53 0.5 9.27 21 2.67 0.5;T ffffff 0 26 7.4 0.5 1 27 7.8 0.5;T 7ad040 4.59 25.5 6.06 0.5 6.05 26.5 6.39 0.5;E e02040 0 30 0 2 2 2",
            "H e4701c 3a2418 8.86 18.94 8.6 happy 21 6.94 2.9 2.6;E e4701c 0 18 0 8.6 9.4 7.4;E f8eede 0 14 3.1 5.33 5.26 4.99;X e4701c -1.4 1.4 -8 24 -6.4 33 -2 26;X 3a1c10 1.4 1.8 -6.8 25.4 -6 30.6 -3.6 26.2;X e4701c -1.4 1.4 8 24 6.4 33 2 26;X 3a1c10 1.4 1.8 6.8 25.4 6 30.6 3.6 26.2;T e4701c 2 12 -7 2 6 11 -12 1.7 11 17 -12 1.2;E f4f2ee 11 17 -12 2 2 2;E f4f2ee 0 16 6.4 4.4 2.8 2",
            "H 7a808c 2a2a32 8.86 18.94 8.6 angry 21 6.94 2.9 2.6;E 7a808c 0 18 0 8.6 9.4 7.4;E c8ccd4 0 14 3.1 5.33 5.26 4.99;X 5c626e -1.4 1.4 -7.6 24 -6 34 -1.6 26;X d8a0a8 1.4 1.8 -6.4 25.4 -5.6 31.6 -3.2 26.2;X 5c626e -1.4 1.4 7.6 24 6 34 1.6 26;X d8a0a8 1.4 1.8 6.4 25.4 5.6 31.6 3.2 26.2;T 5c626e 2 12 -7 2 6 11 -12 1.7 11 17 -12 1.2;E e8e8ee 11 17 -12 2 2 2",
            "H 9298a4 d83838 8.86 18.94 8.6 sleepy 21 6.94 2.9 2.6;E 9298a4 0 18 0 8.6 9.4 7.4;E dcdee4 0 14 3.1 5.33 5.26 4.99;E 9298a4 -8.4 25 0 4.4 4.4 1.6;E f0c8d0 -8.4 25 1.2 2.42 2.42 0.7;E 9298a4 8.4 25 0 4.4 4.4 1.6;E f0c8d0 8.4 25 1.2 2.42 2.42 0.7;E 2a2a32 0 18.6 8 2 2.8 1.4",
            "H 8a5428 d83838 8.86 18.94 8.6 happy 20.6 6.88 2.9 2.6;E 8a5428 0 18 0 8.6 9.4 7.4;E e0b078 0 14 3.1 5.33 5.26 4.99;E 8a5428 -9.4 20 0 3.2 3.2 1.6;E e0b078 -9.4 20 1.2 1.76 1.76 0.7;E 8a5428 9.4 20 0 3.2 3.2 1.6;E e0b078 9.4 20 1.2 1.76 1.76 0.7;E e0b078 0 17.4 5.4 5.8 4.6 3;T 8a5428 2 12 -7 2 6 11 -12 1.7 11 17 -12 1.2",
            "H 8c94b0 d83838 9.65 18.94 8.6 cute 23 7.7 3.4 2.2;E 8c94b0 0 18 0 9.4 9.4 8.08;E 8c94b0 -11 21 -2 5 7.4 1.4;E d89ab0 -11 21 -0.9 3.4 5.4 0.6;E 8c94b0 11 21 -2 5 7.4 1.4;E d89ab0 11 21 -0.9 3.4 5.4 0.6;T 8c94b0 0 17 7 2.2 0 13 10.6 1.7 1 9 11 1.3 4 8.6 11 1",
            "H f0b830 d83838 7.26 18.84 9.6 happy 19.6 5.56 2.9 2.6;E f0b830 0 18 0 7 8.4 6.02;T f0b830 0 25 0 3.4 0 31 1 3;E f0b830 0 32 2 5.4 4.4 5;T 8a5428 -2.4 35 1 0.9 -3 39 1 0.7;E 5a3418 -3 39.4 1 1.2 1.2 1.2;T 8a5428 2.4 35 1 0.9 3 39 1 0.7;E 5a3418 3 39.4 1 1.2 1.2 1.2;E 9a6020 -2.95 14 -4.4 1.7 1.7 1.02;E 9a6020 -5.55 22 -1.74 1.7 1.7 1.02;E 9a6020 -4.42 12 1.38 1.7 1.7 1.02;E 9a6020 -1.81 26 0.83 1.7 1.7 1.02;E 9a6020 3.28 25 1.5 1.7 1.7 1.02;E 9a6020 5.71 14 1.32 1.7 1.7 1.02;E 9a6020 5.97 21 -1.67 1.7 1.7 1.02;E 9a6020 3.26 16 -4.86 1.7 1.7 1.02;E 9a6020 0 24 -4.04 1.7 1.7 1.02;E 9a6020 0 28 0 1.7 1.7 1.02;E 9a6020 -0 29 0 1.7 1.7 1.02;E 9a6020 0 10.5 2.6 1.7 1.7 1.02",
            "H eceaea 2a2a32 8.86 18.94 8.6 shades 20 6.88 2.9 2.6;E eceaea 0 18 0 8.6 9.4 7.4;L 22222a 0 0 0.86 10.25 5.02 11.75 6.57;L 22222a 0 0 0.86 14.65 8.19 16.15 8.58;L 22222a 0 0 0.86 22.65 7.62 24.15 6.65;L 22222a 0 0 0.86 25.3 5.57 26.7 3.41;X eceaea -1.4 1.4 -7 24 -5.4 32 -1 26;X 22222a 1.4 1.8 -5.8 25.4 -5 29.6 -2.6 26.2;X eceaea -1.4 1.4 7 24 5.4 32 1 26;X 22222a 1.4 1.8 5.8 25.4 5 29.6 2.6 26.2;T 22222a 0 27 -2 1.6 0 32 -4 0.8",
            "H f08a1c d83838 8.86 18.94 8.6 angry 19.88 6.9 2.9 2.6;E f08a1c 0 18 0 8.6 9.4 7.4;E f8f0e0 0 14 3.1 5.33 5.26 4.99;E f08a1c -6 26.4 0 2.8 2.8 1.6;E f4f2ee -6 26.4 1.2 1.54 1.54 0.7;E f08a1c 6 26.4 0 2.8 2.8 1.6;E f4f2ee 6 26.4 1.2 1.54 1.54 0.7;T 221810 -8.6 22 0 0.9 -6.6 23 3 0.3;T 221810 8.6 22 0 0.9 6.6 23 3 0.3;T 221810 -8.47 16 -1.28 0.9 -6.5 17 2.03 0.3;T 221810 8.47 16 -1.28 0.9 6.5 17 2.03 0.3;T 221810 -7.45 26 3.7 0.9 -5.72 27 5.8 0.3;T 221810 7.45 26 3.7 0.9 5.72 27 5.8 0.3;T 221810 0 27.4 4 0.6 0 24.6 7 0.4;T f08a1c 2 12 -7 2 6 11 -12 1.7 11 17 -12 1.2;E 221810 11 17 -12 2 2 2",
            "H e8a838 d83838 8.86 18.94 8.6 happy 21 7.4 2.9 2.6;E e8a838 0 18 0 8.6 9.4 7.4;E a8601c 8.6 21 0.6 3.4 3.4 2.6;E a8601c 7.75 24.73 0.6 3.4 3.4 2.6;E a8601c 5.36 27.72 0.6 3.4 3.4 2.6;E a8601c 1.91 29.38 0.6 3.4 3.4 2.6;E a8601c -1.91 29.38 0.6 3.4 3.4 2.6;E a8601c -5.36 27.72 0.6 3.4 3.4 2.6;E a8601c -7.75 24.73 0.6 3.4 3.4 2.6;E a8601c -8.6 21 0.6 3.4 3.4 2.6;E a8601c -7.75 17.27 0.6 3.4 3.4 2.6;E a8601c -5.36 14.28 0.6 3.4 3.4 2.6;E a8601c -1.91 12.62 0.6 3.4 3.4 2.6;E a8601c 1.91 12.62 0.6 3.4 3.4 2.6;E a8601c 5.36 14.28 0.6 3.4 3.4 2.6;E a8601c 7.75 17.27 0.6 3.4 3.4 2.6;T e8a838 2 12 -7 2 6 11 -12 1.7 11 17 -12 1.2;E a8601c 11 17 -12 2 2 2",
            "H f4a0ac 7a4a28 8.86 18.94 8.6 cute 21.4 6.99 2.9 2.6;E f4a0ac 0 18 0 8.6 9.4 7.4;X f4a0ac -1.4 1.4 -7.4 23.6 -5.8 30.6 -1.4 25.6;X e87c90 1.4 1.8 -6.2 25 -5.4 28.2 -3 25.8;X f4a0ac -1.4 1.4 7.4 23.6 5.8 30.6 1.4 25.6;X e87c90 1.4 1.8 6.2 25 5.4 28.2 3 25.8;E ec8c9c 0 16.6 8.2 3.2 2.2 1.4;E 8a3a4a -1 16.6 9.6 0.6 0.9 0.3;E 8a3a4a 1 16.6 9.6 0.6 0.9 0.3;T ec8c9c 0 13 -7 0.8 2 14 -10 0.7 0 16 -11 0.6 1 14 -10 0.4",
            "H f2f0ea 2a2a32 8.86 18.94 8.6 sleepy 21 6.94 2.9 2.6;E f2f0ea 0 18 0 8.6 9.4 7.4;T e8dcc0 -4 25.5 0 1.7 -6 29 0 1.1 -6 33 0 0.3;T e8dcc0 4 25.5 0 1.7 6 29 0 1.1 6 33 0 0.3;E f2f0ea -9 23 0 2.4 2.4 1.6;E f0a8b0 -9 23 1.2 1.32 1.32 0.7;E f2f0ea 9 23 0 2.4 2.4 1.6;E f0a8b0 9 23 1.2 1.32 1.32 0.7;E 22222a -6.88 23 1.04 2.6 2.6 1.56;E 22222a 7.82 15 0 2.6 2.6 1.56;E 22222a -6.05 13 -3.01 2.6 2.6 1.56;E 22222a 4.09 24 -4.19 2.6 2.6 1.56;E 22222a 2.17 26 3.23 2.6 2.6 1.56;E 22222a -0.81 27 1.93 2.6 2.6 1.56;E 22222a 7.35 21 2.3 2.6 2.6 1.56;E f4b0b8 0 14.6 7 4.4 2.8 2",
            "H 3a2a2a 2a2a32 7.66 18.8 10 cute 19.6 5.89 2.9 2.6;E f4f0e6 0 18 0 7.4 8 6.36;E fbf8f0 -2.53 13 -6.01 3 3 3;E fbf8f0 -6.71 13 -2.7 3 3 3;E fbf8f0 -6.95 13 2.19 3 3 3;E fbf8f0 6.71 13 2.7 3 3 3;E fbf8f0 6.95 13 -2.19 3 3 3;E fbf8f0 3.13 13 -5.8 3 3 3;E fbf8f0 -2.53 19 -6.01 3 3 3;E fbf8f0 -6.71 19 -2.7 3 3 3;E fbf8f0 -6.95 19 2.19 3 3 3;E fbf8f0 6.71 19 2.7 3 3 3;E fbf8f0 6.95 19 -2.19 3 3 3;E fbf8f0 3.13 19 -5.8 3 3 3;E fbf8f0 -2.53 25 -6.01 3 3 3;E fbf8f0 -6.71 25 -2.7 3 3 3;E fbf8f0 -6.95 25 2.19 3 3 3;E fbf8f0 -3.13 25 5.8 3 3 3;E fbf8f0 2.53 25 6.01 3 3 3;E fbf8f0 6.71 25 2.7 3 3 3;E fbf8f0 6.95 25 -2.19 3 3 3;E fbf8f0 3.13 25 -5.8 3 3 3;E 3a2a2a -8.6 23 0 2.2 2.2 1.6;E e89aa0 -8.6 23 1.2 1.21 1.21 0.7;E 3a2a2a 8.6 23 0 2.2 2.2 1.6;E e89aa0 8.6 23 1.2 1.21 1.21 0.7",
            "H 8a6a9a d83838 9.85 18.9 9 happy 23 8 2.9 2.2;E 8a6a9a 0 18 0 9.6 9 8.26;E 8a6a9a -5 26 0 2.2 2.2 1.6;E d890a8 -5 26 1.2 1.21 1.21 0.7;E 8a6a9a 5 26 0 2.2 2.2 1.6;E d890a8 5 26 1.2 1.21 1.21 0.7;E 9a7aaa 0 14 5 7 4.4 5;E 4a2a4a -2.4 16.4 9.4 0.8 0.8 0.5;E 4a2a4a 2.4 16.4 9.4 0.8 0.8 0.5;B f4f2ee -2 11.4 9.6 0.9 1.2 0.4;B f4f2ee 2 11.4 9.6 0.9 1.2 0.4",
            "H 8c8a80 d83838 9.65 18.94 8.6 angry 22.4 7.73 3.6 2.2;E 8c8a80 0 18 0 9.4 9.4 8.08;T e8e0c8 0 17 8 1.8 0 19 11.4 1.1 0 23 12 0.25;X 8c8a80 -1.4 1.4 -8 23.6 -6.4 30.6 -2 25.6;X c89a9a 1.4 1.8 -6.8 25 -6 28.2 -3.6 25.8;X 8c8a80 -1.4 1.4 8 23.6 6.4 30.6 2 25.6;X c89a9a 1.4 1.8 6.8 25 6 28.2 3.6 25.8",
            "H 8a5c30 f08020 8.86 18.94 8.6 none 19.88 6.9 2.9 2.6;E 8a5c30 0 18 0 8.6 9.4 7.4;E e8c890 0 14 3.1 5.33 5.26 4.99;X 8a5c30 -1.4 1.4 -8 24 -6.4 31 -2 26;X 5a3818 1.4 1.8 -6.8 25.4 -6 28.6 -3.6 26.2;X 8a5c30 -1.4 1.4 8 24 6.4 31 2 26;X 5a3818 1.4 1.8 6.8 25.4 6 28.6 3.6 26.2;X 6a4420 -3.4 -2.4 -6 18 -12 24 -11 18 -8 17 -7.5 13 -6.5 13;X 6a4420 -3.4 -2.4 6 18 12 24 11 18 8 17 7.5 13 6.5 13;E f4e8c8 -3.4 21 6.4 3.8 3.8 1.6;E f0a818 -3.4 21 7.6 2.4 2.4 0.9;E 141010 -3.4 21 8.4 1.3 1.3 0.6;E f4f2ee -3.9 21.6 9 0.4 0.4 0.2;E f4e8c8 3.4 21 6.4 3.8 3.8 1.6;E f0a818 3.4 21 7.6 2.4 2.4 0.9;E 141010 3.4 21 8.4 1.3 1.3 0.6;E f4f2ee 2.9 21.6 9 0.4 0.4 0.2;T f09020 0 18.6 7.6 1.4 0 16 9.4 0.3",
            "H e02828 6a6a76 8.86 18.94 8.6 crazy 22 7.03 2.9 2.6;E e02828 0 18 0 8.6 9.4 7.4;X 2a6ae0 -3.4 -2.4 -6 19 -13 25 -12 19 -9 18 -8.5 14 -6.5 14;X 2a6ae0 -3.4 -2.4 6 19 13 25 12 19 9 18 8.5 14 6.5 14;T f4c020 0 18.4 7 2.2 0 16.6 10 1.6 0 13.4 9.4 0.4;T 2a6ae0 -2 26 0 1 -4 33 -2 0.5;T f4c020 0 26 0 1 0 33 -2 0.5;T 30a848 2 26 0 1 4 33 -2 0.5;T 30a848 2 12 -7 2 6 11 -12 1.7 11 17 -12 1.2",
            "H ff7aa0 f070a0 7.26 18.74 10.6 cute 19 5.61 2.9 2;E ff7aa0 0 18 0 7 7.4 6.02;T ff7aa0 0 23 2 2.4 -3 28 4 2 0 32 3 2;E ff7aa0 0 33 3 3.8 3.6 3.8;T f4f0e0 0 33 6 1.4 0 31 9 1.1;T 221820 0 31 9 1.1 0 28.6 9 0.4;X f45a84 -3.4 -2.4 -4.4 19 -10.4 25 -9.4 19 -6.4 18 -5.9 14 -4.9 14;X f45a84 -3.4 -2.4 4.4 19 10.4 25 9.4 19 6.4 18 5.9 14 4.9 14",
            "H 20222c 3c6ee6 8.86 18.94 8.6 shades 23.4 7.02 2.9 2.6;E 20222c 0 18 0 8.6 9.4 7.4;E f4f2ee 0 14 3.1 5.33 5.26 4.99;T ff9a10 0 19 7 2.8 0 19.4 12 2.4 0 17 17 0.8;T 22a848 0 21 8 0.8 0 20.4 14 0.6;T 20222c 2 12 -7 2 6 11 -12 1.7 11 17 -12 1.2",
            "H 1a7ab0 d83838 7.07 18.8 10 happy 21 5.44 2.9 2.1;E 1a7ab0 0 18 0 6.8 8 5.85;T 2a9a5a 0 16 -6 0.8 -14.77 19.6 -7 0.7;E 30b860 -14.77 19.6 -7 3 3.4 0.7;E 2a48d0 -14.77 19.6 -6.3 1.6 1.9 0.5;E f0c030 -14.77 19.6 -5.8 0.7 0.8 0.4;T 2a9a5a 0 16 -6 0.8 -12.99 24.5 -7 0.7;E 30b860 -12.99 24.5 -7 3 3.4 0.7;E 2a48d0 -12.99 24.5 -6.3 1.6 1.9 0.5;E f0c030 -12.99 24.5 -5.8 0.7 0.8 0.4;T 2a9a5a 0 16 -6 0.8 -9.64 28.49 -7 0.7;E 30b860 -9.64 28.49 -7 3 3.4 0.7;E 2a48d0 -9.64 28.49 -6.3 1.6 1.9 0.5;E f0c030 -9.64 28.49 -5.8 0.7 0.8 0.4;T 2a9a5a 0 16 -6 0.8 -5.13 31.1 -7 0.7;E 30b860 -5.13 31.1 -7 3 3.4 0.7;E 2a48d0 -5.13 31.1 -6.3 1.6 1.9 0.5;E f0c030 -5.13 31.1 -5.8 0.7 0.8 0.4;T 2a9a5a 0 16 -6 0.8 0 32 -7 0.7;E 30b860 0 32 -7 3 3.4 0.7;E 2a48d0 0 32 -6.3 1.6 1.9 0.5;E f0c030 0 32 -5.8 0.7 0.8 0.4;T 2a9a5a 0 16 -6 0.8 5.13 31.1 -7 0.7;E 30b860 5.13 31.1 -7 3 3.4 0.7;E 2a48d0 5.13 31.1 -6.3 1.6 1.9 0.5;E f0c030 5.13 31.1 -5.8 0.7 0.8 0.4;T 2a9a5a 0 16 -6 0.8 9.64 28.49 -7 0.7;E 30b860 9.64 28.49 -7 3 3.4 0.7;E 2a48d0 9.64 28.49 -6.3 1.6 1.9 0.5;E f0c030 9.64 28.49 -5.8 0.7 0.8 0.4;T 2a9a5a 0 16 -6 0.8 12.99 24.5 -7 0.7;E 30b860 12.99 24.5 -7 3 3.4 0.7;E 2a48d0 12.99 24.5 -6.3 1.6 1.9 0.5;E f0c030 12.99 24.5 -5.8 0.7 0.8 0.4;T 2a9a5a 0 16 -6 0.8 14.77 19.6 -7 0.7;E 30b860 14.77 19.6 -7 3 3.4 0.7;E 2a48d0 14.77 19.6 -6.3 1.6 1.9 0.5;E f0c030 14.77 19.6 -5.8 0.7 0.8 0.4;T f0b020 0 18 6 1.4 0 16.6 8.4 0.3",
            "H ffd828 f08020 8.26 18.82 9.8 cute 21 6.4 2.9 2.6;E ffd828 0 18 0 8 8.2 6.88;T f08a10 0 17 7 1.8 0 16.4 9.4 0.4;T ffd828 0 25.6 0 0.8 -1.4 29 0 0.3;T ffd828 0 25.6 0 0.8 1.4 29.6 0 0.3;X f0bc18 -3.4 -2.4 -5.6 18 -10.6 24 -9.6 18 -6.6 17 -6.1 13 -6.1 13;X f0bc18 -3.4 -2.4 5.6 18 10.6 24 9.6 18 6.6 17 6.1 13 6.1 13",
            "H 6a4a30 d83838 8.86 18.94 8.6 happy 21 6.94 2.9 2.6;E 6a4a30 0 18 0 8.6 9.4 7.4;E d8bc94 0 14 3.1 5.33 5.26 4.99;E 6a4a30 -6.6 25 0 2 2 1.6;E 4a3020 -6.6 25 1.2 1.1 1.1 0.7;E 6a4a30 6.6 25 0 2 2 1.6;E 4a3020 6.6 25 1.2 1.1 1.1 0.7;E d8bc94 0 16 6.6 4.6 3 2.4;T f0e8d8 -2 16 8.6 0.18 -8 16.4 7 0.12;T f0e8d8 -2 17.2 8.6 0.18 -8 18.32 7 0.12;T f0e8d8 2 16 8.6 0.18 8 16.4 7 0.12;T f0e8d8 2 17.2 8.6 0.18 8 18.32 7 0.12;T 6a4a30 0 11 -6 2.6 3 7 -11 1.6 8 7 -12 0.6",
            "H 80848c 2a2a32 8.86 18.94 8.6 none 19.88 6.9 2.9 2.6;E 80848c 0 18 0 8.6 9.4 7.4;E c0c4cc 0 14 3.1 5.33 5.26 4.99;X 80848c -1.4 1.4 -8 23.6 -6.4 31 -2 25.6;X 2a2a32 1.4 1.8 -6.8 25 -6 28.6 -3.6 25.8;X 80848c -1.4 1.4 8 23.6 6.4 31 2 25.6;X 2a2a32 1.4 1.8 6.8 25 6 28.6 3.6 25.8;E 22222a -3.4 21 6 3.6 2.6 2;E f4f2ee -3 21 7.9 1.5 1.5 0.7;E 101014 -3 21 8.5 0.8 0.9 0.4;E 22222a 3.4 21 6 3.6 2.6 2;E f4f2ee 3 21 7.9 1.5 1.5 0.7;E 101014 3 21 8.5 0.8 0.9 0.4;E e8e8ec 0 17 6.8 4 2.8 2.4;E 22222a 0 18 9 1.3 1 0.8;T 3a1c20 -1.6 15.6 8.8 0.3 0 14.8 9.2 0.3 1.6 15.6 8.8 0.3;T 80848c 3 12 -6 2.6 8 12 -10 2.6 12 18 -10 2;E 22222a 6 12 -8.6 2.8 2.8 2.8;E 22222a 10.4 15 -10 2.8 2.8 2.8",
            "H 22222a 8a4ab8 8.86 18.94 8.6 cute 20 6.88 2.9 2.6;E 22222a 0 18 0 8.6 9.4 7.4;T f4f2ee 0 28 1 1.6 0 22 -7 1.8;T 22222a 0 11 -7 3 0 18 -14 4 0 27 -13 4.4 0 31 -8 3;T f4f2ee 0 16 -15.6 1.4 0 27 -16.4 1.6 0 32 -10 1.2;E 22222a -5.6 26 0 2.2 2.2 1.6;E f070a0 -5.6 26 1.2 1.21 1.21 0.7;E 22222a 5.6 26 0 2.2 2.2 1.6;E f070a0 5.6 26 1.2 1.21 1.21 0.7",
            "H d8a878 7a4a28 8.26 18.84 9.6 happy 20.4 6.37 2.9 2.2;E d8a878 0 18 0 8 8.4 6.88;T 5a3c24 -0 14 -6 1.6 -0 16.6 -10 0.2;T 5a3c24 -0 20 -6 1.6 -0 22.6 -10 0.2;T 5a3c24 -0 25 -6 1.6 -0 27.6 -10 0.2;T 5a3c24 -3.3 14 -5.2 1.6 -5.5 16.6 -8.66 0.2;T 5a3c24 -3.3 20 -5.2 1.6 -5.5 22.6 -8.66 0.2;T 5a3c24 -3.3 25 -5.2 1.6 -5.5 27.6 -8.66 0.2;T 5a3c24 -5.72 14 -3 1.6 -9.53 16.6 -5 0.2;T 5a3c24 -5.72 20 -3 1.6 -9.53 22.6 -5 0.2;T 5a3c24 -5.72 25 -3 1.6 -9.53 27.6 -5 0.2;T 5a3c24 -6.6 14 0 1.6 -11 16.6 0 0.2;T 5a3c24 -6.6 20 0 1.6 -11 22.6 0 0.2;T 5a3c24 -6.6 25 0 1.6 -11 27.6 0 0.2;T 5a3c24 6.6 14 0 1.6 11 16.6 0 0.2;T 5a3c24 6.6 20 0 1.6 11 22.6 0 0.2;T 5a3c24 6.6 25 0 1.6 11 27.6 0 0.2;T 5a3c24 5.72 14 -3 1.6 9.53 16.6 -5 0.2;T 5a3c24 5.72 20 -3 1.6 9.53 22.6 -5 0.2;T 5a3c24 5.72 25 -3 1.6 9.53 27.6 -5 0.2;T 5a3c24 3.3 14 -5.2 1.6 5.5 16.6 -8.66 0.2;T 5a3c24 3.3 20 -5.2 1.6 5.5 22.6 -8.66 0.2;T 5a3c24 3.3 25 -5.2 1.6 5.5 27.6 -8.66 0.2;T 5a3c24 0 14 -6 1.6 0 16.6 -10 0.2;T 5a3c24 0 20 -6 1.6 0 22.6 -10 0.2;T 5a3c24 0 25 -6 1.6 0 27.6 -10 0.2;T 5a3c24 -4.8 24.6 0 1.6 -6.8 30.6 -2 0.2;T 5a3c24 -2.4 24.6 0 1.6 -3.4 30.6 -2 0.2;T 5a3c24 0 24.6 0 1.6 0 30.6 -2 0.2;T 5a3c24 2.4 24.6 0 1.6 3.4 30.6 -2 0.2;T 5a3c24 4.8 24.6 0 1.6 6.8 30.6 -2 0.2;E 2a1a14 0 17.4 7.6 1.1 0.9 0.8",
            "H b85c24 d83838 8.86 18.94 8.6 happy 21 6.94 2.9 2.6;E b85c24 0 18 0 8.6 9.4 7.4;E f0d0a0 0 14 3.1 5.33 5.26 4.99;X b85c24 -1.4 1.4 -7.4 23.6 -5.8 31.6 -1.4 25.6;X 7a3410 1.4 1.8 -6.2 25 -5.4 29.2 -3 25.8;X b85c24 -1.4 1.4 7.4 23.6 5.8 31.6 1.4 25.6;X 7a3410 1.4 1.8 6.2 25 5.4 29.2 3 25.8;T c86c2c 0 11 -6 2.4 0 14 -13 4.6 0 24 -14 5 0 31 -10 4 0 31 -5 2;E f4f2ee -0.8 15 8 0.8 1.4 0.4;E f4f2ee 0.8 15 8 0.8 1.4 0.4",
            "H 4a3a38 7a4a28 8.86 18.94 8.6 none 19.88 6.9 2.9 2.6;E 4a3a38 0 18 0 8.6 9.4 7.4;T 141010 -1.4 21 7 0.3 -3.4 21.6 6.6 0.3;E e89ca8 -9 14 3 2.4 2 1.4;T 141010 1.4 21 7 0.3 3.4 21.6 6.6 0.3;E e89ca8 9 14 3 2.4 2 1.4;E e8909c 0 18 8.4 2.4 1.9 2;T 3a1c20 -2 15 7.4 0.35 0 14.2 8 0.35 2 15 7.4 0.35;L f0c020 0 0 1 25.2 5.6 27.2 5.26 29 3.64 29.8 0.5;B f0c020 0 25.6 6.6 3.92 0.35 2.4;E f0c020 0 30 0 0.8 0.5 0.8;E fff8c0 0 27 6 1.6 1.6 0.8",
            "H 4a2a5a 8a4ab8 7.26 18.76 10.4 angry 20 5.46 2.9 2.6;E 4a2a5a 0 18 0 7 7.6 6.02;X 4a2a5a -1.4 1.4 -7 22 -5.4 33 -1 24;X d870a0 1.4 1.8 -5.8 23.4 -5 30.6 -2.6 24.2;X 4a2a5a -1.4 1.4 7 22 5.4 33 1 24;X d870a0 1.4 1.8 5.8 23.4 5 30.6 2.6 24.2;X 2e1a3c -3.4 -2.4 -4 19 -16 25 -15 19 -12 18 -11.5 14 -4.5 14;X 2e1a3c -3.4 -2.4 4 19 16 25 15 19 12 18 11.5 14 4.5 14;B f4f2ee -1.4 14.4 6.4 0.5 1 0.3;B f4f2ee 1.4 14.4 6.4 0.5 1 0.3",
            "H 18181c d83838 8.86 18.94 8.6 cute 19.88 6.9 2.9 2.6;E d82020 0 18 0 8.6 9.4 7.4;B 18181c 0 18 -7.4 0.4 8 0.6;E 18181c -7.02 14 2.2 1.9 1.9 1.14;E 18181c 7.56 15 1.74 1.9 1.9 1.14;E 18181c -7.36 22 -1.12 1.9 1.9 1.14;E 18181c 6.88 23 -1.04 1.9 1.9 1.14;E 18181c -4.1 17 -6.11 1.9 1.9 1.14;E 18181c 4.13 18 -6.15 1.9 1.9 1.14;E 18181c -2.79 26 2.86 1.9 1.9 1.14;E 18181c 3.07 26 2.64 1.9 1.9 1.14;T 18181c -2.4 26 2 0.5 -5 32 3 0.4;E 18181c -5 32.4 3 1.3 1.3 1.3;T 18181c 2.4 26 2 0.5 5 32 3 0.4;E 18181c 5 32.4 3 1.3 1.3 1.3",
            "H 30b0b8 d83838 6.27 18.8 10 crazy 19.6 4.71 2.9 2.6;E 30b0b8 0 18 0 6 8 5.16;E c8ecf8 -11.6 22 -4 8.25 2.4 0.4;E c8ecf8 11.6 22 -4 8.25 2.4 0.4;E c8ecf8 -10.4 15 -4 6.75 2.4 0.4;E c8ecf8 10.4 15 -4 6.75 2.4 0.4;T 30b0b8 0 12 -4 2.2 0 9 -10 1.6 0 12 -15 1;L 1c5a8a 0 0 0.86 12.5 4.51 13.5 5.11;L 1c5a8a 0 0 0.86 15.5 5.85 16.5 6.04;T 30b0b8 -3 24 1 0.8 -4 29 1 0.6;E f4f2ee -4 30 1 1.7 1.7 1.7;E 181418 -4 30 2.4 0.8 0.8 0.6;T 30b0b8 3 24 1 0.8 4 29 1 0.6;E f4f2ee 4 30 1 1.7 1.7 1.7;E 181418 4 30 2.4 0.8 0.8 0.6",
            "H c8d878 d83838 6.67 18.86 9.4 sleepy 20 5 2.9 2;E c8d878 0 18 0 6.4 8.6 5.5;E b0682c 0 17 -9 4.6 9 8;E 8a4c1c 0 17 -9 5 6.6 6.27;E d08838 0 17 -9 5.44 4.4 4.18;E 8a4c1c 0 17 -9 5.88 2.2 2.09;T c8d878 -3 25 1 0.8 -4 30 1 0.6;E f4f2ee -4 31 1 1.7 1.7 1.7;E 181418 -4 31 2.4 0.8 0.8 0.6;T c8d878 3 25 1 0.8 4 30 1 0.6;E f4f2ee 4 31 1 1.7 1.7 1.7;E 181418 4 31 2.4 0.8 0.8 0.6",
            "H 3a8a34 d83838 8.26 18.96 8.4 angry 22 7 2.9 2.6;E 3a8a34 0 18 0 8 9.6 6.88;E 4aa040 0 14 8 5 3.4 6;T f4f2ee -3.8 12.6 13 0.7 -3.8 10.4 13.2 0.15;T f4f2ee -1.9 12.6 13 0.7 -1.9 10.4 13.2 0.15;T f4f2ee 0 12.6 13 0.7 0 10.4 13.2 0.15;T f4f2ee 1.9 12.6 13 0.7 1.9 10.4 13.2 0.15;T f4f2ee 3.8 12.6 13 0.7 3.8 10.4 13.2 0.15;E 1c3a18 -2 17 13 0.8 0.8 0.5;E 1c3a18 2 17 13 0.8 0.8 0.5;T 2a6a24 0 14 -6 1.8 0 16 -10.4 0.2;T 2a6a24 0 19 -6 1.8 0 21 -10.4 0.2;T 2a6a24 0 24 -6 1.8 0 26 -10.4 0.2;T 3a8a34 2 11 -7 2 6 10 -12 1.7 11 16 -12 1.2",
            "H b850c8 3c6ee6 8.86 18.86 8.6 cute 20 6.84 2.9 2.6;E b850c8 0 18 0 8.6 8.6 7.4;T b850c8 -6 13 -5 2 -11 10 -5 1.5 -13 14 -5 0.8;T b850c8 -6 13 0 2 -11 11 0 1.5 -13 16 0 0.8;T b850c8 6 13 -5 2 11 10 -5 1.5 13 14 -5 0.8;T b850c8 6 13 0 2 11 11 0 1.5 13 16 0 0.8;E d888e0 -2.4 25 3.57 1 1 0.6;E d888e0 1.04 26 2.45 1 1 0.6;E d888e0 -6.33 22 3.14 1 1 0.6;E d888e0 5.5 23 3.31 1 1 0.6",
            "H e84a24 d83838 11 17.76 9.4 angry 19 6.4 2.9 2;E e84a24 0 17 0 10.6 7.6 7;E e84a24 -14 25 1 3.6 4.4 2.4;T e84a24 -9 18 0 1.4 -14 22 1 1.2;T a82c10 -14 26 3 0.9 -15.6 30 3 0.2;E e84a24 14 25 1 3.6 4.4 2.4;T e84a24 9 18 0 1.4 14 22 1 1.2;T a82c10 14 26 3 0.9 15.6 30 3 0.2;T e84a24 -3 23 1 0.8 -4 28 1 0.6;E f4f2ee -4 29 1 1.7 1.7 1.7;E 181418 -4 29 2.4 0.8 0.8 0.6;T e84a24 3 23 1 0.8 4 28 1 0.6;E f4f2ee 4 29 1 1.7 1.7 1.7;E 181418 4 29 2.4 0.8 0.8 0.6",
            "H e8c840 d83838 9.65 18.94 8.6 crazy 21 7.62 2.9 2.6;E e8c840 0 18 0 9.4 9.4 8.08;E f8f0d8 0 14 3.38 5.83 5.26 5.45;T a87c18 -4.3 12 -6.41 1 -6.2 12.6 -9.35 0.15;T a87c18 -4.3 18 -6.41 1 -6.2 18.6 -9.35 0.15;T a87c18 -4.3 24 -6.41 1 -6.2 24.6 -9.35 0.15;T a87c18 -8.08 12 -2.53 1 -11.65 12.6 -3.69 0.15;T a87c18 -8.08 18 -2.53 1 -11.65 18.6 -3.69 0.15;T a87c18 -8.08 24 -2.53 1 -11.65 24.6 -3.69 0.15;T a87c18 -8.08 12 2.53 1 -11.65 12.6 3.69 0.15;T a87c18 -8.08 18 2.53 1 -11.65 18.6 3.69 0.15;T a87c18 -8.08 24 2.53 1 -11.65 24.6 3.69 0.15;T a87c18 8.08 12 2.53 1 11.65 12.6 3.69 0.15;T a87c18 8.08 18 2.53 1 11.65 18.6 3.69 0.15;T a87c18 8.08 24 2.53 1 11.65 24.6 3.69 0.15;T a87c18 8.08 12 -2.53 1 11.65 12.6 -3.69 0.15;T a87c18 8.08 18 -2.53 1 11.65 18.6 -3.69 0.15;T a87c18 8.08 24 -2.53 1 11.65 24.6 -3.69 0.15;T a87c18 4.3 12 -6.41 1 6.2 12.6 -9.35 0.15;T a87c18 4.3 18 -6.41 1 6.2 18.6 -9.35 0.15;T a87c18 4.3 24 -6.41 1 6.2 24.6 -9.35 0.15;T e8c840 0 26 0 2 0 31 -2 0.4",
            "H f8801c 2a2a32 7.26 18.96 8.4 happy 19.6 5.59 2.9 2.6;E f8801c 0 18 0 7 9.6 6.02;L f4f2ee 0 0 0.86 11.7 5.43 14.3 6.61;L f4f2ee 0 0 0.86 22.7 6.25 25.3 4.7;T f8801c 0 27 -1 2.4 0 33 -4 0.6;X f8801c -9 -7.6 -2 16 -9 24 -9 8;X f8801c -3.4 -2.4 -4 17 -9 23 -8 17 -5 16 -4.5 12 -4.5 12;X f8801c -3.4 -2.4 4 17 9 23 8 17 5 16 4.5 12 4.5 12",
            "H 8a5a48 2a2a32 9.65 18.94 8.6 sleepy 22.4 7.73 2.9 2.1;E 8a5a48 0 18 0 9.4 9.4 8.08;E b88a74 0 15.6 6.6 6 3.4 3;T f4eedc -2 14 9 1 -2.4 8.4 9.4 0.35;T f4eedc 2 14 9 1 2.4 8.4 9.4 0.35;E 3a2018 0 17.6 9.4 1.6 1 0.8",
            "H 9a7a58 d83838 8.86 18.94 8.6 none 19.88 6.9 2.9 2.6;E 9a7a58 0 18 0 8.6 9.4 7.4;E c8ac88 0 14 3.1 5.33 5.26 4.99;E e8d8b8 0 20 4.6 7 5.6 4;E 5a3c24 -3.2 20.6 7.6 2.6 1.8 1.2;E 141010 -3 20.6 8.7 1 0.9 0.5;E f4f2ee -3.3 21 9.1 0.3 0.3 0.2;E 5a3c24 3.2 20.6 7.6 2.6 1.8 1.2;E 141010 3 20.6 8.7 1 0.9 0.5;E f4f2ee 2.7 21 9.1 0.3 0.3 0.2;E 2a1810 0 18 9 1.4 1 0.8;T 3a1c14 -2 15.8 8 0.3 0 15 8.6 0.3 2 15.8 8 0.3",
            "H 5a3418 d83838 10.3 17.8 9 none 18.6 5.65 2.9 2.6;B 7a4a28 0 17 0 10 8 6;B 1c2c38 -1.4 17.6 6 7 5.8 0.4;E 78f0c8 -4.2 19.4 6.6 1.6 1.9 0.5;T 6a6a76 -1 25 0 0.5 -7 34 0 0.4;E e02828 -7 34.4 0 1 1 1;E 78f0c8 1.4 19.4 6.6 1.6 1.9 0.5;T 6a6a76 1 25 0 0.5 7 34 0 0.4;E e02828 7 34.4 0 1 1 1;T 78f0c8 -4.4 15.4 6.8 0.5 -1.4 13.8 6.9 0.5 1.6 15.4 6.8 0.5;E d8c080 7.8 20 6.2 1 1 0.5;E d8c080 7.8 16 6.2 1 1 0.5",
            "H 44485a d83838 10.3 17.7 10 shades 19 3.6 2.9 2;B 44485a 0 17 0 10 7 3;B 22242e 0 18 3 7 5 0.4;B e84848 -8.6 19 3.4 0.9 2.4 0.3;B e84848 -8.6 19 3.4 2.4 0.9 0.3;E 40c860 8 20.6 3.2 0.9 0.9 0.6;E e8c030 9 18.6 3.2 0.9 0.9 0.6;E 4080f0 7 17.4 3.2 0.9 0.9 0.6",
            "H 2a5aa8 d83838 8.3 19 9 happy 21 4 2.9 2.6;B 2a5aa8 0 19 0 8 10 3.4;B f4eedc 0.8 19 0 8 9.2 3;B 2a5aa8 0 19 3.4 8 10 0.5;B f0c848 0 27 4 6 0.5 0.15;B f0c848 0 11 4 6 0.5 0.15;B c82838 4 7.6 1 1 2.4 0.15",
            "H f4f2ee d83838 8.3 17.8 9 crazy 19 7.65 2.9 2.6;B f4f2ee 0 17 0 8 8 8;E 181820 -5 23 8 1.3 1.3 0.5;E 181820 5 23 8 1.3 1.3 0.5;E 181820 -5 11 8 1.3 1.3 0.5;E 181820 5 11 8 1.3 1.3 0.5;E 181820 8 21 -4 0.5 1.3 1.3;E 181820 8 17 0 0.5 1.3 1.3;E 181820 8 13 4 0.5 1.3 1.3;E 181820 0 25 0 1.8 0.5 1.8",
            "H d8283c d83838 8.7 17.8 9 cute 21 6.65 2.9 2.6;B d8283c 0 17 0 8.4 8 7;B ffd23f 0 17 0 8.6 1.2 7.2;B ffd23f -5.6 17 0 1.1 8.2 7.2;E ffd23f -2.4 27 0 2.2 1.5 0.9;E ffd23f 2.4 27 0 2.2 1.5 0.9;E ffd23f 0 27 0.3 0.9 0.9 0.9",
            "H 2aa0a8 d83838 9.9 16.7 9 happy 18 4.05 2.9 2.6;B 2aa0a8 0 16 0 9.6 7 4.4;T c8ccd4 -4 23 0 0.9 -3.4 27 0 0.9 3.4 27 0 0.9 4 23 0 0.9;B c8ccd4 0 21 4.5 9.7 0.4 0.2;B e8e8f0 0 21 4.8 1.4 1.4 0.3",
            "H c8ccd4 d83838 6.3 19 8 crazy 19 4.65 2.9 2.2;B 2a2e3a 0 18 0 6 10 5;B e87c20 0 23.4 0 6.15 4.6 5.15;B c8ccd4 0 29 0 2.4 1.2 2.4;B f4f2ee 0 25 5.4 1.8 0.5 0.15;B f4f2ee 0 25 5.4 0.5 1.8 0.15",
            "H 24242c d83838 6.3 19 9 cute 22 2.2 2.9 2.2;B 24242c 0 20 0 6 11 1.6;B 58b8f0 0 20 1.6 5 9.4 0.3;B 24242c 0 29 2 2 0.6 0.2;E e02848 3.6 31 0 2.4 2.4 1",
            "H c8ccd8 d83838 9.9 17.14 9 shades 18.4 4.65 2.9 2.6;B c8ccd8 0 16.4 0 9.6 7.4 5;B 3a3c48 0 23.9 0 7 0.2 3.4;X d89848 -2.2 -1 -5 23 5 23 6 28 3 31 -3 31 -6 28;X d89848 1 2.2 -5 23 5 23 6 28 3 31 -3 31 -6 28;B 30323c 10 18 0 0.7 2 1.4",
            "H e0e2e8 d83838 11.3 17.76 9.4 happy 19.4 5.4 2.9 2.1;B e0e2e8 0 17 0 11 7.6 5;B 303644 -2 17 5 7.6 5.8 0.3;B a8acb8 8.4 17 5 2 6 0.4;E 3a3e4a 8.4 21 5.6 0.9 0.9 0.5;E 3a3e4a 8.4 18.6 5.6 0.9 0.9 0.5;E 3a3e4a 8.4 16.2 5.6 0.9 0.9 0.5",
            "H 3a78c8 d83838 9.25 17.44 8.2 happy 18.28 8.47 2.9 2.6;E 3a78c8 0 16.6 0 9 8.4 9;T 3a78c8 7 14 0 2.4 12 17 0 1.6 13.6 23 0 1.1;T 3a78c8 -7 21 0 1.4 -13 19 0 1.4 -12 12 0 1.4 -7 11 0 1.4;L f4f2ee 0 0 1 23.6 6 25 4.6 26 0;E f0c030 0 27 0 2 2 2;L f4f2ee 0 0 1 10.95 6.81 11.85 7.57",
            "H f4f2ee d83838 8.3 16.8 8 sleepy 19 7.65 2.9 2.6;L f4f2ee 0 0 1 8 7 9 8 24 8;L 6a3c20 0 0 1 23 7.6 23.8 0;T f4f2ee 7 21 0 1.4 12 20 0 1.4 12.4 13 0 1.4 7 12 0 1.4;T d8dce8 -2 25 0 0.9 0 29 0 0.7 -2 33 0 0.3;T d8dce8 3 25 0 0.8 1.6 28 0 0.6 3 31 0 0.3;L d8283c 0 0 1 10.3 8.15 11.7 8.15",
            "H f2e4c8 d83838 6.3 17.57 8 cute 18.6 5.65 2.9 2.2;L f2e4c8 0 0 1 8 6 24 6 25 4 25.4 0;L b89858 0 0 1 8 8.6 9.6 8;T 2a2420 0 25 0 0.5 0 27 0 0.4;T ff9a18 0 28 0 1.9 0.4 31 0 1.2 0 34.4 0 0.2;E ffe878 0 28.6 0.6 1 1.5 1;T fff4dc -4.68 25 2.7 1 -5.2 22 3 0.7;T fff4dc 3.47 25 4.14 1 3.86 20 4.6 0.7;T fff4dc 4.68 25 -2.7 1 5.2 20 -3 0.7",
            "H b8bcc8 d83838 6.96 18.45 8 crazy 20 6.17 2.9 2.2;L b8bcc8 0 0 1 8 7 12 5;L 7a3ac0 0 0 1 12 5 17 7 23 5.6 27 4;L b8bcc8 0 0 1 27 4.4 31 2 31.4 0;E ff6ab0 -3 25 4.6 2 2.6 1.4;E ff6ab0 3 15 4.6 2.2 2.86 1.4;E ff6ab0 2 23 4.6 1.4 1.82 1.4",
            "H 8a98a8 d83838 8.82 17.35 8 angry 18.4 8.34 2.9 2.6;L 8a98a8 0 0 1 8 7 24 9.6 25 9.8;L 4a5260 0 0 1 24 9 24.4 0;T c8ccd4 -9.8 23 0 0.6 -8 30 0 0.6 0 33 0 0.6 8 30 0 0.6 9.8 23 0 0.6;L 6a7888 0 0 1 11.55 7.73 12.45 7.87;L 6a7888 0 0 1 20.55 9.19 21.45 9.34",
            "H f4f2ee d83838 7.1 19 8 shades 17 8.05 2.9 2.4;L f4f2ee 0 0 1 8 5 12 8 17 8.4 22 4.4 25 3.6 29 5 32 3.6 33 0;L d82030 0 0 1 22 4.55 23.2 4.23;L d82030 0 0 1 24.4 3.91 25.6 3.96",
            "H f2f0ea d83838 9.65 18.94 8.6 happy 19.88 8.86 2.9 2.6;E f2f0ea 0 18 0 9.4 9.4 9.4;E 20222a -4.93 25 3.45 2.3 2.3 1.38;E 20222a 6.02 24 3.47 2.3 2.3 1.38;E 20222a -7.89 14 2.11 2.3 2.3 1.38;E 20222a 7.53 13 1.33 2.3 2.3 1.38;E 20222a -6.75 20 -5.67 2.3 2.3 1.38;E 20222a 5.77 19 -6.87 2.3 2.3 1.38;E 20222a 0 26 -4.74 2.3 2.3 1.38;E 20222a 0 27.4 0 2.3 2.3 1.38;E 20222a 0 11 -6.02 2.3 2.3 1.38",
            "H e87018 d83838 9.65 18.94 8.6 angry 19.88 8.86 2.9 2.6;E e87018 0 18 0 9.4 9.4 9.4;L 2a1a10 0 0 1 24.35 7.08 24.85 6.59;T 2a1a10 0 27.4 0 0.35 -7 24 6 0.35 -8.4 17 5 0.35 -6 10 5 0.35;T 2a1a10 0 27.4 0 0.35 7 24 6 0.35 8.4 17 5 0.35 6 10 5 0.35",
            "H 30a8e0 d83838 9.65 18.94 8.6 crazy 20 5.4 2.9 2.2;E 30a8e0 0 18 0 9.4 9.4 4.4;E f4f2ee 0 18 2.4 6.4 6.4 2.8;E 30a8e0 0 18 -4 3 3 2;T f4f2ee 0 27 0 0.25 3 33 0 0.25 7 30 0 0.25",
            "H d82828 d83838 10.6 14.54 8.6 happy 17 3.8 2.49 2;E d82828 0 14 0 6 5.4 3.6;T d82828 -7 26 0 3.4 -7 16 0 3.4 -4 10.6 0 3.4 0 9.6 0 3.4 4 10.6 0 3.4 7 16 0 3.4 7 26 0 3.4;L c8ccd4 -7 0 1 26 3.6 31 3.6 31.4 0;L c8ccd4 7 0 1 26 3.6 31 3.6 31.4 0",
            "H 7a3ac8 d83838 6.3 19 8 happy 19 5.65 2.9 2.3;L 7a3ac8 0 0 1 8 6 25 6 32 1.2 33 0;L 2a1848 0 0 1 10.5 6.15 11.5 6.15;L 2a1848 0 0 1 23.5 6.15 24.5 6.15",
            "H ffc828 d83838 5.7 18.25 8.4 cute 20 5.05 2.7 2.2;L ffc828 0 0 1 10 5.4 25 5.4;L ff8aa8 0 0 1 8 5.2 10 5.4;L c8ccd4 0 0 1 10 5.7 12.4 5.7;L e8c090 0 0 1 25 5.4 30 2;L 30303a 0 0 1 30 2 32.6 0",
            "H 30b8a0 d83838 8 17.17 7.6 angry 18.6 1.85 2.69 1.9;E 30b8a0 -4.4 12 0 4.6 4.4 2;E 30b8a0 4.4 12 0 4.6 4.4 2;E c8d0dc 0 19 0 5.4 6 2.2;X c8d0dc -1 1 -1 20 -9 36 -5 34 2 20;X b0b8c4 -1.4 0.6 1 20 9 36 5 34 -2 20;E 5a606c 0 20 2.4 1.2 1.2 0.6",
            "H e8b830 d83838 8.6 19 8 shades 23 4.23 2.9 2;L e8b830 0 0 0.5 16 3 18 8 24 9.4 28 8 30 3 30.4 0;B e8b830 0 13 0 2 5 1.6;B e8b830 3.4 10.4 0 2 1 1.4;B e8b830 3 14 0 1.6 1 1.4;E 6a4a08 0 27.6 4 2 1.4 0.6",
            "H e0a828 d83838 8.7 16.74 8.6 happy 19.4 4.05 2.9 2.6;B e0a828 0 16 0 8.4 7.4 4.4;T c8ccd4 -5 23 0 1.6 -5 30 0 1.6 0 33 0 1.6 5 30 0 1.6 5 23 0 1.6;E 4a3408 0 11 4.4 1.3 1.3 0.4;B 4a3408 0 9.8 4.4 0.5 1.2 0.3",
            "H d83848 d83838 9.9 19 9.4 none 20.92 3.57 2.9 2.6;E d83848 0 19 0 9.6 9.6 4;E f8f6ee 0 19 2.2 8 8 2.4;E 30303a 0 25.6 4.4 0.4 0.4 0.3;E 30303a 3.3 24.72 4.4 0.4 0.4 0.3;E 30303a 5.72 22.3 4.4 0.4 0.4 0.3;E 30303a 6.6 19 4.4 0.4 0.4 0.3;E 30303a 5.72 15.7 4.4 0.4 0.4 0.3;E 30303a 3.3 13.28 4.4 0.4 0.4 0.3;E 30303a 0 12.4 4.4 0.4 0.4 0.3;E 30303a -3.3 13.28 4.4 0.4 0.4 0.3;E 30303a -5.72 15.7 4.4 0.4 0.4 0.3;E 30303a -6.6 19 4.4 0.4 0.4 0.3;E 30303a -5.72 22.3 4.4 0.4 0.4 0.3;E 30303a -3.3 24.72 4.4 0.4 0.4 0.3;T 22222a 0 19 4.8 0.55 0 24 4.8 0.3;T 22222a 0 19 4.9 0.7 4 19 4.9 0.4;E f0c030 -6 29 0 3 2.4 2.4;E 181418 -2.2 20.6 4.9 1 1.3 0.4;E f0c030 6 29 0 3 2.4 2.4;E 181418 2.2 20.6 4.9 1 1.3 0.4;T 7a1c28 -2 15.6 4.8 0.35 0 14.6 5 0.35 2 15.6 4.8 0.35",
            "H e8e0d0 d83838 4.8 19 8 cute 16.6 3.9 2 1.9;L e8e0d0 0 0 1 8 4 22 4.4;L 7a48d0 0 0 1 19 11 22 10.4 27 7.4 31 1.4 31.4 0;T c8ccd4 0 31 0 0.6 0 35 0 0.4;E 7a48d0 0 19.4 10 2 1.6 2;E 7a48d0 7.07 19.4 7.07 2 1.6 2;E 7a48d0 10 19.4 0 2 1.6 2;E 7a48d0 7.07 19.4 -7.07 2 1.6 2;E 7a48d0 0 19.4 -10 2 1.6 2;E 7a48d0 -7.07 19.4 -7.07 2 1.6 2;E 7a48d0 -10 19.4 -0 2 1.6 2;E 7a48d0 -7.07 19.4 7.07 2 1.6 2",
            "H 3a3a44 d83838 13 18.66 7 angry 20 2.4 2.9 2.6;E b8bcc8 0 18 -1 6.6 6.6 2.4;T 24242a -7 11 0 3.8 -9.6 18 0 3.8 -7 25 0 3.8 0 28 0 3.8 7 25 0 3.8 9.6 18 0 3.8 7 11 0 3.8 0 8.4 0 3.8 -7 11 0 3.8",
            "H 2a2c34 e8b020 6.3 19 8 crazy 21.4 6 2.4 1.9;B 2a2c34 0 20 0 6 12 4.4;E e83030 0 28 4 3.4 3.4 1;E f0c020 0 20 4 3.4 3.4 1;E 30c850 0 12 4 3.4 3.4 1",
            "H d82820 d83838 6.7 19 8 shades 19.6 6.05 2.9 2.2;L d82820 0 0 1 8 8 10 6.4 23 6.4 24 7.6 26 6 29 3 29.4 0;B d82820 0 30 0 1.6 1 1.6;L b01c18 -7 0 1 15 2.6 19 2.6;L b01c18 7 0 1 15 2.6 19 2.6;L f0c030 0 0 1 23.2 6.79 24 7.75",
            "H b8e4f8 d83838 9.45 19 8 happy 21 8.8 2.9 2.6;E b8e4f8 0 20 0 9.2 9.2 9.2;L 8a4a20 0 0 1 8 8.4 12.6 7;E f4f2ee 0 15 8 0.5 0.5 0.5;E f4f2ee 5.4 16.5 -5.9 0.5 0.5 0.5;E f4f2ee -7.97 18 0.7 0.5 0.5 0.5;E f4f2ee 6.35 19.5 4.87 0.5 0.5 0.5;E f4f2ee -1.39 21 -7.88 0.5 0.5 0.5;E f4f2ee -4.29 22.5 6.75 0.5 0.5 0.5;E f4f2ee 7.73 24 -2.08 0.5 0.5 0.5;E f4f2ee -7.1 25.5 -3.69 0.5 0.5 0.5;E f4f2ee 2.75 27 7.51 0.5 0.5 0.5;E f4f2ee 3.05 15 -7.4 0.5 0.5 0.5;E f4f2ee -7.24 16.5 3.39 0.5 0.5 0.5;E f4f2ee 7.63 18 2.39 0.5 0.5 0.5;E f4f2ee -4.01 19.5 -6.92 0.5 0.5 0.5;E f4f2ee -1.71 21 7.81 0.5 0.5 0.5;E f4f2ee 6.54 22.5 -4.6 0.5 0.5 0.5;E f4f2ee -7.93 24 -1.02 0.5 0.5 0.5;B f0c848 0 10 7.8 3.6 1.2 0.4",
            "H 4a5870 d83838 4.4 19 9 sleepy 20 2.65 1.8 1.8;B 4a5870 0 19 0 3.4 10 3;B 4a5870 0 25.6 0 9 1.6 2;T 4a5870 -11 17 0 1.4 -9 11 0 2.6 0 8.6 0 3 9 11 0 2.6 11 17 0 1.4;T c8a848 0 29 0 1 -3 32 0 1 0 35 0 1 3 32 0 1 0 29 0 1",
            "H b88a50 d83838 8.9 18.9 9 cute 19.4 6.05 2.9 2.6;B b88a50 0 18 0 8.6 9 6.4;X a87a40 -6 6 -8.6 27 -13 29 -12 30 -6 27.4;X a87a40 -6 6 8.6 27 13 29 12 30 6 27.4;B d8b880 0 25 6.4 1.6 2 0.2;B d8b880 0 27.1 0 1.6 0.15 6.5",
            "H 3f9a3c d83838 7.3 19 9 happy 20.4 4.2 2.9 2.1;E f0bc20 0 19 0 7 7 4.4;E f4f2ee 0 27.8 -1 3 3 1.2;E f4f2ee 4.4 26.62 -1 3 3 1.2;E f4f2ee 7.62 23.4 -1 3 3 1.2;E f4f2ee 8.8 19 -1 3 3 1.2;E f4f2ee 7.62 14.6 -1 3 3 1.2;E f4f2ee 4.4 11.38 -1 3 3 1.2;E f4f2ee 0 10.2 -1 3 3 1.2;E f4f2ee -4.4 11.38 -1 3 3 1.2;E f4f2ee -7.62 14.6 -1 3 3 1.2;E f4f2ee -8.8 19 -1 3 3 1.2;E f4f2ee -7.62 23.4 -1 3 3 1.2;E f4f2ee -4.4 26.62 -1 3 3 1.2;T 3f9a3c 0 12 -2 1.4 0 8 -2 1.2;T 3f9a3c 0.4 9 0 0.4 4 11 0 1.5 8 10.4 0 0.2",
            "H 2f7a30 d83838 8.83 18.7 9 cute 19 8.22 2.9 2.6;L c81844 0 0 1 11 4 15 8 22 9 25 7.6;E e0285a 2.61 25 5.4 3.4 4 3.4;E e0285a 5.85 25 1.33 3.4 4 3.4;E e0285a 4.69 25 -3.75 3.4 4 3.4;E e0285a -0.01 25 -6 3.4 4 3.4;E e0285a -4.7 25 -3.74 3.4 4 3.4;E e0285a -5.85 25 1.34 3.4 4 3.4;E e0285a -2.6 25 5.41 3.4 4 3.4;E a81038 0 27.6 0 4 3 4;T 2f7a30 0 12 0 1.6 0 8 0 1.4;T 3f9a3c 0.4 12 0 0.4 6 14 0 1.5 12 13.4 0 0.2",
            "H 7a5030 d83838 8.1 17.9 8 angry 20 7.45 2.9 2.6;L 7a5030 0 0 1 8 9.4 11 7.8 25 7.8 26 8.2;L d8b078 0 0 1 25.6 7.6 26.8 6.6 27 0;L a87c48 0 0 1 27 5.4 27.1 5;L a87c48 0 0 1 27 3 27.1 2.6;T 7a5030 6 20 0 1.6 11 24 0 1 12 28 0 0.5;T 3f9a3c 0.4 28 0 0.4 3 30 0 1.5 6 29.4 0 0.2;E e8a030 -7.4 13 4 2.6 1 2",
            "H 6a4428 d83838 6 19 8.4 happy 24 6.77 2.9 2.6;L 6a4428 0 0 1 8 5 21 4.6;E 3a8a34 0 25 0 8 6.8 7.2;E 48a040 -7 22 0 5 4.25 4.5;E 48a040 7 22 0 5 4.25 4.5;E 3a8a34 -4 30 0 5 4.25 4.5;E 3a8a34 4 30 0 5 4.25 4.5;E 3a8a34 0 33 0 4 3.4 3.6",
            "H 6a4020 d83838 7.42 19 8 sleepy 19 7.58 2.9 2.6;L 6a4020 0 0 1 8 4 14 8 22 6.6 28 3 30 0;E 8a5830 0 11 6 2 1.2 2;E 8a5830 4.24 11 4.24 2 1.2 2;E 8a5830 6 11 0 2 1.2 2;E 8a5830 4.24 11 -4.24 2 1.2 2;E 8a5830 0 11 -6 2 1.2 2;E 8a5830 -4.24 11 -4.24 2 1.2 2;E 8a5830 -6 11 -0 2 1.2 2;E 8a5830 -4.24 11 4.24 2 1.2 2;E 8a5830 7.25 15 2.94 2 1.2 2;E 8a5830 7.21 15 -3.05 2 1.2 2;E 8a5830 2.94 15 -7.25 2 1.2 2;E 8a5830 -3.05 15 -7.21 2 1.2 2;E 8a5830 -7.25 15 -2.94 2 1.2 2;E 8a5830 -7.21 15 3.05 2 1.2 2;E 8a5830 7.12 19 -0.1 2 1.2 2;E 8a5830 4.96 19 -5.11 2 1.2 2;E 8a5830 -0.1 19 -7.12 2 1.2 2;E 8a5830 -5.11 19 -4.96 2 1.2 2;E 8a5830 -7.12 19 0.1 2 1.2 2;E 8a5830 5.59 23 2.17 2 1.2 2;E 8a5830 5.49 23 -2.42 2 1.2 2;E 8a5830 2.17 23 -5.59 2 1.2 2;E 8a5830 -2.42 23 -5.49 2 1.2 2;E 8a5830 -5.59 23 -2.17 2 1.2 2;E 8a5830 -5.49 23 2.42 2 1.2 2;E 8a5830 4.2 26 -0.12 2 1.2 2;E 8a5830 2.88 26 -3.06 2 1.2 2;E 8a5830 -0.12 26 -4.2 2 1.2 2;E 8a5830 -3.06 26 -2.88 2 1.2 2;E 8a5830 -4.2 26 0.12 2 1.2 2;E 8a5830 -2.88 26 3.06 2 1.2 2;E 8a5830 0.12 26 4.2 2 1.2 2;E 8a5830 3.06 26 2.88 2 1.2 2",
            "H 58a834 d83838 10.3 19 8 cute 20 1.25 2.9 2.6;X 58a834 -1.6 1.6 0 33 7 27 10 19 8 12 3 8 -3 8 -8 12 -10 19 -7 27;T 3a7820 0 9 1.8 0.6 0 31 1.8 0.25;T 3a7820 0 13 1.8 0.4 -6 17 1.7 0.2;T 3a7820 0 13 1.8 0.4 6 17 1.7 0.2;T 3a7820 0 18 1.8 0.4 -6 22 1.7 0.2;T 3a7820 0 18 1.8 0.4 6 22 1.7 0.2;T 3a7820 0 23 1.8 0.4 -6 27 1.7 0.2;T 3a7820 0 23 1.8 0.4 6 27 1.7 0.2",
            "H 3a98e8 d83838 8.1 19 8 happy 17 8.32 2.9 2.6;L 3a98e8 0 0 1 8 4 10 8 15 9.4 21 7 27 3 32 0.6 33 0;E d8f0ff -4 19 6.6 1.2 3 0.6",
            "H ff6a10 d83838 7.8 19 8 angry 18 7.4 2.9 2.6;L ff6a10 0 0 0.8 8 5 11 8.6 16 9 22 6 27 3.4 33 0;L ffc020 0 2.4 0.8 9 4 13 6.4 18 5.4 24 2 26 0;T ff6a10 -6 18 0 2 -10 26 0 0.3;T ff6a10 6 20 0 2 9 29 0 0.3",
            "H d8f0ff d83838 8 19 8 cute 20.4 3.8 2.9 2;E d8f0ff 0 19 0 6.6 6.6 3.6;T b8dcf8 0 19 0 1.4 0 31 0 0.8;T b8dcf8 0 27 0 0.7 -2.58 30.06 0 0.4;T b8dcf8 0 27 0 0.7 2.58 30.06 0 0.4;T b8dcf8 0 19 0 1.4 10.39 25 0 0.8;T b8dcf8 6.93 23 0 0.7 8.29 26.76 0 0.4;T b8dcf8 6.93 23 0 0.7 10.87 22.3 0 0.4;T b8dcf8 0 19 0 1.4 10.39 13 0 0.8;T b8dcf8 6.93 15 0 0.7 10.87 15.7 0 0.4;T b8dcf8 6.93 15 0 0.7 8.29 11.24 0 0.4;T b8dcf8 0 19 0 1.4 0 7 0 0.8;T b8dcf8 0 11 0 0.7 2.58 7.94 0 0.4;T b8dcf8 0 11 0 0.7 -2.58 7.94 0 0.4;T b8dcf8 0 19 0 1.4 -10.39 13 0 0.8;T b8dcf8 -6.93 15 0 0.7 -8.29 11.24 0 0.4;T b8dcf8 -6.93 15 0 0.7 -10.87 15.7 0 0.4;T b8dcf8 0 19 0 1.4 -10.39 25 0 0.8;T b8dcf8 -6.93 23 0 0.7 -10.87 22.3 0 0.4;T b8dcf8 -6.93 23 0 0.7 -8.29 26.76 0 0.4",
            "H 5a4038 d83838 7.78 17.35 8 angry 17.6 8.77 2.9 2.6;L 5a4038 0 0 1 8 11 25 4.6;L ff7a18 0 0 1 24.6 4.6 25.6 3.6 26 0;T ff9a20 2 25 3 1.2 4 18 7 0.9 5 12 8.6 0.6;T ff9a20 -3 25 2 1 -6 19 6 0.6;E a8a0a4 0 30 0 2.6 2.6 2.6;E a8a0a4 2 34 0 3.4 3.4 3.4;E a8a0a4 -1 39 0 4 4 4",
            "H e0b060 d83838 9 19 10.6 shades 21 7.81 2.9 2.6;E e0b060 0 19 0 8.4 8.4 8.4;L c8904a 0 0 1 13.3 6.32 14.7 7.37;L c8904a 0 0 1 22.7 7.69 24.1 6.82;E b8a478 0 21.4 12 2.2 0.8 2.2;E d8c8a0 2.98 21.31 11.7 2.2 0.8 2.2;E b8a478 5.81 21.06 10.81 2.2 0.8 2.2;E d8c8a0 8.35 20.66 9.38 2.2 0.8 2.2;E b8a478 10.48 20.12 7.48 2.2 0.8 2.2;E d8c8a0 12.07 19.48 5.21 2.2 0.8 2.2;E b8a478 13.06 18.76 2.67 2.2 0.8 2.2;E d8c8a0 13.4 18 0 2.2 0.8 2.2;E b8a478 13.06 17.24 -2.67 2.2 0.8 2.2;E d8c8a0 12.07 16.52 -5.21 2.2 0.8 2.2;E b8a478 10.48 15.88 -7.48 2.2 0.8 2.2;E d8c8a0 8.35 15.34 -9.38 2.2 0.8 2.2;E b8a478 5.81 14.94 -10.81 2.2 0.8 2.2;E d8c8a0 2.98 14.69 -11.7 2.2 0.8 2.2;E b8a478 0 14.6 -12 2.2 0.8 2.2;E d8c8a0 -2.98 14.69 -11.7 2.2 0.8 2.2;E b8a478 -5.81 14.94 -10.81 2.2 0.8 2.2;E d8c8a0 -8.35 15.34 -9.38 2.2 0.8 2.2;E b8a478 -10.48 15.88 -7.48 2.2 0.8 2.2;E d8c8a0 -12.07 16.52 -5.21 2.2 0.8 2.2;E b8a478 -13.06 17.24 -2.67 2.2 0.8 2.2;E d8c8a0 -13.4 18 -0 2.2 0.8 2.2;E b8a478 -13.06 18.76 2.67 2.2 0.8 2.2;E d8c8a0 -12.07 19.48 5.21 2.2 0.8 2.2;E b8a478 -10.48 20.12 7.48 2.2 0.8 2.2;E d8c8a0 -8.35 20.66 9.38 2.2 0.8 2.2;E b8a478 -5.81 21.06 10.81 2.2 0.8 2.2;E d8c8a0 -2.98 21.31 11.7 2.2 0.8 2.2",
            "H 2a70d0 d83838 9.65 18.94 8.6 happy 19.88 8.86 2.9 2.6;E 2a70d0 0 18 0 9.4 9.4 9.4;E 48a848 -6.62 23 3.82 3.4 3.4 2.04;E 48a848 -8.84 19 1.56 2.6 2.6 1.56;E 48a848 8.04 15 2.92 3.6 3.6 2.16;E 48a848 8.55 21 0 2.4 2.4 1.44;E 48a848 2.79 22 -7.67 3.6 3.6 2.16;E 48a848 -3.82 13 -6.62 3 3 1.8;E 48a848 1.3 27 2.26 2.6 2.6 1.56;E 48a848 -0 28 0 2.4 2.4 1.44;L f4f2ee 0 0 1 26.6 3.6 27.8 2 28 0",
            "H e8eaf0 d83838 6.97 19 10 crazy 20 6.51 2.6 1.9;L e8eaf0 0 0 1 10 5 14 7 23 6.4 28 4;L d82830 0 0 1 28 4.2 32 2 35 0;X d82830 -1 1 -5.4 19 -11 9 -11 6 -5 11;X d82830 -1 1 5.4 19 11 9 11 6 5 11;E ff9a20 0 8.4 -3 3 2.4 3;E 5ac8f8 0 25.4 5 2 2 1",
            "H a8b0c0 d83838 8 19 12 cute 23 6.6 2.3 1.8;L a8b0c0 0 0 1 12 3 15 11 17 12 19 8 20 6;L 78e0c8 0 0 1 19 7 23 6.4 26 4 27 0;L a8b0c0 0 0 1 8 4 13 5;E ffe040 0 16 11.4 0.9 0.9 0.9;E ff5aa0 6.7 16 9.22 0.9 0.9 0.9;E 40d8ff 10.84 16 3.52 0.9 0.9 0.9;E ffe040 10.84 16 -3.52 0.9 0.9 0.9;E ff5aa0 6.7 16 -9.22 0.9 0.9 0.9;E 40d8ff 0 16 -11.4 0.9 0.9 0.9;E ffe040 -6.7 16 -9.22 0.9 0.9 0.9;E ff5aa0 -10.84 16 -3.52 0.9 0.9 0.9;E 40d8ff -10.84 16 3.52 0.9 0.9 0.9;E ffe040 -6.7 16 9.22 0.9 0.9 0.9",
            "H f8f8fc d83838 9 14.6 9 happy 16.4 5.47 2.9 2;E f8f8fc 0 14 1 7.4 6 5;T e83838 -11.6 15 0 1.2 -10.72 20.55 0 1.2 -8.2 25.25 0 1.2 -4.44 28.4 0 1.2 0 29.5 0 1.2 4.44 28.4 0 1.2 8.2 25.25 0 1.2 10.72 20.55 0 1.2 11.6 15 0 1.2;T f09020 -10 15 0.29 1.2 -9.24 19.78 0.29 1.2 -7.07 23.84 0.29 1.2 -3.83 26.55 0.29 1.2 0 27.5 0.29 1.2 3.83 26.55 0.29 1.2 7.07 23.84 0.29 1.2 9.24 19.78 0.29 1.2 10 15 0.29 1.2;T f0d028 -8.4 15 0.58 1.2 -7.76 19.02 0.58 1.2 -5.94 22.42 0.58 1.2 -3.21 24.7 0.58 1.2 0 25.5 0.58 1.2 3.21 24.7 0.58 1.2 5.94 22.42 0.58 1.2 7.76 19.02 0.58 1.2 8.4 15 0.58 1.2;T 38b848 -6.8 15 0.86 1.2 -6.28 18.25 0.86 1.2 -4.81 21.01 0.86 1.2 -2.6 22.85 0.86 1.2 0 23.5 0.86 1.2 2.6 22.85 0.86 1.2 4.81 21.01 0.86 1.2 6.28 18.25 0.86 1.2 6.8 15 0.86 1.2;T 3888e8 -5.2 15 1.15 1.2 -4.8 17.49 1.15 1.2 -3.68 19.6 1.15 1.2 -1.99 21.01 1.15 1.2 0 21.5 1.15 1.2 1.99 21.01 1.15 1.2 3.68 19.6 1.15 1.2 4.8 17.49 1.15 1.2 5.2 15 1.15 1.2;E f4f2ee -10 14 1 4 3.4 3.4;E f4f2ee 10 14 1 4 3.4 3.4",
            "H e0ac80 2a2a32 6.5 19 9 happy 25.4 6.18 2.9 2.3;E e0ac80 0 24.4 0 7.4 7 6.6;L f4f2ee 0 0 0.75 9 5.6 16 6.4 19 4.48;L f4f2ee 0 0 1 30 4.8 34 4.8;E f4f2ee 0 35 0 6 3 5.4;T 5a3418 -3.6 21.6 6 0.7 0 22.6 6.8 1 3.6 21.6 6 0.7;E 30303a 0 17 5 0.6 0.6 0.4;E 30303a 0 14 5 0.6 0.6 0.4;E 30303a 0 11 5 0.6 0.6 0.4",
            "H c8906a 2a2a32 6.5 19 9 angry 25.4 6.18 2.9 2.3;E c8906a 0 24.4 0 7.4 7 6.6;L b02828 0 0 0.75 9 5.6 16 6.4 19 4.48;L 22222a 0 0 1 29 8.4 30 8.4;L 22222a 0 0 0.9 30 6.4 34 4.6 34.6 0;E f4f2ee 0 32 5.4 1.3 1.3 0.6;B 22222a -3 26 6.6 2 1.6 0.3;T 22222a -7 28.6 2 0.3 3 30 5 0.3;B e0b030 0 12 5 6 0.9 0.4",
            "H d89a6c 7a4a28 6.5 19 9 happy 25.4 6.18 2.9 2.3;E d89a6c 0 24.4 0 7.4 7 6.6;L 3a68b0 0 0 0.75 9 5.6 16 6.4 19 4.48;L d8b050 0 0 1 29.4 9.6 30.4 9.4;L d8b050 0 0 1 30 5.4 34 4.4 34.6 0;L b03030 0 0 1 30.4 5.6 31.6 5.4;B c83838 0 18 4.4 3 1.4 0.4",
            "H a86c44 2a2a32 6.5 19 9 cute 25.4 6.18 2.9 2.3;E a86c44 0 24.4 0 7.4 7 6.6;L f4f4f8 0 0 0.75 9 5.6 16 6.4 19 4.48;T 2a7ab0 -3 18.6 4.6 0.5 -3 14 5.4 0.5 0 11.6 5.6 0.5 3 14 5.4 0.5 3 18.6 4.6 0.5;E c8ccd4 0 11.4 5.8 1.2 1.2 0.5;E 2a1a10 0 30 -1 7.8 3.4 6.6;E 2a1a10 0 33 -3 3 3 3",
            "H c89068 7a4a28 6.5 19 9 happy 25.4 6.18 2.9 2.3;E c89068 0 24.4 0 7.4 7 6.6;L f07818 0 0 0.75 9 5.6 16 6.4 19 4.48;L f4c818 0 0 1 28.6 8.2 29.4 8;L f4c818 0 0 1 29 7.2 32 5.6 34 2 34.4 0;B e8e8f0 0 14 4.6 5.6 0.6 0.4",
            "H b87c50 f4d030 6.5 19 9 shades 25.4 6.18 2.9 2.3;E b87c50 0 24.4 0 7.4 7 6.6;L 30b8c8 0 0 0.75 9 5.6 16 6.4 19 4.48;E f0d060 -5 30 -1 3.4 3.4 3.4;E f0d060 0 31.6 -1 4 4 4;E f0d060 5 30 -1 3.4 3.4 3.4;E f0d060 -7.4 27 -1 2.6 2.6 2.6;E f0d060 7.4 27 -1 2.6 2.6 2.6;E f0d060 0 29 -1 5 5 5;X ff7a50 -9 -7.6 8 8 13 18 11 34 7 20",
            "H e8b890 2a2a32 6.5 19 9 sleepy 25.4 6.18 2.9 2.3;E e8b890 0 24.4 0 7.4 7 6.6;L a8884c 0 0 0.75 9 5.6 16 6.4 19 4.48;L 8a6a38 0 0 1 29 8 30 8;L 8a6a38 0 0 0.9 29.6 6 33 4.6 33.6 0;L 3a2a18 0 0 1 30 6 31 5.7;T 4a3018 6 16 5 0.7 9 14 7 0.7;T d8b848 9 14 7 2 9.2 14 7.4 2",
            "H f0c098 d83838 6.5 19 9 crazy 25.4 6.18 2.9 2.3;E f0c098 0 24.4 0 7.4 7 6.6;L 24242c 0 0 0.75 9 5.6 16 6.4 19 4.48;T e82878 -2.7 29.6 0 2 -6 34 -1 0.3;T e82878 -1.8 29.6 0 2 -4 35 -1 0.3;T e82878 -0.9 29.6 0 2 -2 36 -1 0.3;T e82878 0 29.6 0 2 0 37 -1 0.3;T e82878 0.9 29.6 0 2 2 36 -1 0.3;T e82878 1.8 29.6 0 2 4 35 -1 0.3;T e82878 2.7 29.6 0 2 6 34 -1 0.3;E d82830 6 14 6 3.6 4.4 1;T c89048 7 15 6.6 0.8 13 21 6 0.8",
            "H e8b49c 8a4ab8 6.5 19 9 cute 25.4 6.18 2.9 2.3;E e8b49c 0 24.4 0 7.4 7 6.6;L b878b8 0 0 0.75 9 5.6 16 6.4 19 4.48;E d8d8e0 0 29 -1 8 4.6 7;E d8d8e0 0 34 -2 3.4 3 3.4;T b89830 -0.8 26 7.4 0.3 -3 28 7.4 0.3 -5.2 26 7 0.3 -3 23.6 7.4 0.3 -0.8 26 7.4 0.3;T b89830 0.8 26 7.4 0.3 3 28 7.4 0.3 5.2 26 7 0.3 3 23.6 7.4 0.3 0.8 26 7.4 0.3",
            "H d8a47c 7a4a28 6.5 19 9 sleepy 25.4 6.18 2.9 2.3;E d8a47c 0 24.4 0 7.4 7 6.6;L 6a7a50 0 0 0.75 9 5.6 16 6.4 19 4.48;E d8a47c -7.4 24 0 2 2 1.6;E c89068 -7.4 24 1.2 1.1 1.1 0.7;E d8a47c 7.4 24 0 2 2 1.6;E c89068 7.4 24 1.2 1.1 1.1 0.7;E e8e8ee -6 27 -2 3 3.4 3;E e8e8ee 6 27 -2 3 3.4 3;T e8e8ee -3.6 21.8 6 1 0 22.6 6.8 0.8 3.6 21.8 6 1;L 5a5a64 0 0 1 28.6 5.6 30.6 5.26 32.4 3.64 33.2 0.5;B 5a5a64 0 29 6.6 3.92 0.35 2.4;E 5a5a64 0 33.4 0 0.8 0.5 0.8",
            "H f0bc94 f070a0 6.5 19 9 cute 25.4 6.18 2.9 2.3;E f0bc94 0 24.4 0 7.4 7 6.6;L f06aa8 0 0 0.75 9 5.6 16 6.4 19 4.48;L f06aa8 0 0 1 8 10 15 6;L ffd23f 0 0 1 30.6 3.4 33 3.4;T ffd23f 0 32.8 2.89 1 0 35.8 3.23 0.25;T ffd23f 2.75 32.8 0.89 1 3.07 35.8 1 0.25;T ffd23f 1.7 32.8 -2.34 1 1.9 35.8 -2.61 0.25;T ffd23f -1.7 32.8 -2.34 1 -1.9 35.8 -2.61 0.25;T ffd23f -2.75 32.8 0.89 1 -3.07 35.8 1 0.25;E e8304a 0 32 3.4 0.9 0.9 0.5;E e8b840 -6.6 23 -2 3 6 3;E e8b840 6.6 23 -2 3 6 3;E e8b840 0 29 -1.6 7.8 4 6.6",
            "H d8986c e8b020 7.3 19 9 happy 25.4 6.18 2.9 2.3;E d8986c 0 24.4 0 7.4 7 6.6;L 7a2ab0 0 0 0.75 9 6.4 16 7.2 19 5.12;L ffd23f 0 0 1 30.2 5 32.6 5;T ffd23f 0 32.4 4.25 1 0 35.4 4.75 0.25;T ffd23f 4.04 32.4 1.31 1 4.52 35.4 1.47 0.25;T ffd23f 2.5 32.4 -3.44 1 2.79 35.4 -3.84 0.25;T ffd23f -2.5 32.4 -3.44 1 -2.79 35.4 -3.84 0.25;T ffd23f -4.04 32.4 1.31 1 -4.52 35.4 1.47 0.25;E e8304a 0 31.6 5 0.9 0.9 0.5;E f4f2ee 0 18 3.4 6.4 1.8 3;X c82030 -5.4 -4 -6 19 6 19 11 6 -11 6;T e8e0d0 -3 21 6 1.4 0 19 7 2 3 21 6 1.4",
            "H f4eee8 2a2a32 6.5 19 9 cute 25.4 6.18 2.9 2.3;E f4eee8 0 24.4 0 7.4 7 6.6;L f4f2ee 0 0 0.75 9 5.6 16 6.4 19 4.48;L 1c1c22 0 0 0.89 10.4 5.91 11.6 6.05;L 1c1c22 0 0 0.89 13.4 6.25 14.6 6.39;L 1c1c22 0 0 0.89 16.4 6.29 17.6 5.53;E 1c1c22 0 30.4 0 6 2.2 5.4;T 1c1c22 0 32 0 0.6 0.6 34 0 0.4",
            "H f8f0e8 d83838 6.5 19 9 crazy 25.4 6.18 2.9 2.3;E f8f0e8 0 24.4 0 7.4 7 6.6;L 30a860 0 0 0.75 9 5.6 16 6.4 19 4.48;E f07820 -7.6 28 -1 4 4 4;E f07820 -7.6 23 -1 3.4 3.4 3.4;E f07820 7.6 28 -1 4 4 4;E f07820 7.6 23 -1 3.4 3.4 3.4;E e82020 0 23.4 7.6 1.8 1.8 1.6;L 3860d0 0 0 1 30 4.8 31 4.8;L 3860d0 0 0 1 30.6 3 37.6 3;L f0d030 0 0 1 31.2 3.15 32.6 3.15;E f0d030 0 17 5.2 1.2 1.2 0.8;E e83838 0 13.4 5.2 1.2 1.2 0.8",
            "H e0a47c 7a4a28 6.5 19 9 angry 25.4 6.18 2.9 2.3;E e0a47c 0 24.4 0 7.4 7 6.6;L 7a5a3a 0 0 0.75 9 5.6 16 6.4 19 4.48;L a8b0bc 0 0 1 28 7.6 31 6 33 2.6 33.6 0;T f0e8d0 -6 28.5 0 1.7 -8 32 0 1.1 -9 36 0 0.3;T f0e8d0 6 28.5 0 1.7 8 32 0 1.1 9 36 0 0.3;T d89030 -6.6 25 2 1.6 -7.6 16 4 1.2 -7 11 4 0.6;T d89030 6.6 25 2 1.6 7.6 16 4 1.2 7 11 4 0.6",
            "H e8b488 2a2a32 6.5 19 9 angry 25.4 6.18 2.9 2.3;E e8b488 0 24.4 0 7.4 7 6.6;L b81c28 0 0 0.75 9 5.6 16 6.4 19 4.48;L 2a2a34 0 0 1 27.6 8.4 28.6 8.2;L 2a2a34 0 0 1 28 7.4 32 5 33 0;T e8c030 0 31 6 0.8 -5 37 5 0.3;T e8c030 0 31 6 0.8 5 37 5 0.3;B 2a2a34 0 13 0 6.6 1 5.2;T c8d0dc -6 10 -5 0.5 9 26 -7 0.4",
            "H c8885c 7a4a28 6.5 19 9 sleepy 25.4 6.18 2.9 2.3;E c8885c 0 24.4 0 7.4 7 6.6;L 8a5a30 0 0 0.75 9 5.6 16 6.4 19 4.48;L 6a4020 0 0 0.85 29.6 10.6 30.4 10.4;L 6a4020 0 0 0.85 30 5.6 35 4.6 35.4 0;L 30180c 0 0 0.85 30.6 5.6 32 5.4;E f0c838 0 16 5 1.4 1.4 0.5;L c82828 0 0 1 18 5.41 20 5.41;T c82828 3.3 19 3.3 1.1 5.31 14 3.53 0.8",
            "H f0c8a0 3fa64a 6.5 19 9 happy 25.4 6.18 2.9 2.3;E f0c8a0 0 24.4 0 7.4 7 6.6;L 2a9a44 0 0 0.75 9 5.6 16 6.4 19 4.48;T f0c8a0 -6.6 24 0 1.6 -11.6 28 0 0.2;T f0c8a0 6.6 24 0 1.6 11.6 28 0 0.2;L 2a9a44 0 0 1 30 6.6 34 3.6 40 0;E f0d040 0 40 0 1.2 1.2 1.2;L 6a3418 0 0 0.89 11.4 6.02 12.6 6.16",
            "H d89870 30b8a0 6.5 19 9 cute 25.4 6.18 2.9 2.3;E d89870 0 24.4 0 7.4 7 6.6;L 30b8a0 0 0 0.75 9 5.6 16 6.4 19 4.48;E c83c2c 0 29 -2 8.4 5 7;T c83c2c -6.6 28 -2 2.6 -8.6 18 -2 2 -6 11 -2 1;T c83c2c 6.6 28 -2 2.6 8.6 18 -2 2 6 11 -2 1;E a850d8 -2.4 17 4.2 2.2 2 1.4;E a850d8 2.4 17 4.2 2.2 2 1.4;E f07850 5 32 3 1.8 1.8 1",
            "H 8ab870 6a6a76 6.5 19 9 crazy 25.4 6.18 2.9 2.3;E 8ab870 0 24.4 0 7.4 7 6.6;L 6a5a8a 0 0 0.75 9 5.6 16 6.4 19 4.48;T 4a3424 -3 30 2 1.6 -6 33 0 0.4;T 4a3424 1 31 0 1.6 2 34.6 1 0.4;B 4a6a3a 4 28.4 5.4 2 0.3 0.3;B 2a3a20 3 28.4 5.6 0.15 0.9 0.2;B 2a3a20 4.4 28.4 5.6 0.15 0.9 0.2;B 2a3a20 5.6 28.4 5.6 0.15 0.9 0.2;E d85a6a 0 33 -2 2.6 2 2.6",
            "H d8ccac b8a880 6.5 19 9 cute 25.4 6.18 2.9 2.3;E d8ccac 0 24.4 0 7.4 7 6.6;L d8ccac 0 0 0.75 9 5.6 16 6.4 19 4.48;L b8aa88 0 0 0.89 10.2 5.89 11 5.98;L b8aa88 0 0 0.89 13.2 6.23 14 6.32;L b8aa88 0 0 0.89 16.2 6.42 17 5.91;L b8aa88 0 0 0.9 20 6 20.8 6.4;L b8aa88 0 0 0.9 29 6 29.8 6.4;T e4dabc 6 18 2 0.9 10 12 3 0.4",
            "H 90b858 2a2a32 6.5 19 9 sleepy 25.4 6.18 2.9 2.3;E 90b858 0 24.4 0 7.4 7 6.6;L 3a4250 0 0 0.75 9 5.6 16 6.4 19 4.48;B 22222a 0 31 -1 6 2.2 5.6;T b8bcc8 -6.4 21.4 0 0.9 -9.4 21.4 0 0.9;E 8a909c -9.6 21.4 0 1.3 1.3 1.3;T b8bcc8 6.4 21.4 0 0.9 9.4 21.4 0 0.9;E 8a909c 9.6 21.4 0 1.3 1.3 1.3;B 2a4020 -3 29 5.6 2.4 0.25 0.2",
            "H d82838 2a2a32 6.5 19 9 angry 25.4 6.18 2.9 2.3;E d82838 0 24.4 0 7.4 7 6.6;L 8a1420 0 0 0.75 9 5.6 16 6.4 19 4.48;T 3a1414 -4 28.5 0 1.7 -6 32 0 1.1 -5 36 0 0.3;T 3a1414 4 28.5 0 1.7 6 32 0 1.1 5 36 0 0.3;T d82838 0 11 -4 0.8 5 7 -9 0.7 9 12 -9 0.6;X d82838 -9.6 -8.4 7.4 11 12 14 9 16;T 2a2a30 11 6 2 0.6 11 30 2 0.6;T 2a2a30 9 28 2 0.5 9 33 2 0.15;T 2a2a30 11 28 2 0.5 11 33 2 0.15;T 2a2a30 13 28 2 0.5 13 33 2 0.15",
            "H f0c098 e8b020 6.5 19 9 cute 25.4 6.18 2.9 2.3;E f0c098 0 24.4 0 7.4 7 6.6;L f4f4ff 0 0 0.75 9 5.6 16 6.4 19 4.48;X fbfbff -3.4 -2.4 -3 19 -14 25 -13 19 -10 18 -9.5 14 -3.5 14;X fbfbff -3.4 -2.4 3 19 14 25 13 19 10 18 9.5 14 3.5 14;E ffe050 0 34.4 5.4 1 0.7 1;E ffe050 1.67 34.4 5.14 1 0.7 1;E ffe050 3.17 34.4 4.37 1 0.7 1;E ffe050 4.37 34.4 3.17 1 0.7 1;E ffe050 5.14 34.4 1.67 1 0.7 1;E ffe050 5.4 34.4 0 1 0.7 1;E ffe050 5.14 34.4 -1.67 1 0.7 1;E ffe050 4.37 34.4 -3.17 1 0.7 1;E ffe050 3.17 34.4 -4.37 1 0.7 1;E ffe050 1.67 34.4 -5.14 1 0.7 1;E ffe050 0 34.4 -5.4 1 0.7 1;E ffe050 -1.67 34.4 -5.14 1 0.7 1;E ffe050 -3.17 34.4 -4.37 1 0.7 1;E ffe050 -4.37 34.4 -3.17 1 0.7 1;E ffe050 -5.14 34.4 -1.67 1 0.7 1;E ffe050 -5.4 34.4 -0 1 0.7 1;E ffe050 -5.14 34.4 1.67 1 0.7 1;E ffe050 -4.37 34.4 3.17 1 0.7 1;E ffe050 -3.17 34.4 4.37 1 0.7 1;E ffe050 -1.67 34.4 5.14 1 0.7 1;E e8b030 0 29 -1.4 7.8 4 6.8",
            "H 9ab8d8 8aa0c0 7.9 19 9 happy 25.4 6.6 2.9 2.3;E 9ab8d8 0 24.4 0 7.4 7 6.6;L eef4fc 0 0 0.75 9 7 16 7.8 19 5.6;E eef4fc 0 25 -1.4 9.4 9 7;T d8e4f4 -5 33 -1 1.4 -7 37 -1 0.3;T d8e4f4 5 33 -1 1.4 7 37 -1 0.3",
            "H 6ab030 7a4a28 6.6 19 9 crazy 24 6.59 2.9 2.2;E 6ab030 0 23 0 8.6 7.4 7;L 6a4a2a 0 0 0.8 9 6 17 5;T 6ab030 -7.6 23 0 2.4 -14 26 -1 0.3;T 6ab030 7.6 23 0 2.4 14 26 -1 0.3;E e8b830 9 20 0 1 1 1",
            "H f050b0 8a4ab8 9.65 18.94 8.6 crazy 19.88 8.86 2.9 2.6;E f050b0 0 18 0 9.4 9.4 9.4;T ff78c8 -0 10 -4.44 1.4 -0 11.6 -7.94 0.2;T ff78c8 -0 15 -8.02 1.4 -0 16.6 -11.91 0.2;T ff78c8 -0 21 -8.02 1.4 -0 22.6 -11.91 0.2;T ff78c8 -0 26 -4.44 1.4 -0 27.6 -7.94 0.2;T ff78c8 -1.81 10 -4.06 1.4 -3.23 11.6 -7.25 0.2;T ff78c8 -3.26 15 -7.32 1.4 -4.84 16.6 -10.88 0.2;T ff78c8 -3.26 21 -7.32 1.4 -4.84 22.6 -10.88 0.2;T ff78c8 -1.81 26 -4.06 1.4 -3.23 27.6 -7.25 0.2;T ff78c8 -3.3 10 -2.97 1.4 -5.9 11.6 -5.31 0.2;T ff78c8 -5.96 15 -5.36 1.4 -8.85 16.6 -7.97 0.2;T ff78c8 -5.96 21 -5.36 1.4 -8.85 22.6 -7.97 0.2;T ff78c8 -3.3 26 -2.97 1.4 -5.9 27.6 -5.31 0.2;T ff78c8 -4.22 10 -1.37 1.4 -7.55 11.6 -2.45 0.2;T ff78c8 -7.63 15 -2.48 1.4 -11.33 16.6 -3.68 0.2;T ff78c8 -7.63 21 -2.48 1.4 -11.33 22.6 -3.68 0.2;T ff78c8 -4.22 26 -1.37 1.4 -7.55 27.6 -2.45 0.2;T ff78c8 -4.42 10 0.46 1.4 -7.89 11.6 0.83 0.2;T ff78c8 -7.97 15 0.84 1.4 -11.84 16.6 1.24 0.2;T ff78c8 -7.97 21 0.84 1.4 -11.84 22.6 1.24 0.2;T ff78c8 -4.42 26 0.46 1.4 -7.89 27.6 0.83 0.2;T ff78c8 -3.85 10 2.22 1.4 -6.87 11.6 3.97 0.2;T ff78c8 -3.85 26 2.22 1.4 -6.87 27.6 3.97 0.2;T ff78c8 -2.61 10 3.59 1.4 -4.66 11.6 6.42 0.2;T ff78c8 -2.61 26 3.59 1.4 -4.66 27.6 6.42 0.2;T ff78c8 -0.92 10 4.34 1.4 -1.65 11.6 7.76 0.2;T ff78c8 -0.92 26 4.34 1.4 -1.65 27.6 7.76 0.2;T ff78c8 0.92 10 4.34 1.4 1.65 11.6 7.76 0.2;T ff78c8 0.92 26 4.34 1.4 1.65 27.6 7.76 0.2;T ff78c8 2.61 10 3.59 1.4 4.66 11.6 6.42 0.2;T ff78c8 2.61 26 3.59 1.4 4.66 27.6 6.42 0.2;T ff78c8 3.85 10 2.22 1.4 6.87 11.6 3.97 0.2;T ff78c8 3.85 26 2.22 1.4 6.87 27.6 3.97 0.2;T ff78c8 4.42 10 0.46 1.4 7.89 11.6 0.83 0.2;T ff78c8 7.97 15 0.84 1.4 11.84 16.6 1.24 0.2;T ff78c8 7.97 21 0.84 1.4 11.84 22.6 1.24 0.2;T ff78c8 4.42 26 0.46 1.4 7.89 27.6 0.83 0.2;T ff78c8 4.22 10 -1.37 1.4 7.55 11.6 -2.45 0.2;T ff78c8 7.63 15 -2.48 1.4 11.33 16.6 -3.68 0.2;T ff78c8 7.63 21 -2.48 1.4 11.33 22.6 -3.68 0.2;T ff78c8 4.22 26 -1.37 1.4 7.55 27.6 -2.45 0.2;T ff78c8 3.3 10 -2.97 1.4 5.9 11.6 -5.31 0.2;T ff78c8 5.96 15 -5.36 1.4 8.85 16.6 -7.97 0.2;T ff78c8 5.96 21 -5.36 1.4 8.85 22.6 -7.97 0.2;T ff78c8 3.3 26 -2.97 1.4 5.9 27.6 -5.31 0.2;T ff78c8 1.81 10 -4.06 1.4 3.23 11.6 -7.25 0.2;T ff78c8 3.26 15 -7.32 1.4 4.84 16.6 -10.88 0.2;T ff78c8 3.26 21 -7.32 1.4 4.84 22.6 -10.88 0.2;T ff78c8 1.81 26 -4.06 1.4 3.23 27.6 -7.25 0.2;T ff78c8 -3 27 0 1 -4.8 32 0 0.2;T ff78c8 0 27 0 1 0 32 0 0.2;T ff78c8 3 27 0 1 4.8 32 0 0.2",
            "H b87838 d83838 7.2 19 8 none 24.8 5.05 2.9 2.6;B b87838 0 13 0 6.4 5 5;B 3a8ab0 0 23 0 7 5 5.4;B c84838 0 32 0 6 4 4.6;E f4f2ee -2.8 14.6 5.2 1.6 1.4 0.5;E 181010 -2.8 14.6 5.6 0.8 0.8 0.3;E f4f2ee 2.8 14.6 5.2 1.6 1.4 0.5;E 181010 2.8 14.6 5.6 0.8 0.8 0.3;B 3a1c10 0 11.2 5.2 2.6 0.7 0.3;E f4f2ee -2.8 25 5.6 1.6 1.4 0.5;E 181010 -2.8 25 6 0.8 0.8 0.3;E f4f2ee 2.8 25 5.6 1.6 1.4 0.5;E 181010 2.8 25 6 0.8 0.8 0.3;B 3a1c10 0 21.6 5.6 2.6 0.7 0.3;E f4f2ee -2.8 33.4 4.8 1.6 1.4 0.5;E 181010 -2.8 33.4 5.2 0.8 0.8 0.3;E f4f2ee 2.8 33.4 4.8 1.6 1.4 0.5;E 181010 2.8 33.4 5.2 0.8 0.8 0.3;B 3a1c10 0 30 4.8 2.6 0.7 0.3;X e8c048 -1 1 -7 26 -14 29 -13 23 -7 20;X e8c048 -1 1 7 26 14 29 13 23 7 20"};
}
