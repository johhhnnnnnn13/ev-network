package com.evnetwork.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
  public record Login(
      @NotBlank @Size(max = 50) String username, @NotBlank @Size(max = 100) String password) {}

  private final AuthService auth;

  public AuthController(AuthService auth) {
    this.auth = auth;
  }

  @PostMapping("/login")
  public AuthService.LoginResult login(@Valid @RequestBody Login login) {
    return auth.login(login.username(), login.password());
  }
}
