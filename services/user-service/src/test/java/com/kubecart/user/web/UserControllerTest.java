package com.kubecart.user.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kubecart.user.api.RegisterUserRequest;
import com.kubecart.user.api.UserResponse;
import com.kubecart.user.service.EmailAlreadyRegisteredException;
import com.kubecart.user.service.UserNotFoundException;
import com.kubecart.user.service.UserService;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@WebMvcTest(UserController.class)
class UserControllerTest {

    private static final UserResponse ADA =
            new UserResponse(1L, "ada@example.com", "Ada Lovelace", Instant.parse("2026-01-01T00:00:00Z"));

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private UserService userService;

    @Test
    void registerReturnsCreatedWithLocation() {
        when(userService.register(any(RegisterUserRequest.class))).thenReturn(ADA);

        assertThat(mvc.post().uri("/api/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "ada@example.com", "name": "Ada Lovelace"}
                        """))
                .hasStatus(HttpStatus.CREATED)
                .hasHeader("Location", "http://localhost/api/users/1")
                .bodyJson().extractingPath("$.email").isEqualTo("ada@example.com");
    }

    @Test
    void registerRejectsInvalidEmail() {
        assertThat(mvc.post().uri("/api/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "not-an-email", "name": "Ada"}
                        """))
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson().extractingPath("$.errors.email").isNotNull();
        verify(userService, never()).register(any());
    }

    @Test
    void registerReturnsConflictForDuplicateEmail() {
        when(userService.register(any(RegisterUserRequest.class)))
                .thenThrow(new EmailAlreadyRegisteredException("ada@example.com"));

        assertThat(mvc.post().uri("/api/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "ada@example.com", "name": "Ada"}
                        """))
                .hasStatus(HttpStatus.CONFLICT)
                .bodyJson().extractingPath("$.title").isEqualTo("Email already registered");
    }

    @Test
    void getReturnsUser() {
        when(userService.get(1L)).thenReturn(ADA);

        assertThat(mvc.get().uri("/api/users/1"))
                .hasStatusOk()
                .bodyJson().extractingPath("$.name").isEqualTo("Ada Lovelace");
    }

    @Test
    void getReturnsProblemDetailWhenMissing() {
        when(userService.get(42L)).thenThrow(new UserNotFoundException(42L));

        assertThat(mvc.get().uri("/api/users/42"))
                .hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson().extractingPath("$.detail").isEqualTo("User 42 does not exist");
    }

    @Test
    void listReturnsAllUsers() {
        when(userService.list()).thenReturn(List.of(ADA));

        assertThat(mvc.get().uri("/api/users"))
                .hasStatusOk()
                .bodyJson().extractingPath("$.length()").isEqualTo(1);
    }
}
