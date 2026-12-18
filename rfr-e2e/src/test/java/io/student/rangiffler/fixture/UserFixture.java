package io.student.rangiffler.fixture;

import io.student.rangiffler.db.Databases;
import io.student.rangiffler.db.Jdbc;
import io.student.rangiffler.model.TestUser;
import io.student.rangiffler.utils.RandomDataUtils;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public class UserFixture implements AutoCloseable {

  private static final PasswordEncoder PASSWORD_ENCODER = PasswordEncoderFactories.createDelegatingPasswordEncoder();
  private static final List<String> AUTHORITIES = List.of("read", "write");

  //language=SQL
  private static final String INSERT_USER = """
      INSERT INTO `user` (username, password, enabled, account_non_expired,
                          account_non_locked, credentials_non_expired)
      VALUES (?, ?, true, true, true, true)
      """;
  //language=SQL
  private static final String INSERT_AUTHORITY = """
      INSERT INTO authority (user_id, authority)
      SELECT id, ? FROM `user` WHERE username = ?
      """;
  //language=SQL
  private static final String SELECT_USER_ID = "SELECT BIN_TO_UUID(id, true) FROM `user` WHERE username = ?";
  //language=SQL
  private static final String SELECT_PASSWORD = "SELECT password FROM `user` WHERE username = ?";
  //language=SQL
  private static final String SELECT_AUTHORITIES = """
      SELECT authority.authority FROM authority
      JOIN `user` ON `user`.id = authority.user_id
      WHERE `user`.username = ?
      """;
  //language=SQL
  private static final String DELETE_AUTHORITIES = """
      DELETE FROM authority
      WHERE user_id = (SELECT id FROM `user` WHERE username = ?)
      """;
  //language=SQL
  private static final String DELETE_USER = "DELETE FROM `user` WHERE username = ?";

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
    return client().sql(SELECT_AUTHORITIES).params(user.username()).query(String.class).set();
  }

  @Override
  public void close() {
    JdbcClient jdbc = client();
    Optional<RuntimeException> authoritiesFailure = delete(jdbc, DELETE_AUTHORITIES);
    Optional<RuntimeException> userFailure = delete(jdbc, DELETE_USER);

    if (userFailure.isPresent()) {
      authoritiesFailure.ifPresent(userFailure.orElseThrow()::addSuppressed);
      throw userFailure.orElseThrow();
    }
    if (authoritiesFailure.isPresent()) {
      throw authoritiesFailure.orElseThrow();
    }
  }

  private TestUser create(String username, String rawPassword) {
    Jdbc.inTransaction(Databases.AUTH, jdbc -> {
      jdbc.sql(INSERT_USER).params(username, PASSWORD_ENCODER.encode(rawPassword)).update();
      AUTHORITIES.forEach(authority -> jdbc.sql(INSERT_AUTHORITY).params(authority, username).update());
    });
    return new TestUser(userId(username), username, rawPassword);
  }

  private Optional<RuntimeException> delete(JdbcClient jdbc, String sql) {
    try {
      jdbc.sql(sql).params(user.username()).update();
      return Optional.empty();
    } catch (RuntimeException e) {
      return Optional.of(e);
    }
  }

  private UUID userId(String username) {
    return client().sql(SELECT_USER_ID).params(username).query(String.class).optional()
        .map(UUID::fromString)
        .orElseThrow(() -> new IllegalStateException("Test user " + username + " was not inserted"));
  }

  private Optional<String> passwordHash() {
    return client().sql(SELECT_PASSWORD).params(user.username()).query(String.class).optional();
  }

  private JdbcClient client() {
    return Jdbc.client(Databases.AUTH);
  }
}
