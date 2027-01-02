package me.donutprofit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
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

    static void payment(double amount) {
        if (Settings.sound && amount >= Settings.soundFrom) play();
    }

    static void play() {
        SoundEvent event = SoundEvent.createVariableRangeEvent(
                Identifier.withDefaultNamespace(ALL[Settings.soundChoice][1]));
        Minecraft.getInstance().getSoundManager()
                .play(SimpleSoundInstance.forUI(event, 1F, Settings.volume / 100F));
    }
}

/** Small pixel pictures, 10 by 10, drawn from text so there are no picture files to go missing. */
final class Art {
    private static final String KEY = "WKSDGLYORBCPMNTA";
    private static final int[] RGB = {0xFFFFFF, 0x101014, 0xB8BCC8, 0x5A5E6C, 0x2E9A48, 0x8CF050, 0xFFE040,
            0xFF8A20, 0xE02830, 0x3A6CE8, 0x58E0F0, 0x9A50E8, 0xFF80C0, 0x8A5A2E, 0xE8C89A, 0x9ED8FF};

    static final String[][] SOUNDS = {
            {"...GGGG...", "..GLLLLG..", ".GLLYYLLG.", "GLLYWWYLLG", "GLYWWYYLLG", "GLLYYYLLLG", ".GLLYLLLG.", "..GLLLLG..", "...GGGG...", ".........."},
            {"....LL....", "...LLLL...", "..LLLLLL..", ".LLLLLLLL.", "...GLLG...", "...GLLG...", "...GLLG...", "...GLLG...", "...GGGG...", ".........."},
            {"....KKKKK.", "....KKKKK.", "....KK..K.", "....K...K.", "....K...K.", "....K.KKK.", "..KKK.KKK.", ".KKKK.KKK.", ".KKKK.....", "..KK......"},
            {"....OO....", "....YY....", "...YYYY...", "..YWYYYY..", "..YWYYYY..", "..YWYYYO..", ".YYYYYYOO.", "YYYYYYYOOO", "....NN....", ".........."},
            {".NNNNNNNN.", "..S.S.S.S.", "..C.S.S.S.", "..C.Y.S.S.", "..C.Y.P.S.", "....Y.P.M.", "......P.M.", "........M.", "..........", ".........."},
            {"DDDDDDDDDD", "DLLLLLLLLD", "DLKKLLKKLD", "DLKKLLKKLD", "DLLLLLLLLD", "DLLKKKKLLD", "DLKLLLLKLD", "DLLLLLLLLD", "DDDDDDDDDD", ".........."},
            {"..NNNNN...", "..NYSSSN..", "..N.Y.SN..", "..N.Y.SN..", "..NSY.SN..", "..N.YSN...", "..N.YN....", "..NYN.....", "..NN......", ".........."},
            {"RRRR......", "SSSS......", "OOOOOO....", "SSSSSS....", "YYYYYYYY..", "SSSSSSSS..", "LLLLLLLLLL", "SSSSSSSSSS", "CCCCCCCCCC", ".........."},
            {"....P.....", "...PMP....", "...PMP.P..", ".P.PMPPMP.", "PMPPMPPMP.", "PMPPMPPMP.", "PMPPMPPMP.", "PPPPPPPPP.", "DDDDDDDDD.", ".........."},
            {"NNNNNNNNNN", ".N..DD..N.", ".N.YYYY.N.", ".N.YWYY.N.", ".N.YWYY.N.", ".NYYYYYYN.", ".N..OO..N.", ".N......N.", "SSSSSSSSSS", ".........."},
            {"DDDDDDDDDD", "DSSSSSSSSD", ".DDSSSSDD.", "...DSSD...", "...DSSD...", "..DSSSSD..", ".DSSSSSSD.", ".DDDDDDDD.", "..........", ".........."},
            {"..TTTTTT..", ".TTTTTTTT.", ".TNNTTNNT.", ".TWGTTGWT.", ".TTTNNTTT.", ".TTTNNTTT.", ".TKKNNKKT.", "..TTNNTT..", "...GGGG...", ".........."},
            {"....LL....", "...LLLL...", "..LWLLLL..", "..LWLLLG..", ".LWLLLLLG.", ".LLLLLLGG.", "..LLLLGG..", "...LLGG...", "....GG....", ".........."},
            {"......NNNN", ".....NTTTN", "....NTTTTN", "...NTTTTN.", "..NTTTTN..", ".NNTTTN...", "..NNNN....", ".NN.......", "NN........", ".........."},
            {"....AA....", "...AWWA...", "...AWWA...", "....CC....", "...DWWD...", "..DDCCDD..", ".KKKKKKKK.", "KDDDDDDDDK", "KKKKKKKKKK", ".........."},
            {"R...Y...C.", ".R..Y..C..", "..R.Y.C...", "...RWC....", "YYYWWWYYY.", "...LWM....", "..L.Y.M...", ".L..Y..M..", "L...Y...M.", ".........."},
            {"YYYYYYYYY.", "Y.YYYYY.Y.", "Y.YWYYY.Y.", ".YYWYYYY..", "..YYYYY...", "...YYY....", "....Y.....", "...YYY....", "..NNNNN...", ".........."},
            {"...YYYY...", "...YKYKY..", "...YYYY...", "..GGYYGG..", ".GYYYYYYG.", "Y.YYYYYY.Y", "...YYYY...", "...YGGY...", "....YY....", ".........."},
            {".RRRRRRRR.", "RRRRRRRRRR", "..KCKKCK..", "..CKCCKC..", "...KKKK...", "..DDDDDD..", "..DPDDPD..", "DDDDDDDDDD", "DPDDDDDDPD", ".........."},
            {".......WWW", "......SWWS", ".....SWS..", "....SWS...", ".N.SWS....", ".NSWS.....", "..NN......", ".NNNN.....", "NN..N.....", "W........."},
    };

