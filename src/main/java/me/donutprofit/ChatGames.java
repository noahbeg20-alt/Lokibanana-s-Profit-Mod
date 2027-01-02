package me.donutprofit;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/** Seven games your stream chat plays by typing. Only reads chat, never posts. */
final class ChatGames {
    static final String[] NAMES = {"Draw & Guess", "Minecraft Quiz", "Word Scramble", "Guess the Number",
            "Hangman", "Quick Maths", "Type Race"};
    private static final String[] WORDS = {"creeper", "diamond", "pickaxe", "enderman", "netherite", "villager",
            "beacon", "elytra", "shulker", "obsidian", "redstone", "spawner", "skeleton", "zombie", "spider", "blaze",
            "ghast", "warden", "axolotl", "parrot", "dolphin", "turtle", "campfire", "lantern", "anvil", "cauldron",
            "trident", "crossbow", "totem", "emerald", "pumpkin", "melon", "cactus", "bamboo", "portal", "dragon",
            "fishing rod", "boat", "minecart", "torch", "ladder", "bed", "chest", "furnace", "sword", "shield",
            "apple", "cake", "cookie", "bee", "fox", "wolf", "cat", "pig", "cow", "sheep", "chicken", "horse"};
    private static final String[][] QUIZ = {
            {"How many obsidian does a nether portal need at least?", "10"},
            {"Which mob drops gunpowder and explodes?", "creeper"},
            {"What do you need to tame a wolf?", "bone", "bones"},
            {"What is the boss of the End called?", "ender dragon", "dragon"},
            {"Which ore do you need an iron pickaxe or better to mine, that is blue?", "diamond", "diamonds"},
            {"How many planks does one log make?", "4", "four"},
            {"What do villagers use as money?", "emerald", "emeralds"},
            {"Which item saves you from dying when held?", "totem", "totem of undying"},
            {"What drops from an enderman?", "ender pearl", "pearl"},
            {"What is used to breed cows?", "wheat"},
            {"Which block stops phantoms spawning if you sleep in it?", "bed"},
            {"How many eyes of ender fit in an end portal frame?", "12", "twelve"},
            {"Which dimension has ghasts?", "nether", "the nether"},
            {"What lets you glide?", "elytra"},
            {"Which mob is immune to fire and drops blaze rods?", "blaze"},
            {"What do you smelt sand into?", "glass"},
            {"How many hearts does a player have?", "10", "ten"},
            {"What food do parrots die from?", "cookie", "cookies"},
            {"Which mob guards ancient cities?", "warden"},
            {"What do you put in a brewing stand as fuel?", "blaze powder"},
            {"Which ingot is made with gold and ancient debris scrap?", "netherite"},
            {"What do bees make?", "honey"},
            {"Which block do you need to summon a wither, besides skulls?", "soul sand", "soul soil"},
            {"What colour is a creeper?", "green"},
    };
    private static final String[] PHRASES = {"never dig straight down", "creeper aw man", "the cake is on the table",
            "always bring a water bucket", "diamonds at last", "sell it on the auction house",
            "who left the gate open", "one more block and we are home", "do not look at the enderman"};
    private static final int SECONDS = 60;

    static int game = -1;
    static String prompt = "", answer = "", note = "", winner = "";
    static final Map<String, Integer> scores = new LinkedHashMap<>();
    static final Set<Character> tried = new HashSet<>();
    static final List<int[]> strokes = new ArrayList<>(); // x0, y0, x1, y1 out of 1000, colour
    static long endsAt;
    static int wrong;
    private static String[] accepted = {};
    private static int low = 1, high = 1000;
    private static final Random RANDOM = new Random();

    static boolean over() {
        return !winner.isEmpty() || System.currentTimeMillis() >= endsAt;
    }

    static int secondsLeft() {
        return (int) Math.max(0, (endsAt - System.currentTimeMillis() + 999) / 1000);
    }

