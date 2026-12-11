# Matching Engine

## Overview

This is a single stock, order matching CLI tool built with pure Java.
It takes an input as such, a side (buy or sell), id, qty, and price.


## Quick start

Requires Java 21 and Maven.

```bash
mvn test                                                  # build and run all tests
mvn -q package -DskipTests                                # compile
java -cp target/classes io.github.sashin123.matching.cli.Main
```

The engine reads one command per line from standard input:

```
BUY <id> <qty> <price>     e.g.  BUY 42 300 50.20
SELL <id> <qty> <price>
CANCEL <id>
```

Prices are in dollars with at most two decimal places. Commands are case-insensitive. Blank lines are skipped. `HELP` shows the command list again; `QUIT` (or Ctrl+D) exits.

### Sample session

Input:

```
SELL 1 100 50.10
SELL 2 100 50.20
BUY 3 150 50.20
CANCEL 2
CANCEL 2
BUY 4 0 50.00
BUY 5 10 50.205
```

Output (after the startup banner):

```
  ACCEPTED   #1 SELL    100 @ 50.10
  RESTED     #1 100 left in book
  ACCEPTED   #2 SELL    100 @ 50.20
  RESTED     #2 100 left in book
  ACCEPTED   #3 BUY     150 @ 50.20
  TRADE      buy #3 / sell #1     100 @ 50.10
  TRADE      buy #3 / sell #2      50 @ 50.20
  CANCELLED  #2 50 removed from book
  REJECTED   #2 UNKNOWN_ORDER
  REJECTED   #4 INVALID_QUANTITY
  error: BUY 5 10 50.205 → Rounding necessary
```

What happened:
- The buy for 150 takes the cheapest ask first (100 @ 50.10), then 50 of the next one (@ 50.20). Each trade is at the resting order's price.
- Cancelling order 2 removes its remaining 50. A second cancel of the same order is rejected.
- A quantity of 0 is rejected by the engine (a business rule).
- A sub-cent price is rejected by the parser (a format rule), and the session keeps running.

## How it works

<!-- TODO (Sashin):
     - The data flow: text → parse → Command → Main → engine → book → events → print
     - Matching rules in plain words: best price first; earliest first at the same price;
       the trade happens at the resting order's price, and why
     - What happens to leftover quantity, and what a cancel does -->

## Design decisions

<!-- TODO (Sashin): one or two sentences of "why" for each.
     - Price as long cents (not double, not BigDecimal; BigDecimal only at the CLI edge)
     - Arrival order: sequence number, not timestamp
     - Mutable Order with fill() vs immutable record + copy-on-fill
     - Book structures: TreeMap (bids reversed), LinkedHashMap per level, HashMap index
     - Complexity table: add, cancel, fill, best bid/ask
     - Events returned, no I/O in the engine; sealed interfaces
     - Validation: a rejection changes no state; ids unique for the whole session
     - Single-threaded by design; single-writer queue next -->

## Testing

```bash
mvn test
```

- **Style:** given / when / then, plain JUnit 5, no mocks. Each test builds a fresh engine and asserts the full list of events it returns.
- **Invariants are checked after every operation**, not only at the end of a test:
  1. Best bid < best ask (the book is never crossed).
  2. No empty price levels.
  3. Every resting order has remaining quantity > 0.
  4. The order index holds exactly the resting orders.
- **What's covered:** crossing and non-crossing orders on both sides, sweeping several price levels, partial fills keeping their place in line, time priority at the same price, leftovers resting, cancels (including a repeated cancel), every validation rule, duplicate ids (including after a cancel), and the command parser's format errors.
- **Coverage (JaCoCo 0.8.12):** `MatchingEngine` 100% lines, 96% branches; `CommandParser` 100% branches. JaCoCo isn't in the pom; to measure:

  ```bash
  mvn org.jacoco:jacoco-maven-plugin:0.8.12:prepare-agent test \
      org.jacoco:jacoco-maven-plugin:0.8.12:report
  # report: target/site/jacoco/index.html
  ```

## Out of scope and roadmap

<!-- TODO (Sashin):
     - Next: market orders
     - Order modification and its priority rule (reduce keeps place; increase or price change goes to the back)
     - Single-writer threading layer (LMAX style), JMH benchmarks (p50/p99)
     - Not planned for now: multiple stocks, stop orders, accounts, persistence, REST -->

## Project layout

Base package: `io.github.sashin123.matching`

| Package | Contents |
|---|---|
| `domain` | `Side`, `Order` (mutable only through `fill`), `Trade` |
| `book` | `OrderBook` (bids, asks, id index) and `PriceLevel` (FIFO queue of orders at one price) |
| `engine` | `MatchingEngine` (validation and matching), `EngineEvent` (sealed event records), `RejectReason` |
| `cli` | `CommandParser` (text → `Command`), `Command` (sealed `NewOrder` / `Cancel`), `Main` (stdin read loop) |
