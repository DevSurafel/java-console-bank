package com.devsurafel.bank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BankCliTest {

    @TempDir
    Path dir;

    private String run(Bank bank, BankStore store, String... lines) {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        String input = String.join("\n", lines) + "\n";
        new BankCli(bank, store, new BufferedReader(new StringReader(input)),
                new PrintStream(buf, true, StandardCharsets.UTF_8)).run();
        return buf.toString(StandardCharsets.UTF_8);
    }

    @Test
    void fullSessionWithBadInputDoesNotCrash() {
        Bank bank = new Bank();
        bank.openAccount("bob", "Bob");
        String out = run(bank, null,
                "2", "Alice", "alice",       // open account
                "2", "abc", "-5", "100",     // deposit: two bad amounts, then 100
                "3", "1000",                 // withdraw too much
                "4", "bob", "40",            // transfer
                "4", "ghost",                // unknown recipient
                "9",                         // bad menu option
                "6",                         // history
                "0", "0");

        assertTrue(out.contains("Account opened for Alice (alice)"), out);
        assertTrue(out.contains("'abc' is not a valid amount."), out);
        assertTrue(out.contains("Amount must be greater than zero."), out);
        assertTrue(out.contains("Insufficient balance"), out);
        assertTrue(out.contains("No account with customer ID 'ghost'"), out);
        assertTrue(out.contains("Incorrect option"), out);
        assertTrue(out.contains("Transfer out"), out);
        assertEquals(new BigDecimal("60.00"), bank.require("alice").getBalance());
        assertEquals(new BigDecimal("40.00"), bank.require("bob").getBalance());
    }

    @Test
    void endOfInputExitsCleanly() {
        String out = run(new Bank(), null, "2", "Alice");
        assertTrue(out.contains("Thank you for using Simple Bank."), out);
    }

    @Test
    void changesArePersistedBetweenSessions() {
        BankStore store = new BankStore(dir.resolve("bank.tsv"));
        run(store.load(), store, "2", "Alice", "alice", "2", "75.50", "0", "0");

        Bank reloaded = store.load();
        String out = run(reloaded, store, "1", "alice", "1", "0", "0");
        assertTrue(out.contains("Balance: 75.50"), out);
    }
}
