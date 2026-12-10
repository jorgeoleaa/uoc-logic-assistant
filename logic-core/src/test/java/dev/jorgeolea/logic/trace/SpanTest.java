package dev.jorgeolea.logic.trace;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class SpanTest {

  @Test
  void columnsAreOneBasedAndInclusive() {
    Span span = new Span(3, 5);

    assertThat(span.start()).isEqualTo(3);
    assertThat(span.end()).isEqualTo(5);
    assertThat(span.length()).isEqualTo(3);
  }

  @Test
  void singleColumn() {
    assertThat(Span.at(7)).isEqualTo(new Span(7, 7));
    assertThat(Span.at(7).length()).isEqualTo(1);
  }

  @Test
  void rejectsColumnZeroOrNegative() {
    assertThatThrownBy(() -> new Span(0, 2)).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> Span.at(-1)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void rejectsEndBeforeStart() {
    assertThatThrownBy(() -> new Span(4, 3)).isInstanceOf(IllegalArgumentException.class);
  }
}
