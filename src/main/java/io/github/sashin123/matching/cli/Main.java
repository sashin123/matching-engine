package io.github.sashin123.matching.cli;

import io.github.sashin123.matching.engine.EngineEvent;
import io.github.sashin123.matching.engine.MatchingEngine;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.List;

public final class Main {


    private Main() {
    }

    public static void main(String[] args) throws IOException {

        MatchingEngine matchingEngine = new MatchingEngine();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(System.in))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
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
                        System.out.println(e);
                    }
                } catch (IllegalArgumentException | ArithmeticException e) {
                    System.err.println("error: " + line + " → " + e.getMessage());
                }
            }


        }
    }
}
