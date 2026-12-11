package io.github.sashin123.matching.engine;

import io.github.sashin123.matching.domain.Order;
import io.github.sashin123.matching.domain.Side;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MatchingEngineTest {

    private MatchingEngine engine;

    @BeforeEach
    void setUp() {
        engine = new MatchingEngine();
    }

    // Design doc scenario: Buy 300 @ 50.20 against Bob 100 @ 50.10,
    // Carol 100 @ 50.20 and Dave 150 @ 50.20 produces three trades.
    @Test
    void buySweepsThreeAsks() {
        // given
        engine.submit(1, Side.SELL, 5010, 100); // Bob
        assertInvariants();
        engine.submit(2, Side.SELL, 5020, 100); // Carol
        assertInvariants();
        engine.submit(3, Side.SELL, 5020, 150); // Dave
        assertInvariants();

        // when
        List<EngineEvent> events = engine.submit(42, Side.BUY, 5020, 300);
        assertInvariants();

        // then
        List<EngineEvent> expected = List.of(
                new EngineEvent.OrderAccepted(42, Side.BUY, 5020, 300),
                new EngineEvent.TradeExecuted(42, 1, 5010, 100),  // Bob, at his price
                new EngineEvent.TradeExecuted(42, 2, 5020, 100),  // Carol, before Dave (time priority)
                new EngineEvent.TradeExecuted(42, 3, 5020, 100)   // Dave, partial: keeps 50
        );
        assertEquals(expected, events);

        Order front = engine.book().peekBestOrder(Side.SELL);
        assertEquals(3, front.getId());
        assertEquals(50, front.getRemainingQuantity());

        assertInvariants();
    }

    @Test
    void cancelRemovesOrderAndSecondCancelIsRejected() {
        //given
        engine.submit(1, Side.SELL, 5010, 100);
        assertInvariants();

        //when
        List<EngineEvent> first = engine.cancel(1);
        assertInvariants();
        List<EngineEvent> second = engine.cancel(1);
        assertInvariants();

        //then
        assertEquals(List.of(new EngineEvent.OrderCancelled(1, 100)), first);
        assertEquals(List.of(new EngineEvent.OrderRejected(1, RejectReason.UNKNOWN_ORDER)), second);
        assertNull(engine.book().bestAsk());
        assertInvariants();


    }

    @Test
    void leftOverRestsInBook() {
        //given
        engine.submit(1, Side.SELL, 5010, 100);
        assertInvariants();
        engine.submit(2, Side.SELL, 5020, 100);
        assertInvariants();

        //when
        List<EngineEvent> events = engine.submit(43, Side.BUY, 5015, 250);
        assertInvariants();

        //then
        List<EngineEvent> expected = List.of(
                new EngineEvent.OrderAccepted(43, Side.BUY, 5015, 250),
                new EngineEvent.TradeExecuted(43, 1, 5010, 100),
                new EngineEvent.OrderRested(43, 150));

        assertEquals(expected, events);
        assertEquals(5015L, engine.book().bestBid());
        assertEquals(5020L, engine.book().bestAsk());
        assertInvariants();

    }

    @Test
    void invalidQuantityRejected(){
        //given: an empty engine(created in setUp)

        //when
        List<EngineEvent> events = engine.submit(1, Side.BUY, 5010, 0);
        assertInvariants();

        assertEquals(List.of(new EngineEvent.OrderRejected(1, RejectReason.INVALID_QUANTITY)), events);
        assertNull(engine.book().bestBid());
        assertInvariants();


    }

    @Test
    void duplicateIdRejectedEvenAfterCancel(){
        //given
        engine.submit(1, Side.SELL, 5010, 100);
        assertInvariants();
        engine.cancel(1);
        assertInvariants();

        //when
        List<EngineEvent> events = engine.submit(1, Side.SELL, 5020, 50);
        assertInvariants();

        //then
        assertEquals(List.of(new EngineEvent.OrderRejected(1, RejectReason.DUPLICATE_ID)), events);
        assertNull(engine.book().bestAsk());
        assertInvariants();
    }

    @Test
    void invalidPriceRejected(){
        //given: an empty engine(created at setup)

        //when
        List<EngineEvent> events = engine.submit(1, Side.BUY, 0, 100);
        assertInvariants();

        // then
        assertEquals(List.of(new EngineEvent.OrderRejected(1, RejectReason.INVALID_PRICE)), events);
        assertNull(engine.book().bestBid());
        assertInvariants();
    }

    @Test
    void rejectedIdCanBeReused(){
        //given
        engine.submit(1, Side.BUY, 5010, 0);
        assertInvariants();

        //when
        List<EngineEvent> events = engine.submit(1, Side.BUY, 5010, 100);
        assertInvariants();

        //then
        assertEquals(List.of(
                new EngineEvent.OrderAccepted(1, Side.BUY, 5010, 100),
                new EngineEvent.OrderRested(1, 100)
                ), events);

        assertEquals(5010L, engine.book().bestBid());
        assertInvariants();
    }


    @Test
    void orderThatDoesNotCrossRests() {
        // given
        engine.submit(1, Side.SELL, 5030, 100);
        assertInvariants();

        // when
        List<EngineEvent> events = engine.submit(2, Side.BUY, 5020, 100);
        assertInvariants();

        // then
        assertEquals(List.of(
                new EngineEvent.OrderAccepted(2, Side.BUY, 5020, 100),
                new EngineEvent.OrderRested(2, 100)
        ), events);
        assertEquals(5020L, engine.book().bestBid());
        assertEquals(5030L, engine.book().bestAsk());
    }

    @Test
    void partiallyFilledRestingOrderKeepsItsPlaceInLine() {
        // given: A (id 1) then B (id 2), both 100 @ 50.20
        engine.submit(1, Side.SELL, 5020, 100);
        assertInvariants();
        engine.submit(2, Side.SELL, 5020, 100);
        assertInvariants();

        // when
        List<EngineEvent> firstBuy = engine.submit(10, Side.BUY, 5020, 30);
        assertInvariants();
        List<EngineEvent> secondBuy = engine.submit(11, Side.BUY, 5020, 50);
        assertInvariants();

        // then: both buys trade against A, not B
        assertEquals(List.of(
                new EngineEvent.OrderAccepted(10, Side.BUY, 5020, 30),
                new EngineEvent.TradeExecuted(10, 1, 5020, 30)
        ), firstBuy);
        assertEquals(List.of(
                new EngineEvent.OrderAccepted(11, Side.BUY, 5020, 50),
                new EngineEvent.TradeExecuted(11, 1, 5020, 50)
        ), secondBuy);
        Order front = engine.book().peekBestOrder(Side.SELL);
        assertEquals(1, front.getId());
        assertEquals(20, front.getRemainingQuantity());
    }

    @Test
    void incomingSellTradesAgainstRestingBid() {
        // given
        engine.submit(1, Side.BUY, 5020, 100);
        assertInvariants();

        // when: the sell crosses the bid and is larger than it
        List<EngineEvent> events = engine.submit(2, Side.SELL, 5010, 150);
        assertInvariants();

        // then: trade at the bid's price, bid fully filled, sell's leftover rests
        assertEquals(List.of(
                new EngineEvent.OrderAccepted(2, Side.SELL, 5010, 150),
                new EngineEvent.TradeExecuted(1, 2, 5020, 100),
                new EngineEvent.OrderRested(2, 50)
        ), events);
        assertNull(engine.book().bestBid());
        assertEquals(5010L, engine.book().bestAsk());
    }

    private void assertInvariants() {
        Long bid = engine.book().bestBid();
        Long ask = engine.book().bestAsk();

        if (bid != null && ask != null) {
            assertTrue(bid < ask, "book is crossed: bid " + bid + " >= ask " + ask);

        }
        engine.book().checkInvariants();
    }


}
