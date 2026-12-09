package io.github.sashin123.matching.cli;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class CommandParserTest {

    @Test
    void parsePriceIsExact (){
        assertEquals(29L, CommandParser.parsePrice("0.29"));
        assertEquals(115L, CommandParser.parsePrice("1.15"));
        assertEquals(5020L, CommandParser.parsePrice("50.20"));
        assertEquals(5020L, CommandParser.parsePrice("50.2"));
        assertEquals(5000L, CommandParser.parsePrice("50"));
    }

    @Test
    void parsePriceRejectsFractionOfACent(){
        assertThrows(ArithmeticException.class, () -> CommandParser.parsePrice("50.205"));
    }

}
