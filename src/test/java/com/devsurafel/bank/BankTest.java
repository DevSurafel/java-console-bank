package com.devsurafel.bank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BankTest {

    private Bank bank;

    @BeforeEach
    void setUp() {
        bank = new Bank();
        bank.openAccount("alice", "Alice").deposit(new BigDecimal("100"));
        bank.openAccount("bob", "Bob");
    }

    @Test
    void duplicateIdsAreRejectedCaseInsensitively() {
        assertThrows(IllegalArgumentException.class, () -> bank.openAccount("ALICE", "Other"));
    }

    @Test
    void lookupIsCaseInsensitive() {
        assertEquals("Alice", bank.find("Alice").orElseThrow().getCustomerName());
        assertTrue(bank.find("nobody").isEmpty());
        assertTrue(bank.find(null).isEmpty());
    }

    @Test
    void transferMovesMoneyAndRecordsBothSides() {
        bank.transfer("alice", "bob", new BigDecimal("30"));
        Account alice = bank.require("alice");
        Account bob = bank.require("bob");
        assertEquals(new BigDecimal("70.00"), alice.getBalance());
        assertEquals(new BigDecimal("30.00"), bob.getBalance());

        Transaction out = alice.lastTransaction().orElseThrow();
        assertEquals(TransactionType.TRANSFER_OUT, out.type());
        assertEquals("bob", out.counterparty());
        Transaction in = bob.lastTransaction().orElseThrow();
        assertEquals(TransactionType.TRANSFER_IN, in.type());
        assertEquals("alice", in.counterparty());
        assertEquals(new BigDecimal("100.00"), bank.totalDeposits());
    }

    @Test
    void failedTransferChangesNothing() {
        assertThrows(InsufficientFundsException.class,
                () -> bank.transfer("alice", "bob", new BigDecimal("500")));
        assertThrows(IllegalArgumentException.class,
                () -> bank.transfer("alice", "ghost", new BigDecimal("5")));
        assertThrows(IllegalArgumentException.class,
                () -> bank.transfer("alice", "ALICE", new BigDecimal("5")));
        assertEquals(new BigDecimal("100.00"), bank.require("alice").getBalance());
        assertEquals(1, bank.require("alice").getHistory().size());
        assertTrue(bank.require("bob").getHistory().isEmpty());
    }

    @Test
    void depositHasNoCounterparty() {
        assertNull(bank.require("alice").lastTransaction().orElseThrow().counterparty());
    }
}
