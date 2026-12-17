package com.streampick.security;

import com.streampick.user.Role;

/** The authenticated caller, rebuilt from JWT claims on each request (no database lookup). */
public record AuthUser(Long id, String email, Role role) {
}
