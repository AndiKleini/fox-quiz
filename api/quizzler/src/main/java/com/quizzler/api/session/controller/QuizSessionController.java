package com.quizzler.api.session.controller;

import com.quizzler.api.session.dto.QuizSessionDto;
import com.quizzler.api.session.dto.SessionListItemDto;
import com.quizzler.api.session.dto.SessionPageDto;
import com.quizzler.api.session.dto.SessionPageSearchParameter;
import com.quizzler.api.session.service.QuizSessionService;
import com.quizzler.api.session.service.SessionCatalogService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/session")
public class QuizSessionController {

    private final QuizSessionService quizSessionService;
    private final SessionCatalogService sessionCatalogService;

    public QuizSessionController(QuizSessionService quizSessionService,
                                 SessionCatalogService sessionCatalogService) {
        this.quizSessionService = quizSessionService;
        this.sessionCatalogService = sessionCatalogService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public QuizSessionDto createSession() {
        return quizSessionService.createSession();
    }

    @GetMapping
    public ResponseEntity<SessionPageDto> getSessions(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "" + SessionCatalogService.DEFAULT_PAGE_SIZE) int size) {

        if (page < 0) {
            return ResponseEntity.badRequest().build();
        }

        if (size < 1) {
            return ResponseEntity.badRequest().build();
        }

        return ResponseEntity.ok(sessionCatalogService.getSessions(new SessionPageSearchParameter(search, page, size)));
    }

    @GetMapping("/{publicId}")
    public SessionListItemDto getSession(@PathVariable String publicId) {
        return sessionCatalogService.getSession(publicId);
    }
}
