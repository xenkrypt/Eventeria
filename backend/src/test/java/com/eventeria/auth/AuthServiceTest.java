package com.eventeria.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eventeria.auth.dto.LoginRequest;
import com.eventeria.auth.dto.RegisterRequest;
import com.eventeria.auth.entity.Role;
import com.eventeria.auth.entity.User;
import com.eventeria.auth.repository.UserRepository;
import com.eventeria.auth.service.AuthService;
import com.eventeria.common.exception.ConflictException;
import com.eventeria.common.exception.UnauthorizedException;
import com.eventeria.common.security.JwtService;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository users;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    private final UUID userId = UUID.randomUUID();

    @Test
    void registerNormalizesEmailHashesPasswordAndIssuesToken() {
        when(users.existsByEmail("asha@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("hashed");
        when(users.save(any(User.class))).thenAnswer(inv -> {
            User saved = inv.getArgument(0);
            saved.setId(userId);
            return saved;
        });
        when(jwtService.generateToken(userId, "asha@example.com", Role.ORGANIZER)).thenReturn("jwt");

        var response = authService.register(
                new RegisterRequest("  Asha ", "  Asha@Example.COM ", "password123", Role.ORGANIZER));

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(users).save(captor.capture());
        assertThat(captor.getValue().getPasswordHash()).isEqualTo("hashed");
        assertThat(captor.getValue().getName()).isEqualTo("Asha");
        assertThat(response.token()).isEqualTo("jwt");
        assertThat(response.user().email()).isEqualTo("asha@example.com");
    }

    @Test
    void registerRejectsExistingEmail() {
        when(users.existsByEmail("asha@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(
                        new RegisterRequest("Asha", "asha@example.com", "password123", Role.ATTENDEE)))
                .isInstanceOf(ConflictException.class);
        verify(users, never()).save(any());
    }

    @Test
    void loginSucceedsWithMatchingPassword() {
        User user = User.builder().id(userId).name("Asha").email("asha@example.com")
                .passwordHash("hashed").role(Role.ATTENDEE).build();
        when(users.findByEmail("asha@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "hashed")).thenReturn(true);
        when(jwtService.generateToken(userId, "asha@example.com", Role.ATTENDEE)).thenReturn("jwt");

        var response = authService.login(new LoginRequest("Asha@example.com", "password123"));

        assertThat(response.token()).isEqualTo("jwt");
        assertThat(response.user().id()).isEqualTo(userId);
    }

    @Test
    void loginFailsForWrongPassword() {
        User user = User.builder().id(userId).email("asha@example.com").passwordHash("hashed")
                .role(Role.ATTENDEE).build();
        when(users.findByEmail("asha@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "hashed")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest("asha@example.com", "wrong")))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Invalid email or password");
    }

    @Test
    void loginFailsForUnknownEmail() {
        when(users.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest("nobody@example.com", "password123")))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void currentUserFailsWhenUserWasDeleted() {
        when(users.findById(userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.currentUser(userId)).isInstanceOf(UnauthorizedException.class);
    }
}
