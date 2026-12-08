package io.github.sashin123.matching.domain;

import java.util.Objects;

public class Order {
    private final long id;
    private final Side side;
    private final long price;
    private int remainingQuantity;
    private final long sequenceNumber;

    public Order(long id, Side side, long price, int quantity, long sequenceNumber) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("quantity must be positive, was " + quantity);
        }
        if (price <= 0) {
            throw new IllegalArgumentException("price must be positive, was " + price);
        }
        this.id = id;
        this.side = Objects.requireNonNull(side, "side can not be null");
        this.price = price;
        this.remainingQuantity = quantity;
        this.sequenceNumber = sequenceNumber;
    }

    public Side getSide() {
        return side;
    }

    public long getPrice() {
        return price;
    }

    public long getSequenceNumber() {
        return sequenceNumber;
    }


    public int getRemainingQuantity() {
        return remainingQuantity;
    }

    public long getId() {
        return id;
    }

    public void fill(int qty) {
        if (qty <= 0) {
            throw new IllegalArgumentException("Fill quantity must be positive, was " + qty);
        } else if (qty > remainingQuantity) {
            throw new IllegalArgumentException("Fill of order id: " + id + " with quantity " + qty + " exceeds remaining quantity " + remainingQuantity);
        }
        remainingQuantity -= qty;
    }

}
