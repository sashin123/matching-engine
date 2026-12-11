package io.github.sashin123.matching.cli;

import io.github.sashin123.matching.engine.EngineEvent;

import java.math.BigDecimal;

final class EventFormatter {

    private EventFormatter() {
    }

    static String format(EngineEvent event) {
        return switch (event) {
            case EngineEvent.OrderAccepted a -> "ACCEPTED   #%d %-4s %6d @ %s".formatted(
                    a.orderId(), a.side(), a.quantity(), formatPrice(a.price()));
            case EngineEvent.TradeExecuted t -> "TRADE      buy #%d / sell #%d  %6d @ %s".formatted(
                    t.buyOrderId(), t.sellOrderId(), t.quantity(), formatPrice(t.price()));
            case EngineEvent.OrderRested r -> "RESTED     #%d %d left in book".formatted(
                    r.orderId(), r.remainingQuantity());
            case EngineEvent.OrderCancelled c -> "CANCELLED  #%d %d removed from book".formatted(
                    c.orderId(), c.cancelledQuantity());
            case EngineEvent.OrderRejected r -> "REJECTED   #%d %s".formatted(
                    r.orderId(), r.reason());
        };
    }

    static String formatPrice(long cents) {
        return BigDecimal.valueOf(cents, 2).toPlainString();
    }
}
