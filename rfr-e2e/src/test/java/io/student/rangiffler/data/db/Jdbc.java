package io.student.rangiffler.data.db;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Consumer;

public final class Jdbc {

  private Jdbc() {
  }

  public static JdbcClient client(Databases database) {
    return JdbcClient.create(database.dataSource());
  }

  public static void inTransaction(Databases database, Consumer<JdbcClient> work) {
    new TransactionTemplate(database.transactionManager())
        .executeWithoutResult(status -> work.accept(client(database)));
  }
}
