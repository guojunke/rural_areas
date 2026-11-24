package com.ruralareas.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Component;
import com.ruralareas.config.RuralProperties;

/**
 * 登录票据。pc 前端预留了 header.token 但从未签发过 token，这里补上真实签发与校验。
 */
@Component
public class JwtService {

  private final SecretKey key;
  private final Duration ttl;

  public JwtService(RuralProperties props) {
    String secret = props.getJwt().getSecret();
    if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
      throw new IllegalStateException("rural.jwt.secret 至少需要 32 字节，请通过 JWT_SECRET 环境变量配置");
    }
    this.key = Keys.hmacShaKeyFor(toKeyBytes(secret));
    this.ttl = Duration.ofMinutes(props.getJwt().getExpireMinutes());
  }

  // 允许 base64 或原始字符串两种写法，避免部署时因编码不一致导致签名失败
  private static byte[] toKeyBytes(String secret) {
    try {
      return Decoders.BASE64.decode(secret);
    } catch (Exception ignored) {
      return secret.getBytes(StandardCharsets.UTF_8);
    }
  }

  public String issue(Long userId, String username, Long roleId) {
    Date now = new Date();
    return Jwts.builder()
        .subject(String.valueOf(userId))
        .claim("username", username)
        .claim("roleId", roleId)
        .issuedAt(now)
        .expiration(new Date(now.getTime() + ttl.toMillis()))
        .signWith(key)
        .compact();
  }

  /** 校验失败返回 null，由拦截器统一转 401。 */
  public Claims parse(String token) {
    if (token == null || token.isBlank()) {
      return null;
    }
    try {
      return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    } catch (JwtException | IllegalArgumentException ex) {
      return null;
    }
  }
}
