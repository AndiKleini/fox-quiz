package com.quizzler.api.config;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Tells the routing guard of the UI whether the caller has trainer access (REQ_8). It needs no
 * logic of its own: as a protected endpoint it is only reached with access.
 */
@RestController
public class TrainerAccessController {

    @GetMapping("/trainer-access")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void confirmTrainerAccess() {
    }
}
