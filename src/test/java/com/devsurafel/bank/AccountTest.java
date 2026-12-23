package com.devsurafel.bank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AccountTest {

    private static BigDecimal amt(String s) {
        return new BigDecimal(s);
    }

    @Test
    void newAccountStartsEmpty() {
        Account a = new Account("C-100", "Abebe");
        assertEquals(0, a.getBalance().signum());
        assertTrue(a.getHistory().isEmpty());
        assertTrue(a.lastTransaction().isEmpty());
    }

    @Test
    void depositAndWithdrawUpdateBalanceAndHistory() {
        Account a = new Account("C-100", "Abebe");
        a.deposit(amt("100.50"));
        a.withdraw(amt("40.25"));
        assertEquals(amt("60.25"), a.getBalance());
        assertEquals(2, a.getHistory().size());
        Transaction last = a.lastTransaction().orElseThrow();
        assertEquals(TransactionType.WITHDRAWAL, last.type());
        assertEquals(amt("-40.25"), last.signedAmount());
        assertEquals(amt("60.25"), last.balanceAfter());
    }

    @Test
    void decimalMathIsExact() {
        Account a = new Account("C-100", "Abebe");
        for (int i = 0; i < 10; i++) {
            a.deposit(amt("0.10"));
        }
        assertEquals(amt("1.00"), a.getBalance());
    }

    @Test
    void overdraftIsRejectedAndNothingChanges() {
        Account a = new Account("C-100", "Abebe");
        a.deposit(amt("10"));
        assertThrows(InsufficientFundsException.class, () -> a.withdraw(amt("10.01")));
        assertEquals(amt("10.00"), a.getBalance());
        assertEquals(1, a.getHistory().size());
    }

    @Test
    void negativeOrZeroAmountsAreRejected() {
        Account a = new Account("C-100", "Abebe");
        assertThrows(IllegalArgumentException.class, () -> a.deposit(amt("0")));
        assertThrows(IllegalArgumentException.class, () -> a.deposit(amt("-5")));
        // In the original version a negative withdrawal silently increased the balance.
        assertThrows(IllegalArgumentException.class, () -> a.withdraw(amt("-5")));
        assertEquals(0, a.getBalance().signum());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  ", "ab", "has space", "way-too-long-customer-id-123", "bad/char"})
    void invalidIdsAreRejected(String id) {
        assertThrows(IllegalArgumentException.class, () -> new Account(id, "Name"));
    }

    @Test
    void invalidNamesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Account("C-100", " "));
        assertThrows(IllegalArgumentException.class, () -> new Account("C-100", "Tab\tName"));
        assertThrows(IllegalArgumentException.class, () -> new Account("C-100", "x".repeat(61)));
    }

    @Test
    void historyIsReadOnly() {
        Account a = new Account("C-100", "Abebe");
        a.deposit(amt("1"));
        assertThrows(UnsupportedOperationException.class, () -> a.getHistory().clear());
    }
}
