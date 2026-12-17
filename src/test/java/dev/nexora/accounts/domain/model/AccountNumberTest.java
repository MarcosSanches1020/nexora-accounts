package dev.nexora.accounts.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.nexora.accounts.domain.exception.InvalidAccountNumberException;
import org.junit.jupiter.api.Test;

class AccountNumberTest {

    @Test
    void knownNumberHasExpectedCheckDigit() {
        String digit = AccountNumber.checkDigitOf("1234567");

        assertThat(digit).isEqualTo("9");
    }

    @Test
    void numberWithRightCheckDigitIsAccepted() {
        AccountNumber number = AccountNumber.of("1234567-9");

        assertThat(number).isNotNull();
    }

    @Test
    void resultTenBecomesZero() {
        String digit = AccountNumber.checkDigitOf("0000023");

        assertThat(digit).isEqualTo("0");
    }

    @Test
    void resultElevenBecomesZero() {
        String digit = AccountNumber.checkDigitOf("0000093");

        assertThat(digit).isEqualTo("0");
    }

    @Test
    void wrongCheckDigitIsRejected() {
        assertThatThrownBy(() -> AccountNumber.of("1234567-0"))
                .isInstanceOf(InvalidAccountNumberException.class);
    }

    @Test
    void numberWithMissingDigitIsRejected() {
        assertThatThrownBy(() -> AccountNumber.of("123456-9"))
                .isInstanceOf(InvalidAccountNumberException.class);
    }

    @Test
    void numberWithoutHyphenIsRejected() {
        assertThatThrownBy(() -> AccountNumber.of("12345679"))
                .isInstanceOf(InvalidAccountNumberException.class);
    }

    @Test
    void sequenceValueIsPaddedToSevenDigitsAndGetsItsCheckDigit() {
        AccountNumber number = AccountNumber.fromSequence(23);

        assertThat(number).isEqualTo(AccountNumber.of("0000023-0"));
    }
}
