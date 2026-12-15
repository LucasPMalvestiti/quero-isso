package com.lucaspmalvestiti.queroisso.account.authentication;

import java.nio.charset.StandardCharsets;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ConsumerLoginRequest(
        @NotBlank(message = "Email must not be blank")
        @Email(message = "Invalid email format")
        @Size(max = 320, message = "Email must contain a maximum of 320 characters")
        String email,
        @NotBlank(message = "Password must not be blank")
        String password) {

    @AssertTrue(message = "Password must not exceed 72 UTF-8 bytes")
    public boolean isPasswordWithinByteLimit() {
        if (password == null) {
            return true;
        }
        return password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

}
