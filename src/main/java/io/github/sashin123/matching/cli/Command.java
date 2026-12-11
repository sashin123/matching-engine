package io.github.sashin123.matching.cli;

import io.github.sashin123.matching.domain.Side;

sealed interface Command {

    record NewOrder(long orderId, Side side, int quantity, long price) implements Command{

    }

    record Cancel(long orderId) implements Command{

    }
}
