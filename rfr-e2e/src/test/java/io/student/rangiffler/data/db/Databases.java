package io.student.rangiffler.data.db;

import io.student.rangiffler.config.TestProperties;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.PlatformTransactionManager;

import javax.sql.DataSource;

public enum Databases {

  AUTH,
  API;

  private final String schema = name().toLowerCase();
  private final DataSource dataSource;
  private final PlatformTransactionManager transactionManager;

  Databases() {
    DriverManagerDataSource source = new DriverManagerDataSource();
    source.setDriverClassName("com.mysql.cj.jdbc.Driver");
    source.setUrl(TestProperties.get(key("url"), "jdbc:mysql://localhost:3306/rangiffler-" + schema + "?serverTimezone=UTC"));
    source.setUsername(TestProperties.get(key("username"), "root"));
    source.setPassword(TestProperties.get(key("password"), "secret"));
    this.dataSource = source;
    this.transactionManager = new DataSourceTransactionManager(source);
  }

  public String schema() {
    return schema;
  }

  public DataSource dataSource() {
    return dataSource;
  }

  public PlatformTransactionManager transactionManager() {
    return transactionManager;
  }

  private String key(String property) {
    return "db." + schema + "." + property;
  }
}