    /** A fresh round of the given game. */
    static void start(int which) {
        game = which;
        winner = note = "";
        tried.clear();
        strokes.clear();
        wrong = 0;
        endsAt = System.currentTimeMillis() + SECONDS * 1000L * (which == 0 || which == 3 ? 2 : 1);
        String word = WORDS[RANDOM.nextInt(WORDS.length)];
        switch (which) {
            case 0 -> set("Guess what is being drawn!", word);
            case 1 -> {
                String[] q = QUIZ[RANDOM.nextInt(QUIZ.length)];
                set(q[0], java.util.Arrays.copyOfRange(q, 1, q.length));
            }
            case 2 -> set("Unscramble:  " + scramble(word), word);
            case 3 -> {
                low = 1;
                high = 1000;
                set("I'm thinking of a number from 1 to 1000", String.valueOf(1 + RANDOM.nextInt(1000)));
            }
            case 4 -> set("Type a letter, or the whole word", word);
            case 5 -> {
                int a = 6 + RANDOM.nextInt(44), b = 3 + RANDOM.nextInt(12), c = 2 + RANDOM.nextInt(30);
                set("What is " + a + " x " + b + " + " + c + "?", String.valueOf(a * b + c));
            }
            default -> {
                String phrase = PHRASES[RANDOM.nextInt(PHRASES.length)];
                set("Type this first:  " + phrase, phrase);
            }
        }
    }

    private static void set(String question, String... right) {
        prompt = question;
        answer = right[0];
        accepted = right;
    }

    private static String scramble(String word) {
        char[] c = word.replace(" ", "").toCharArray();
        for (int tries = 0; tries < 10; tries++) {
            for (int i = c.length - 1; i > 0; i--) {
                int j = RANDOM.nextInt(i + 1);
                char swap = c[i];
                c[i] = c[j];
                c[j] = swap;
            }
            if (!new String(c).equals(word)) break;
        }
        return new String(c).toUpperCase(Locale.ROOT);
    }

    /** The hangman word with the letters nobody has found yet left blank. */
    static String blanks() {
        StringBuilder out = new StringBuilder();
        for (char c : answer.toCharArray()) {
            out.append(c == ' ' ? ' ' : over() || tried.contains(c) ? Character.toUpperCase(c) : '_').append(' ');
        }
        return out.toString().trim();
    }

    static void chat(String user, String text) {
        if (game < 0 || over()) return;
        String said = text.trim().toLowerCase(Locale.ROOT);
        if (said.isEmpty()) return;
        if (game == 3) {
            if (!said.matches("\\d{1,4}")) return;
            int guess = Integer.parseInt(said), real = Integer.parseInt(answer);
            if (guess < real) low = Math.max(low, guess + 1);
            if (guess > real) high = Math.min(high, guess - 1);
            note = user + " said " + guess + (guess < real ? ", go higher!" : guess > real ? ", go lower!" : "")
                    + "   (" + low + " to " + high + ")";
        }
        if (game == 4 && said.length() == 1 && Character.isLetter(said.charAt(0))) {
            char letter = said.charAt(0);
            if (!tried.add(letter)) return;
            if (answer.indexOf(letter) < 0) {
                if (++wrong >= 7) endsAt = 0; // out of lives
                note = user + " tried " + Character.toUpperCase(letter) + ": not in it";
                return;
            }
            note = user + " found " + Character.toUpperCase(letter) + "!";
            scores.merge(user, 1, Integer::sum);
            if (answer.chars().allMatch(c -> c == ' ' || tried.contains((char) c))) winner = user;
            return;
        }
        for (String right : accepted) {
            if (said.equals(right)) {
                winner = user;
                scores.merge(user, 3, Integer::sum);
                return;
            }
        }
    }

    /** The best five players, highest first. */
    static List<Map.Entry<String, Integer>> top() {
        List<Map.Entry<String, Integer>> all = new ArrayList<>(scores.entrySet());
        all.sort((a, b) -> b.getValue() - a.getValue());
        return all.subList(0, Math.min(5, all.size()));
    }
}
