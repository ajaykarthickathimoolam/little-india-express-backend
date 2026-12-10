package com.littleindiaexpress.identity.domain;

import com.littleindiaexpress.identity.domain.exception.WeakPasswordException;
import com.littleindiaexpress.identity.domain.policy.PasswordPolicy;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PasswordPolicyTest {

    private final PasswordPolicy policy = new PasswordPolicy();

    @Test
    void rejectsAPasswordShorterThanEightCharacters() {
        assertThatThrownBy(() -> policy.check("short"))
                .isInstanceOf(WeakPasswordException.class);
    }

    @Test
    void acceptsAPasswordOfEightCharacters() {
        assertThatCode(() -> policy.check("pantry12")).doesNotThrowAnyException();
    }
}
