package io.github.sashin123.matching.cli;

import io.github.sashin123.matching.domain.Side;
import io.github.sashin123.matching.engine.EngineEvent;
import io.github.sashin123.matching.engine.RejectReason;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EventFormatterTest {

    // ---- format ----

    @Test
    void formatAcceptedBuyPadsSideToFourAndQuantityToSix() {
        // given
        EngineEvent event = new EngineEvent.OrderAccepted(42, Side.BUY, 5020, 300);

        // when
        String line = EventFormatter.format(event);

        // then: "BUY" + 1 pad space + 1 separator + "   300"
        assertEquals("ACCEPTED   #42 BUY     300 @ 50.20", line);
    }

    @Test
    void formatAcceptedSellUsesSameColumnWidthAsBuy() {
        // given
        EngineEvent event = new EngineEvent.OrderAccepted(42, Side.SELL, 5020, 300);

        // when
        String line = EventFormatter.format(event);

        // then: "SELL" fills the 4-wide column, so "@" lands in the same place as for BUY
        assertEquals("ACCEPTED   #42 SELL    300 @ 50.20", line);
    }

    @Test
    void formatTradeShowsBothIdsPaddedQuantityAndPrice() {
        // given
        EngineEvent event = new EngineEvent.TradeExecuted(7, 3, 5010, 100);

        // when
        String line = EventFormatter.format(event);

        // then
        assertEquals("TRADE      buy #7 / sell #3     100 @ 50.10", line);
    }

    @Test
    void formatRestedShowsRemainingQuantity() {
        // given
        EngineEvent event = new EngineEvent.OrderRested(42, 50);

        // when
        String line = EventFormatter.format(event);

        // then
        assertEquals("RESTED     #42 50 left in book", line);
    }

    @Test
    void formatCancelledShowsCancelledQuantity() {
        // given
        EngineEvent event = new EngineEvent.OrderCancelled(42, 150);

        // when
        String line = EventFormatter.format(event);

        // then
        assertEquals("CANCELLED  #42 150 removed from book", line);
    }

    @Test
    void formatRejectedShowsReasonName() {
        // given
        EngineEvent event = new EngineEvent.OrderRejected(42, RejectReason.DUPLICATE_ID);

        // when
        String line = EventFormatter.format(event);

        // then
        assertEquals("REJECTED   #42 DUPLICATE_ID", line);
    }

    // ---- formatPrice ----

    @Test
    void formatPriceShowsDollarsAndCents() {
        // given
        long cents = 5020;

        // when
        String text = EventFormatter.formatPrice(cents);

        // then
        assertEquals("50.20", text);
    }

    @Test
    void formatPriceKeepsTrailingZeroCents() {
        // given
        long cents = 5000;

        // when
        String text = EventFormatter.formatPrice(cents);

        // then
        assertEquals("50.00", text);
    }

    @Test
    void formatPricePadsSingleDigitCentsWithLeadingZero() {
        // given
        long cents = 5;

        // when
        String text = EventFormatter.formatPrice(cents);

        // then
        assertEquals("0.05", text);
    }

    @Test
    void formatPriceOfZeroIsZeroDollarsZeroCents() {
        // given
        long cents = 0;

        // when
        String text = EventFormatter.formatPrice(cents);

        // then
        assertEquals("0.00", text);
    }

    @Test
    void formatPriceOfLongMaxIsExactWithNoScientificNotation() {
        // given
        long cents = Long.MAX_VALUE;

        // when
        String text = EventFormatter.formatPrice(cents);

        // then
        assertEquals("92233720368547758.07", text);
    }
}
