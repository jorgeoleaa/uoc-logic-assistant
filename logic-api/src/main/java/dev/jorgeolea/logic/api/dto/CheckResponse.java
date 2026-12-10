package dev.jorgeolea.logic.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

/**
 * The verdict on a written resolution or proof.
 *
 * @param valid every line correct and the goal reached
 * @param lines a verdict per line
 * @param errors global errors
 * @param steps the trace, when there is one
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CheckResponse(
    boolean valid, List<LineVerdict> lines, List<ErrorDto> errors, List<StepDto> steps) {

  /**
   * @param number line number
   * @param level subproof level (natural deduction only)
   * @param formula the formula or clause as read
   * @param rule the comment as read, e.g. {@code E→ 3, 1}
   * @param correct no errors
   * @param errors what is wrong
   */
  @JsonInclude(JsonInclude.Include.NON_NULL)
  public record LineVerdict(
      int number,
      Integer level,
      String formula,
      String rule,
      boolean correct,
      List<ErrorDto> errors) {}
}
