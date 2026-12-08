package io.github.sashin123.matching.book;

import io.github.sashin123.matching.domain.Order;
import io.github.sashin123.matching.domain.Side;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OrderBookTest {

    private OrderBook book;

    @BeforeEach
    void setUp() {
        book = new OrderBook();
    }

    @Test
    void emptyBookHasNoBestBidOrAsk() {
        // given: an empty book (created in setUp)

        // when / then
        assertNull(book.bestBid());
        assertNull(book.bestAsk());
    }

    @Test
    void addedBuyOrderBecomesBestBid() {
        // given
        Order buy = new Order(1, Side.BUY, 5010, 100, 1);

        // when
        book.add(buy);

        // then
        assertEquals(5010L, book.bestBid());
        assertNull(book.bestAsk());
    }

    // Tests for you to write:
    // - with two bids at different prices, the higher one is the best bid
    @Test
    void higherOfTwoBidsIsBestBid() {
        //given
        Order buy = new Order(1, Side.BUY, 5010, 100, 1);
        Order buy2 = new Order(2, Side.BUY, 5020, 100, 2);

        //when
        book.add(buy);
        book.add(buy2);

        //then
        assertEquals(5020L, book.bestBid());

    }

    // - with two asks at different prices, the lower one is the best ask
    @Test
    void lowerOfTwoAsksIsBestAsk() {
        //given
        Order ask = new Order(1, Side.SELL, 5010, 100, 1);
        Order ask2 = new Order(2, Side.SELL, 5020, 100, 2);

        //when
        book.add(ask2);
        book.add(ask);

        //then
        assertEquals(5010L, book.bestAsk());

    }

    // - cancel returns the order and removes it (best bid/ask changes)
    @Test
    void cancelReturnsOrderAndRemovesIt() {
        //given
        Order buy = new Order(1, Side.BUY, 5010, 100, 1);
        book.add(buy);

        //when
        Order cancelled = book.cancel(buy.getId());

        //then
        assertSame(buy, cancelled);
        assertNull(book.bestBid());

    }

    // - cancelling the last order at a price removes that level
    @Test
    void cancellingLastOrderAtPriceRemovesLevel() {
        //given
        Order buy = new Order(1, Side.BUY, 5010, 100, 1);
        Order buy2 = new Order(2, Side.BUY, 5020, 100, 2);
        book.add(buy);
        book.add(buy2);

        //when
        Order cancelOrder = book.cancel(buy2.getId());

        //then
        assertEquals(5010L, book.bestBid());
        assertSame(buy2, cancelOrder);


    }

    // - cancelling the same id twice returns null the second time
    @Test
    void cancellingTheSameIdTwiceReturnsNull() {
        //given
        Order buy = new Order(1, Side.BUY, 5010, 100, 1);
        book.add(buy);
        book.cancel(buy.getId());

        //when
        Order cancelOrderById = book.cancel(buy.getId());

        //then
        assertNull(cancelOrderById);

    }
    // - cancelling an unknown id returns null
    @Test
    void cancelUnknownIdReturnsNull(){
        Order buy = new Order(1, Side.BUY, 5010, 100, 1);
        book.add(buy);

        assertNull(book.cancel(3));

    }
    //Removes best order with the same price by taking the lower/earlier id
    @Test
    void removeBestOrderTakesEarliestAtSamePrice(){
        //given
        Order sell = new Order(1, Side.SELL, 5010, 100, 1);
        Order sell2 = new Order(2, Side.SELL, 5010, 100, 2);
        book.add(sell);
        book.add(sell2);
        //when
        Order removed = book.removeBestOrder(Side.SELL);
        Order next = book.peekBestOrder(Side.SELL);

        //then
        assertSame(sell, removed);
        assertSame(sell2, next);



    }
}
