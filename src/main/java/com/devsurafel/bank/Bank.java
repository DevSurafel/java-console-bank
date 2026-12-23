package com.devsurafel.bank;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** Holds all accounts and performs operations that involve more than one account. */
public class Bank {

    private final Map<String, Account> accounts = new LinkedHashMap<>();

    /**
     * Opens a new account.
     *
     * @throws IllegalArgumentException if the ID is invalid or already taken
     */
    public Account openAccount(String customerId, String customerName) {
        Account account = new Account(customerId, customerName);
        return add(account);
    }

    Account add(Account account) {
        String key = key(account.getCustomerId());
        if (accounts.containsKey(key)) {
            throw new IllegalArgumentException("Customer ID '" + account.getCustomerId() + "' is already in use.");
        }
        accounts.put(key, account);
        return account;
    }

    /** Looks an account up by customer ID (case-insensitive). */
    public Optional<Account> find(String customerId) {
        if (customerId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(accounts.get(key(customerId.trim())));
    }

    public Account require(String customerId) {
        return find(customerId).orElseThrow(
                () -> new IllegalArgumentException("No account with customer ID '" + customerId + "'."));
    }

    public Collection<Account> accounts() {
        return Collections.unmodifiableCollection(accounts.values());
    }

    /**
     * Moves money between two existing accounts. Either both sides are recorded or nothing changes.
     */
    public void transfer(String fromId, String toId, BigDecimal amount) {
        BigDecimal valid = Money.validate(amount);
        Account from = require(fromId);
        Account to = require(toId);
        if (from == to) {
            throw new IllegalArgumentException("Cannot transfer to the same account.");
        }
        from.ensureFunds(valid);
        from.debit(TransactionType.TRANSFER_OUT, valid, to.getCustomerId());
        to.credit(TransactionType.TRANSFER_IN, valid, from.getCustomerId());
    }

    /** Sum of all balances, useful as a sanity check: transfers never change it. */
    public BigDecimal totalDeposits() {
        return accounts.values().stream().map(Account::getBalance).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static String key(String id) {
        return id.toLowerCase();
    }
}
