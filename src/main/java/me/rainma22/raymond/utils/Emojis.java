package me.rainma22.raymond.utils;

import java.util.List;

import net.dv8tion.jda.api.entities.emoji.Emoji;

public class Emojis {
    public static Emoji CHECK = Emoji.fromUnicode("✅");
    public static Emoji CANCEL = Emoji.fromUnicode("❌");
    public static Emoji LEFT = Emoji.fromUnicode("⬅️");
    public static Emoji RIGHT = Emoji.fromUnicode("➡️");
    public static Emoji ZERO = Emoji.fromUnicode("0️⃣");
    public static Emoji ONE = Emoji.fromUnicode("1️⃣");
    public static Emoji TWO = Emoji.fromUnicode("2️⃣");
    public static Emoji THREE = Emoji.fromUnicode("3️⃣");
    public static Emoji FOUR = Emoji.fromUnicode("4️⃣");
    public static Emoji FIVE = Emoji.fromUnicode("5️⃣");
    public static Emoji SIX = Emoji.fromUnicode("6️⃣");
    public static Emoji SEVEN = Emoji.fromUnicode("7️⃣");
    public static Emoji EIGHT = Emoji.fromUnicode("8️⃣");
    public static Emoji NINE = Emoji.fromUnicode("9️⃣");
    public static final List<Emoji> ByNumber = List.of(
            ZERO, ONE, TWO, THREE, FOUR, FIVE, SIX, SEVEN, EIGHT, NINE
    );
}
