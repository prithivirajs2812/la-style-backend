package com.ecommerce.ecommerce_backend.service;

import com.ecommerce.ecommerce_backend.dto.auth.AuthResponse;
import com.ecommerce.ecommerce_backend.dto.auth.LoginRequest;
import com.ecommerce.ecommerce_backend.dto.auth.RefreshTokenRequest;
import com.ecommerce.ecommerce_backend.dto.auth.RegisterRequest;
import com.ecommerce.ecommerce_backend.entity.RefreshToken;
import com.ecommerce.ecommerce_backend.entity.Role;
import com.ecommerce.ecommerce_backend.entity.User;
import com.ecommerce.ecommerce_backend.exception.BadRequestException;
import com.ecommerce.ecommerce_backend.exception.ResourceNotFoundException;
import com.ecommerce.ecommerce_backend.repository.RefreshTokenRepository;
import com.ecommerce.ecommerce_backend.repository.RoleRepository;
import com.ecommerce.ecommerce_backend.repository.UserRepository;
import com.ecommerce.ecommerce_backend.security.jwt.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private RefreshTokenRepository refreshTokenRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AuthenticationManager authenticationManager;
    @Mock private JwtService jwtService;

    private AuthService authService;
    private User user;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, roleRepository, refreshTokenRepository,
                passwordEncoder, authenticationManager, jwtService);

        Role userRole = Role.builder().name("ROLE_USER").build();
        user = User.builder()
                .firstName("Asha").lastName("Customer").email("asha@example.com")
                .password("hashed").enabled(true).roles(new HashSet<>(Set.of(userRole)))
                .build();
        user.setId(5L);
    }

    private RegisterRequest registerRequest() {
        RegisterRequest r = new RegisterRequest();
        r.setFirstName("Asha");
        r.setLastName("Customer");
        r.setEmail("asha@example.com");
        r.setPassword("Passw0rd1");
        r.setPhone("9999999999");
        return r;
    }

    private LoginRequest loginRequest(String password) {
        LoginRequest r = new LoginRequest();
        r.setEmail("asha@example.com");
        r.setPassword(password);
        return r;
    }

    // ---------- register ----------

    @Test
    void register_savesUserWithHashedPasswordAndUserRole_andReturnsTokens() {
        when(userRepository.existsByEmail("asha@example.com")).thenReturn(false);
        when(roleRepository.findByName("ROLE_USER"))
                .thenReturn(Optional.of(Role.builder().name("ROLE_USER").build()));
        when(passwordEncoder.encode("Passw0rd1")).thenReturn("hashed-pw");
        when(jwtService.generateAccessToken(any())).thenReturn("access-token");

        AuthResponse response = authService.register(registerRequest());

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getPassword()).isEqualTo("hashed-pw");
        assertThat(saved.getValue().isEnabled()).isTrue();
        assertThat(saved.getValue().getRoles()).extracting(Role::getName).containsExactly("ROLE_USER");

        assertThat(response.getAccessToken()).isEqualTo("access-token");
        assertThat(response.getRefreshToken()).isNotBlank();
        assertThat(response.getTokenType()).isEqualTo("Bearer");
        assertThat(response.getEmail()).isEqualTo("asha@example.com");
    }

    @Test
    void register_rejectsDuplicateEmail() {
        when(userRepository.existsByEmail("asha@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(registerRequest()))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Email already registered");

        verify(userRepository, never()).save(any());
    }

    @Test
    void register_failsClearlyWhenRolesWereNeverSeeded() {
        when(userRepository.existsByEmail("asha@example.com")).thenReturn(false);
        when(roleRepository.findByName("ROLE_USER")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.register(registerRequest()))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(userRepository, never()).save(any());
    }

    // ---------- login ----------

    @Test
    void login_returnsTokens_andReplacesTheOldRefreshToken() {
        when(userRepository.findByEmail("asha@example.com")).thenReturn(Optional.of(user));
        when(jwtService.generateAccessToken(any())).thenReturn("access-token");

        AuthResponse response = authService.login(loginRequest("Passw0rd1"));

        verify(refreshTokenRepository).deleteByUser_Id(5L); // one refresh token per user
        ArgumentCaptor<RefreshToken> token = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(token.capture());
        assertThat(token.getValue().getExpiryDate())
                .isBetween(LocalDateTime.now().plusDays(7).minusMinutes(1), LocalDateTime.now().plusDays(7).plusMinutes(1));

        assertThat(response.getAccessToken()).isEqualTo("access-token");
        assertThat(response.getRefreshToken()).isEqualTo(token.getValue().getToken());
        assertThat(response.getUserId()).isEqualTo(5L);
    }

    @Test
    void login_wrongPassword_throwsAndIssuesNothing() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("bad"));

        assertThatThrownBy(() -> authService.login(loginRequest("wrong")))
                .isInstanceOf(BadCredentialsException.class);

        verify(refreshTokenRepository, never()).save(any());
        verify(jwtService, never()).generateAccessToken(any());
    }

    @Test
    void login_disabledAccount_throws() {
        when(authenticationManager.authenticate(any())).thenThrow(new DisabledException("disabled"));

        assertThatThrownBy(() -> authService.login(loginRequest("Passw0rd1")))
                .isInstanceOf(DisabledException.class);

        verify(refreshTokenRepository, never()).save(any());
    }

    // ---------- refresh ----------

    @Test
    void refresh_validToken_returnsNewAccessTokenAndKeepsSameRefreshToken() {
        RefreshToken stored = RefreshToken.builder()
                .user(user).token("refresh-1").expiryDate(LocalDateTime.now().plusDays(1)).build();
        when(refreshTokenRepository.findByToken("refresh-1")).thenReturn(Optional.of(stored));
        when(jwtService.generateAccessToken(any())).thenReturn("new-access");

        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken("refresh-1");
        AuthResponse response = authService.refresh(request);

        assertThat(response.getAccessToken()).isEqualTo("new-access");
        assertThat(response.getRefreshToken()).isEqualTo("refresh-1"); // not rotated (known limitation)
        assertThat(response.getUserId()).isEqualTo(5L);
    }

    @Test
    void refresh_unknownToken_isRejected() {
        when(refreshTokenRepository.findByToken("nope")).thenReturn(Optional.empty());

        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken("nope");

        assertThatThrownBy(() -> authService.refresh(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Invalid refresh token");
    }

    @Test
    void refresh_expiredToken_isDeletedAndRejected() {
        RefreshToken stored = RefreshToken.builder()
                .user(user).token("old").expiryDate(LocalDateTime.now().minusMinutes(1)).build();
        when(refreshTokenRepository.findByToken("old")).thenReturn(Optional.of(stored));

        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken("old");

        assertThatThrownBy(() -> authService.refresh(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("expired");

        verify(refreshTokenRepository).delete(stored);
        verify(jwtService, never()).generateAccessToken(any());
    }

    // ---------- logout ----------

    @Test
    void logout_deletesTheStoredToken() {
        RefreshToken stored = RefreshToken.builder().user(user).token("t").expiryDate(LocalDateTime.now().plusDays(1)).build();
        when(refreshTokenRepository.findByToken("t")).thenReturn(Optional.of(stored));

        authService.logout("t");

        verify(refreshTokenRepository).delete(stored);
    }

    @Test
    void logout_unknownToken_isANoOp() {
        when(refreshTokenRepository.findByToken("ghost")).thenReturn(Optional.empty());

        authService.logout("ghost");

        verify(refreshTokenRepository, never()).delete(any());
    }
}
