package com.lantz.mazemaker;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/** How hard a maze is: its size, the way it is carved, and whether it has loops. */
public enum Level {
  /** Small, with long winding corridors and few branches. */
  EASY("Easy", 12, Carving.BACKTRACKER, 0, "Long winding corridors with few branches"),
  /** Mid-sized, with branches and dead ends of every length. */
  MEDIUM("Medium", 20, Carving.WILSON, 0, "More branches, and dead ends of every length"),
  /** Large, with many short dead ends, and loops, so following one wall is no sure way out. */
  HARD("Hard", 30, Carving.KRUSKAL, 30, "Many short dead ends, and loops");

  /** The way a maze's passages are carved; each gives mazes a look of its own. */
  public enum Carving {
    /** Depth first: walk until stuck, then step back. Long corridors, few branches. */
    BACKTRACKER,
    /** Wilson's loop-erased random walks: every maze equally likely. */
    WILSON,
    /** Kruskal's: walls taken down in random order wherever that joins two parts. */
    KRUSKAL
  }

  private final String label;
  private final int size;
  private final Carving carving;
  private final int loops;
  private final String hint;

  Level(
      final String label,
      final int size,
      final Carving carving,
      final int loops,
      final String hint) {
    this.label = label;
    this.size = size;
    this.carving = carving;
    this.loops = loops;
    this.hint = hint;
  }

  /** The level with this id ("easy"). */
  public static Optional<Level> of(final @Nullable String id) {
    return Arrays.stream(values()).filter(l -> l.id().equals(id)).findFirst();
  }

  public String id() {
    return name().toLowerCase(Locale.ROOT);
  }

  public String label() {
    return label;
  }

  /** The maze's rows, and its columns. */
  public int size() {
    return size;
  }

  public Carving carving() {
    return carving;
  }

  /** How many walls come down after the carving; each one closes a loop. */
  public int loops() {
    return loops;
  }

  public String hint() {
    return hint;
  }
}
