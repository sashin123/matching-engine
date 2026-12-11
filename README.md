# Matching Engine

## Overview

A limit order matching engine for a single stock, written in Java 21. Orders match on price-time priority: best price first, and at the same price, whoever got there first.

You send commands in (buy, sell, cancel) and get events back (accepted, traded, rested, cancelled, rejected). The engine does no I/O itself, so the CLI is just one way to drive it.

This is the MVP. The goal was to prove the matching is correct first. Performance work (threading, benchmarks) comes next.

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

Prices are in dollars with at most two decimal places. Commands are case-insensitive. Blank lines are skipped. `HELP` shows the command list again, and `QUIT` (or Ctrl+D) exits.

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
- The buy for 150 takes the cheapest ask first (100 @ 50.10), then 50 of the next one (@ 50.20). Each trade happens at the resting order's price.
- Cancelling order 2 removes its remaining 50. A second cancel of the same order is rejected.
- A quantity of 0 is rejected by the engine, because it's a business rule.
- A sub-cent price is rejected by the parser, because it's a format problem. The session keeps running either way.

## How it works

The data moves through one path, and each layer has one job:

```
text → parse → Command → Main → engine → book → events → print
```

1. **`CommandParser`** turns a line of text into a `Command` record (`NewOrder` or `Cancel`). It only checks format: word count, numbers, no fractions of a cent.
2. **`Main`** reads the lines, skips blanks, handles `HELP`/`QUIT`, and passes each `Command` to the engine.
3. **`MatchingEngine`** validates the order, then matches it against the other side of the book.
4. **`OrderBook`** holds the resting orders: bids on one side, asks on the other.
5. The engine returns a **list of events**, and `EventFormatter` turns each one into a line of text.

**The matching rules:**
- An incoming buy trades against the lowest ask, as long as the ask's price is at or below the buy's price. An incoming sell trades against the highest bid, as long as the bid is at or above the sell's price.
- At the same price, the order that arrived first fills first.
- **The trade price is always the resting order's price.** The resting order was a standing public offer at that price, and the incoming order accepted it. That's why the sample buy at 50.20 paid 50.10 for the first 100.
- The engine keeps matching until the incoming order is filled or nothing on the other side crosses anymore. Whatever is left over rests in the book.
- A partially filled resting order keeps its place in line. Filling it changes its quantity, not when it arrived.
- A cancel removes whatever quantity is left. Cancelling an order that isn't in the book is rejected.

## Design decisions

