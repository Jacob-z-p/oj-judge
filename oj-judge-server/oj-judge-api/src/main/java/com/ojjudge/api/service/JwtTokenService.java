package com.ojjudge.api.service;

import com.ojjudge.api.entity.UserEntity;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/**
 * 签发 HS256 access token。{@code sub} 为用户 ID 十进制字符串。
 *
 * @author jacobzp
 */
@Service
public class JwtTokenService {

    private final JwtEncoder jwtEncoder;
    private final long accessTtlSeconds;

    public JwtTokenService(
            JwtEncoder jwtEncoder, @Value("${jwt.access-ttl-seconds:1800}") long accessTtlSeconds) {
        this.jwtEncoder = jwtEncoder;
        this.accessTtlSeconds = accessTtlSeconds;
    }

    public String issueAccessToken(UserEntity user) {
        Instant now = Instant.now();
        JwtClaimsSet claims =
                JwtClaimsSet.builder()
                        .subject(String.valueOf(user.getId()))
                        .issuedAt(now)
                        .expiresAt(now.plusSeconds(accessTtlSeconds))
                        .claim("username", user.getUsername())
                        .claim("role", user.getRole())
                        .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    public long getAccessTtlSeconds() {
        return accessTtlSeconds;
    }
}
