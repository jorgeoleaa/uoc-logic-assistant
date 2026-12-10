package dev.jorgeolea.logic.api.dto;

/**
 * An error found in an exercise (not in the request).
 *
 * @param code stable code, e.g. RULE_NOT_APPLICABLE
 * @param message the reason for this line, in Spanish
 * @param explanation the general explanation of the code, in Spanish
 */
public record ErrorDto(String code, String message, String explanation) {}
