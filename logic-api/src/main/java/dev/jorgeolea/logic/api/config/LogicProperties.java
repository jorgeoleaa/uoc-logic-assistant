package dev.jorgeolea.logic.api.config;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Configurable limits and CORS ({@code logic.*} in application.properties).
 *
 * @param limits computation limits
 * @param cors allowed origins of the frontend
 */
@ConfigurationProperties("logic")
public record LogicProperties(@DefaultValue Limits limits, @DefaultValue Cors cors) {

  /**
   * @param maxInputLength characters of any text field
   * @param maxAtoms atoms of a truth table or normal form
   * @param resolutionLimit clauses or search nodes of a resolution
   * @param timeout wall-clock limit of one computation
   */
  public record Limits(
      @DefaultValue("2000") int maxInputLength,
      @DefaultValue("10") int maxAtoms,
      @DefaultValue("20000") int resolutionLimit,
      @DefaultValue("5s") Duration timeout) {}

  /**
   * @param allowedOrigins origins allowed to call {@code /api/**}
   */
  public record Cors(@DefaultValue("http://localhost:4200") List<String> allowedOrigins) {}
}
