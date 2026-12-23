package com.quizzler.api.session.dto;

import java.util.List;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

/**
 * One session to be imported (REQ_11).
 *
 * {@code session-upload.schema.json} documents the same contract for the authors of session
 * files. A change here has to be made there as well.
 *
 * @param sessionId the public id of the session, it is part of the quiz link
 */
public record SessionImportDto(
        @NotNull(message = "is required")
        @Size(max = 255, message = "must have at most {max} characters")
        @Pattern(regexp = "[A-Za-z0-9_-]+", message = "may only contain letters, digits, '-' and '_'")
        String sessionId,

        @NotBlank(message = "is required and must not be blank")
        @Size(max = 255, message = "must have at most {max} characters")
        String name,

        @NotEmpty(message = "must contain at least one question")
        List<@NotNull(message = "must not be null") @Valid QuestionImportDto> questions) {
}
