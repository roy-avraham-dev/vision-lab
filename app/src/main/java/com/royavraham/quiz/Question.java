package com.royavraham.quiz;

/** A single multiple-choice question. answers[0] is always the correct answer in the bank. */
public final class Question {
    public final String id;
    public final String category;
    public final String text;
    public final String[] answers;

    public Question(String id, String category, String text, String[] answers) {
        if (answers == null || answers.length != 4) {
            throw new IllegalArgumentException("Question " + id + " must have exactly 4 answers");
        }
        this.id = id;
        this.category = category;
        this.text = text;
        this.answers = answers;
    }

    public String correctAnswer() {
        return answers[0];
    }
}
