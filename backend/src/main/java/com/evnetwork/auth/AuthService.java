package com.evnetwork.auth;

import com.evnetwork.common.ApiException;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
  public record LoginResult(String token, String role, Instant expiresAt) {}

  private final AuthRepository users;
  private final PasswordEncoder passwords;
  private final JwtEncoder encoder;
  private final long minutes;
  private final String dummyHash;

  public AuthService(
      AuthRepository users,
      PasswordEncoder passwords,
      JwtEncoder encoder,
      @Value("${app.token-minutes}") long minutes) {
    this.users = users;
    this.passwords = passwords;
    this.encoder = encoder;
    this.minutes = minutes;
    this.dummyHash = passwords.encode("invalid-user-dummy");
  }

  public LoginResult login(String username, String password) {
    var user = users.find(username);
    boolean matches =
        passwords.matches(password, user.map(AuthRepository.User::passwordHash).orElse(dummyHash));
    if (user.isEmpty() || !matches)
      throw new ApiException(
          HttpStatus.UNAUTHORIZED, "credentials", "Invalid username or password");
    var now = Instant.now();
    var expires = now.plusSeconds(minutes * 60);
    var claims =
        JwtClaimsSet.builder()
            .issuer("ev-network")
            .issuedAt(now)
            .expiresAt(expires)
            .subject(username)
            .claim("role", user.get().role())
            .build();
    String token =
        encoder
            .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
            .getTokenValue();
    return new LoginResult(token, user.get().role(), expires);
  }
}
