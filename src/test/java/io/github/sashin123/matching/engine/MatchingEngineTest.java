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
        engine.submit(2, Side.SELL, 5020, 100); // Carol
        engine.submit(3, Side.SELL, 5020, 150); // Dave

        // when
        List<EngineEvent> events = engine.submit(42, Side.BUY, 5020, 300);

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
    void cancelRemovesOrderAndSecondCancelIsRejected(){
        //given
        engine.submit(1, Side.SELL, 5010, 100);

        //when
        List<EngineEvent> first = engine.cancel(1);
        List<EngineEvent> second = engine.cancel(1);

        //then
        assertEquals(List.of(new EngineEvent.OrderCancelled(1, 100)), first);
        assertEquals(List.of(new EngineEvent.OrderRejected(1, RejectReason.UNKNOWN_ORDER)), second);
        assertNull(engine.book().bestAsk());
        assertInvariants();


    }


    private void assertInvariants(){
        Long bid = engine.book().bestBid();
        Long ask = engine.book().bestAsk();

        if(bid != null && ask !=null){
            assertTrue(bid < ask, "book is crossed: bid " + bid + " >= ask " + ask);

        }
        engine.book().checkInvariants();
    }


}
