package com.evnetwork.auth;

import org.springframework.boot.*;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Order(0)
public class SeedUsers implements ApplicationRunner {
  private final AuthRepository users;
  private final PasswordEncoder passwords;

  public SeedUsers(AuthRepository users, PasswordEncoder passwords) {
    this.users = users;
    this.passwords = passwords;
  }

  public void run(ApplicationArguments args) {
    users.seed("viewer", passwords.encode("Viewer@123"), "VIEWER");
    users.seed("operator", passwords.encode("Operator@123"), "OPERATOR");
  }
}
