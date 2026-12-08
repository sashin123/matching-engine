package io.github.sashin123.matching.engine;

import io.github.sashin123.matching.domain.Side;

public sealed interface EngineEvent {

    record OrderAccepted(long orderId, Side side, long price, int quantity) implements EngineEvent{

    }
    record TradeExecuted(long buyOrderId, long sellOrderId, long price, int quantity) implements EngineEvent{

    }
    record OrderRested(long orderId, int remainingQuantity) implements EngineEvent{

    }

    record OrderCancelled(long orderId, int cancelledQuantity) implements EngineEvent{

    }
    record OrderRejected(long orderId, RejectReason reason) implements EngineEvent{

    }
}


