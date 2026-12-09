package io.github.sashin123.matching.cli;

import java.math.BigDecimal;

class CommandParser {

    static long parsePrice(String text){
        return new BigDecimal(text).movePointRight(2).longValueExact();
    }
}
