package com.lantz.mazemaker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Maze Maker: mazes drawn in code from a seed, to solve on the page or print. */
@SpringBootApplication
// Not a utility class: Spring instantiates (and CGLIB-proxies) it as a @Configuration, so it needs
// a non-private constructor. Same targeted suppression as the other apps in this workspace.
@SuppressWarnings("PMD.UseUtilityClass")
public class MazeMakerApplication {

  public static void main(final String[] args) {
    SpringApplication.run(MazeMakerApplication.class, args);
  }
}
