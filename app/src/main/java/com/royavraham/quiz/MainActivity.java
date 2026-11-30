package com.royavraham.quiz;

import android.app.Activity;
import android.app.AlertDialog;
import android.animation.ValueAnimator;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class MainActivity extends Activity {

    private static final int MAX_PLAYERS = 5;
    private static final int MAX_QUESTIONS = 30;
    private static final String RESET_CODE = "67";

    // "Quiz-show night" palette
    private static final int BG = Color.parseColor("#13112B");
    private static final int SURFACE = Color.parseColor("#1E1B3F");
    private static final int SURFACE_2 = Color.parseColor("#2A2654");
    private static final int STROKE = Color.parseColor("#3A3570");
    private static final int TEXT = Color.parseColor("#F4F2FF");
    private static final int MUTED = Color.parseColor("#A7A2D6");
    private static final int GOLD = Color.parseColor("#FFC24B");
    private static final int INK = Color.parseColor("#1A1530");
    private static final int GOOD = Color.parseColor("#3DDC97");
    private static final int BAD = Color.parseColor("#FF5C7A");
    private static final int[] SLOT_COLORS = {
            Color.parseColor("#8B7CFF"), Color.parseColor("#2EC4B6"),
            Color.parseColor("#FF8A5B"), Color.parseColor("#FFC24B")
    };
    private static final int[] PLAYER_COLORS = {
            Color.parseColor("#8B7CFF"), Color.parseColor("#FF8A5B"), Color.parseColor("#3DDC97"),
            Color.parseColor("#FF6FB5"), Color.parseColor("#4FC3F7")
    };
    private static final String[] SLOT_LETTERS = {"א", "ב", "ג", "ד"};

    private enum Screen { HOME, GAME, RESULTS, ARCHIVE }

    private final Random rnd = new Random();
    private List<Question> bank = new ArrayList<>();
    private final Map<String, Question> byId = new HashMap<>();
    private Archive archive;
    private Typeface black;
    private Typeface medium;

    private Screen screen = Screen.HOME;
    private int playerCount = 2;
    private int questionCount = 10;
    private final String[] names = new String[MAX_PLAYERS];
    /** Index into Personality.CHARACTERS for each player slot. */
    private final int[] avatars = new int[MAX_PLAYERS];
    /** Characters snapshot for the game in progress. */
    private String[] gameAvatars = new String[0];
    private SharedPreferences playerPrefs;
    private int lastRenderedView = -1, lastRenderedPlayer = -1;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private GameSession game;
    private int qIndex;
    private int pIndex;
    private int viewIndex;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        black = Typeface.create("sans-serif-black", Typeface.NORMAL);
        medium = Typeface.create("sans-serif-medium", Typeface.NORMAL);
        playerPrefs = getSharedPreferences("quiz_players", MODE_PRIVATE);
        playerCount = Math.max(1, Math.min(MAX_PLAYERS, playerPrefs.getInt("count", 2)));
        for (int i = 0; i < MAX_PLAYERS; i++) {
            names[i] = playerPrefs.getString("name_" + i, "");
            avatars[i] = playerPrefs.getInt("avatar_" + i, i) % Personality.CHARACTERS.length;
        }
        archive = new Archive(this);
        try {
            bank = loadBank();
        } catch (Exception e) {
            bank = new ArrayList<>();
        }
        for (Question q : bank) byId.put(q.id, q);
        showHome();
    }

    // ---------------------------------------------------------------- data

    private List<Question> loadBank() throws Exception {
        InputStream in = getAssets().open("questions.json");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        in.close();
        JSONArray arr = new JSONArray(new String(out.toByteArray(), StandardCharsets.UTF_8));
        List<Question> list = new ArrayList<>();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.getJSONObject(i);
            JSONArray a = o.getJSONArray("a");
            String[] answers = new String[4];
            for (int k = 0; k < 4; k++) answers[k] = a.getString(k);
            list.add(new Question(o.getString("id"), o.getString("c"), o.getString("q"), answers));
        }
        return list;
    }

    /** Archived questions that still exist in the bank (ignores removed topics). */
    private int archivedCount() {
        int n = 0;
        for (String id : archive.usedIds()) if (byId.containsKey(id)) n++;
        return n;
    }

    private String playerName(int p) {
        String n = names[p] == null ? "" : names[p].trim();
        return n.isEmpty() ? "שחקן " + (p + 1) : n;
    }

    // ---------------------------------------------------------------- home

    private void showHome() {
        handler.removeCallbacksAndMessages(null);
        screen = Screen.HOME;
        LinearLayout col = column();

        // logo: tilted gold tile with a question mark
        TextView logo = new TextView(this);
        logo.setText("?");
        logo.setTextSize(TypedValue.COMPLEX_UNIT_SP, 46);
        logo.setTypeface(black);
        logo.setTextColor(INK);
        logo.setGravity(Gravity.CENTER);
        logo.setBackground(rounded(GOLD, 22, 0, 0));
        logo.setRotation(-8f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(84), dp(84));
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        lp.setMargins(0, dp(18), 0, dp(14));
        col.addView(logo, lp);

        TextView title = text("חידון", 42, TEXT, black);
        title.setGravity(Gravity.CENTER);
        title.setLetterSpacing(0.02f);
        col.addView(title, matchWrap(0, 0, 0, 0));
        TextView sub = text("ידע כללי", 20, GOLD, medium);
        sub.setGravity(Gravity.CENTER);
        col.addView(sub, matchWrap(0, dp(-6), 0, dp(10)));

        int unused = QuestionPicker.countUnused(bank, archive.usedIds());
        TextView pill = text(unused + " שאלות חדשות מחכות לכם", 13, MUTED, medium);
        pill.setGravity(Gravity.CENTER);
        pill.setPadding(dp(14), dp(6), dp(14), dp(6));
        pill.setBackground(rounded(SURFACE, 20, STROKE, 1));
        LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pl.gravity = Gravity.CENTER_HORIZONTAL;
        pl.setMargins(0, 0, 0, dp(22));
        col.addView(pill, pl);

        // players card
        LinearLayout playersCard = card();
        final LinearLayout namesBox = new LinearLayout(this);
        namesBox.setOrientation(LinearLayout.VERTICAL);
        final TextView playersValue = text(String.valueOf(playerCount), 28, TEXT, black);
        playersCard.addView(headerRow("מי משחקים?", stepper(playersValue, () -> {
            if (playerCount > 1) { playerCount--; playersValue.setText(String.valueOf(playerCount)); fillNames(namesBox); savePlayers(); }
        }, () -> {
            if (playerCount < MAX_PLAYERS) { playerCount++; playersValue.setText(String.valueOf(playerCount)); fillNames(namesBox); savePlayers(); }
        })));
        fillNames(namesBox);
        playersCard.addView(namesBox, matchWrap(0, dp(8), 0, 0));
        playersCard.addView(text("לחצו על הדמות כדי להחליף אותה", 12, MUTED, medium), matchWrap(0, dp(8), 0, 0));
        col.addView(playersCard, matchWrap(0, 0, 0, dp(14)));

        // questions card
        LinearLayout qCard = card();
        final TextView qValue = text(String.valueOf(questionCount), 28, GOLD, black);
        qCard.addView(headerRow("כמה שאלות?", qValue));
        SeekBar seek = new SeekBar(this);
        seek.setMax(MAX_QUESTIONS - 1);
        seek.setProgress(questionCount - 1);
        seek.setProgressTintList(ColorStateList.valueOf(GOLD));
        seek.setProgressBackgroundTintList(ColorStateList.valueOf(STROKE));
        seek.setThumbTintList(ColorStateList.valueOf(GOLD));
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int progress, boolean fromUser) {
                questionCount = progress + 1;
                qValue.setText(String.valueOf(questionCount));
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        qCard.addView(seek, matchWrap(0, dp(12), 0, dp(4)));
        LinearLayout scale = new LinearLayout(this);
        scale.addView(text("1", 12, MUTED, medium), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        scale.addView(text("30", 12, MUTED, medium));
        qCard.addView(scale);
        col.addView(qCard, matchWrap(0, 0, 0, dp(22)));

        TextView start = primaryButton("יאללה, מתחילים");
        start.setOnClickListener(v -> tryStart());
        col.addView(start, matchWrap(0, 0, 0, dp(12)));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        TextView arch = ghostButton("ארכיון (" + archivedCount() + ")", TEXT);
        arch.setOnClickListener(v -> showArchive());
        TextView reset = ghostButton("איפוס הכול", BAD);
        reset.setOnClickListener(v -> confirmReset());
        LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        LinearLayout.LayoutParams half2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        half2.setMarginStart(dp(10));
        row.addView(arch, half);
        row.addView(reset, half2);
        col.addView(row, matchWrap(0, 0, 0, dp(8)));

        show(scroll(col));
    }

    private void fillNames(LinearLayout box) {
        box.removeAllViews();
        for (int i = 0; i < playerCount; i++) {
            final int idx = i;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPaddingRelative(dp(10), dp(4), dp(10), dp(4));
            row.setBackground(rounded(SURFACE_2, 14, 0, 0));

            final TextView face = avatar(Personality.CHARACTERS[avatars[i]], PLAYER_COLORS[i], 40, 22);
            face.setClickable(true);
            face.setOnClickListener(v -> {
                avatars[idx] = nextFreeCharacter(idx);
                face.setText(Personality.CHARACTERS[avatars[idx]]);
                face.setRotation(-20f);
                face.setScaleX(0.6f);
                face.setScaleY(0.6f);
                face.animate().rotation(0f).scaleX(1f).scaleY(1f).setDuration(350)
                        .setInterpolator(new OvershootInterpolator(3f)).start();
                haptic(face);
                savePlayers();
            });
            row.addView(face, new LinearLayout.LayoutParams(dp(40), dp(40)));

            EditText et = new EditText(this);
            et.setHint("שם שחקן " + (i + 1));
            et.setHintTextColor(MUTED);
            et.setText(names[i]);
            et.setSingleLine(true);
            et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
            et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            et.setTextColor(TEXT);
            et.setTypeface(medium);
            et.setBackground(null);
            et.setTextDirection(View.TEXT_DIRECTION_RTL);
            et.setPaddingRelative(dp(12), dp(10), dp(8), dp(10));
            et.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
                @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
                @Override public void afterTextChanged(Editable s) { names[idx] = s.toString(); savePlayers(); }
            });
            row.addView(et, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            box.addView(row, matchWrap(0, dp(8), 0, 0));
        }
    }

    private void tryStart() {
        int unused = QuestionPicker.countUnused(bank, archive.usedIds());
        if (unused == 0) {
            new AlertDialog.Builder(this)
                    .setTitle("המאגר נגמר")
                    .setMessage("כל השאלות במאגר כבר נשאלו ונמצאות בארכיון. אפשר לאפס הכול עם קוד האיפוס.")
                    .setPositiveButton("איפוס הכול", (d, w) -> confirmReset())
                    .setNegativeButton("ביטול", null)
                    .show();
            return;
        }
        if (unused < questionCount) {
            final int available = unused;
            new AlertDialog.Builder(this)
                    .setTitle("אין מספיק שאלות חדשות")
                    .setMessage("נותרו רק " + available + " שאלות שעוד לא נשאלו. לשחק איתן?")
                    .setPositiveButton("שחקו עם " + available, (d, w) -> startGame(available))
                    .setNegativeButton("ביטול", null)
                    .show();
            return;
        }
        startGame(questionCount);
    }

    private void startGame(int count) {
        String[] players = new String[playerCount];
        for (int i = 0; i < playerCount; i++) players[i] = playerName(i);
        List<Question> picked = QuestionPicker.pick(bank, archive.usedIds(), count, rnd);
        game = new GameSession(players, picked, rnd);
        gameAvatars = new String[playerCount];
        for (int i = 0; i < playerCount; i++) gameAvatars[i] = Personality.CHARACTERS[avatars[i]];
        lastRenderedView = -1;
        lastRenderedPlayer = -1;
        qIndex = 0;
        pIndex = 0;
        viewIndex = 0;
        if (game.players.length > 1) showHandoff(); else showQuestion();
    }

    // ---------------------------------------------------------------- game
    //
    // Round-robin: every player answers the current question (qIndex) and passes the device on.
    // During their turn a player may browse back to any question already reached (<= qIndex)
    // and change their own earlier answers; nobody can jump ahead of the current question.

    /** Pass-the-device screen shown before each turn so nobody sees the others' answers. */
    private void showHandoff() {
        handler.removeCallbacksAndMessages(null);
        screen = Screen.GAME;
        LinearLayout col = column();
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        int pc = PLAYER_COLORS[pIndex];

        TextView step = text("שאלה " + (qIndex + 1) + " מתוך " + game.questions.size(), 14, MUTED, medium);
        step.setGravity(Gravity.CENTER);
        col.addView(step, matchWrap(0, dp(70), 0, dp(24)));

        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(dp(110), dp(110));
        al.gravity = Gravity.CENTER_HORIZONTAL;
        col.addView(avatar(gameAvatars[pIndex], pc, 110, 48), al);

        View face = col.getChildAt(col.getChildCount() - 1);
        face.setScaleX(0f);
        face.setScaleY(0f);
        face.animate().scaleX(1f).scaleY(1f).setStartDelay(120).setDuration(520)
                .setInterpolator(new OvershootInterpolator(2.2f)).start();

        TextView pass = text("העבירו את המכשיר אל", 16, MUTED, medium);
        pass.setGravity(Gravity.CENTER);
        col.addView(pass, matchWrap(0, dp(24), 0, dp(2)));
        TextView nm = text(game.players[pIndex], 34, pc, black);
        nm.setGravity(Gravity.CENTER);
        col.addView(nm, matchWrap(0, 0, 0, dp(14)));

        String hintText = Personality.handoffLine(game.players[pIndex], rnd);
        if (qIndex == 0) hintText += "\n\nכל שחקן עונה על שאלה אחת ומעביר הלאה. בתור שלך אפשר לחזור לשאלות קודמות ולשנות תשובות.";
        TextView hint = text(hintText, 14, MUTED, medium);
        hint.setGravity(Gravity.CENTER);
        hint.setLineSpacing(0, 1.25f);
        col.addView(hint, matchWrap(dp(10), 0, dp(10), dp(36)));

        TextView ready = primaryButton("אני מוכן/ה");
        ready.setOnClickListener(v -> { viewIndex = qIndex; showQuestion(); });
        col.addView(ready, matchWrap(0, 0, 0, 0));
        show(scroll(col));
    }

    private void showQuestion() {
        screen = Screen.GAME;
        final Question q = game.questions.get(viewIndex);
        archive.add(q.id); // once shown, a question is archived for good
        final int total = game.questions.size();
        final int pc = PLAYER_COLORS[pIndex];
        final int chosen = game.choice[pIndex][viewIndex];
        final boolean multi = game.players.length > 1;
        final boolean reviewing = viewIndex < qIndex;
        final boolean fresh = viewIndex != lastRenderedView || pIndex != lastRenderedPlayer;
        lastRenderedView = viewIndex;
        lastRenderedPlayer = pIndex;

        LinearLayout col = column();

        // top bar: player + category
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        if (multi) {
            top.addView(avatar(gameAvatars[pIndex], pc, 30, 14), new LinearLayout.LayoutParams(dp(30), dp(30)));
            TextView who = text(game.players[pIndex], 16, pc, black);
            who.setPaddingRelative(dp(8), 0, dp(8), 0);
            who.setSingleLine(true);
            top.addView(who, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        } else {
            top.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
        }
        Personality.Topic topic = Personality.topic(q.category);
        TextView cat = text(topic.icon + "  " + q.category, 13, topic.color, black);
        cat.setPadding(dp(12), dp(5), dp(12), dp(5));
        cat.setBackground(rounded(Color.argb(40, Color.red(topic.color), Color.green(topic.color), Color.blue(topic.color)), 20, topic.color, 1));
        top.addView(cat);
        col.addView(top, matchWrap(0, dp(4), 0, dp(12)));

        col.addView(navigator(total), matchWrap(0, 0, 0, dp(14)));

        if (reviewing) {
            TextView note = text("את/ה בשאלה קודמת – אפשר לשנות את התשובה שלך", 13, GOLD, medium);
            note.setGravity(Gravity.CENTER);
            note.setPadding(dp(10), dp(7), dp(10), dp(7));
            note.setBackground(rounded(Color.argb(30, 255, 194, 75), 12, 0, 0));
            col.addView(note, matchWrap(0, 0, 0, dp(12)));
        }

        // question
        LinearLayout qCard = new LinearLayout(this);
        qCard.setOrientation(LinearLayout.VERTICAL);
        qCard.setPadding(dp(20), dp(18), dp(20), dp(24));
        qCard.setBackground(rounded(SURFACE, 22, topic.color, 1));
        qCard.addView(text("שאלה " + (viewIndex + 1) + " מתוך " + total, 13, MUTED, medium), matchWrap(0, 0, 0, dp(8)));
        TextView qt = text(q.text, 23, TEXT, black);
        qt.setLineSpacing(0, 1.2f);
        qCard.addView(qt);
        col.addView(qCard, matchWrap(0, 0, 0, dp(16)));
        if (fresh) {
            qCard.setAlpha(0f);
            qCard.setScaleX(0.94f);
            qCard.setScaleY(0.94f);
            qCard.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(300)
                    .setInterpolator(new DecelerateInterpolator(2f)).start();
        }

        for (int s = 0; s < 4; s++) {
            final int slot = s;
            View tile = answerTile(SLOT_LETTERS[s], game.answerText(viewIndex, s), SLOT_COLORS[s], chosen == s);
            tile.setOnClickListener(v -> { haptic(v); select(slot); });
            col.addView(tile, matchWrap(0, 0, 0, dp(10)));
            if (fresh) {
                tile.setAlpha(0f);
                tile.setTranslationX(dp(s % 2 == 0 ? 60 : -60));
                tile.animate().alpha(1f).translationX(0f).setStartDelay(90L + s * 70L).setDuration(320)
                        .setInterpolator(new DecelerateInterpolator(2f)).start();
            }
        }

        // prev / next (next only up to the current question)
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        TextView prev = ghostButton("→  הקודמת", viewIndex > 0 ? TEXT : STROKE);
        TextView next = ghostButton("הבאה  ←", viewIndex < qIndex ? TEXT : STROKE);
        prev.setOnClickListener(v -> { if (viewIndex > 0) { viewIndex--; showQuestion(); } });
        next.setOnClickListener(v -> { if (viewIndex < qIndex) { viewIndex++; showQuestion(); } });
        LinearLayout.LayoutParams h1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        LinearLayout.LayoutParams h2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        h2.setMarginStart(dp(10));
        nav.addView(prev, h1);
        nav.addView(next, h2);
        col.addView(nav, matchWrap(0, dp(6), 0, dp(12)));

        // pass on / finish
        boolean currentAnswered = game.choice[pIndex][qIndex] >= 0;
        TextView done;
        if (!currentAnswered) {
            done = ghostButton(reviewing ? "חזרה לשאלה " + (qIndex + 1) + " כדי להמשיך" : "בחרו תשובה כדי להמשיך", MUTED);
            done.setOnClickListener(v -> { if (viewIndex != qIndex) { viewIndex = qIndex; showQuestion(); } });
        } else {
            done = primaryButton(passLabel());
            done.setOnClickListener(v -> endTurn());
        }
        col.addView(done, matchWrap(0, 0, 0, 0));

        show(scroll(col));
    }

    private String passLabel() {
        boolean lastPlayer = pIndex == game.players.length - 1;
        boolean lastQuestion = qIndex == game.questions.size() - 1;
        if (lastPlayer && lastQuestion) return "לתוצאות";
        if (game.players.length == 1) return "לשאלה הבאה";
        return "העבירו ל" + game.players[(pIndex + 1) % game.players.length];
    }

    /** Numbered dots: gold = answered by this player, outlined = shown now, dim = not reached yet. */
    private View navigator(int total) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int perRow = 10;
        for (int start = 0; start < total; start += perRow) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int i = start; i < start + perRow; i++) {
                LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(0, dp(28), 1f);
                cl.setMargins(dp(2), dp(2), dp(2), dp(2));
                if (i >= total) { row.addView(new View(this), cl); continue; }
                final int idx = i;
                boolean reachable = i <= qIndex;
                boolean answered = game.choice[pIndex][i] >= 0;
                boolean current = i == viewIndex;
                int fg = answered ? INK : (current ? TEXT : (reachable ? MUTED : STROKE));
                TextView d = text(String.valueOf(i + 1), 12, fg, black);
                d.setGravity(Gravity.CENTER);
                d.setTextDirection(View.TEXT_DIRECTION_LTR);
                int bg = answered ? GOLD : (reachable ? SURFACE : BG);
                d.setBackground(rounded(bg, 9, current ? TEXT : STROKE, current ? 2 : 1));
                if (reachable) {
                    d.setClickable(true);
                    d.setOnClickListener(v -> { viewIndex = idx; showQuestion(); });
                }
                row.addView(d, cl);
            }
            box.addView(row);
        }
        return box;
    }

    private View answerTile(String letter, String answer, int color, boolean selected) {
        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.HORIZONTAL);
        tile.setGravity(Gravity.CENTER_VERTICAL);
        tile.setPaddingRelative(dp(12), dp(12), dp(14), dp(12));
        tile.setMinimumHeight(dp(60));
        tile.setClickable(true);
        pressable(tile);
        int bg = selected ? Color.argb(70, Color.red(color), Color.green(color), Color.blue(color)) : SURFACE_2;
        tile.setBackground(ripple(bg, color, 18, selected ? 3 : 2));

        TextView badge = text(selected ? "✓" : letter, 17, INK, black);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(rounded(color, 12, 0, 0));
        tile.addView(badge, new LinearLayout.LayoutParams(dp(38), dp(38)));

        TextView t = text(answer, 17, TEXT, selected ? black : medium);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tl.setMarginStart(dp(14));
        tile.addView(t, tl);
        return tile;
    }

    private void select(int slot) {
        game.choice[pIndex][viewIndex] = slot;
        showQuestion();
        // a single player moves on automatically after answering the current question
        if (game.players.length == 1 && viewIndex == qIndex && qIndex < game.questions.size() - 1) {
            final int answered = qIndex;
            handler.postDelayed(() -> {
                if (screen == Screen.GAME && game != null && qIndex == answered && viewIndex == answered) endTurn();
            }, 280);
        }
    }

    private void endTurn() {
        handler.removeCallbacksAndMessages(null);
        pIndex++;
        if (pIndex >= game.players.length) {
            pIndex = 0;
            qIndex++;
        }
        if (qIndex >= game.questions.size()) {
            showResults();
            return;
        }
        viewIndex = qIndex;
        if (game.players.length > 1) showHandoff(); else showQuestion();
    }

    // ---------------------------------------------------------------- results

    private void showResults() {
        screen = Screen.RESULTS;
        LinearLayout col = column();
        int n = game.questions.size();

        TextView over = text("סוף הסבב", 14, MUTED, medium);
        over.setGravity(Gravity.CENTER);
        col.addView(over, matchWrap(0, dp(10), 0, dp(2)));

        String headline;
        List<Integer> w = game.winners();
        if (game.players.length == 1) {
            headline = scoreWord(game.score(0), n);
        } else if (game.bestScore() == 0) {
            headline = "אף אחד לא צבר נקודות";
        } else if (w.size() == 1) {
            headline = "👑 " + game.players[w.get(0)] + " ניצח/ה!";
        } else {
            StringBuilder sb = new StringBuilder("🤝 תיקו בין ");
            for (int i = 0; i < w.size(); i++) {
                if (i > 0) sb.append(i == w.size() - 1 ? " ו" : ", ");
                sb.append(game.players[w.get(i)]);
            }
            headline = sb.toString();
        }
        TextView head = text(headline, 30, GOLD, black);
        head.setGravity(Gravity.CENTER);
        col.addView(head, matchWrap(0, 0, 0, dp(20)));
        head.setScaleX(0.3f);
        head.setScaleY(0.3f);
        head.setAlpha(0f);
        head.animate().scaleX(1f).scaleY(1f).alpha(1f).setStartDelay(game.players.length > 1 ? 1300 : 200)
                .setDuration(600).setInterpolator(new OvershootInterpolator(2.5f)).start();

        List<Integer> order = new ArrayList<>();
        for (int p = 0; p < game.players.length; p++) order.add(p);
        order.sort((a, b) -> game.score(b) - game.score(a));

        if (game.players.length == 1) {
            col.addView(bigScore(game.score(0), n), matchWrap(0, 0, 0, dp(20)));
        } else {
            col.addView(podium(order), matchWrap(0, 0, 0, dp(14)));
            for (int i = 3; i < order.size(); i++) {
                int p = order.get(i);
                LinearLayout r = new LinearLayout(this);
                r.setOrientation(LinearLayout.HORIZONTAL);
                r.setGravity(Gravity.CENTER_VERTICAL);
                r.setPadding(dp(12), dp(10), dp(14), dp(10));
                r.setBackground(rounded(SURFACE, 14, 0, 0));
                r.addView(text(String.valueOf(place(p)), 15, MUTED, black), new LinearLayout.LayoutParams(dp(24), ViewGroup.LayoutParams.WRAP_CONTENT));
                r.addView(avatar(gameAvatars[p], PLAYER_COLORS[p], 30, 14), new LinearLayout.LayoutParams(dp(30), dp(30)));
                TextView nm = text(game.players[p], 16, TEXT, medium);
                nm.setPaddingRelative(dp(10), 0, 0, 0);
                r.addView(nm, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                r.addView(text(game.score(p) + " נק'", 16, TEXT, black));
                col.addView(r, matchWrap(0, 0, 0, dp(8)));
            }
        }

        col.addView(titlesCard(), matchWrap(0, dp(6), 0, dp(14)));

        TextView again = primaryButton("משחק חדש");
        again.setOnClickListener(v -> showHome());
        col.addView(again, matchWrap(0, dp(10), 0, dp(26)));

        col.addView(text("התשובות הנכונות", 20, TEXT, black), matchWrap(0, 0, 0, dp(12)));

        for (int q = 0; q < n; q++) {
            Question qq = game.questions.get(q);
            LinearLayout c = card();
            LinearLayout hdr = new LinearLayout(this);
            hdr.setOrientation(LinearLayout.HORIZONTAL);
            TextView num = text(String.valueOf(q + 1), 13, INK, black);
            num.setGravity(Gravity.CENTER);
            num.setBackground(rounded(GOLD, 8, 0, 0));
            hdr.addView(num, new LinearLayout.LayoutParams(dp(26), dp(26)));
            TextView qtext = text(qq.text, 15, TEXT, medium);
            qtext.setPaddingRelative(dp(10), 0, 0, 0);
            hdr.addView(qtext, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            c.addView(hdr);

            TextView correct = text("✓  " + qq.correctAnswer(), 15, GOOD, black);
            correct.setPadding(dp(12), dp(8), dp(12), dp(8));
            correct.setBackground(rounded(Color.argb(38, 61, 220, 151), 10, 0, 0));
            c.addView(correct, matchWrap(0, dp(10), 0, dp(6)));

            for (int p = 0; p < game.players.length; p++) {
                int ch = game.choice[p][q];
                boolean ok = game.isCorrect(p, q);
                String ans = ch < 0 ? "—" : game.answerText(q, ch);
                String who = game.players.length > 1 ? game.players[p] : "התשובה שלך";
                LinearLayout pr = new LinearLayout(this);
                pr.setOrientation(LinearLayout.HORIZONTAL);
                pr.setGravity(Gravity.CENTER_VERTICAL);
                View dot = new View(this);
                GradientDrawable dd = new GradientDrawable();
                dd.setShape(GradientDrawable.OVAL);
                dd.setColor(game.players.length > 1 ? PLAYER_COLORS[p] : MUTED);
                dot.setBackground(dd);
                LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(dp(8), dp(8));
                dl.setMarginStart(dp(2));
                dl.setMarginEnd(dp(8));
                pr.addView(dot, dl);
                pr.addView(text(who + ": " + ans, 13, MUTED, medium), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                pr.addView(text(ok ? "✓" : "✗", 15, ok ? GOOD : BAD, black));
                c.addView(pr, matchWrap(0, dp(3), 0, dp(3)));
            }
            col.addView(c, matchWrap(0, 0, 0, dp(10)));
        }

        TextView again2 = primaryButton("משחק חדש");
        again2.setOnClickListener(v -> showHome());
        col.addView(again2, matchWrap(0, dp(8), 0, dp(10)));

        FrameLayout frame = new FrameLayout(this);
        frame.addView(scroll(col), new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        boolean celebrate = game.bestScore() > 0 && (game.players.length > 1 || game.score(0) * 2 >= n);
        if (celebrate) {
            final ConfettiView confetti = new ConfettiView(this, new int[]{GOLD, SLOT_COLORS[0], SLOT_COLORS[1], SLOT_COLORS[2], PLAYER_COLORS[3], PLAYER_COLORS[4]});
            confetti.setVisibility(View.INVISIBLE);
            frame.addView(confetti, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            handler.postDelayed(() -> { confetti.setVisibility(View.VISIBLE); confetti.invalidate(); haptic(confetti); },
                    game.players.length > 1 ? 1300 : 250);
        }
        show(frame);
    }

    private String scoreWord(int score, int n) {
        double r = n == 0 ? 0 : (double) score / n;
        if (r == 1.0) return "מושלם!";
        if (r >= 0.8) return "מצוין!";
        if (r >= 0.5) return "יפה מאוד!";
        return "בפעם הבאה זה יילך!";
    }

    private View bigScore(int score, int n) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(dp(20), dp(26), dp(20), dp(26));
        box.setBackground(rounded(SURFACE, 22, GOLD, 2));
        TextView big = text(score + "/" + n, 54, TEXT, black);
        big.setTextDirection(View.TEXT_DIRECTION_LTR);
        big.setGravity(Gravity.CENTER);
        box.addView(big);
        TextView l = text("תשובות נכונות", 14, MUTED, medium);
        l.setGravity(Gravity.CENTER);
        box.addView(l);
        return box;
    }

    /** Competition ranking: players with equal scores share a place (1, 1, 3...). */
    private int place(int player) {
        int higher = 0;
        for (int p = 0; p < game.players.length; p++) if (game.score(p) > game.score(player)) higher++;
        return higher + 1;
    }

    /**
     * Podium for the top three slots: second, first, third (first in the middle).
     * Block height and color follow the player's place, so tied players stand at the same height.
     */
    private View podium(List<Integer> order) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.BOTTOM);
        int[] slotOrder = order.size() >= 3 ? new int[]{1, 0, 2} : (order.size() == 2 ? new int[]{1, 0} : new int[]{0});
        for (int slot : slotOrder) {
            int p = order.get(slot);
            int pl = place(p);
            boolean first = pl == 1;
            int height = pl == 1 ? 118 : (pl == 2 ? 84 : 60);
            int pc = PLAYER_COLORS[p];
            LinearLayout colm = new LinearLayout(this);
            colm.setOrientation(LinearLayout.VERTICAL);
            colm.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM);

            int size = first ? 56 : 46;
            LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(dp(size), dp(size));
            al.gravity = Gravity.CENTER_HORIZONTAL;
            colm.addView(avatar(gameAvatars[p], pc, size, first ? 24 : 20), al);
            TextView nm = text(game.players[p], 14, TEXT, black);
            nm.setGravity(Gravity.CENTER);
            nm.setSingleLine(true);
            colm.addView(nm, matchWrap(0, dp(6), 0, 0));
            TextView sc = text("0 נק'", 13, MUTED, medium);
            sc.setGravity(Gravity.CENTER);
            colm.addView(sc, matchWrap(0, 0, 0, dp(6)));
            long delay = pl == 1 ? 1000 : (pl == 2 ? 600 : 200);
            countUp(sc, game.score(p), delay);

            TextView block = text(String.valueOf(pl), first ? 34 : 26, INK, black);
            block.setGravity(Gravity.CENTER);
            GradientDrawable bd = new GradientDrawable();
            bd.setColor(first ? GOLD : pc);
            float r = dp(14);
            bd.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
            block.setBackground(bd);
            colm.addView(block, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(height)));
            block.setPivotY(dp(height));
            block.setScaleY(0f);
            block.animate().scaleY(1f).setStartDelay(delay).setDuration(550)
                    .setInterpolator(new OvershootInterpolator(1.4f)).start();

            LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            cl.setMargins(dp(4), 0, dp(4), 0);
            row.addView(colm, cl);
        }
        return row;
    }

    // ---------------------------------------------------------------- archive

    private void showArchive() {
        screen = Screen.ARCHIVE;
        LinearLayout col = column();

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(text("הארכיון", 30, TEXT, black), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView back = ghostButton("חזרה", TEXT);
        back.setOnClickListener(v -> showHome());
        top.addView(back, new LinearLayout.LayoutParams(dp(100), ViewGroup.LayoutParams.WRAP_CONTENT));
        col.addView(top, matchWrap(0, dp(8), 0, dp(4)));
        col.addView(text(archivedCount() + " שאלות שכבר נשאלו ולא יחזרו", 14, MUTED, medium), matchWrap(0, 0, 0, dp(16)));

        List<String> ids = archive.newestFirst();
        if (ids.isEmpty()) {
            TextView empty = text("עוד לא נשאלו שאלות. כל שאלה שתוצג במשחק תגיע לכאן.", 16, MUTED, medium);
            empty.setGravity(Gravity.CENTER);
            col.addView(empty, matchWrap(0, dp(40), 0, dp(40)));
        }
        int shownCount = 0;
        for (String id : ids) {
            Question q = byId.get(id);
            if (q == null) continue;
            LinearLayout c = card();
            c.addView(text(q.category, 12, GOLD, medium));
            c.addView(text(q.text, 15, TEXT, medium), matchWrap(0, dp(4), 0, dp(6)));
            c.addView(text("✓  " + q.correctAnswer(), 14, GOOD, black));
            col.addView(c, matchWrap(0, 0, 0, dp(8)));
            if (++shownCount >= 300) break; // keep the screen light
        }

        if (!ids.isEmpty()) {
            TextView reset = ghostButton("איפוס הכול", BAD);
            reset.setOnClickListener(v -> confirmReset());
            col.addView(reset, matchWrap(0, dp(8), 0, dp(10)));
        }
        show(scroll(col));
    }

    /** Full reset of the archive, protected by a code so it isn't done casually. */
    private void confirmReset() {
        final EditText code = new EditText(this);
        code.setHint("קוד איפוס");
        code.setSingleLine(true);
        code.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        code.setGravity(Gravity.CENTER);
        LinearLayout box = new LinearLayout(this);
        box.setPadding(dp(24), dp(8), dp(24), 0);
        box.addView(code, matchWrap(0, 0, 0, 0));

        new AlertDialog.Builder(this)
                .setTitle("איפוס הכול")
                .setMessage("כל " + archivedCount() + " השאלות שנשאלו עד כה יחזרו להיות פעילות ויוכלו להישאל שוב.\nכדי לאשר, הקלידו את קוד האיפוס:")
                .setView(box)
                .setPositiveButton("אפס", (d, w) -> {
                    if (RESET_CODE.equals(code.getText().toString().trim())) {
                        archive.clear();
                        Toast.makeText(this, "האיפוס בוצע – כל השאלות פעילות שוב", Toast.LENGTH_LONG).show();
                        showHome();
                    } else {
                        Toast.makeText(this, "קוד שגוי – האיפוס לא בוצע", Toast.LENGTH_LONG).show();
                    }
                })
                .setNegativeButton("ביטול", null)
                .show();
    }

    // ---------------------------------------------------------------- back

    @Override
    public void onBackPressed() {
        switch (screen) {
            case GAME:
                new AlertDialog.Builder(this)
                        .setTitle("לצאת מהמשחק?")
                        .setMessage("השאלות שכבר הוצגו יישארו בארכיון.")
                        .setPositiveButton("יציאה", (d, w) -> showHome())
                        .setNegativeButton("המשך לשחק", null)
                        .show();
                break;
            case RESULTS:
            case ARCHIVE:
                showHome();
                break;
            default:
                super.onBackPressed();
        }
    }

    // ---------------------------------------------------------------- motion & personality helpers

    private void show(View root) {
        root.setAlpha(0f);
        setContentView(root);
        root.animate().alpha(1f).setDuration(220).start();
    }

    /** Shrinks slightly while pressed; clicks still go through. */
    private void pressable(final View v) {
        v.setOnTouchListener((view, e) -> {
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) {
                view.animate().scaleX(0.96f).scaleY(0.96f).setStartDelay(0).setDuration(90).start();
            } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                view.animate().scaleX(1f).scaleY(1f).setStartDelay(0).setDuration(160)
                        .setInterpolator(new OvershootInterpolator(3f)).start();
            }
            return false;
        });
    }

    private void haptic(View v) {
        v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
    }

    private void countUp(final TextView tv, final int target, long delay) {
        ValueAnimator va = ValueAnimator.ofInt(0, target);
        va.setStartDelay(delay);
        va.setDuration(Math.max(300, 90L * target));
        va.addUpdateListener(an -> tv.setText(an.getAnimatedValue() + " נק'"));
        va.start();
    }

    private int nextFreeCharacter(int slot) {
        int n = Personality.CHARACTERS.length;
        for (int step = 1; step <= n; step++) {
            int cand = (avatars[slot] + step) % n;
            boolean taken = false;
            for (int i = 0; i < playerCount; i++) if (i != slot && avatars[i] == cand) taken = true;
            if (!taken) return cand;
        }
        return avatars[slot];
    }

    private void savePlayers() {
        SharedPreferences.Editor ed = playerPrefs.edit();
        ed.putInt("count", playerCount);
        for (int i = 0; i < MAX_PLAYERS; i++) {
            ed.putString("name_" + i, names[i] == null ? "" : names[i]);
            ed.putInt("avatar_" + i, avatars[i]);
        }
        ed.apply();
    }

    /** One fun title per player, based on the topic they nailed most often. */
    private View titlesCard() {
        LinearLayout c = card();
        c.addView(text("התארים של הסבב", 17, TEXT, black), matchWrap(0, 0, 0, dp(8)));
        for (int p = 0; p < game.players.length; p++) {
            Map<String, Integer> per = new HashMap<>();
            String best = null;
            int bestN = 0;
            for (int q = 0; q < game.questions.size(); q++) {
                if (!game.isCorrect(p, q)) continue;
                String cat = game.questions.get(q).category;
                int k = per.containsKey(cat) ? per.get(cat) + 1 : 1;
                per.put(cat, k);
                if (k > bestN) { bestN = k; best = cat; }
            }
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.addView(avatar(gameAvatars[p], PLAYER_COLORS[p], 36, 19), new LinearLayout.LayoutParams(dp(36), dp(36)));
            LinearLayout tx = new LinearLayout(this);
            tx.setOrientation(LinearLayout.VERTICAL);
            tx.setPaddingRelative(dp(10), 0, 0, 0);
            tx.addView(text(game.players[p], 13, MUTED, medium));
            if (best == null) {
                tx.addView(text(Personality.ZERO_TITLE, 16, TEXT, black));
            } else {
                Personality.Topic tp = Personality.topic(best);
                tx.addView(text(tp.icon + " " + tp.title, 16, tp.color, black));
            }
            r.addView(tx, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            c.addView(r, matchWrap(0, dp(5), 0, dp(5)));
        }
        return c;
    }

    // ---------------------------------------------------------------- ui helpers

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private String initial(String name) {
        String n = name.trim();
        if (n.isEmpty()) return "?";
        return n.substring(0, Character.charCount(n.codePointAt(0)));
    }

    private LinearLayout column() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        col.setPadding(dp(18), dp(16), dp(18), dp(28));
        return col;
    }

    private ScrollView scroll(View content) {
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(BG);
        sv.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        sv.setFillViewport(true);
        sv.addView(content, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return sv;
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(16), dp(14), dp(16), dp(14));
        c.setBackground(rounded(SURFACE, 20, STROKE, 1));
        return c;
    }

    private LinearLayout headerRow(String label, View right) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.addView(text(label, 18, TEXT, black), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        r.addView(right);
        return r;
    }

    private TextView text(String s, int sp, int color, Typeface tf) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setTextDirection(View.TEXT_DIRECTION_RTL);
        t.setTypeface(tf);
        return t;
    }

    private TextView primaryButton(String label) {
        TextView b = text(label, 19, INK, black);
        pressable(b);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(16), dp(17), dp(16), dp(17));
        b.setClickable(true);
        b.setBackground(ripple(GOLD, 0, 18));
        return b;
    }

    private TextView ghostButton(String label, int color) {
        TextView b = text(label, 15, color, medium);
        pressable(b);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(12), dp(13), dp(12), dp(13));
        b.setClickable(true);
        b.setBackground(ripple(SURFACE, STROKE, 16));
        return b;
    }

    private TextView avatar(String letter, int color, int sizeDp, int sp) {
        TextView a = text(letter, sp, INK, black);
        a.setGravity(Gravity.CENTER);
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(color);
        a.setBackground(d);
        a.setMinimumWidth(dp(sizeDp));
        a.setMinimumHeight(dp(sizeDp));
        return a;
    }

    private View stepper(TextView value, Runnable minus, Runnable plus) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView p = roundIcon("+");
        TextView m = roundIcon("−");
        p.setOnClickListener(v -> plus.run());
        m.setOnClickListener(v -> minus.run());
        value.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(dp(40), dp(40));
        // In RTL the first child sits on the right.
        row.addView(p, bl);
        row.addView(value, new LinearLayout.LayoutParams(dp(48), ViewGroup.LayoutParams.WRAP_CONTENT));
        row.addView(m, bl);
        return row;
    }

    private TextView roundIcon(String s) {
        TextView t = text(s, 22, TEXT, black);
        pressable(t);
        t.setGravity(Gravity.CENTER);
        t.setClickable(true);
        t.setBackground(ripple(SURFACE_2, STROKE, 20));
        return t;
    }

    private GradientDrawable rounded(int color, int radiusDp, int strokeColor, int strokeDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radiusDp));
        if (strokeDp > 0) d.setStroke(dp(strokeDp), strokeColor);
        return d;
    }

    private Drawable ripple(int color, int strokeColor, int radiusDp) {
        return ripple(color, strokeColor, radiusDp, strokeColor == 0 ? 0 : 2);
    }

    private Drawable ripple(int color, int strokeColor, int radiusDp, int strokeDp) {
        GradientDrawable content = rounded(color, radiusDp, strokeColor, strokeDp);
        return new RippleDrawable(ColorStateList.valueOf(Color.argb(60, 255, 255, 255)), content, null);
    }

    private LinearLayout.LayoutParams matchWrap(int l, int t, int r, int b) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(l, t, r, b);
        return lp;
    }
}
