package com.kubecart.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kubecart.user.api.RegisterUserRequest;
import com.kubecart.user.api.UserResponse;
import com.kubecart.user.domain.User;
import com.kubecart.user.domain.UserRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository users;

    @InjectMocks
    private UserService userService;

    @Test
    void registerNormalisesEmailAndSavesUser() {
        when(users.existsByEmail("ada@example.com")).thenReturn(false);
        when(users.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse response = userService.register(new RegisterUserRequest(" Ada@Example.com ", " Ada Lovelace "));

        assertThat(response.email()).isEqualTo("ada@example.com");
        assertThat(response.name()).isEqualTo("Ada Lovelace");
        assertThat(response.createdAt()).isNotNull();
    }

    @Test
    void registerRejectsDuplicateEmail() {
        when(users.existsByEmail("ada@example.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.register(new RegisterUserRequest("ada@example.com", "Ada")))
                .isInstanceOf(EmailAlreadyRegisteredException.class)
                .hasMessageContaining("ada@example.com");
        verify(users, never()).save(any());
    }

    @Test
    void getReturnsExistingUser() {
        when(users.findById(1L)).thenReturn(Optional.of(new User("ada@example.com", "Ada")));

        assertThat(userService.get(1L).email()).isEqualTo("ada@example.com");
    }

    @Test
    void getThrowsWhenUserIsMissing() {
        when(users.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.get(42L))
                .isInstanceOf(UserNotFoundException.class)
                .hasMessage("User 42 does not exist");
    }

    @Test
    void listReturnsUsersSortedById() {
        when(users.findAll(Sort.by("id"))).thenReturn(List.of(
                new User("ada@example.com", "Ada"),
                new User("alan@example.com", "Alan")));

        assertThat(userService.list()).extracting(UserResponse::email)
                .containsExactly("ada@example.com", "alan@example.com");
    }
}
