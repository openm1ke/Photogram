package ru.school21.photogram.users.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Health endpoint for users service availability checks. */
@RestController
public class HealthcheckController {
  /** Returns 200 OK when users service is running. */
  @GetMapping("/healthcheck")
  public ResponseEntity<Void> healthcheck() {
    return ResponseEntity.ok().build();
  }
}
