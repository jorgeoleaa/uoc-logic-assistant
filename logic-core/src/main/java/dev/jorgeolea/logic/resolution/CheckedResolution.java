package dev.jorgeolea.logic.resolution;

import dev.jorgeolea.logic.trace.EngineError;
import java.util.List;

/**
 * Verdict on a written resolution.
 *
 * @param lines a verdict per line, in order
 * @param errors global errors (e.g. □ not reached)
 * @param valid every line is correct and the last one is □
 */
public record CheckedResolution(List<LineVerdict> lines, List<EngineError> errors, boolean valid) {

  public CheckedResolution {
    lines = List.copyOf(lines);
    errors = List.copyOf(errors);
  }
}
