package dev.jorgeolea.logic.deduction;

import dev.jorgeolea.logic.syntax.Printer;
import dev.jorgeolea.logic.trace.EngineError;
import dev.jorgeolea.logic.trace.Step;
import java.util.List;
import java.util.stream.Collectors;

/** Steps of a proof check. */
public sealed interface ProofStep extends Step {

  /**
   * One line checked.
   *
   * @param line the line
   * @param errors what is wrong with it
   */
  record LineChecked(ProofLine line, List<EngineError> errors) implements ProofStep {
    public LineChecked {
      errors = List.copyOf(errors);
    }

    @Override
    public String rule() {
      return line.comment();
    }

    @Override
    public String description() {
      String head = "Línea " + line.number() + ", " + Printer.canonical(line.formula());
      return errors.isEmpty()
          ? head + ": correcta"
          : head
              + ": "
              + errors.stream().map(EngineError::message).collect(Collectors.joining("; "));
    }
  }
}
