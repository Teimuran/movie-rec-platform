package com.movierec.platform.auth.dto;

import com.movierec.platform.user.Role;
import com.movierec.platform.user.User;

import java.util.UUID;

public record UserSummary(
        UUID id,
        String email,
        String nickname,
        Role role
) {
    public static UserSummary from(User user) {
        return new UserSummary(user.getId(), user.getEmail(), user.getNickname(), user.getRole());
    }
}
