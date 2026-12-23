package com.quizzler.api.session.controller;

import java.util.List;
import java.util.stream.Collectors;

import com.fasterxml.jackson.core.JsonParseException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import com.fasterxml.jackson.databind.exc.UnrecognizedPropertyException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.quizzler.api.session.domain.question.QuestionKind;
import com.quizzler.api.session.dto.SessionImportErrorDto;
import com.quizzler.api.session.dto.SessionImportViolation;
import com.quizzler.api.session.service.InvalidSessionImportException;
import com.quizzler.api.session.service.SessionNameAlreadyUsedException;
import com.quizzler.api.session.service.SessionNotFoundException;

@RestControllerAdvice(assignableTypes = {QuizSessionController.class})
public class QuizSessionExceptionHandler {

    @ExceptionHandler(SessionNotFoundException.class)
    public ResponseEntity<String> handleSessionNotFound(SessionNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Session not found");
    }

    /** The body is missing, no JSON, or does not have the structure of an import. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<SessionImportErrorDto> handleUnreadableBody(HttpMessageNotReadableException ex) {
        return ResponseEntity.badRequest().body(new SessionImportErrorDto(List.of(toViolation(ex.getCause()))));
    }

    private static SessionImportViolation toViolation(Throwable cause) {
        if (cause instanceof JsonMappingException mappingException
                && !(cause.getCause() instanceof JsonParseException)) {
            return new SessionImportViolation(locationOf(mappingException), ruleOf(mappingException));
        }
        return new SessionImportViolation("$", "must be valid JSON");
    }

    private static String locationOf(JsonMappingException ex) {
        return ex.getPath().stream()
                .map(step -> step.getFieldName() == null ? "[" + step.getIndex() + "]" : "." + step.getFieldName())
                .collect(Collectors.joining("", "$", ""));
    }

    /** The exceptions' own messages quote the content and name Java types, so they are not passed on. */
    private static String ruleOf(JsonMappingException ex) {
        if (ex instanceof UnrecognizedPropertyException) {
            return "is not an allowed property";
        }
        if (ex instanceof InvalidFormatException invalidFormat && invalidFormat.getTargetType() == QuestionKind.class) {
            return "must be SINGLE_PICK, MULTI_PICK or DECISION";
        }
        return ex.getPath().isEmpty() ? "must be a list of sessions" : "has the wrong data type";
    }

    @ExceptionHandler(InvalidSessionImportException.class)
    public ResponseEntity<SessionImportErrorDto> handleInvalidSessionImport(InvalidSessionImportException ex) {
        return ResponseEntity.badRequest().body(new SessionImportErrorDto(ex.getViolations()));
    }

    @ExceptionHandler(SessionNameAlreadyUsedException.class)
    public ResponseEntity<SessionImportErrorDto> handleSessionNameAlreadyUsed(SessionNameAlreadyUsedException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new SessionImportErrorDto(ex.getViolations()));
    }
}
