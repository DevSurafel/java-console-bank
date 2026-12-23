package com.devsurafel.bank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BankStoreTest {

    @TempDir
    Path dir;

    @Test
    void missingFileGivesEmptyBank() {
        Bank bank = new BankStore(dir.resolve("none.tsv")).load();
        assertTrue(bank.accounts().isEmpty());
    }

    @Test
    void roundTripKeepsAccountsBalancesAndHistory() {
        Bank bank = new Bank();
        bank.openAccount("alice", "Alice Tesfaye").deposit(new BigDecimal("250.75"));
        bank.openAccount("bob", "Bob").deposit(new BigDecimal("10"));
        bank.transfer("alice", "bob", new BigDecimal("50.25"));
        bank.require("bob").withdraw(new BigDecimal("5"));

        BankStore store = new BankStore(dir.resolve("sub/bank.tsv"));
        store.save(bank);
        Bank loaded = store.load();

        assertEquals(2, loaded.accounts().size());
        Account alice = loaded.require("alice");
        Account bob = loaded.require("bob");
        assertEquals("Alice Tesfaye", alice.getCustomerName());
        assertEquals(new BigDecimal("200.50"), alice.getBalance());
        assertEquals(new BigDecimal("55.25"), bob.getBalance());
        assertEquals(bank.require("bob").getHistory(), bob.getHistory());
        assertEquals(bank.require("alice").getHistory(), alice.getHistory());

        // the loaded bank keeps working
        loaded.transfer("bob", "alice", new BigDecimal("55.25"));
        assertEquals(0, bob.getBalance().signum());
    }

    @Test
    void corruptFileIsReportedWithLineNumber() throws IOException {
        Path file = dir.resolve("bad.tsv");
        Files.writeString(file, BankStore.HEADER + "\nA\talice\tAlice\t0.00\nT\talice\tNOPE\t1\t1\t2024-01-01T00:00\t-\n");
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> new BankStore(file).load());
        assertTrue(e.getMessage().contains("line 3"), e.getMessage());
    }

    @Test
    void tamperedBalanceIsDetected() throws IOException {
        Path file = dir.resolve("tampered.tsv");
        Files.writeString(file, BankStore.HEADER + "\nA\talice\tAlice\t999.00\n");
        assertThrows(IllegalStateException.class, () -> new BankStore(file).load());
    }
}
