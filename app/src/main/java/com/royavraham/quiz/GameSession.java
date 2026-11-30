package com.royavraham.quiz;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** State of one game: players, the questions drawn, shuffled answer order, and every player's choice. */
public final class GameSession {
    public final String[] players;
    public final List<Question> questions;
    /** shown[q][slot] = index into question.answers shown in that slot. */
    public final int[][] shown;
    /** choice[p][q] = slot chosen by player p for question q, -1 if unanswered. */
    public final int[][] choice;

    public GameSession(String[] players, List<Question> questions, Random rnd) {
        this.players = players;
        this.questions = questions;
        this.shown = new int[questions.size()][];
        for (int q = 0; q < questions.size(); q++) {
            List<Integer> order = new ArrayList<>(Arrays.asList(0, 1, 2, 3));
            Collections.shuffle(order, rnd);
            shown[q] = new int[4];
            for (int s = 0; s < 4; s++) shown[q][s] = order.get(s);
        }
        this.choice = new int[players.length][questions.size()];
        for (int[] row : choice) Arrays.fill(row, -1);
    }

    public String answerText(int q, int slot) {
        return questions.get(q).answers[shown[q][slot]];
    }

    public int correctSlot(int q) {
        for (int s = 0; s < 4; s++) if (shown[q][s] == 0) return s;
        throw new IllegalStateException();
    }

    public boolean isCorrect(int player, int q) {
        return choice[player][q] == correctSlot(q);
    }

    public int score(int player) {
        int s = 0;
        for (int q = 0; q < questions.size(); q++) if (isCorrect(player, q)) s++;
        return s;
    }

    public int bestScore() {
        int best = 0;
        for (int p = 0; p < players.length; p++) best = Math.max(best, score(p));
        return best;
    }

    /** All players sharing the top score (more than one means a tie). */
    public List<Integer> winners() {
        int best = bestScore();
        List<Integer> w = new ArrayList<>();
        for (int p = 0; p < players.length; p++) if (score(p) == best) w.add(p);
        return w;
    }
}
