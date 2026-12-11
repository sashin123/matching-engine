package io.github.sashin123.matching.cli;

import io.github.sashin123.matching.domain.Side;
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

    @Test
    void parseBuyReturnsNewOrder() {
        // given
        String line = "BUY 42 300 50.20";
        // when
        Command command = CommandParser.parse(line);
        // then
        assertEquals(new Command.NewOrder(42, Side.BUY, 300, 5020), command);
    }

    @Test
    void parseSellReturnsNewOrder() {
        // given
        String line = "SELL 7 150 49.95";
        // when
        Command command = CommandParser.parse(line);
        // then
        assertEquals(new Command.NewOrder(7, Side.SELL, 150, 4995), command);
    }

    @Test
    void parseLowercaseCancelReturnsCancel() {
        // given
        String line = "cancel 42";
        // when
        Command command = CommandParser.parse(line);
        // then
        assertEquals(new Command.Cancel(42), command);
    }

    @Test
    void parseMixedCaseBuyReturnsNewOrder() {
        // given
        String line = "bUy 1 10 1.00";
        // when
        Command command = CommandParser.parse(line);
        // then
        assertEquals(new Command.NewOrder(1, Side.BUY, 10, 100), command);
    }

    @Test
    void parseIgnoresLeadingTrailingAndRepeatedWhitespace() {
        // given
        String line = "   SELL\t 5   20  10.50  \n";
        // when
        Command command = CommandParser.parse(line);
        // then
        assertEquals(new Command.NewOrder(5, Side.SELL, 20, 1050), command);
    }

    @Test
    void parseLeavesZeroQuantityToTheEngine() {
        // given: qty <= 0 is a business rule, not a format error
        String line = "BUY 1 0 50.00";
        // when
        Command command = CommandParser.parse(line);
        // then
        assertEquals(new Command.NewOrder(1, Side.BUY, 0, 5000), command);
    }

    @Test
    void parseLeavesNegativePriceToTheEngine() {
        // given: price <= 0 is a business rule, not a format error
        String line = "BUY 1 5 -1.00";
        // when
        Command command = CommandParser.parse(line);
        // then
        assertEquals(new Command.NewOrder(1, Side.BUY, 5, -100), command);
    }

    @Test
    void parseBuyWithTooFewWordsThrows() {
        assertThrows(IllegalArgumentException.class, () -> CommandParser.parse("BUY 42 300"));
    }

    @Test
    void parseBuyWithTooManyWordsThrows() {
        assertThrows(IllegalArgumentException.class, () -> CommandParser.parse("BUY 42 300 50.20 extra"));
    }

    @Test
    void parseCancelWithoutIdThrows() {
        assertThrows(IllegalArgumentException.class, () -> CommandParser.parse("CANCEL"));
    }

    @Test
    void parseCancelWithTooManyWordsThrows() {
        assertThrows(IllegalArgumentException.class, () -> CommandParser.parse("CANCEL 42 43"));
    }

    @Test
    void parseUnknownVerbThrows() {
        assertThrows(IllegalArgumentException.class, () -> CommandParser.parse("MODIFY 42 300 50.20"));
    }

    @Test
    void parseNonNumericIdThrows() {
        assertThrows(NumberFormatException.class, () -> CommandParser.parse("BUY abc 300 50.20"));
    }

    @Test
    void parseNonNumericQuantityThrows() {
        assertThrows(NumberFormatException.class, () -> CommandParser.parse("SELL 42 lots 50.20"));
    }

    @Test
    void parseNonNumericCancelIdThrows() {
        assertThrows(NumberFormatException.class, () -> CommandParser.parse("CANCEL x"));
    }

    @Test
    void parseNonNumericPriceThrows() {
        assertThrows(NumberFormatException.class, () -> CommandParser.parse("BUY 42 300 fifty"));
    }

    @Test
    void parseSubCentPriceThrows() {
        assertThrows(ArithmeticException.class, () -> CommandParser.parse("BUY 42 300 50.205"));
    }

    @Test
    void parseEmptyLineThrows() {
        // documents current behaviour: "" -> parts [""] -> default branch
        assertThrows(IllegalArgumentException.class, () -> CommandParser.parse(""));
    }
}
