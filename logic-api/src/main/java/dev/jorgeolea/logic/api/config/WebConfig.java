package dev.jorgeolea.logic.api.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * CORS for the frontend, configurable per environment. Entries are origin patterns, so
 * https://*.example.pages.dev also allows the Cloudflare Pages previews.
 */
@Configuration
@EnableConfigurationProperties(LogicProperties.class)
public class WebConfig implements WebMvcConfigurer {

  private final LogicProperties properties;

  public WebConfig(LogicProperties properties) {
    this.properties = properties;
  }

  @Override
  public void addCorsMappings(CorsRegistry registry) {
    registry
        .addMapping("/api/**")
        .allowedOriginPatterns(properties.cors().allowedOrigins().toArray(String[]::new))
        .allowedMethods("GET", "POST", "OPTIONS");
  }
}
