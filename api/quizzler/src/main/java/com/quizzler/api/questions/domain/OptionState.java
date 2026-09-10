package com.quizzler.api.questions.domain;

import java.util.Arrays;

/**
 * State of an option within its question.
 *
 * Persisted as the explicit numeric code, so that further states can be added without
 * changing the meaning of already stored rows.
 */
public enum OptionState {

    INCORRECT((short) 0),
    CORRECT((short) 1);

    private final short code;

    OptionState(short code) {
        this.code = code;
    }

    public short getCode() {
        return code;
    }

    public static OptionState fromCode(short code) {
        return Arrays.stream(values())
                .filter(state -> state.code == code)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown option state code " + code));
    }
}
