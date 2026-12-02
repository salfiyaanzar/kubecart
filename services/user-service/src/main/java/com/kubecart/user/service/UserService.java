package com.kubecart.user.service;

import com.kubecart.user.api.RegisterUserRequest;
import com.kubecart.user.api.UserResponse;
import com.kubecart.user.domain.User;
import com.kubecart.user.domain.UserRepository;
import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository users;

    public UserService(UserRepository users) {
        this.users = users;
    }

    @Transactional
    public UserResponse register(RegisterUserRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmail(email)) {
            throw new EmailAlreadyRegisteredException(email);
        }
        User user = users.save(new User(email, request.name().trim()));
        return UserResponse.from(user);
    }

    public UserResponse get(long id) {
        return users.findById(id)
                .map(UserResponse::from)
                .orElseThrow(() -> new UserNotFoundException(id));
    }

    public List<UserResponse> list() {
        return users.findAll(Sort.by("id")).stream()
                .map(UserResponse::from)
                .toList();
    }
}
