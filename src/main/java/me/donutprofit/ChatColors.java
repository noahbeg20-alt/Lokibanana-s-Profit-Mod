package me.donutprofit;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/** Recolours chat lines on your screen only. */
public final class ChatColors {
    private static boolean part(String line, int i) {
        return i >= 0 && i < line.length() && (Character.isLetterOrDigit(line.charAt(i)) || line.charAt(i) == '_');
    }

    public static Component paint(Component message) {
        int name = Settings.nameColorOn ? Settings.nameColor : -1;
        int sent = Settings.sentColorOn ? Settings.sentColor : -1;
        int got = Settings.gotColorOn ? Settings.gotColor : -1;
        if (name < 0 && sent < 0 && got < 0 && Settings.friends.isEmpty()
                && !message.getString().contains("tax")) return message;

        // split into plain characters, each remembering its style
        StringBuilder text = new StringBuilder();
        List<Style> styles = new ArrayList<>();
        message.visit((style, part) -> {
            Style now = style;
            for (int i = 0; i < part.length(); i++) {
                char c = part.charAt(i);
                if (c == '\u00a7' && i + 1 < part.length()) { // old style colour code
                    ChatFormatting code = ChatFormatting.getByCode(part.charAt(++i));
                    if (code == ChatFormatting.RESET) now = style;
                    else if (code != null) now = now.applyLegacyFormat(code);
                    continue;
                }
                text.append(c);
                styles.add(now);
            }
            return Optional.empty();
        }, Style.EMPTY);

        List<String> online = new ArrayList<>();
        var connection = Minecraft.getInstance().getConnection();
        if (connection != null) {
            for (PlayerInfo info : connection.getOnlinePlayers()) online.add(info.getProfile().name());
        }
        String line = text.toString();
        int[] colors = ChatPaint.colors(line, online, name, sent, got);

        for (String friend : Settings.friendList()) { // friends stand out over other names
            for (int at = line.indexOf(friend); at >= 0; at = line.indexOf(friend, at + 1)) {
                int end = at + friend.length();
                if (!part(line, at - 1) && !part(line, end)) Arrays.fill(colors, at, end, Settings.friendColor);
            }
        }

        MutableComponent out = Component.empty();
        boolean changed = false;
        for (int start = 0, i = 1; i <= line.length(); i++) {
            if (i < line.length() && colors[i] == colors[start] && styles.get(i).equals(styles.get(start))) continue;
            Style style = styles.get(start);
            if (colors[start] >= 0) {
                style = style.withColor(colors[start]);
                changed = true;
            }
            out.append(Component.literal(line.substring(start, i)).setStyle(style));
            start = i;
        }
        return changed ? out : message;
    }
}
