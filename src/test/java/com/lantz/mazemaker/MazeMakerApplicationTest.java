package com.lantz.mazemaker;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

// Given here, not by @DynamicPropertySource: the import of application.properties is resolved
// before a dynamic property exists, and the test must not read this machine's cluster file.
@SpringBootTest(properties = "cluster.config=/nonexistent/cluster.properties")
class MazeMakerApplicationTest {

  @Autowired private MazeController controller;

  @Test
  void startsWithItsLevelsAndMakesAMaze() {
    assertThat(controller.choices()).containsKey("levels");
    assertThat(controller.maze("easy", 1L).getBody()).isEqualTo(MazeMaker.make(Level.EASY, 1));
  }
}
