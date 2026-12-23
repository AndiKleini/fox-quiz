package com.quizzler.api.questions.domain;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

import com.quizzler.api.questions.api.NewQuestion;

/**
 * Identifies a question by its content: two questions have the same key exactly if type, title,
 * text, categories and the ordered options with their state are equal.
 *
 * Stored keys depend on this encoding. Changing it makes imports miss the existing questions.
 */
final class QuestionContentKey {

    private QuestionContentKey() {
    }

    static String of(NewQuestion question) {
        StringBuilder content = new StringBuilder();
        append(content, question.type().name());
        append(content, question.title());
        append(content, question.text());
        append(content, question.positiveCategory());
        append(content, question.negativeCategory());
        for (String option : question.options()) {
            append(content, option);
            append(content, question.correctOptions().contains(option) ? "1" : "0");
        }
        return sha256(content.toString());
    }

    /** Prefixes the value with its length, so that adjacent values cannot run into each other. */
    private static void append(StringBuilder content, String value) {
        if (value == null) {
            content.append("-;");
        } else {
            content.append(value.length()).append(':').append(value).append(';');
        }
    }

    private static String sha256(String content) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(content.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Every Java platform provides SHA-256", e);
        }
    }
}
