package com.quizzler.api.session.controller;

import com.quizzler.api.session.dto.DashboardQuestionPageDto;
import com.quizzler.api.session.dto.DashboardQuestionPageParameter;
import com.quizzler.api.session.dto.SessionDashboardDto;
import com.quizzler.api.session.service.SessionDashboardService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Read-only statistics of a session for the trainer dashboard (REQ_5).
 *
 * Every endpoint of this controller discloses the correct solution of the session's questions
 * and must therefore never be reachable by a quizzer: none of them may become a
 * {@link com.quizzler.api.config.PublicEndpoint} (REQ_8).
 */
@RestController
@RequestMapping("/session/{publicId}/dashboard")
public class SessionDashboardController {

    private final SessionDashboardService sessionDashboardService;

    public SessionDashboardController(SessionDashboardService sessionDashboardService) {
        this.sessionDashboardService = sessionDashboardService;
    }

    @GetMapping
    public SessionDashboardDto getDashboard(@PathVariable String publicId) {
        return sessionDashboardService.getDashboard(publicId);
    }

    /** One slice of the question list, for the endless scrolling of the dashboard. */
    @GetMapping("/questions")
    public ResponseEntity<DashboardQuestionPageDto> getQuestions(
            @PathVariable String publicId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "" + SessionDashboardService.DEFAULT_PAGE_SIZE) int size) {

        if (page < 0) {
            return ResponseEntity.badRequest().build();
        }

        if (size < 1) {
            return ResponseEntity.badRequest().build();
        }

        return ResponseEntity.ok(sessionDashboardService.getQuestions(new DashboardQuestionPageParameter(publicId, page, size)));
    }
}
