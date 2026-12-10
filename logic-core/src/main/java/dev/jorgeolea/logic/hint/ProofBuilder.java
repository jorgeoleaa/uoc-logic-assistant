package dev.jorgeolea.logic.hint;

import dev.jorgeolea.logic.deduction.ProofLine;
import dev.jorgeolea.logic.deduction.Rule;
import dev.jorgeolea.logic.syntax.Formula;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** A proof being written: lines, open subproofs and what is accessible, with undo points. */
final class ProofBuilder {

  /** Why a line was written, for the hint texts. */
  record Reason(String approach, String rule) {}

  /** An open subproof. */
  record Frame(int hypothesis, List<Integer> lines, Optional<int[]> closedSibling) {}

  final List<ProofLine> lines = new ArrayList<>();
  final Map<Integer, Reason> reasons = new HashMap<>();
  private final Map<Integer, Formula> formulas = new HashMap<>();
  private List<Frame> frames = new ArrayList<>();

  ProofBuilder() {
    frames.add(new Frame(0, new ArrayList<>(), Optional.empty()));
  }

  int level() {
    return frames.size() - 1;
  }

  Frame top() {
    return frames.getLast();
  }

  List<Frame> frames() {
    return frames;
  }

  Formula formula(int number) {
    return formulas.get(number);
  }

  private int nextNumber() {
    return lines.isEmpty() ? 1 : lines.getLast().number() + 1;
  }

  int add(Formula f, Rule rule, Integer... refs) {
    int n = nextNumber();
    append(new ProofLine(n, level(), f, rule, Arrays.asList(refs)));
    return n;
  }

  int add(Formula f, Rule rule, Reason reason, Integer... refs) {
    int n = add(f, rule, refs);
    reasons.put(n, reason);
    return n;
  }

  private void append(ProofLine line) {
    lines.add(line);
    formulas.put(line.number(), line.formula());
    top().lines().add(line.number());
  }

  int open(Formula hypothesis, Reason reason) {
    int n = nextNumber();
    frames.add(new Frame(n, new ArrayList<>(), Optional.empty()));
    append(new ProofLine(n, level(), hypothesis, Rule.HYPOTHESIS, List.of()));
    reasons.put(n, reason);
    return n;
  }

  /** Closes the current subproof and opens a sibling one (the second case of E∨). */
  int openSibling(Formula hypothesis, Reason reason) {
    Frame closed = frames.removeLast();
    int n = nextNumber();
    frames.add(
        new Frame(n, new ArrayList<>(), Optional.of(new int[] {closed.hypothesis(), last()})));
    append(new ProofLine(n, level(), hypothesis, Rule.HYPOTHESIS, List.of()));
    reasons.put(n, reason);
    return n;
  }

  void close() {
    frames.removeLast();
  }

  int last() {
    return lines.getLast().number();
  }

  /** Replays a line the student wrote (the prefix is known to be correct). */
  void replay(ProofLine line) {
    if (line.rule() == Rule.HYPOTHESIS) {
      if (line.level() == level() && level() > 0) {
        Frame closed = frames.removeLast();
        frames.add(
            new Frame(
                line.number(),
                new ArrayList<>(),
                Optional.of(new int[] {closed.hypothesis(), last()})));
      } else {
        while (level() >= line.level()) {
          close();
        }
        frames.add(new Frame(line.number(), new ArrayList<>(), Optional.empty()));
      }
    } else {
      while (level() > line.level()) {
        close();
      }
    }
    append(line);
  }

  /** The most recent accessible line with the formula. */
  Optional<Integer> find(Formula f) {
    for (int i = frames.size() - 1; i >= 0; i--) {
      List<Integer> in = frames.get(i).lines();
      for (int j = in.size() - 1; j >= 0; j--) {
        if (formulas.get(in.get(j)).equals(f)) {
          return Optional.of(in.get(j));
        }
      }
    }
    return Optional.empty();
  }

  /** Whether an open subproof has this hypothesis. */
  boolean assumed(Formula f) {
    for (int i = 1; i < frames.size(); i++) {
      if (formulas.get(frames.get(i).hypothesis()).equals(f)) {
        return true;
      }
    }
    return false;
  }

  /** Every accessible line number, outer scopes first. */
  List<Integer> accessible() {
    List<Integer> out = new ArrayList<>();
    for (Frame frame : frames) {
      out.addAll(frame.lines());
    }
    return out;
  }

  /** The line in the current scope: iterates it in when it is in an outer one. */
  int here(int number) {
    if (top().lines().contains(number)) {
      return number;
    }
    Formula f = formulas.get(number);
    for (int n : top().lines()) {
      if (formulas.get(n).equals(f)) {
        return n;
      }
    }
    return add(formulas.get(number), Rule.ITERATION, number);
  }

  /** The line as the last one of the current scope (E∨ cites the end of each case). */
  int asLast(int number) {
    int n = here(number);
    return n == last() ? n : add(formulas.get(n), Rule.ITERATION, n);
  }

  /** An undo point. */
  Object mark() {
    List<Frame> copy = new ArrayList<>();
    for (Frame f : frames) {
      copy.add(new Frame(f.hypothesis(), new ArrayList<>(f.lines()), f.closedSibling()));
    }
    return new Mark(lines.size(), copy);
  }

  void reset(Object mark) {
    Mark m = (Mark) mark;
    while (lines.size() > m.size()) {
      ProofLine removed = lines.removeLast();
      formulas.remove(removed.number());
      reasons.remove(removed.number());
    }
    frames = new ArrayList<>(m.frames());
  }

  private record Mark(int size, List<Frame> frames) {}
}
