package com.devsurafel.bank;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Interactive, menu-driven console front end. Input and output are injected so the whole
 * flow can be driven from tests.
 */
public class BankCli {

    private static final String LINE = "-".repeat(40);

    private final Bank bank;
    private final BankStore store;
    private final BufferedReader in;
    private final PrintStream out;

    /** @param store where to persist after every change, or {@code null} for an in-memory session */
    public BankCli(Bank bank, BankStore store, BufferedReader in, PrintStream out) {
        this.bank = bank;
        this.store = store;
        this.in = in;
        this.out = out;
    }

    /** Runs until the user chooses Exit or input ends. */
    public void run() {
        out.println("Welcome to Simple Bank");
        while (true) {
            out.println(LINE);
            out.println("1) Log in with customer ID");
            out.println("2) Open a new account");
            out.println("0) Exit");
            out.println(LINE);
            Optional<String> choice = prompt("Choose an option: ");
            if (choice.isEmpty() || choice.get().equals("0")) {
                out.println("Thank you for using Simple Bank.");
                return;
            }
            switch (choice.get()) {
                case "1" -> login().ifPresent(this::accountMenu);
                case "2" -> openAccount().ifPresent(this::accountMenu);
                default -> out.println("Incorrect option, please choose 0, 1 or 2.");
            }
        }
    }

    private Optional<Account> login() {
        Optional<String> id = prompt("Customer ID: ");
        if (id.isEmpty()) {
            return Optional.empty();
        }
        Optional<Account> account = bank.find(id.get());
        if (account.isEmpty()) {
            out.println("No account found with that customer ID.");
        }
        return account;
    }

    private Optional<Account> openAccount() {
        Optional<String> name = prompt("Your name: ");
        if (name.isEmpty()) {
            return Optional.empty();
        }
        Optional<String> id = prompt("Choose a customer ID (3-20 letters/digits): ");
        if (id.isEmpty()) {
            return Optional.empty();
        }
        try {
            Account account = bank.openAccount(id.get(), name.get());
            save();
            out.println("Account opened for " + account + ".");
            return Optional.of(account);
        } catch (IllegalArgumentException e) {
            out.println(e.getMessage());
            return Optional.empty();
        }
    }

    private void accountMenu(Account account) {
        out.println();
        out.println("Welcome " + account.getCustomerName());
        out.println("Your ID: " + account.getCustomerId());
        while (true) {
            out.println(LINE);
            out.println("1) Check balance");
            out.println("2) Deposit");
            out.println("3) Withdraw");
            out.println("4) Transfer funds");
            out.println("5) Last transaction");
            out.println("6) Transaction history");
            out.println("7) Account details");
            out.println("0) Log out");
            out.println(LINE);
            Optional<String> choice = prompt("Choose an option: ");
            if (choice.isEmpty() || choice.get().equals("0")) {
                out.println("Logged out.");
                return;
            }
            try {
                switch (choice.get()) {
                    case "1" -> out.println("Balance: " + Money.format(account.getBalance()));
                    case "2" -> readAmount("Amount to deposit: ").ifPresent(a -> {
                        account.deposit(a);
                        save();
                        out.println(Money.format(a) + " deposited. New balance: " + Money.format(account.getBalance()));
                    });
                    case "3" -> readAmount("Amount to withdraw: ").ifPresent(a -> {
                        account.withdraw(a);
                        save();
                        out.println(Money.format(a) + " withdrawn. New balance: " + Money.format(account.getBalance()));
                    });
                    case "4" -> transfer(account);
                    case "5" -> out.println(account.lastTransaction()
                            .map(t -> "Last transaction: " + t.describe())
                            .orElse("No transactions yet."));
                    case "6" -> printHistory(account);
                    case "7" -> {
                        out.println("Customer name: " + account.getCustomerName());
                        out.println("Customer ID:   " + account.getCustomerId());
                        out.println("Balance:       " + Money.format(account.getBalance()));
                        out.println("Transactions:  " + account.getHistory().size());
                    }
                    default -> out.println("Incorrect option, please choose 0-7.");
                }
            } catch (IllegalArgumentException | InsufficientFundsException e) {
                out.println(e.getMessage());
            }
        }
    }

    private void transfer(Account from) {
        Optional<String> toId = prompt("Recipient customer ID: ");
        if (toId.isEmpty()) {
            return;
        }
        Account to = bank.require(toId.get());
        readAmount("Amount to transfer: ").ifPresent(a -> {
            bank.transfer(from.getCustomerId(), to.getCustomerId(), a);
            save();
            out.println(Money.format(a) + " transferred to " + to + ". New balance: "
                    + Money.format(from.getBalance()));
        });
    }

    private void printHistory(Account account) {
        List<Transaction> history = account.getHistory();
        if (history.isEmpty()) {
            out.println("No transactions yet.");
            return;
        }
        out.println("Transaction history for " + account + ":");
        history.forEach(t -> out.println("  " + t.describe()));
    }

    /** Re-prompts until a valid amount is entered; empty if input ends. */
    private Optional<BigDecimal> readAmount(String label) {
        while (true) {
            Optional<String> text = prompt(label);
            if (text.isEmpty()) {
                return Optional.empty();
            }
            try {
                return Optional.of(Money.parse(text.get()));
            } catch (IllegalArgumentException e) {
                out.println(e.getMessage());
            }
        }
    }

    /** Prints a label and reads one trimmed line; empty when input is exhausted. */
    private Optional<String> prompt(String label) {
        out.print(label);
        out.flush();
        try {
            String line = in.readLine();
            if (line == null) {
                out.println();
                return Optional.empty();
            }
            return Optional.of(line.trim());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void save() {
        if (store != null) {
            store.save(bank);
        }
    }
}
