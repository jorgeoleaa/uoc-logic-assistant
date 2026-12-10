package dev.jorgeolea.logic.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Entry point of the REST API. Endpoints arrive in Phase 2. */
@SpringBootApplication
public class LogicApiApplication {

  public static void main(String[] args) {
    SpringApplication.run(LogicApiApplication.class, args);
  }
}
