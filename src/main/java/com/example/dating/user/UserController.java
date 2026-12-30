package com.example.dating.user;

import com.example.dating.common.PageResponse;
import com.example.dating.user.dto.UserSummaryResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@Validated
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public PageResponse<UserSummaryResponse> listUsers(
            Authentication authentication,
            @RequestParam(name = "page", defaultValue = "0")
            @Min(value = 0, message = "page must be at least 0") int page,
            @RequestParam(name = "size", defaultValue = "20")
            @Min(value = 1, message = "size must be at least 1")
            @Max(value = 100, message = "size must be at most 100") int size,
            @RequestParam(name = "sort", required = false) String sort) {
        return userService.listUsers(authentication.getName(), page, size, sort);
    }
}
