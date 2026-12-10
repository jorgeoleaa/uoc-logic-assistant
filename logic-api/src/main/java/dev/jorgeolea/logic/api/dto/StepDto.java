package dev.jorgeolea.logic.api.dto;

/**
 * A step of a trace.
 *
 * @param rule the rule or law, as the module writes it
 * @param description what it did, in Spanish
 */
public record StepDto(String rule, String description) {}
