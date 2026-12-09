package com.movierec.platform.auth;

import com.movierec.platform.auth.dto.AuthResponse;
import com.movierec.platform.auth.dto.LoginRequest;
import com.movierec.platform.auth.dto.RegisterRequest;
import com.movierec.platform.auth.exception.EmailAlreadyExistsException;
import com.movierec.platform.auth.exception.InvalidCredentialsException;
import com.movierec.platform.auth.exception.PasswordTooLongException;
import com.movierec.platform.security.JwtTokenProvider;
import com.movierec.platform.user.Role;
import com.movierec.platform.user.User;
import com.movierec.platform.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final UUID USER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @Mock
    private AuthenticationManager authenticationManager;

    @InjectMocks
    private AuthService authService;

    @Test
    void registerNormalizesEmailHashesPasswordAndIssuesTokens() {
        when(userRepository.existsByEmail("user@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("$2a$12$hash");
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(USER_ID);
            return user;
        });
        when(jwtTokenProvider.generateAccessToken(any(User.class))).thenReturn("access-token");
        when(jwtTokenProvider.generateRefreshToken(any(User.class))).thenReturn("refresh-token");

        AuthResponse response = authService.register(
                new RegisterRequest("  User@Example.COM  ", "password123", "  Alice  "));

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).saveAndFlush(captor.capture());
        User persisted = captor.getValue();

        assertThat(persisted.getEmail()).isEqualTo("user@example.com");
        assertThat(persisted.getNickname()).isEqualTo("Alice");
        assertThat(persisted.getPasswordHash()).isEqualTo("$2a$12$hash");
        assertThat(persisted.getRole()).isEqualTo(Role.ROLE_USER);

        assertThat(response.accessToken()).isEqualTo("access-token");
        assertThat(response.refreshToken()).isEqualTo("refresh-token");
        assertThat(response.user().id()).isEqualTo(USER_ID);
        assertThat(response.user().email()).isEqualTo("user@example.com");
    }

    @Test
    void registerRejectsExistingEmail() {
        when(userRepository.existsByEmail("taken@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(
                new RegisterRequest("taken@example.com", "password123", "Taken")))
                .isInstanceOf(EmailAlreadyExistsException.class);

        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    void registerRejectsPasswordAboveBcryptInputLimit() {
        when(userRepository.existsByEmail("long@example.com")).thenReturn(false);

        assertThatThrownBy(() -> authService.register(
                new RegisterRequest("long@example.com", "a".repeat(73), "Long")))
                .isInstanceOf(PasswordTooLongException.class);

        verify(passwordEncoder, never()).encode(any());
        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    void loginAuthenticatesAndIssuesTokens() {
        User user = User.builder()
                .id(USER_ID)
                .email("login@example.com")
                .passwordHash("$2a$12$hash")
                .nickname("Login")
                .role(Role.ROLE_USER)
                .build();
        when(userRepository.findByEmail("login@example.com")).thenReturn(Optional.of(user));
        when(jwtTokenProvider.generateAccessToken(user)).thenReturn("access-token");
        when(jwtTokenProvider.generateRefreshToken(user)).thenReturn("refresh-token");

        AuthResponse response = authService.login(new LoginRequest(" LOGIN@example.com ", "password123"));

        ArgumentCaptor<UsernamePasswordAuthenticationToken> captor =
                ArgumentCaptor.forClass(UsernamePasswordAuthenticationToken.class);
        verify(authenticationManager).authenticate(captor.capture());
        assertThat(captor.getValue().getPrincipal()).isEqualTo("login@example.com");

        assertThat(response.accessToken()).isEqualTo("access-token");
        assertThat(response.user().email()).isEqualTo("login@example.com");
    }

    @Test
    void loginRejectsInvalidCredentials() {
        when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThatThrownBy(() -> authService.login(
                new LoginRequest("login@example.com", "wrong-password")))
                .isInstanceOf(InvalidCredentialsException.class);

        verify(userRepository, never()).findByEmail(any());
    }
}
