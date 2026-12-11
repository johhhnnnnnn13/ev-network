package com.evnetwork.auth;

import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AuthRepository {
  public record User(String username, String passwordHash, String role) {}

  private final JdbcTemplate jdbc;

  public AuthRepository(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public Optional<User> find(String username) {
    return jdbc
        .query(
            "SELECT username,password_hash,role FROM app_users WHERE username=?",
            (rs, n) -> new User(rs.getString(1), rs.getString(2), rs.getString(3)),
            username)
        .stream()
        .findFirst();
  }

  public void seed(String username, String hash, String role) {
    jdbc.update(
        "INSERT INTO app_users(username,password_hash,role) VALUES (?,?,?) ON CONFLICT(username) DO"
            + " NOTHING",
        username,
        hash,
        role);
  }
}
