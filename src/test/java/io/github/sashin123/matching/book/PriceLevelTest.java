package io.github.sashin123.matching.book;

import io.github.sashin123.matching.domain.Order;
import io.github.sashin123.matching.domain.Side;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;

class PriceLevelTest {

    private PriceLevel level;

    @BeforeEach
    void setUp() {
        level = new PriceLevel();
    }

    @Test
    void peekFirstReturnsEarliestOrder() {
        // given: two orders at the same price. The earlier one has the LARGER id (7 vs 3),
        // so sorting by id would put them in the wrong order. Only arrival order passes.
        Order first = new Order(7, Side.SELL, 5020, 100, 1);
        Order second = new Order(3, Side.SELL, 5020, 150, 2);
        level.add(first);
        level.add(second);

        // when
        Order front = level.peekFirst();

        // then: the earlier order is at the front, and peek did not remove it
        assertSame(first, front);
        assertSame(first, level.peekFirst());
    }

    @Test
    void removeFirstReturnsEarliestAndNextMovesUp() {
        // given
        Order first = new Order(7, Side.SELL, 5020, 100, 1);
        Order second = new Order(3, Side.SELL, 5020, 150, 2);
        level.add(first);
        level.add(second);

        // when
        Order removed = level.removeFirst();

        // then: the earliest order came out, and the second is now at the front
        assertSame(first, removed);
        assertSame(second, level.peekFirst());
    }

    @Test
    void peekFirstOnEmptyLevelThrows() {
        // given: an empty level (created in setUp)

        // when / then
        assertThrows(NoSuchElementException.class, () -> level.peekFirst());
    }
}
