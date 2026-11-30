package com.royavraham.quiz;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/** Characters, topic colors/icons, witty lines and end-of-game titles. */
public final class Personality {
    private Personality() {}

    public static final String[] CHARACTERS = {
            "🦉", "🦊", "🚀", "🐯", "🐙", "🦄", "🐸", "🐼", "🦁", "🐧", "🤖", "👽"
    };

    public static final class Topic {
        public final String icon;
        public final int color;
        public final String title;
        Topic(String icon, int color, String title) { this.icon = icon; this.color = color; this.title = title; }
    }

    private static final Map<String, Topic> TOPICS = new HashMap<>();
    private static void t(String name, String icon, int color, String title) { TOPICS.put(name, new Topic(icon, color, title)); }
    static {
        t("יהדות", "🕎", 0xFFFFC24B, "תלמיד חכם");
        t("דתות בעולם", "🛕", 0xFFFF8A5B, "שגריר הדתות");
        t("גאוגרפיה", "🌍", 0xFF4FC3F7, "אטלס מהלך");
        t("מדעי המחשב", "💻", 0xFF8B7CFF, "מכונת קוד");
        t("המצאות ופיתוחים", "💡", 0xFFFFD166, "ממציא בנשמה");
        t("מדע", "🔬", 0xFF2EC4B6, "מדען מטורף");
        t("טבע", "🌿", 0xFF3DDC97, "חבר של הטבע");
        t("היסטוריה כללית", "🏛️", 0xFFE0A26A, "מכונת זמן");
        t("מדינת ישראל", "🇮🇱", 0xFF5AA9FF, "ספר תולדות המדינה");
        t("מילים לועזיות", "🔤", 0xFFFF6FB5, "מילון מהלך");
        t("מקורות פתגמים", "📜", 0xFFD9B26F, "חכם הפתגמים");
        t("כסף וכלכלה", "💰", 0xFF7BD389, "הטייקון");
        t("תחבורה ותעופה", "✈️", 0xFF6EC6FF, "טייס אוטומטי");
        t("פסיכולוגיה והתנהגות", "🧠", 0xFFFF8FB1, "קורא מחשבות");
        t("אקלים ומזג אוויר", "🌦️", 0xFF9AD0EC, "חזאי הבית");
    }

    public static Topic topic(String category) {
        Topic tp = TOPICS.get(category);
        return tp != null ? tp : new Topic("❓", 0xFFFFC24B, "יודע הכול");
    }

    public static final String ZERO_TITLE = "תייר בעולם הידע 😅";

    private static final String[] HANDOFF_LINES = {
            "%s, הגיע הזמן לזרוח ✨",
            "כולם לעצום עיניים – %s בפעולה 🙈",
            "%s, אין להציץ בתשובות של אחרים. אנחנו רואים אותך 👀",
            "התור של %s. בלי לחץ… כולם רק מסתכלים 😬",
            "%s, הבמה שלך 🎤",
            "מוכנים? %s עולה למגרש ⚽",
            "%s, תן/י בראש! 🔥",
            "שקט בבקשה, %s חושב/ת 🤫",
            "%s, המוח שלך על הכוונת 🎯",
            "הכסא החם מחכה ל%s 🪑"
    };

    public static String handoffLine(String name, Random rnd) {
        return String.format(HANDOFF_LINES[rnd.nextInt(HANDOFF_LINES.length)], name);
    }
}
