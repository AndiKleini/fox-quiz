package com.quizzler.api.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.reactive.server.WebTestClient;

/** The other controller tests run without a secret as well and cover the remaining endpoints. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "trainer.secret=")
@AutoConfigureWebTestClient
public class TrainerAccessInactiveTests {

    @Test
    public void without_a_secret_no_cookie_is_needed(@Autowired WebTestClient webTestClient) {
        webTestClient.get().uri("/trainer-access").exchange().expectStatus().isNoContent();
        webTestClient.get().uri("/session").exchange().expectStatus().isOk();
    }
}
