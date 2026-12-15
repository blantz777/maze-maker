package com.lantz.mazemaker;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

class MazeControllerTest {

  private final MazeController controller = new MazeController(() -> 777L);

  @Test
  void offersTheLevels() {
    assertThat(controller.choices())
        .isEqualTo(
            Map.of(
                "levels",
                List.of(
                    Map.of(
                        "id", "easy",
                        "label", "Easy",
                        "size", 12,
                        "hint", "Long winding corridors with few branches"),
                    Map.of(
                        "id", "medium",
                        "label", "Medium",
                        "size", 20,
                        "hint", "More branches, and dead ends of every length"),
                    Map.of(
                        "id", "hard",
                        "label", "Hard",
                        "size", 30,
                        "hint", "Many short dead ends, and loops"))));
  }

  @Test
  void makesTheMazeOfALevelAndSeed() {
    final ResponseEntity<Object> res = controller.maze("medium", 5L);
    assertThat(res.getStatusCode().value()).isEqualTo(200);
    assertThat(res.getBody()).isEqualTo(MazeMaker.make(Level.MEDIUM, 5));
  }

  @Test
  void withoutASeedOneIsDrawn() {
    assertThat(controller.maze("easy", null).getBody()).isEqualTo(MazeMaker.make(Level.EASY, 777));
  }

  @Test
  void theAppsOwnSeedsAreSmallAndPositive() {
    final MazeController real = new MazeController();
    for (int i = 0; i < 50; i++) {
      final Maze maze = (Maze) real.maze("easy", null).getBody();
      assertThat(maze.seed()).isBetween(1L, MazeController.MAX_SEED - 1);
    }
  }

  @Test
  void anUnknownLevelIsNotFound() {
    for (final ResponseEntity<Object> res :
        List.of(controller.maze("impossible", 1L), controller.maze(null, 1L))) {
      assertThat(res.getStatusCode().value()).isEqualTo(404);
      assertThat(res.getBody()).isEqualTo(Map.of("error", "There is no such level."));
    }
  }
}
