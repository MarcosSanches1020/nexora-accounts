package dev.nexora.accounts.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.nexora.accounts.domain.exception.InvalidAccountNumberException;
import dev.nexora.accounts.domain.exception.InvalidAccountNumberException.Reason;
import org.junit.jupiter.api.Test;

class AccountNumberTests {

    @Test
    void checkDigitOf1234567Is9() {
        int digit = AccountNumber.checkDigitOf("1234567");

        assertThat(digit).isEqualTo(9);
    }

    @Test
    void checkDigitIsZeroWhenResultIsTen() {
        int digit = AccountNumber.checkDigitOf("0000006");

        assertThat(digit).isZero();
    }

    @Test
    void checkDigitIsZeroWhenResultIsEleven() {
        int digit = AccountNumber.checkDigitOf("0000014");

        assertThat(digit).isZero();
    }

    @Test
    void knownValidNumberIsAccepted() {
        AccountNumber number = new AccountNumber("1234567-9");

        assertThat(number.value()).isEqualTo("1234567-9");
    }

    @Test
    void numberWithWrongCheckDigitIsRejected() {
        assertRejectedWith("1234567-8", Reason.CHECK_DIGIT);
    }

    @Test
    void nullNumberIsRejected() {
        assertThatThrownBy(() -> new AccountNumber(null))
                .isInstanceOf(InvalidAccountNumberException.class)
                .extracting(e -> ((InvalidAccountNumberException) e).reason())
                .isEqualTo(Reason.NULL);
    }

    @Test
    void numberWithSixDigitsIsRejected() {
        assertRejectedWith("000000-0", Reason.FORMAT);
    }

    @Test
    void numberWithEightDigitsIsRejected() {
        assertRejectedWith("12345678-9", Reason.FORMAT);
    }

    @Test
    void numberWithExtraTrailingDigitIsRejected() {
        assertRejectedWith("1234567-99", Reason.FORMAT);
    }

    @Test
    void numberWithoutHyphenIsRejected() {
        assertRejectedWith("12345679", Reason.FORMAT);
    }

    @Test
    void numberWithTrailingLineBreakIsRejected() {
        assertRejectedWith("1234567-9\n", Reason.FORMAT);
    }

    @Test
    void numberWithSeparatorOtherThanHyphenIsRejected() {
        assertRejectedWith("1234567.9", Reason.FORMAT);
    }

    @Test
    void numberWithLetterIsRejected() {
        assertRejectedWith("123456A-0", Reason.FORMAT);
    }

    private static void assertRejectedWith(String value, Reason reason) {
        assertThatThrownBy(() -> new AccountNumber(value))
                .isInstanceOf(InvalidAccountNumberException.class)
                .extracting(e -> ((InvalidAccountNumberException) e).reason())
                .isEqualTo(reason);
    }
}
