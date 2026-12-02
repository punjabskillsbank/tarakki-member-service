package com.tarakki.member.exception;

public class InvalidPlatformRoleException extends RuntimeException {

    public InvalidPlatformRoleException(String roleName) {
        super("Invalid platform role: " + roleName + ". Allowed values: PLATFORM_ADMIN, PLATFORM_MEMBER");
    }
}
