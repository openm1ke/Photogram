package ru.school21.photogram.users;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Users microservice entry point. */
@SpringBootApplication
public class UsersApplication {
  /**
   * Starts the users microservice.
   *
   * @param args command-line arguments
   */
  public static void main(String[] args) {
    SpringApplication.run(UsersApplication.class, args);
  }
}
