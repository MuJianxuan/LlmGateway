package org.ai.llmGateway.service;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.ai.llmGateway.entity.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JWT服务
 * 负责JWT Token的生成、验证和解析
 */
@Slf4j
@Service
public class JwtService {

    @Value("${jwt.secret:LLM-Gateway-Secret-Key-2025-Change-In-Production}")
    private String secret;

    @Value("${jwt.expiration:259200000}")  // 默认72小时
    private Long expiration;

    @Value("${jwt.remember-me-expiration:2592000000}")  // 默认30天
    private Long rememberMeExpiration;

    @Value("${jwt.refresh-window:3600000}")  // 默认1小时（过期前1小时内可以刷新）
    private Long refreshWindow;

    /**
     * 生成JWT Token
     */
    public String generateToken(User user, boolean rememberMe) {
        long expirationTime = rememberMe ? rememberMeExpiration : expiration;
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + expirationTime);

        return Jwts.builder()
                .subject(user.getUsername())
                .claim("userId", user.getId())
                .claim("role", user.getRole())
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(getSigningKey())
                .compact();
    }

    /**
     * 从Token中获取用户名
     */
    public String getUsernameFromToken(String token) {
        Claims claims = extractClaims(token);
        return claims.getSubject();
    }

    /**
     * 从Token中获取用户ID
     */
    public Long getUserIdFromToken(String token) {
        Claims claims = extractClaims(token);
        return claims.get("userId", Long.class);
    }

    /**
     * 从Token中获取角色
     */
    public String getRoleFromToken(String token) {
        Claims claims = extractClaims(token);
        return claims.get("role", String.class);
    }

    /**
     * 验证Token是否有效
     */
    public boolean validateToken(String token) {
        try {
            Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(token);
            return true;
        } catch (SecurityException e) {
            log.error("Invalid JWT signature: {}", e.getMessage());
        } catch (MalformedJwtException e) {
            log.error("Invalid JWT token: {}", e.getMessage());
        } catch (ExpiredJwtException e) {
            log.error("JWT token is expired: {}", e.getMessage());
        } catch (UnsupportedJwtException e) {
            log.error("JWT token is unsupported: {}", e.getMessage());
        } catch (IllegalArgumentException e) {
            log.error("JWT claims string is empty: {}", e.getMessage());
        }
        return false;
    }

    /**
     * 获取Token过期时间（毫秒）
     */
    public long getExpirationTime(boolean rememberMe) {
        return rememberMe ? rememberMeExpiration : expiration;
    }

    /**
     * 检查Token是否即将过期（在刷新窗口期内）
     */
    public boolean shouldRefreshToken(String token) {
        try {
            Claims claims = extractClaims(token);
            Date expiration = claims.getExpiration();
            long timeToExpiry = expiration.getTime() - System.currentTimeMillis();
            return timeToExpiry > 0 && timeToExpiry <= refreshWindow;
        } catch (Exception e) {
            log.error("Error checking if token should refresh: {}", e.getMessage());
            return false;
        }
    }

    /**
     * 检查Token是否已过期
     */
    public boolean isTokenExpired(String token) {
        try {
            Claims claims = extractClaims(token);
            Date expiration = claims.getExpiration();
            return expiration.before(new Date());
        } catch (Exception e) {
            log.error("Error checking if token is expired: {}", e.getMessage());
            return true;
        }
    }

    /**
     * 刷新Token（生成新的Token）
     * 原Token必须未过期，但在刷新窗口期内
     */
    public String refreshToken(String oldToken) {
        Claims claims = extractClaims(oldToken);
        
        String username = claims.getSubject();
        Long userId = claims.get("userId", Long.class);
        String role = claims.get("role", String.class);
        
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + expiration);

        return Jwts.builder()
                .subject(username)
                .claim("userId", userId)
                .claim("role", role)
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(getSigningKey())
                .compact();
    }

    /**
     * 提取Claims
     */
    private Claims extractClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * 获取签名密钥
     */
    private SecretKey getSigningKey() {
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
