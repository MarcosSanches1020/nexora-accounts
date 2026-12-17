package dev.nexora.accounts.domain.model;

import dev.nexora.accounts.domain.exception.InvalidAccountNumberException;
import dev.nexora.accounts.domain.exception.InvalidAccountNumberException.Reason;

import java.util.regex.Pattern;

public record AccountNumber(String value) {

    private static final Pattern FORMAT = Pattern.compile("^\\d{7}-\\d$");

    public AccountNumber {
        if (value == null) {
            throw new InvalidAccountNumberException(Reason.NULL);
        }
        if (!FORMAT.matcher(value).matches()) {
            throw new InvalidAccountNumberException(Reason.FORMAT);
        }
        int expected = checkDigitOf(value.substring(0, 7));
        if (expected != value.charAt(8) - '0') {
            throw new InvalidAccountNumberException(Reason.CHECK_DIGIT);
        }
    }

    public static int checkDigitOf(String sevenDigits) {
        int sum = 0;
        for (int i = 0; i < 7; i++) {
            int digit = sevenDigits.charAt(6 - i) - '0';
            sum += digit * (i + 2);
        }
        int result = 11 - (sum % 11);
        return result >= 10 ? 0 : result;
    }
}
