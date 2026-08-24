package com.quizzler.api.controller;

import com.quizzler.api.dto.SessionPageDto;
import com.quizzler.api.service.SessionCatalogService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * The trainer's list of all sessions (REQ_7) — the entry point into the session dashboard.
 *
 * Deliberately a class of its own next to {@link QuizSessionController}, which serves the
 * quizzer: a list of all sessions is a list of all quiz links and must never be reachable
 * without trainer authentication, while {@code GET /session/{publicId}} has to stay
 * anonymous. The whole class is the surface REQ_8 has to protect; under which path prefix
 * the trainer endpoints finally live is REQ_8's decision.
 */
@RestController
@RequestMapping("/session")
public class SessionCatalogController {

    private final SessionCatalogService sessionCatalogService;

    public SessionCatalogController(SessionCatalogService sessionCatalogService) {
        this.sessionCatalogService = sessionCatalogService;
    }

    /**
     * One slice of the session list, ordered by label. The optional {@code search} term
     * filters over all sessions, so the figures of the slice refer to the matching ones.
     */
    @GetMapping
    public SessionPageDto getSessions(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "" + SessionCatalogService.DEFAULT_PAGE_SIZE) int size) {
        return sessionCatalogService.getSessions(search, page, size);
    }
}
