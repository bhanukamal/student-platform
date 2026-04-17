package com.studentplatform.backend.security;

public record StudentPrincipal(
        String userId,
        String email,
        String name
) {
}
