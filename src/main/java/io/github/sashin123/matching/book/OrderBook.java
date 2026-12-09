package io.github.sashin123.matching.book;

import io.github.sashin123.matching.domain.Order;
import io.github.sashin123.matching.domain.Side;

import java.util.Comparator;
import java.util.HashMap;
import java.util.TreeMap;

public class OrderBook {
    private final TreeMap<Long, PriceLevel> bids = new TreeMap<>(Comparator.reverseOrder());
    private final TreeMap<Long, PriceLevel> asks = new TreeMap<>();
    private final HashMap<Long, Order> index = new HashMap<>();

    public void add(Order order) {
        TreeMap<Long, PriceLevel> side;
        if (order.getSide() == Side.BUY) {
            side = bids;
        } else {
            side = asks;
        }
        PriceLevel level = side.computeIfAbsent(order.getPrice(), k -> new PriceLevel());
        level.add(order);
        index.put(order.getId(), order);
    }

    public Order cancel(long orderId) {
        Order order = index.get(orderId);
        if (order == null) {
            return null;
        }
        TreeMap<Long, PriceLevel> side;
        if (order.getSide() == Side.BUY) {
            side = bids;
        } else {
            side = asks;
        }
        PriceLevel level = side.get(order.getPrice());
        level.removeById(orderId);

        if (level.isEmpty()) {
            side.remove(order.getPrice());
        }
        index.remove(orderId);
        return order;

    }

    public Long bestBid() {
        if (bids.isEmpty()) {
            return null;
        } else {
            return bids.firstKey();
        }
    }

    public Long bestAsk() {
        if (asks.isEmpty()) {
            return null;
        } else {
            return asks.firstKey();
        }
    }

    public Order peekBestOrder(Side side) {

        TreeMap<Long, PriceLevel> tree;
        if (side == Side.BUY) {
            tree = bids;
        } else {
            tree = asks;
        }

        if (tree.isEmpty()) {
            return null;
        }

        return tree.firstEntry().getValue().peekFirst();


    }

    public Order removeBestOrder(Side side) {

        Order bestOrder = peekBestOrder(side);
        if (bestOrder == null) {
            return null;
        } else {
            return cancel(bestOrder.getId());
        }
    }

    public void checkInvariants() {
        int restingCount = checkSide(bids, "bids") + checkSide(asks, "asks");

        if(restingCount != index.size()){
            throw new IllegalStateException("index has " + index.size() + " entries but " + restingCount + " orders rest in levels");
        }
    }

    private int checkSide(TreeMap<Long, PriceLevel> tree, String sideName){
        int count = 0;
        for(PriceLevel level : tree.values()){
            if (level.isEmpty()){
                throw new IllegalStateException("empty price level on " +
                        sideName + ".");
            }
            for (Order order : level.orders()){
                if(order.getRemainingQuantity() <= 0){
                    throw new IllegalStateException("order " + order.getId() + " rests with quantity " + order.getRemainingQuantity());
                }
                if(index.get(order.getId()) != order){
                    throw new IllegalStateException("order " + order.getId() + " is in a level but not in the index.");
                }
                count++;
            }

        }
        return count;
    }
}



