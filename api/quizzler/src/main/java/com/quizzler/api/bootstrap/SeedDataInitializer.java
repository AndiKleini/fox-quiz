package com.quizzler.api.bootstrap;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.quizzler.api.questions.api.QuestionType;
import com.quizzler.api.questions.domain.DecisionQuestion;
import com.quizzler.api.questions.domain.MultiPickQuestion;
import com.quizzler.api.questions.domain.OptionState;
import com.quizzler.api.questions.domain.Question;
import com.quizzler.api.questions.domain.QuestionOption;
import com.quizzler.api.questions.domain.SinglePickQuestion;
import com.quizzler.api.questions.repository.QuestionRepository;
import com.quizzler.api.session.domain.QuizSession;
import com.quizzler.api.session.domain.QuizSpecification;
import com.quizzler.api.session.repository.QuizSessionRepository;
import com.quizzler.api.session.repository.QuizSpecificationRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class SeedDataInitializer implements CommandLineRunner {

    static final String SEED_SESSION_PUBLIC_ID = "11111111-2222-3333-4444-555555555555";
    static final String WORKSHOP_SESSION_PUBLIC_ID = "session-part-1";
    static final String SEED_SESSION_NAME = "Beispiel-Session";
    static final String QUESTION_TITLE = "Question ES 1";
    static final String QUESTION_TEXT =
            "Which of the following qualities can most likely be improved by using a layered architecture?";
    static final String CORRECT_OPTION_TEXT = "Flexibility in modifying or changing the system.";
    static final List<String> OPTION_TEXTS = List.of(
            "Runtime efficiency (performance).",
            CORRECT_OPTION_TEXT,
            "Flexibility at runtime (configurability).",
            "Non-repudiability.");
    static final String MULTI_QUESTION_TITLE = "Question ES 2";
    static final String MULTI_QUESTION_TEXT =
            "Which of the following statements about layered architectures are correct?";
    static final List<String> MULTI_CORRECT_OPTION_TEXTS = List.of(
            "A layer may only use the layer directly below it, unless the architecture allows layer bridging.",
            "Layers can be exchanged as long as their interface stays stable.");
    static final List<String> MULTI_OPTION_TEXTS = List.of(
            MULTI_CORRECT_OPTION_TEXTS.get(0),
            "Every layer has to be deployed as a separate process.",
            MULTI_CORRECT_OPTION_TEXTS.get(1),
            "Layering reduces the number of calls needed to serve a request.");

    private final QuestionRepository questionRepository;
    private final QuizSpecificationRepository quizSpecificationRepository;
    private final QuizSessionRepository quizSessionRepository;
    private final ObjectMapper objectMapper;

    public SeedDataInitializer(QuestionRepository questionRepository,
                               QuizSpecificationRepository quizSpecificationRepository,
                               QuizSessionRepository quizSessionRepository,
                               ObjectMapper objectMapper) {
        this.questionRepository = questionRepository;
        this.quizSpecificationRepository = quizSpecificationRepository;
        this.quizSessionRepository = quizSessionRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public void run(String... args) {
        // Seed existing default session if it doesn't exist
        Optional<QuizSession> seedSession = quizSessionRepository.findByPublicId(SEED_SESSION_PUBLIC_ID);
        if (seedSession.isPresent()) {
            nameIfUnnamed(seedSession.get(), SEED_SESSION_NAME);
        } else {
            long firstQuestionId = seedQuestion(OPTION_TEXTS);
            long secondQuestionId = seedQuestion(rotated(OPTION_TEXTS, 1));
            long thirdQuestionId = seedQuestion(rotated(OPTION_TEXTS, 2));

            long multiPickQuestionId = seedMultiPickQuestion();

            QuizSpecification specification = quizSpecificationRepository.save(
                    new QuizSpecification(
                            List.of(firstQuestionId, secondQuestionId, thirdQuestionId, multiPickQuestionId)));

            quizSessionRepository.save(
                    new QuizSession(SEED_SESSION_PUBLIC_ID, SEED_SESSION_NAME, specification));
        }

        // Seed workshop sessions
        seedWorkshopSession(new ClassPathResource("workshop-questions.json"));

        seedWorkshopSession(new ClassPathResource("isaqb-questions.json"));
    }

    private void seedWorkshopSession(ClassPathResource classPathResource) {
        try {
            ClassPathResource resource = classPathResource;
            InputStream inputStream = resource.getInputStream();
            List<SessionDto> sessionDtos = objectMapper.readValue(
                    inputStream, new TypeReference<List<SessionDto>>() {});

            for (SessionDto sessionDto : sessionDtos) {
                Optional<QuizSession> existing =
                        quizSessionRepository.findByPublicId(sessionDto.sessionId);
                if (existing.isPresent()) {
                    nameIfUnnamed(existing.get(), sessionDto.name);
                    continue;
                }

                // Create new questions
                List<Long> questionIds = new ArrayList<>();
                for (QuestionDto questionDto : sessionDto.questions) {
                    long questionId = seedQuestionFromDto(questionDto);
                    questionIds.add(questionId);
                }

                // Create new specification and session
                QuizSpecification specification = quizSpecificationRepository.save(
                        new QuizSpecification(questionIds));
                quizSessionRepository.save(
                        new QuizSession(sessionDto.sessionId, sessionDto.name, specification));
            }

        } catch (IOException e) {
            throw new RuntimeException("Failed to load workshop questions", e);
        }
    }

    /**
     * Gives an already seeded session its name (REQ_7). The seeder is idempotent by public id,
     * so a database seeded before the names existed would keep sessions without one — they
     * would be listed under their public id forever. A name the trainer has set is never
     * overwritten.
     */
    private void nameIfUnnamed(QuizSession session, String name) {
        if (name != null && session.getName() == null) {
            session.setName(name);
            quizSessionRepository.save(session);
        }
    }

    private long seedQuestionFromDto(QuestionDto dto) {
        validate(dto);
        Question question = newQuestion(dto);
        dto.options.forEach(text -> question.addOption(new QuestionOption(
                text,
                dto.correctOptions.contains(text) ? OptionState.CORRECT : OptionState.INCORRECT)));
        return questionRepository.save(question).getId();
    }

    private static Question newQuestion(QuestionDto dto) {
        QuestionType type = typeOf(dto);
        switch (type) {
            case SINGLE_PICK:
                return new SinglePickQuestion(dto.title, dto.text);
            case MULTI_PICK:
                return new MultiPickQuestion(dto.title, dto.text);
            case DECISION:
                return new DecisionQuestion(dto.title, dto.text, dto.positiveCategory, dto.negativeCategory);
            default:
                throw new IllegalStateException("Question '" + dto.title + "' has an unsupported type " + type);
        }
    }

    private static QuestionType typeOf(QuestionDto dto) {
        try {
          return QuestionType.valueOf(dto.type);
        } catch (IllegalArgumentException e) {
          throw new IllegalStateException("Question '" + dto.title + "' has an unknown type " + dto.type, e);
      }
    }

    /**
     * A correct option that matches no option text would silently produce a question with fewer
     * correct options than intended, so the seed data is rejected instead.
     */
    private static void validate(QuestionDto dto) {
        if (dto.type == null) {
          throw new IllegalStateException("Question '" + dto.title + "' declares no type");
        }
        QuestionType type = typeOf(dto);
        if (dto.correctOptions == null) {
            throw new IllegalStateException("Question '" + dto.title + "' declares no correctOptions");
        }
        // A decision question may legitimately put all of its options into the negative
        // category, so an explicitly empty list is accepted for that type only.
        if (dto.correctOptions.isEmpty() && type != QuestionType.DECISION) {
            throw new IllegalStateException("Question '" + dto.title + "' has no correct options");
        }
        List<String> unknown = dto.correctOptions.stream()
                .filter(correctOption -> !dto.options.contains(correctOption))
                .collect(Collectors.toList());
        if (!unknown.isEmpty()) {
            throw new IllegalStateException(
                    "Question '" + dto.title + "' declares correct options that are no options: " + unknown);
        }
        if (type == QuestionType.SINGLE_PICK && dto.correctOptions.size() != 1) {
            throw new IllegalStateException(
                    "Single pick question '" + dto.title + "' must have exactly one correct option");
        }
        if (type == QuestionType.DECISION && (isBlank(dto.positiveCategory) || isBlank(dto.negativeCategory))) {
            throw new IllegalStateException(
                    "Decision question '" + dto.title + "' must name both categories");
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    static class SessionDto {
        public String sessionId;
        /** Human readable label of the session (REQ_7); optional. */
        public String name;
        public List<QuestionDto> questions;
    }

    static class QuestionDto {
        public String title;
        public String text;
        /** Question type, defaults to {@link QuestionType#SINGLE_PICK} when absent. */
        public String type;
        public List<String> options;
        /**
         * The options in state {@link OptionState#CORRECT}. For a {@link QuestionType#DECISION}
         * question these are the options belonging to {@link #positiveCategory}; the remaining
         * options belong to {@link #negativeCategory}.
         */
        public List<String> correctOptions;
        /** {@link QuestionType#DECISION} only: label of the category shown first. */
        public String positiveCategory;
        /** {@link QuestionType#DECISION} only: label of the category shown second. */
        public String negativeCategory;
    }

    private long seedQuestion(List<String> optionTexts) {
        SinglePickQuestion question = new SinglePickQuestion(QUESTION_TITLE, QUESTION_TEXT);
        optionTexts.forEach(text -> question.addOption(new QuestionOption(text, stateOf(text, CORRECT_OPTION_TEXT))));
        return questionRepository.save(question).getId();
    }

    private long seedMultiPickQuestion() {
        MultiPickQuestion question = new MultiPickQuestion(MULTI_QUESTION_TITLE, MULTI_QUESTION_TEXT);
        MULTI_OPTION_TEXTS.forEach(text -> question.addOption(new QuestionOption(
                text,
                MULTI_CORRECT_OPTION_TEXTS.contains(text) ? OptionState.CORRECT : OptionState.INCORRECT)));
        return questionRepository.save(question).getId();
    }

    private static OptionState stateOf(String optionText, String correctOptionText) {
        return optionText.equals(correctOptionText) ? OptionState.CORRECT : OptionState.INCORRECT;
    }

    private static List<String> rotated(List<String> source, int shift) {
        List<String> rotated = new ArrayList<>(source);
        Collections.rotate(rotated, shift);
        return rotated;
    }
}
