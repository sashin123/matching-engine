package io.github.sashin123.matching.domain;

public record Trade(long buyOrderId, long sellOrderId, long price, int quantity) {
    public Trade{
        if (quantity <= 0)
            throw new IllegalArgumentException("Quantity must be positive and greater than zero");
        if (price <= 0)
            throw new IllegalArgumentException("Price must be positive and greater than zero");
        if (buyOrderId == sellOrderId)
            throw new IllegalArgumentException("Can only be a seller or buyer of a trade! Invalid trade");
    }


}
