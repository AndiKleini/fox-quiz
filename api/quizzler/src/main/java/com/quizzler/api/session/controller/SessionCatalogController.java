package com.quizzler.api.session.controller;

import com.quizzler.api.session.dto.SessionListItemDto;
import com.quizzler.api.session.dto.SessionPageDto;
import com.quizzler.api.session.dto.SessionPageSearchParameter;
import com.quizzler.api.session.service.SessionCatalogService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping("/session")
public class SessionCatalogController {

    private final SessionCatalogService sessionCatalogService;

    public SessionCatalogController(SessionCatalogService sessionCatalogService) {
        this.sessionCatalogService = sessionCatalogService;
    }

    @GetMapping
    public ResponseEntity<SessionPageDto> getSessions(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "" + SessionCatalogService.DEFAULT_PAGE_SIZE) int size) {

        if (page < 0) {
            return ResponseEntity.badRequest().build();
        }

        if(size < 1) {
            return ResponseEntity.badRequest().build();
        }

        return ResponseEntity.ok(sessionCatalogService.getSessions(new SessionPageSearchParameter(search, page, size)));
    }

    @GetMapping("/{publicId}/invitation")
    public SessionListItemDto getInvitation(@PathVariable String publicId) {
        return sessionCatalogService.getSession(publicId);
    }
}
