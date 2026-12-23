package com.quizzler.api.config;

import java.io.IOException;
import java.util.Set;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.deser.DeserializationProblemHandler;
import com.fasterxml.jackson.databind.exc.UnrecognizedPropertyException;
import com.quizzler.api.session.dto.QuestionImportDto;
import com.quizzler.api.session.dto.SessionImportDto;

import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JacksonConfig {

    /** Types that reject unknown properties, so that a typo in a session file does not go unnoticed. */
    private static final Set<Class<?>> STRICT_TYPES = Set.of(SessionImportDto.class, QuestionImportDto.class);

    // Not strict in general: the UI submits answers with a property the API does not know.
    @Bean
    public Jackson2ObjectMapperBuilderCustomizer strictSessionImport() {
        return builder -> builder
                .featuresToEnable(DeserializationFeature.FAIL_ON_NUMBERS_FOR_ENUMS)
                .postConfigurer(objectMapper -> objectMapper.addHandler(new UnknownPropertyHandler()));
    }

    private static class UnknownPropertyHandler extends DeserializationProblemHandler {

        @Override
        public boolean handleUnknownProperty(DeserializationContext context, JsonParser parser,
                                             JsonDeserializer<?> deserializer, Object beanOrClass,
                                             String propertyName) throws IOException {
            Class<?> type = beanOrClass instanceof Class<?> clazz ? clazz : beanOrClass.getClass();
            if (STRICT_TYPES.contains(type)) {
                throw UnrecognizedPropertyException.from(parser, type, propertyName, null);
            }
            return false;
        }
    }
}
