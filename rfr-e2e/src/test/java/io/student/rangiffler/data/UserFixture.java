package io.student.rangiffler.data;

import io.student.rangiffler.data.db.Databases;
import io.student.rangiffler.data.db.Jdbc;
import io.student.rangiffler.data.db.Sql;
import io.student.rangiffler.model.TestUser;
import io.student.rangiffler.utils.RandomDataUtils;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public class UserFixture implements AutoCloseable {

  private static final PasswordEncoder PASSWORD_ENCODER = PasswordEncoderFactories.createDelegatingPasswordEncoder();
  private static final List<String> AUTHORITIES = List.of("read", "write");
  private static final String COUNTRY_CODE = "ru";

  private static final String INSERT_USER = Sql.query(Databases.AUTH, "user-insert");
  private static final String INSERT_AUTHORITY = Sql.query(Databases.AUTH, "user-insert-authority");
  private static final String SELECT_USER_ID = Sql.query(Databases.AUTH, "user-select-id");
  private static final String SELECT_PASSWORD = Sql.query(Databases.AUTH, "user-select-password");
  private static final String SELECT_AUTHORITIES = Sql.query(Databases.AUTH, "user-select-authorities");
  private static final String DELETE_AUTHORITIES = Sql.query(Databases.AUTH, "user-delete-authorities");
  private static final String DELETE_USER = Sql.query(Databases.AUTH, "user-delete");
  private static final String INSERT_API_USER = Sql.query(Databases.API, "user-insert");
  private static final String SELECT_API_USER_ID = Sql.query(Databases.API, "user-select-id");
  private static final String DELETE_API_USER = Sql.query(Databases.API, "user-delete");

  private final TestUser user;

  public UserFixture() {
    this("", "");
  }

  public UserFixture(String username, String password) {
    this.user = create(
        username.isBlank() ? RandomDataUtils.username() : username,
        password.isBlank() ? RandomDataUtils.password() : password);
  }

  public TestUser user() {
    return user;
  }

  public boolean exists() {
    return passwordHash().isPresent();
  }

  public boolean authenticates() {
    return passwordHash()
        .map(hash -> PASSWORD_ENCODER.matches(user.password(), hash))
        .orElse(false);
  }

  public Set<String> authorities() {
    return client(Databases.AUTH).sql(SELECT_AUTHORITIES).params(user.username()).query(String.class).set();
  }

  public boolean apiUserExists() {
    return findApiUserId().isPresent();
  }

  public UUID apiUserId() {
    return findApiUserId().orElseThrow(() -> new IllegalStateException(
        "Test user " + user.username() + " is missing in schema " + Databases.API.schema()));
  }

  @Override
  public void close() {
    List<RuntimeException> failures = new ArrayList<>();
    delete(Databases.AUTH, DELETE_AUTHORITIES, failures);
    delete(Databases.AUTH, DELETE_USER, failures);
    delete(Databases.API, DELETE_API_USER, failures);

    if (!failures.isEmpty()) {
      RuntimeException failure = failures.remove(failures.size() - 1);
      failures.forEach(failure::addSuppressed);
      throw failure;
    }
  }

  private TestUser create(String username, String rawPassword) {
    Jdbc.inTransaction(Databases.AUTH, jdbc -> {
      jdbc.sql(INSERT_USER).params(username, PASSWORD_ENCODER.encode(rawPassword)).update();
      AUTHORITIES.forEach(authority -> jdbc.sql(INSERT_AUTHORITY).params(authority, username).update());
    });
    createApiUser(username);
    return new TestUser(authUserId(username), username, rawPassword);
  }

  private void createApiUser(String username) {
    if (client(Databases.API).sql(INSERT_API_USER).params(username, COUNTRY_CODE).update() == 0) {
      throw new IllegalStateException("Country " + COUNTRY_CODE + " not found in schema " + Databases.API.schema());
    }
  }

  private void delete(Databases database, String sql, List<RuntimeException> failures) {
    try {
      client(database).sql(sql).params(user.username()).update();
    } catch (RuntimeException e) {
      failures.add(e);
    }
  }

  private UUID authUserId(String username) {
    return client(Databases.AUTH).sql(SELECT_USER_ID).params(username).query(String.class).optional()
        .map(UUID::fromString)
        .orElseThrow(() -> new IllegalStateException("Test user " + username + " was not inserted"));
  }

  private Optional<String> passwordHash() {
    return client(Databases.AUTH).sql(SELECT_PASSWORD).params(user.username()).query(String.class).optional();
  }

  private Optional<UUID> findApiUserId() {
    return client(Databases.API).sql(SELECT_API_USER_ID).params(user.username()).query(String.class).optional()
        .map(UUID::fromString);
  }

  private JdbcClient client(Databases database) {
    return Jdbc.client(database);
  }
}
