package com.devsurafel.bank;

import java.math.BigDecimal;

/** Thrown when a withdrawal or transfer is larger than the available balance. */
public class InsufficientFundsException extends RuntimeException {

    public InsufficientFundsException(BigDecimal requested, BigDecimal available) {
        super("Insufficient balance: requested " + Money.format(requested)
                + ", available " + Money.format(available) + ".");
    }
}
