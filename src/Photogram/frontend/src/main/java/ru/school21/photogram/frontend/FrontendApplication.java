package ru.school21.photogram.frontend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Entry point for SSR frontend module. */
@SpringBootApplication
public class FrontendApplication {
  /** Starts frontend application. */
  public static void main(String[] args) {
    SpringApplication.run(FrontendApplication.class, args);
  }
}
