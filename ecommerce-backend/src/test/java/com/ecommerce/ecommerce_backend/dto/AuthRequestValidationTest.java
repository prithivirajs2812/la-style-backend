package com.ecommerce.ecommerce_backend.dto;

import com.ecommerce.ecommerce_backend.dto.auth.LoginRequest;
import com.ecommerce.ecommerce_backend.dto.auth.RegisterRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** Pure Bean Validation tests, no Spring context and no database needed. */
class AuthRequestValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void init() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void close() {
        factory.close();
    }

    private static RegisterRequest valid() {
        RegisterRequest r = new RegisterRequest();
        r.setFirstName("Asha");
        r.setLastName("Customer");
        r.setEmail("asha@example.com");
        r.setPassword("Passw0rd1");
        return r;
    }

    private static Set<String> fieldsWithErrors(Object target) {
        Set<ConstraintViolation<Object>> violations = validator.validate(target);
        return violations.stream().map(v -> v.getPropertyPath().toString())
                .collect(java.util.stream.Collectors.toSet());
    }

    @Test
    void validRegistration_hasNoViolations() {
        assertThat(validator.validate(valid())).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"short1", "onlyletters", "12345678", ""})
    void weakPasswords_areRejected(String password) {
        RegisterRequest r = valid();
        r.setPassword(password);
        assertThat(fieldsWithErrors(r)).contains("password");
    }

    @ParameterizedTest
    @ValueSource(strings = {"not-an-email", "a@", ""})
    void badEmails_areRejected(String email) {
        RegisterRequest r = valid();
        r.setEmail(email);
        assertThat(fieldsWithErrors(r)).contains("email");
    }

    @Test
    void blankNames_areRejected() {
        RegisterRequest r = valid();
        r.setFirstName(" ");
        r.setLastName("");
        assertThat(fieldsWithErrors(r)).contains("firstName", "lastName");
    }

    @Test
    void loginRequest_needsValidEmailAndPassword() {
        LoginRequest ok = new LoginRequest();
        ok.setEmail("asha@example.com");
        ok.setPassword("x");
        assertThat(validator.validate(ok)).isEmpty();

        LoginRequest bad = new LoginRequest();
        bad.setEmail("nope");
        bad.setPassword("");
        assertThat(fieldsWithErrors(bad)).contains("email", "password");
    }
}
