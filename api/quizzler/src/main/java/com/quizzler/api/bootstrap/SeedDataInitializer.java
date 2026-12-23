package com.quizzler.api.bootstrap;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.quizzler.api.session.dto.SessionImportDto;
import com.quizzler.api.session.repository.QuizSessionRepository;
import com.quizzler.api.session.service.SessionCatalogService;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/**
 * Imports the seed files on startup, the same way as uploaded sessions (REQ_11).
 *
 * Only sessions that do not exist yet are imported. An import replaces an existing session, so
 * without that restriction every restart would undo what a trainer has uploaded.
 */
@Component
public class SeedDataInitializer implements CommandLineRunner {

    private static final List<String> SEED_FILES =
            List.of("example-questions.json", "workshop-questions.json", "isaqb-questions.json");

    private final ObjectMapper objectMapper;
    private final SessionCatalogService sessionCatalogService;
    private final QuizSessionRepository quizSessionRepository;

    public SeedDataInitializer(ObjectMapper objectMapper,
                               SessionCatalogService sessionCatalogService,
                               QuizSessionRepository quizSessionRepository) {
        this.objectMapper = objectMapper;
        this.sessionCatalogService = sessionCatalogService;
        this.quizSessionRepository = quizSessionRepository;
    }

    @Override
    public void run(String... args) {
        SEED_FILES.forEach(this::seed);
    }

    private void seed(String seedFile) {
        List<SessionImportDto> missingSessions = read(seedFile).stream()
                .filter(session -> quizSessionRepository.findByPublicId(session.sessionId()).isEmpty())
                .toList();
        if (!missingSessions.isEmpty()) {
            sessionCatalogService.importSessions(missingSessions);
        }
    }

    private List<SessionImportDto> read(String seedFile) {
        try (InputStream content = new ClassPathResource(seedFile).getInputStream()) {
            return objectMapper.readValue(content, new TypeReference<>() {});
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to load " + seedFile, e);
        }
    }
}