**Price is a `long` in cents** ($50.10 = `5010`). `double` can't represent most decimal prices exactly: `(long)(0.29 * 100)` gives 28. `BigDecimal` is exact, but it's slower, allocates on every operation, and its `equals` compares scale (`50.1` isn't equal to `50.10`). So the engine only ever sees whole cents. `BigDecimal` is used at the edges only: the CLI parses `"50.20"` into `5020` and formats `5020` back into `"50.20"`, and it throws on sub-cent prices instead of rounding.

**Arrival order is a sequence number, not a timestamp.** Two orders can arrive in the same millisecond, but they can't get the same sequence number. It increments once per accepted order.

**`Order` is a mutable class, not a record.** Only the remaining quantity changes, through `fill(qty)`. Every other field is `final`, and there are no setters. I considered an immutable record with copy-on-fill, but then every fill would create a new object and I'd have to swap the reference in two places (the price level and the index). It would also be easy to put the copy back at the end of the line by mistake, and the order would lose its place.

**The order book:**

| Structure | Type | Why |
|---|---|---|
| Bids | `TreeMap<Long, PriceLevel>`, reverse order | Highest bid first |
| Asks | `TreeMap<Long, PriceLevel>`, natural order | Lowest ask first |
| Price level | `LinkedHashMap<Long, Order>` keyed by order id | Keeps arrival order (FIFO) and removes any order in O(1) |
| Index | `HashMap<Long, Order>` | Finds an order by id in O(1) for cancels |

**Complexity** (P = number of price levels on one side):

| Operation | Cost |
|---|---|
| Add an order | O(log P) |
| Cancel | O(1), or O(log P) if its level empties |
| One fill | O(1), or O(log P) if the level empties |
| Best bid / best ask | O(log P) |

**Events out, no I/O in the engine.** Every call returns a `List<EngineEvent>`. `EngineEvent` is a sealed interface, and its five records are `OrderAccepted`, `TradeExecuted`, `OrderRested`, `OrderCancelled` and `OrderRejected`. Since it's sealed, any `switch` over it is checked by the compiler. If I add a sixth event, every place that handles events stops compiling until I handle the new one. The engine doesn't print anything, so it's easy to test, and the CLI (or a future network layer) decides what to do with the events.

**Validation, and a rejection changes nothing.** The engine rejects a quantity ≤ 0 (`INVALID_QUANTITY`), a price ≤ 0 (`INVALID_PRICE`), an id already used this session (`DUPLICATE_ID`), and a cancel of an unknown order (`UNKNOWN_ORDER`). A rejected order gets no sequence number, its id isn't recorded, and the book isn't touched. Order ids are unique for the whole session, so an id can't be reused even after its order fills or gets cancelled. The engine tracks used ids in its own set, separate from the book, because the book forgets an order once it's gone.

**The parser checks format, and the engine checks business rules.** `BUY 1 0 50.00` parses fine. The engine is what rejects the 0 quantity. That way the rules live in one place, and they apply no matter where the order comes from.

**Single-threaded by design.** The MVP engine isn't thread-safe, and that's on purpose. The plan is a single-writer queue (LMAX style): many threads can submit, but only one thread ever touches the book, so the core needs no locks.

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
- **What's covered:** crossing and non-crossing orders on both sides, sweeping several price levels, partial fills keeping their place in line, time priority at the same price, leftovers resting, cancels (including a repeated cancel), every validation rule, duplicate ids (including after a cancel), the command parser's format errors, and the exact text of every output line.
- **Coverage (JaCoCo 0.8.12):** `MatchingEngine` 100% lines, 96% branches; `CommandParser` and `EventFormatter` 100% branches. JaCoCo isn't in the pom. To measure:

  ```bash
  mvn org.jacoco:jacoco-maven-plugin:0.8.12:prepare-agent test \
      org.jacoco:jacoco-maven-plugin:0.8.12:report
  # report: target/site/jacoco/index.html
  ```

## Out of scope and roadmap

**Next:**
- **Market orders.** An order with no price that takes whatever is available. It's the first planned extension.
- **Order modification.** The usual rule is that reducing an order's quantity keeps its place in line, but increasing it or changing the price sends it to the back. Otherwise someone could rest a 1-share order early to hold the front of the line, then raise it to 10,000 shares and jump ahead of everyone who committed real size first. In this engine, "modify up" would just be a cancel plus a new order with a new sequence number.
- **Threading.** The single-writer queue described above.
- **Benchmarks.** JMH, measuring latency at p50 and p99.

**Not planned for now:** multiple stocks, stop orders, accounts and settlement, persistence, a REST API.

## Project layout

Base package: `io.github.sashin123.matching`

| Package | Contents |
|---|---|
| `domain` | `Side`, `Order` (mutable only through `fill`), `Trade` |
| `book` | `OrderBook` (bids, asks, id index) and `PriceLevel` (FIFO queue of orders at one price) |
| `engine` | `MatchingEngine` (validation and matching), `EngineEvent` (sealed event records), `RejectReason` |
| `cli` | `CommandParser` (text → `Command`), `Command` (sealed `NewOrder` / `Cancel`), `EventFormatter` (event → text), `Main` (stdin read loop) |

## Credits

Co-authored with Claude (Anthropic).

- **I wrote:** the domain, order book and matching engine, the command parser and the CLI read loop, and the first round of tests (order book, price level, engine sweep, cancel and validation).
- **Claude:** reviewed my code like a pull request, wrote the later tests (parser, remaining engine scenarios, output formatting) and measured coverage, wrote the readable output formatting and the CLI banner, and drafted this README.
