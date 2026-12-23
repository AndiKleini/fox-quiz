package com.quizzler.api.session.dto;

import java.util.List;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

import com.quizzler.api.session.domain.question.QuestionKind;

import org.hibernate.validator.constraints.UniqueElements;

/**
 * One question of a session to be imported (REQ_11).
 *
 * The rules that depend on the type, such as the number of correct options, are not part of the
 * constraints here. They belong to the questions context.
 *
 * @param positiveCategory for DECISION only
 * @param negativeCategory for DECISION only
 * @param correctOptions   each has to equal one of the options. For DECISION these are the options
 *                         of the positive category, which may be none
 */
public record QuestionImportDto(
        @NotBlank(message = "is required and must not be blank")
        @Size(max = 255, message = "must have at most {max} characters")
        String title,

        @NotBlank(message = "is required and must not be blank")
        @Size(max = 2000, message = "must have at most {max} characters")
        String text,

        @NotNull(message = "is required")
        QuestionKind type,

        @Size(max = 255, message = "must have at most {max} characters")
        String positiveCategory,

        @Size(max = 255, message = "must have at most {max} characters")
        String negativeCategory,

        @NotNull(message = "is required")
        @Size(min = 2, message = "must contain at least {min} options")
        @UniqueElements(message = "must not contain duplicates")
        List<@NotBlank(message = "must not be blank")
             @Size(max = 1000, message = "must have at most {max} characters") String> options,

        @NotNull(message = "is required")
        @UniqueElements(message = "must not contain duplicates")
        List<@NotNull(message = "must not be null") String> correctOptions) {
}
