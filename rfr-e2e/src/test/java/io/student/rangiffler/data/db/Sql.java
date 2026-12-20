package io.student.rangiffler.data.db;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

public final class Sql {

  private Sql() {
  }

  public static String query(Databases database, String name) {
    String resource = "/sql/" + database.schema() + "/" + name + ".sql";
    try (InputStream input = Sql.class.getResourceAsStream(resource)) {
      if (input == null) {
        throw new IllegalStateException("SQL query " + resource + " not found on test classpath");
      }
      return new String(input.readAllBytes(), StandardCharsets.UTF_8).strip();
    } catch (IOException e) {
      throw new UncheckedIOException("Cannot read " + resource, e);
    }
  }
}
