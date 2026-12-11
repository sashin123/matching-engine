package io.github.sashin123.matching.cli;

import io.github.sashin123.matching.engine.EngineEvent;
import io.github.sashin123.matching.engine.MatchingEngine;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.List;

public final class Main {

    private static final String BANNER = """
            Matching Engine: a single-stock limit order book with price-time priority.
            Orders that cross trade at the resting order's price; the rest wait in the book.

            Commands (one per line, case-insensitive):
              BUY  <id> <qty> <price>    e.g. BUY 42 300 50.20
              SELL <id> <qty> <price>    e.g. SELL 7 100 50.10
              CANCEL <id>                e.g. CANCEL 42
              HELP                       show this message
              QUIT                       exit (or Ctrl+D)

            Prices are in dollars with at most two decimals. Ids must be unique for the session.
            """;

    private Main() {
    }

    public static void main(String[] args) throws IOException {

        MatchingEngine matchingEngine = new MatchingEngine();
        boolean interactive = System.console() != null;

        System.out.println(BANNER);

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(System.in))) {
            String line;
            while ((line = readLine(reader, interactive)) != null) {
                if (line.isBlank()) {
                    continue;
                }
                String word = line.trim().toUpperCase();
                if (word.equals("QUIT") || word.equals("EXIT")) {
                    break;
                }
                if (word.equals("HELP")) {
                    System.out.println(BANNER);
                    continue;
                }
                try {
                    Command command = CommandParser.parse(line);
                    List<EngineEvent> events = switch (command) {
                        case Command.NewOrder n ->
                                matchingEngine.submit(n.orderId(), n.side(), n.price(), n.quantity());

                        case Command.Cancel c -> matchingEngine.cancel(c.orderId());

                    };
                    for (EngineEvent e : events) {
                        System.out.println("  " + EventFormatter.format(e));
                    }
                } catch (IllegalArgumentException | ArithmeticException e) {
                    System.err.println("  error: " + line + " → " + e.getMessage());
                }
            }
        }
    }

    private static String readLine(BufferedReader reader, boolean interactive) throws IOException {
        if (interactive) {
            System.out.print("> ");
            System.out.flush();
        }
        return reader.readLine();
    }
}
