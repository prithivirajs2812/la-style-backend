package com.ecommerce.ecommerce_backend.security;

import com.ecommerce.ecommerce_backend.entity.Role;
import com.ecommerce.ecommerce_backend.entity.User;
import com.ecommerce.ecommerce_backend.security.jwt.JwtProperties;
import com.ecommerce.ecommerce_backend.security.jwt.JwtService;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-that-is-at-least-32-chars-long!!";

    private UserPrincipal principal;

    private static JwtService serviceWith(String secret, long accessMs) {
        JwtProperties props = new JwtProperties();
        props.setSecret(secret);
        props.setAccessTokenExpirationMs(accessMs);
        props.setRefreshTokenExpirationMs(604_800_000L);
        return new JwtService(props);
    }

    @BeforeEach
    void setUp() {
        User user = User.builder()
                .email("asha@example.com").password("hashed").enabled(true)
                .roles(new HashSet<>(Set.of(Role.builder().name("ROLE_USER").build())))
                .build();
        user.setId(5L);
        principal = new UserPrincipal(user);
    }

    @Test
    void generatedToken_carriesTheEmailAndIsValid() {
        JwtService jwt = serviceWith(SECRET, 900_000L);

        String token = jwt.generateAccessToken(principal);

        assertThat(jwt.extractUsername(token)).isEqualTo("asha@example.com");
        assertThat(jwt.isTokenValid(token, principal)).isTrue();
    }

    @Test
    void tokenIsNotValidForADifferentUser() {
        JwtService jwt = serviceWith(SECRET, 900_000L);
        String token = jwt.generateAccessToken(principal);

        User other = User.builder().email("other@example.com").password("x").enabled(true)
                .roles(new HashSet<>()).build();

        assertThat(jwt.isTokenValid(token, new UserPrincipal(other))).isFalse();
    }

    @Test
    void expiredToken_isRejected() {
        JwtService jwt = serviceWith(SECRET, -1_000L); // already expired when issued
        String token = jwt.generateAccessToken(principal);

        assertThatThrownBy(() -> jwt.isTokenValid(token, principal)).isInstanceOf(JwtException.class);
    }

    @Test
    void tokenSignedWithAnotherSecret_isRejected() {
        String token = serviceWith(SECRET, 900_000L).generateAccessToken(principal);
        JwtService attacker = serviceWith("a-completely-different-secret-of-32+-chars-xx", 900_000L);

        assertThatThrownBy(() -> attacker.extractUsername(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void tamperedToken_isRejected() {
        JwtService jwt = serviceWith(SECRET, 900_000L);
        String token = jwt.generateAccessToken(principal);
        int i = token.lastIndexOf('.') + 5; // a character in the middle of the signature
        char swapped = token.charAt(i) == 'A' ? 'B' : 'A';
        String tampered = token.substring(0, i) + swapped + token.substring(i + 1);

        assertThatThrownBy(() -> jwt.extractUsername(tampered)).isInstanceOf(JwtException.class);
    }
}
