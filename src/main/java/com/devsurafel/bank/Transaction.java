package com.devsurafel.bank;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * An immutable record of one movement on an account.
 *
 * @param type         what happened
 * @param amount       the (always positive) amount moved
 * @param balanceAfter the account balance right after this transaction
 * @param timestamp    when it happened
 * @param counterparty the other account's customer ID for transfers, otherwise {@code null}
 */
public record Transaction(TransactionType type,
                          BigDecimal amount,
                          BigDecimal balanceAfter,
                          LocalDateTime timestamp,
                          String counterparty) {

    private static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public Transaction {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(balanceAfter, "balanceAfter");
        Objects.requireNonNull(timestamp, "timestamp");
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("Transaction amount must be positive");
        }
    }

    /** Amount with a sign: positive for credits, negative for debits. */
    public BigDecimal signedAmount() {
        return type.isCredit() ? amount : amount.negate();
    }

    /** A one-line, human-readable description used by the CLI. */
    public String describe() {
        StringBuilder sb = new StringBuilder()
                .append(DISPLAY.format(timestamp)).append("  ")
                .append(String.format("%-13s", type.label()))
                .append(String.format("%12s", Money.format(signedAmount())))
                .append("  balance ").append(Money.format(balanceAfter));
        if (counterparty != null) {
            sb.append(type == TransactionType.TRANSFER_OUT ? "  to " : "  from ").append(counterparty);
        }
        return sb.toString();
    }
}
