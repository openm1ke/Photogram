package ru.school21.photogram.images.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Health endpoint for images service availability checks. */
@RestController
public class HealthcheckController {
  /** Returns 200 OK when images service is running. */
  @GetMapping("/healthcheck")
  public ResponseEntity<Void> healthcheck() {
    return ResponseEntity.ok().build();
  }
}
