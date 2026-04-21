package ru.school21.photogram.frontend.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Health endpoint for comments service availability checks. */
@RestController
public class HealthcheckController {
  /** Returns 200 OK when comments service is running. */
  @GetMapping("/healthcheck")
  public ResponseEntity<Void> healthcheck() {
    return ResponseEntity.ok().build();
  }
}
