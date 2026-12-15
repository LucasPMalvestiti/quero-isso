package com.lucaspmalvestiti.queroisso.account;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.stream.Stream;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.test.util.ReflectionTestUtils;

class RegisterConsumerRequestTest {

    @ParameterizedTest
    @MethodSource("passwordBoundaryCases")
    void shouldValidatePasswordUtf8ByteLimit(String password, boolean valid) {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            RegisterConsumerRequest request = new RegisterConsumerRequest();
            ReflectionTestUtils.setField(request, "email", "consumer@example.com");
            ReflectionTestUtils.setField(request, "password", password);

            assertEquals(valid, validator.validate(request).isEmpty());
        }
    }

    private static Stream<Arguments> passwordBoundaryCases() {
        return Stream.of(
                Arguments.of("a".repeat(72), true),
                Arguments.of("a".repeat(73), false),
                Arguments.of("é".repeat(36), true),
                Arguments.of("é".repeat(37), false)
        );
    }
}
