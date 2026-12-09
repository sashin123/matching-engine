package io.github.sashin123.matching.book;
import io.github.sashin123.matching.domain.Order;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.NoSuchElementException;

public class PriceLevel {

    private final LinkedHashMap<Long, Order> pLMap = new LinkedHashMap<>();

    public void add(Order order) {
        pLMap.put(order.getId(), order);
    }


    public Order removeById(long orderId) {

        return pLMap.remove(orderId);

    }


    public Order peekFirst() {
        if (pLMap.isEmpty()) throw new NoSuchElementException("Price level map is empty");
        return pLMap.firstEntry().getValue();
    }


    public Order removeFirst() {
        if (pLMap.isEmpty()) throw new NoSuchElementException("Price Level map is empty");
        return pLMap.pollFirstEntry().getValue();
    }


    public boolean isEmpty() {
        return pLMap.isEmpty();
    }

    public Collection<Order> orders(){
        return Collections.unmodifiableCollection(pLMap.values());
    }
}

