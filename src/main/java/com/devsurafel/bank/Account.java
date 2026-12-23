package com.devsurafel.bank;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/** A single customer account with a balance and a full transaction history. */
public class Account {

    private static final Pattern ID_PATTERN = Pattern.compile("[A-Za-z0-9_-]{3,20}");
    private static final int MAX_NAME_LENGTH = 60;

    private final String customerId;
    private final String customerName;
    private final Clock clock;
    private BigDecimal balance = BigDecimal.ZERO.setScale(2);
    private final List<Transaction> history = new ArrayList<>();

    public Account(String customerId, String customerName) {
        this(customerId, customerName, Clock.systemDefaultZone());
    }

    Account(String customerId, String customerName, Clock clock) {
        this.customerId = validateId(customerId);
        this.customerName = validateName(customerName);
        this.clock = clock;
    }

    /** Customer IDs are 3 to 20 letters, digits, '-' or '_'. */
    public static String validateId(String id) {
        if (id == null || !ID_PATTERN.matcher(id.trim()).matches()) {
            throw new IllegalArgumentException(
                    "Customer ID must be 3-20 characters: letters, digits, '-' or '_'.");
        }
        return id.trim();
    }

    /** Names must be non-blank, at most 60 characters and on a single line. */
    public static String validateName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Customer name cannot be empty.");
        }
        String trimmed = name.trim();
        if (trimmed.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException("Customer name is too long (max " + MAX_NAME_LENGTH + ").");
        }
        if (trimmed.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Customer name contains invalid characters.");
        }
        return trimmed;
    }

    public String getCustomerId() {
        return customerId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    /** Read-only view of every transaction, oldest first. */
    public List<Transaction> getHistory() {
        return Collections.unmodifiableList(history);
    }

    public Optional<Transaction> lastTransaction() {
        return history.isEmpty() ? Optional.empty() : Optional.of(history.get(history.size() - 1));
    }

    public Transaction deposit(BigDecimal amount) {
        return credit(TransactionType.DEPOSIT, Money.validate(amount), null);
    }

    public Transaction withdraw(BigDecimal amount) {
        return debit(TransactionType.WITHDRAWAL, Money.validate(amount), null);
    }

    Transaction credit(TransactionType type, BigDecimal amount, String counterparty) {
        balance = balance.add(amount);
        return record(type, amount, counterparty);
    }

    Transaction debit(TransactionType type, BigDecimal amount, String counterparty) {
        ensureFunds(amount);
        balance = balance.subtract(amount);
        return record(type, amount, counterparty);
    }

    void ensureFunds(BigDecimal amount) {
        if (balance.compareTo(amount) < 0) {
            throw new InsufficientFundsException(amount, balance);
        }
    }

    /** Re-applies a stored transaction when loading from disk. */
    void restore(Transaction tx) {
        balance = tx.balanceAfter();
        history.add(tx);
    }

    private Transaction record(TransactionType type, BigDecimal amount, String counterparty) {
        Transaction tx = new Transaction(type, amount, balance, LocalDateTime.now(clock), counterparty);
        history.add(tx);
        return tx;
    }

    @Override
    public String toString() {
        return customerName + " (" + customerId + ")";
    }
}
