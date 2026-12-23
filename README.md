# Simple Bank Application

A clean, tested console banking app in Java: open accounts, deposit, withdraw, transfer between customers, review a timestamped transaction history, and keep everything saved between runs.

[![CI](https://github.com/DevSurafel/simple-bank-application/actions/workflows/ci.yml/badge.svg)](https://github.com/DevSurafel/simple-bank-application/actions/workflows/ci.yml)
![Java](https://img.shields.io/badge/Java-17%2B-ED8B00?logo=openjdk&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-3.9-C71A36?logo=apachemaven&logoColor=white)
![JUnit 5](https://img.shields.io/badge/tests-JUnit%205-25A162?logo=junit5&logoColor=white)
![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)

## Overview

This project started in 2023 as a single-file student exercise (`BankApplication.java`) with one in-memory account and a numbered menu. Version 2 turns it into a small, properly structured Maven project with a real domain model, input validation, file persistence and a JUnit 5 test suite that runs in CI.

## Features

- **Multiple accounts** identified by a customer ID (case-insensitive, 3 to 20 letters, digits, `-` or `_`)
- **Deposit, withdraw and transfer** with exact decimal math (`BigDecimal`, 2 decimal places)
- **Transfers between existing accounts** that are all-or-nothing: both sides are recorded or nothing changes
- **Transaction history** with timestamp, type, signed amount, running balance and counterparty
- **Input validation**: non-numeric, negative, zero, over-precise (`1.234`) or oversized amounts are rejected with a clear message and the prompt repeats instead of crashing
- **Persistence** to a plain tab-separated data file, written atomically (temp file + move) and checked for consistency on load
- **CLI options**: `--data <file>`, `--no-save`, `--help`
- **38 JUnit 5 tests** covering the domain, parsing, persistence and full CLI sessions, run on Java 17 and 21 by GitHub Actions

## How it works

```mermaid
flowchart LR
    User((User)) -->|stdin| CLI[BankCli]
    CLI --> Bank
    Bank -->|1..n| Account
    Account -->|history| Transaction
    CLI -->|after every change| Store[BankStore]
    Store <-->|bank-data.tsv| File[(Data file)]
    Main[BankApplication<br/>parses flags] --> Store
    Main --> CLI
```

| Class | Responsibility |
|-------|----------------|
| `BankApplication` | Entry point, parses command-line flags, loads the data file and starts the CLI |
| `BankCli` | Menu-driven console UI. Input/output are injected, so tests can drive whole sessions |
| `Bank` | Holds accounts, opens new ones, performs atomic transfers |
| `Account` | Balance, validation of ID/name, deposit/withdraw, transaction history |
| `Transaction` / `TransactionType` | Immutable record of one movement (deposit, withdrawal, transfer in/out) |
| `Money` | Parses and validates user-entered amounts, formats output |
| `BankStore` | Saves/loads the bank to a tab-separated file and detects corrupted or edited files |
| `InsufficientFundsException` | Raised when a withdrawal or transfer exceeds the balance |

### Data file format

```text
# simple-bank v1
A	surafel	Surafel	379.50
T	surafel	DEPOSIT	500.00	500.00	2026-12-23T09:54:17.839	-
T	surafel	WITHDRAWAL	120.50	379.50	2026-12-23T09:54:17.871	-
```

`A` lines are accounts (ID, name, balance). `T` lines are transactions (account, type, amount, balance after, timestamp, counterparty). On load, every account's stored balance must match the balance produced by its history, otherwise the app refuses to start rather than silently using bad data.

## Tech stack

- Java 17+ (records, switch expressions)
- Maven 3.9
- JUnit 5 (Jupiter, parameterized tests)
- GitHub Actions (Java 17 and 21 matrix)

No runtime dependencies.

## Getting started

Requirements: JDK 17 or newer and Maven.

```bash
git clone https://github.com/DevSurafel/simple-bank-application.git
cd simple-bank-application
mvn package            # compiles, runs all tests, builds target/bank.jar
java -jar target/bank.jar
```

No environment variables or configuration are needed.

### Command-line options

```text
java -jar target/bank.jar                       # data saved in ./bank-data.tsv
java -jar target/bank.jar --data ~/my-bank.tsv  # use a different data file
java -jar target/bank.jar --no-save             # in-memory session, nothing written
java -jar target/bank.jar --help
```

## Usage example

```text
Welcome to Simple Bank
----------------------------------------
1) Log in with customer ID
2) Open a new account
0) Exit
----------------------------------------
Choose an option: 2
Your name: Surafel
Choose a customer ID (3-20 letters/digits): surafel
Account opened for Surafel (surafel).

Welcome Surafel
Your ID: surafel
----------------------------------------
1) Check balance
2) Deposit
3) Withdraw
4) Transfer funds
5) Last transaction
6) Transaction history
7) Account details
0) Log out
----------------------------------------
Choose an option: 2
Amount to deposit: abc
'abc' is not a valid amount.
Amount to deposit: 500
500.00 deposited. New balance: 500.00
...
Choose an option: 6
Transaction history for Surafel (surafel):
  2026-12-23 09:54:17  Deposit            500.00  balance 500.00
  2026-12-23 09:54:17  Withdrawal        -120.50  balance 379.50
```

## Project structure

```text
simple-bank-application/
├── pom.xml
├── .github/workflows/ci.yml
└── src
    ├── main/java/com/devsurafel/bank
    │   ├── Account.java
    │   ├── Bank.java
    │   ├── BankApplication.java
    │   ├── BankCli.java
    │   ├── BankStore.java
    │   ├── InsufficientFundsException.java
    │   ├── Money.java
    │   ├── Transaction.java
    │   └── TransactionType.java
    └── test/java/com/devsurafel/bank
        ├── AccountTest.java
        ├── BankCliTest.java
        ├── BankStoreTest.java
        ├── BankTest.java
        └── MoneyTest.java
```

## Tests

```bash
mvn test
```

The suite checks, among other things, that:

- negative withdrawals can no longer increase a balance (a bug in the original version)
- `0.10` deposited ten times is exactly `1.00`
- failed transfers (insufficient funds, unknown or same account) leave both accounts untouched
- saving and reloading keeps balances and full history identical, and a hand-edited balance is detected
- a scripted CLI session with bad input (letters, negative amounts, unknown menu options) completes without crashing

## What's new in version 2

Compared with the original 2023 single-file version:

- Split into focused classes in a Maven project with a runnable jar
- `BigDecimal` money instead of `double`
- Fixed: a negative deposit or withdrawal amount was accepted and changed the balance
- Fixed: typing a non-number at any prompt crashed the app (`InputMismatchException`)
- Fixed: "transfer" created a throwaway recipient object, so the money disappeared; transfers now go to real, existing accounts
- Fixed: a transfer was reported as "Withdrawn" in the previous-transaction view
- Multiple accounts with login by customer ID
- Full transaction history instead of only the last transaction
- File persistence with integrity check
- JUnit 5 tests and GitHub Actions CI

## Roadmap

- PIN-protected login with hashed PINs
- Export an account statement to CSV
- Monthly interest for savings accounts

## Acknowledgements

The original 2023 version followed the classic "console bank account" exercise that is widely used in Java courses and video tutorials (a `BankAccount` class with deposit, withdraw, previous transaction and a `do/while` + `switch` menu). No single source for the original file could be identified. Version 2 is a rewrite of that exercise.

## License

[MIT](LICENSE) © Surafel Diriba

## Author

**Surafel Diriba**

- GitHub: [@DevSurafel](https://github.com/DevSurafel)
- Website: [devsurafel.github.io](https://devsurafel.github.io)
