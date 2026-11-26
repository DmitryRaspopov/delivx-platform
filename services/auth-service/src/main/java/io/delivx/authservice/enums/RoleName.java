package io.delivx.authservice.enums;

public enum RoleName {
    ADMIN,
    USER,
    MANAGER,
    COURIER;

    public String getAuthority() {
        return "ROLE_" + name();
    }
}
