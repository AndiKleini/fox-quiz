package com.quizzler.api.config;

import static org.assertj.core.api.Assertions.assertThat;

import javax.servlet.http.Cookie;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.web.MockHttpServletRequest;

@ExtendWith(OutputCaptureExtension.class)
public class TrainerAccessTests {

    private static final String SECRET = "s3cret";

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    public void without_a_secret_everybody_has_access_and_a_warning_is_logged(String secret, CapturedOutput output) {
        TrainerAccess trainerAccess = new TrainerAccess(secret);

        assertThat(trainerAccess.isGranted(new MockHttpServletRequest())).isTrue();
        assertThat(output).contains("WARN").contains("Trainer access control is INACTIVE");
    }

    @Test
    public void with_a_secret_the_log_says_active_and_does_not_contain_the_secret(CapturedOutput output) {
        new TrainerAccess(SECRET);

        assertThat(output).contains("Trainer access control is active").doesNotContain(SECRET);
    }

    @Test
    public void the_trainer_cookie_with_the_secret_grants_access() {
        TrainerAccess trainerAccess = new TrainerAccess(SECRET);

        assertThat(trainerAccess.isGranted(
                with(new Cookie("other", "x"), new Cookie(TrainerAccess.COOKIE_NAME, SECRET)))).isTrue();
    }

    @Test
    public void a_wrong_secret_grants_no_access() {
        TrainerAccess trainerAccess = new TrainerAccess(SECRET);

        assertThat(trainerAccess.isGranted(with(new Cookie(TrainerAccess.COOKIE_NAME, "s3cre")))).isFalse();
    }

    @Test
    public void the_secret_in_a_cookie_with_a_wrong_name_grants_no_access() {
        TrainerAccess trainerAccess = new TrainerAccess(SECRET);

        assertThat(trainerAccess.isGranted(with(new Cookie("other", SECRET)))).isFalse();
    }

    @Test
    public void an_empty_secret_in_the_cookie_grants_no_access() {
        TrainerAccess trainerAccess = new TrainerAccess(SECRET);

        assertThat(trainerAccess.isGranted(with(new Cookie(TrainerAccess.COOKIE_NAME, "")))).isFalse();
    }

    @Test
    public void a_request_without_cookies_has_no_access() {
        TrainerAccess trainerAccess = new TrainerAccess(SECRET);

        assertThat(trainerAccess.isGranted(new MockHttpServletRequest())).isFalse();
    }

    private static MockHttpServletRequest with(Cookie... cookies) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(cookies);
        return request;
    }
}
