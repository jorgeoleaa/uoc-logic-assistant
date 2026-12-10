package dev.jorgeolea.logic.deduction;

/** A subproof (or the main scope, id 0): where it starts and ends, as line indexes. */
final class Scope {
  final int id;
  final Scope parent;
  final int depth;
  final int hypothesis; // index of the H line; -1 for the main scope
  int last; // index of the last line directly or indirectly in it

  Scope(int id, Scope parent, int hypothesis) {
    this.id = id;
    this.parent = parent;
    this.depth = parent == null ? 0 : parent.depth + 1;
    this.hypothesis = hypothesis;
    this.last = hypothesis;
  }

  boolean isAncestorOrSelfOf(Scope other) {
    for (Scope s = other; s != null; s = s.parent) {
      if (s == this) {
        return true;
      }
    }
    return false;
  }
}
