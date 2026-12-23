package com.devsurafel.bank;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Saves and loads a {@link Bank} to a plain, tab-separated text file.
 *
 * <pre>
 * # simple-bank v1
 * A	&lt;customerId&gt;	&lt;name&gt;	&lt;balance&gt;
 * T	&lt;customerId&gt;	&lt;type&gt;	&lt;amount&gt;	&lt;balanceAfter&gt;	&lt;timestamp&gt;	&lt;counterparty or -&gt;
 * </pre>
 *
 * Writes go to a temporary file that is then moved over the target, so a crash mid-save
 * never leaves a half-written data file behind.
 */
public final class BankStore {

    static final String HEADER = "# simple-bank v1";

    private final Path file;

    public BankStore(Path file) {
        this.file = file;
    }

    public Path file() {
        return file;
    }

    /** Loads the bank, or returns an empty one if the file does not exist yet. */
    public Bank load() {
        Bank bank = new Bank();
        if (!Files.exists(file)) {
            return bank;
        }
        List<String> lines;
        try {
            lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + file, e);
        }
        List<Account> loaded = new ArrayList<>();
        List<BigDecimal> expectedBalances = new ArrayList<>();
        int lineNo = 0;
        for (String line : lines) {
            lineNo++;
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] f = line.split("\t", -1);
            try {
                switch (f[0]) {
                    case "A" -> {
                        expectFields(f, 4);
                        Account account = bank.add(new Account(f[1], f[2]));
                        loaded.add(account);
                        expectedBalances.add(new BigDecimal(f[3]));
                    }
                    case "T" -> {
                        expectFields(f, 7);
                        Account account = bank.require(f[1]);
                        account.restore(new Transaction(
                                TransactionType.valueOf(f[2]),
                                new BigDecimal(f[3]),
                                new BigDecimal(f[4]),
                                LocalDateTime.parse(f[5]),
                                "-".equals(f[6]) ? null : f[6]));
                    }
                    default -> throw new IllegalArgumentException("unknown record type '" + f[0] + "'");
                }
            } catch (RuntimeException e) {
                throw new IllegalStateException("Corrupt data file " + file + " at line " + lineNo + ": "
                        + e.getMessage(), e);
            }
        }
        for (int i = 0; i < loaded.size(); i++) {
            Account a = loaded.get(i);
            if (a.getBalance().compareTo(expectedBalances.get(i)) != 0) {
                throw new IllegalStateException("Corrupt data file " + file + ": balance of "
                        + a.getCustomerId() + " does not match its transaction history.");
            }
        }
        return bank;
    }

    public void save(Bank bank) {
        StringBuilder sb = new StringBuilder(HEADER).append('\n');
        for (Account a : bank.accounts()) {
            sb.append(String.join("\t", "A", a.getCustomerId(), a.getCustomerName(),
                    a.getBalance().toPlainString())).append('\n');
        }
        for (Account a : bank.accounts()) {
            for (Transaction t : a.getHistory()) {
                sb.append(String.join("\t", "T", a.getCustomerId(), t.type().name(),
                        t.amount().toPlainString(), t.balanceAfter().toPlainString(),
                        t.timestamp().toString(), t.counterparty() == null ? "-" : t.counterparty()))
                        .append('\n');
            }
        }
        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Path tmp = Files.createTempFile(parent, ".bank", ".tmp");
            Files.writeString(tmp, sb.toString(), StandardCharsets.UTF_8);
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not save " + file, e);
        }
    }

    private static void expectFields(String[] f, int n) {
        if (f.length != n) {
            throw new IllegalArgumentException("expected " + n + " fields but found " + f.length);
        }
    }
}
