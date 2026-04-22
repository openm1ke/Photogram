package ru.school21.photogram.images;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Images microservice entry point. */
@SpringBootApplication
public class ImagesApplication {
  /**
   * Starts the images microservice.
   *
   * @param args command-line arguments
   */
  public static void main(String[] args) {
    SpringApplication.run(ImagesApplication.class, args);
  }
}
