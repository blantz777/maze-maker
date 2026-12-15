package com.lantz.mazemaker;

import static org.assertj.core.api.Assertions.assertThat;

import com.lantz.mazemaker.Level.Carving;
import org.junit.jupiter.api.Test;

class LevelTest {

  @Test
  void aLevelIsFoundByItsId() {
    assertThat(Level.of("easy")).contains(Level.EASY);
    assertThat(Level.of("hard")).contains(Level.HARD);
    assertThat(Level.of("EASY")).isEmpty();
    assertThat(Level.of(null)).isEmpty();
  }

  @Test
  void harderLevelsAreBiggerAndCarvedAnotherWay() {
    assertThat(Level.EASY.size()).isEqualTo(12);
    assertThat(Level.MEDIUM.size()).isEqualTo(20);
    assertThat(Level.HARD.size()).isEqualTo(30);
    assertThat(Level.EASY.carving()).isEqualTo(Carving.BACKTRACKER);
    assertThat(Level.MEDIUM.carving()).isEqualTo(Carving.WILSON);
    assertThat(Level.HARD.carving()).isEqualTo(Carving.KRUSKAL);
    assertThat(Level.EASY.loops()).isZero();
    assertThat(Level.MEDIUM.loops()).isZero();
    assertThat(Level.HARD.loops()).isEqualTo(30);
    assertThat(Level.MEDIUM.label()).isEqualTo("Medium");
    assertThat(Level.HARD.hint()).isEqualTo("Many short dead ends, and loops");
  }
}
