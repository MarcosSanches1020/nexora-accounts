package dev.nexora.accounts.domain.model;

import dev.nexora.accounts.domain.exception.InvalidAccountNumberException;
import java.util.Locale;
import java.util.regex.Pattern;

public record AccountNumber(String value) {

    private static final Pattern FORMAT = Pattern.compile("[0-9]{7}-[0-9]");
    private static final int SEQUENCE_DIGITS = 7;

    public AccountNumber {
        if (value == null || !FORMAT.matcher(value).matches()) {
            throw new InvalidAccountNumberException("Número de conta fora do formato NNNNNNN-D: " + value);
        }
        String expected = checkDigitOf(value.substring(0, SEQUENCE_DIGITS));
        if (!value.endsWith(expected)) {
            throw new InvalidAccountNumberException("Dígito verificador inválido: " + value);
        }
    }

    public static String checkDigitOf(String sevenDigits) {
        int sum = 0;
        int weight = 2;
        for (int i = sevenDigits.length() - 1; i >= 0; i--) {
            sum += Character.digit(sevenDigits.charAt(i), 10) * weight++;
        }
        int digit = 11 - sum % 11;
        return String.valueOf(digit >= 10 ? 0 : digit);
    }

    public static AccountNumber of(String formatted) {
        return new AccountNumber(formatted);
    }

    public static AccountNumber fromSequence(long value) {
        String digits = String.format(Locale.ROOT, "%07d", value);
        return new AccountNumber(digits + "-" + checkDigitOf(digits));
    }
}
