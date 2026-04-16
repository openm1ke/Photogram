package ru.school21.photogram.comments;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Comments microservice entry point. */
@SpringBootApplication
public class CommentsApplication {
  /**
   * Starts the comments microservice.
   *
   * @param args command-line arguments
   */
  public static void main(String[] args) {
    SpringApplication.run(CommentsApplication.class, args);
  }
}
