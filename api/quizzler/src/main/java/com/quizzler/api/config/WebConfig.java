package com.quizzler.api.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    // Browser origins allowed to call this API, also with the trainer cookie. The default is the
    // UI of the local development and docker-compose; override via CORS_ALLOWED_ORIGINS.
    @Value("${cors.allowed-origins:http://localhost:4200}")
    private String[] allowedOrigins;

    private final TrainerAccessInterceptor trainerAccessInterceptor;

    public WebConfig(TrainerAccessInterceptor trainerAccessInterceptor) {
        this.trainerAccessInterceptor = trainerAccessInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(trainerAccessInterceptor);
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOrigins(allowedOrigins)
                .allowedMethods("GET", "POST")
                .allowedHeaders("Content-Type")
                // lets the browser send the trainer cookie; requires explicit origins, "*" is refused
                .allowCredentials(true);
    }

    
}
