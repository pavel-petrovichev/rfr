package io.student.rangiffler.utils;

import java.util.concurrent.ThreadLocalRandom;

public final class RandomDataUtils {

  private static final String PASSWORD = "Secret123";

  private RandomDataUtils() {
  }

  public static String username() {
    return "e2e_" + System.currentTimeMillis() + ThreadLocalRandom.current().nextInt(100, 999);
  }

  public static String password() {
    return PASSWORD;
  }
}
