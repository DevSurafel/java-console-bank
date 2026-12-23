package com.devsurafel.bank;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

/**
 * Entry point.
 *
 * <pre>
 * java -jar target/bank.jar                    # data stored in ./bank-data.tsv
 * java -jar target/bank.jar --data my-bank.tsv # custom data file
 * java -jar target/bank.jar --no-save          # in-memory session, nothing written
 * </pre>
 */
public final class BankApplication {

    static final String DEFAULT_DATA_FILE = "bank-data.tsv";

    private BankApplication() {
    }

    public static void main(String[] args) {
        Path dataFile = Path.of(DEFAULT_DATA_FILE);
        boolean persist = true;
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--data" -> {
                    if (i + 1 >= args.length) {
                        usage("--data needs a file path");
                        return;
                    }
                    dataFile = Path.of(args[++i]);
                }
                case "--no-save" -> persist = false;
                case "-h", "--help" -> {
                    usage(null);
                    return;
                }
                default -> {
                    usage("Unknown option: " + args[i]);
                    return;
                }
            }
        }

        BankStore store = persist ? new BankStore(dataFile) : null;
        Bank bank;
        try {
            bank = store != null ? store.load() : new Bank();
        } catch (IllegalStateException e) {
            System.err.println(e.getMessage());
            System.exit(1);
            return;
        }
        if (store != null) {
            System.out.println("Using data file: " + store.file().toAbsolutePath());
        }
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        new BankCli(bank, store, in, System.out).run();
    }

    private static void usage(String error) {
        if (error != null) {
            System.err.println(error);
        }
        System.out.println("Usage: java -jar bank.jar [--data <file>] [--no-save]");
    }
}