    static final String[][] WEATHERS = {
            {"...SSSS...", "..SSSSSS..", ".SSSSSSSS.", "SSSSSSSSSS", ".DDDDDDDD.", "..........", ".B..B..B..", "B..B..B...", "...B..B..B", "..B..B..B."},
            {"..DDDD....", ".DDDDDDD..", "DDDDDDDDDD", "DDDDDDDDDD", "....YY....", "...YY.....", "..YYYY..B.", ".B..YY.B..", "...YY..B..", ".B.Y..B..."},
            {"....W.....", "..W.W.W...", "...WWW....", ".WWWAWWW..", "...WWW....", "..W.W.W...", "....W.....", "WWWW..WWWW", "WWWWWWWWWW", "WWWWWWWWWW"},
            {"..........", "WWW.WWWW..", "..........", ".AAAAA..W.", "W......W..", "..WWWWWWWW", "..........", "AA.AAAA...", "....W...W.", "WWWWWWWWWW"},
            {"..MM......", ".MMMM..MM.", ".MWMM.MMMM", "..MM..MWMM", "...N...MM.", "....N.N...", "MM...N....", "MMM.NN....", ".M..N.....", "....N....."},
            {".......OO.", ".....OOOO.", "....OORO..", "....OROO..", "...OR.....", "..N...RR..", "OO....RRR.", "OOR....R..", ".OR...N...", "...N......"},
            {"..........", "..Y.....Y.", ".YWY......", "..Y...L...", ".....LWL..", "......L...", ".Y........", "YWY....Y..", ".Y....YWY.", ".......Y.."},
            {"......K.YW", "........YY", "......YYO.", ".....YYO..", "....OOR...", "...OOR....", "..RR......", ".R.....W..", "...W......", "W.......W."},
            {"..SSSS....", ".SSSSSSS..", "SSSSSSSSSS", ".SSSSSSSS.", "..........", "..A....A..", "..........", "....A....A", "..........", ".A....A..."},
            {"DDDDDDDDDD", "DDDDDDDDDD", ".DDDDDDDD.", "B.B.B.B.B.", "B.B.B.B.B.", ".B.B.B.B.B", "B.B.B.B.B.", ".B.B.B.B.B", "BBBBBBBBBB", "ABABABABAB"},
            {"..DDDDD...", ".DDDDDDDD.", "DDDDDDDDDD", "..........", ".WA...WA..", ".AA...AA..", "....WA....", "....AA..WA", "WA......AA", "AA........"},
            {"......YY..", ".....YWWY.", "......YY..", "..TTT.....", ".TTTTT..O.", "OOOOOOOO..", "..TTTTTTT.", "TTTOOOOOOO", "OOOOOOOTTT", "NNNNNNNNNN"},
            {"..DD.D....", ".D..DDD.D.", "...DDDD...", "..S...D...", ".......S..", "...NN.....", "..NRONN...", ".NNNNNNN..", "NNNNNNNNN.", "DDDDDDDDDD"},
            {"..Y.......", "......O...", ".O...R....", "....Y...Y.", "...RR.....", "..ROOR..O.", "..OYYO....", ".ROYYOR...", ".OYWWYO...", "DDDDDDDDDD"},
            {"..........", "SSSSSSS...", "..........", "..SSSSSSSS", "..........", "SSSSSSSSS.", "..........", ".SSSSSSSSS", "..........", "SSSSSS...."},
            {"...KKKK...", "..KKKKKKK.", ".KKKKKKKKK", "..........", ".R..R..R..", "RR.RR.RR..", "....R..R..", "...RR.RR..", "..R.......", "RRRRRRRRRR"},
    };

    /** Draws one picture with its top left at (x, y), size pixels across. */
    static void draw(GuiGraphics g, String[] rows, int x, int y, int size) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(size / 10F, size / 10F);
        for (int row = 0; row < rows.length; row++) {
            for (int col = 0, end; col < rows[row].length(); col = end) {
                char dot = rows[row].charAt(col);
                end = col + 1;
                while (end < rows[row].length() && rows[row].charAt(end) == dot) end++;
                int c = KEY.indexOf(dot);
                if (c >= 0) g.fill(col, row, end, row + 1, 0xFF000000 | RGB[c]);
            }
        }
        g.pose().popMatrix();
    }

    /** A button with a picture at its left and the name beside it, squeezed to fit if it is long. */
    static void tile(MenuScreen m, GuiGraphics g, String[] picture, String name, int x, int y, int w, int h,
                     boolean on, Runnable action) {
        Font font = Minecraft.getInstance().font;
        Ui.round(g, x, y, w, h, on ? Ui.PURPLE : Ui.CARD);
        if (on) Ui.outline(g, x, y, w, h, Ui.TEXT);
        int size = h - 4;
        Ui.round(g, x + 2, y + 2, size, size, 0x60000000);
        draw(g, picture, x + 2, y + 2, size);
        float room = w - size - 7, shrink = Math.min(1F, room / Math.max(1, font.width(name)));
        g.pose().pushMatrix();
        g.pose().translate(x + size + 5, y + h / 2F - 4 * shrink);
        g.pose().scale(shrink, shrink);
        g.drawString(font, name, 0, 0, Ui.TEXT);
        g.pose().popMatrix();
        m.hit(x, y, w, h, action);
    }
}
