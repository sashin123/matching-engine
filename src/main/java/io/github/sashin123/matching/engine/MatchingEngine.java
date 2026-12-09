package io.github.sashin123.matching.engine;

import io.github.sashin123.matching.book.OrderBook;
import io.github.sashin123.matching.domain.Order;
import io.github.sashin123.matching.domain.Side;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static io.github.sashin123.matching.domain.Side.BUY;
import static io.github.sashin123.matching.domain.Side.SELL;
import static io.github.sashin123.matching.engine.RejectReason.*;

public class MatchingEngine {
    private final OrderBook theBook = new OrderBook();
    private final Set<Long> acceptedIds = new HashSet<>();
    private long nextSequenceNumber;

    OrderBook book(){
        return theBook;
    }

    public List<EngineEvent> submit(long orderId, Side side, long price, int quantity){
        if (quantity <= 0){
            return List.of(new EngineEvent.OrderRejected(orderId, INVALID_QUANTITY));
        }
        if (price <= 0){
            return List.of(new EngineEvent.OrderRejected(orderId, INVALID_PRICE));
        }
        if (acceptedIds.contains(orderId)){
            return List.of(new EngineEvent.OrderRejected(orderId, DUPLICATE_ID));
        }
        List<EngineEvent> events = new ArrayList<>();
        Order order = new Order(orderId, side, price, quantity, nextSequenceNumber);
        nextSequenceNumber++;

        acceptedIds.add(orderId);
        events.add(new EngineEvent.OrderAccepted(orderId, side, price, quantity));

        Side opposite;
        if(side == BUY){
            opposite = SELL;
        } else {
            opposite = BUY;
        }
        while(order.getRemainingQuantity() > 0){
            Order resting = theBook.peekBestOrder(opposite);
            if (resting == null){
                break;
            }
            boolean crosses;
            if(side == BUY){
                crosses = price >= resting.getPrice();
            }else{
                crosses = price <= resting.getPrice();
            }
            if(!crosses){
                break;
            }
            int fillQty = Math.min(order.getRemainingQuantity(), resting.getRemainingQuantity());
            order.fill(fillQty);
            resting.fill(fillQty);
            long buyId;
            long sellId;
            if(side == BUY){
                buyId = orderId;
                sellId = resting.getId();
            }else {
                buyId = resting.getId();
                sellId = orderId;
            }
            events.add(new EngineEvent.TradeExecuted(buyId, sellId, resting.getPrice(), fillQty));
            
            if (resting.getRemainingQuantity() == 0){
                theBook.removeBestOrder(opposite);
            }
        }
        if(order.getRemainingQuantity() > 0){
            theBook.add(order);
            events.add(new EngineEvent.OrderRested(orderId, order.getRemainingQuantity()));
        }

        return events;
    }
    public List<EngineEvent> cancel(long orderId){
        Order result = theBook.cancel(orderId);
        if(result == null){
            return List.of(new EngineEvent.OrderRejected(orderId, UNKNOWN_ORDER));
        }
        return List.of(new EngineEvent.OrderCancelled(orderId, result.getRemainingQuantity()));


    }

}
