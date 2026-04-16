package ru.school21.photogram.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Gateway application entry point. */
@SpringBootApplication
public class GatewayApplication {
  /**
   * Starts the gateway application.
   *
   * @param args command-line arguments
   */
  public static void main(String[] args) {
    SpringApplication.run(GatewayApplication.class, args);
  }
}
