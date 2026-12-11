package io.github.sashin123.matching.cli;

import io.github.sashin123.matching.domain.Side;

import java.math.BigDecimal;

class CommandParser {

    static long parsePrice(String text){
        return new BigDecimal(text).movePointRight(2).longValueExact();
    }

    static Command parse(String line){
        String[] parts = line.trim().split("\\s+");
        String sideToUpper = parts[0].toUpperCase();

        return switch (sideToUpper){
            case "BUY", "SELL" -> {
                if(parts.length != 4){
                    throw new IllegalArgumentException("usage: " + sideToUpper +  " <id> <qty> <price>");
                }
                yield new Command.NewOrder(Long.parseLong(parts[1]), Side.valueOf(sideToUpper), Integer.parseInt(parts[2]), parsePrice(parts[3]));
            }
            case "CANCEL" -> {
                if (parts.length != 2){
                    throw new IllegalArgumentException("usage: CANCEL <id>");
                }
                yield new Command.Cancel(Long.parseLong(parts[1]));
            }
            default -> throw new IllegalArgumentException("Unknown Command: " + sideToUpper);
        };
    }
}
