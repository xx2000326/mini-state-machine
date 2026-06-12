package com.xx.statemachine;

import com.xx.statemachine.builder.StateMachineBuilder;
import com.xx.statemachine.core.StateContext;
import com.xx.statemachine.core.StateMachine;
import com.xx.statemachine.exception.GuardRejectedException;
import com.xx.statemachine.exception.TransitionNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 订单状态机单元测试
 */
@DisplayName("订单状态机测试")
class OrderStateMachineTest {

    enum OrderState { CREATED, PAID, SHIPPED, COMPLETED, CANCELLED }

    enum OrderEvent { PAY, SHIP, COMPLETE, CANCEL }

    private StateMachine<OrderState, OrderEvent> stateMachine;

    @BeforeEach
    void setUp() {
        stateMachine = StateMachineBuilder.<OrderState, OrderEvent>builder()
                .machineId("order-machine")
                .initialState(OrderState.CREATED)
                .transition()
                    .from(OrderState.CREATED).on(OrderEvent.PAY).to(OrderState.PAID)
                    .and()
                .transition()
                    .from(OrderState.PAID).on(OrderEvent.SHIP).to(OrderState.SHIPPED)
                    .and()
                .transition()
                    .from(OrderState.SHIPPED).on(OrderEvent.COMPLETE).to(OrderState.COMPLETED)
                    .and()
                .transition()
                    .fromAny(OrderState.CREATED, OrderState.PAID)
                    .on(OrderEvent.CANCEL).to(OrderState.CANCELLED)
                    .and()
                .build();
    }

    @Test
    @DisplayName("正常支付流程：CREATED -> PAID")
    void testPay() {
        StateContext<OrderState, OrderEvent> ctx = StateContext.<OrderState, OrderEvent>builder()
                .source(OrderState.CREATED).event(OrderEvent.PAY).build();

        OrderState newState = stateMachine.fire(OrderEvent.PAY, ctx);
        assertEquals(OrderState.PAID, newState);
    }

    @Test
    @DisplayName("完整流程：CREATED -> PAID -> SHIPPED -> COMPLETED")
    void testFullFlow() {
        OrderState state = OrderState.CREATED;

        state = stateMachine.fire(OrderEvent.PAY,
                StateContext.<OrderState, OrderEvent>builder().source(state).event(OrderEvent.PAY).build());
        assertEquals(OrderState.PAID, state);

        state = stateMachine.fire(OrderEvent.SHIP,
                StateContext.<OrderState, OrderEvent>builder().source(state).event(OrderEvent.SHIP).build());
        assertEquals(OrderState.SHIPPED, state);

        state = stateMachine.fire(OrderEvent.COMPLETE,
                StateContext.<OrderState, OrderEvent>builder().source(state).event(OrderEvent.COMPLETE).build());
        assertEquals(OrderState.COMPLETED, state);
    }

    @Test
    @DisplayName("多来源取消：CREATED 可取消")
    void testCancelFromCreated() {
        StateContext<OrderState, OrderEvent> ctx = StateContext.<OrderState, OrderEvent>builder()
                .source(OrderState.CREATED).event(OrderEvent.CANCEL).build();
        assertEquals(OrderState.CANCELLED, stateMachine.fire(OrderEvent.CANCEL, ctx));
    }

    @Test
    @DisplayName("多来源取消：PAID 可取消")
    void testCancelFromPaid() {
        StateContext<OrderState, OrderEvent> ctx = StateContext.<OrderState, OrderEvent>builder()
                .source(OrderState.PAID).event(OrderEvent.CANCEL).build();
        assertEquals(OrderState.CANCELLED, stateMachine.fire(OrderEvent.CANCEL, ctx));
    }

    @Test
    @DisplayName("不合法转换：COMPLETED 无法再取消，抛出异常")
    void testIllegalTransition() {
        StateContext<OrderState, OrderEvent> ctx = StateContext.<OrderState, OrderEvent>builder()
                .source(OrderState.COMPLETED).event(OrderEvent.CANCEL).build();
        assertThrows(TransitionNotFoundException.class, () -> stateMachine.fire(OrderEvent.CANCEL, ctx));
    }

    @Test
    @DisplayName("守卫条件拒绝转换")
    void testGuardRejected() {
        StateMachine<OrderState, OrderEvent> machineWithGuard =
                StateMachineBuilder.<OrderState, OrderEvent>builder()
                        .initialState(OrderState.CREATED)
                        .transition()
                            .from(OrderState.CREATED).on(OrderEvent.PAY).to(OrderState.PAID)
                            .guard(ctx -> false)
                            .and()
                        .build();

        StateContext<OrderState, OrderEvent> ctx = StateContext.<OrderState, OrderEvent>builder()
                .source(OrderState.CREATED).event(OrderEvent.PAY).build();

        assertThrows(GuardRejectedException.class, () -> machineWithGuard.fire(OrderEvent.PAY, ctx));
    }

    @Test
    @DisplayName("canFire 判断")
    void testCanFire() {
        assertTrue(stateMachine.canFire(OrderState.CREATED, OrderEvent.PAY));
        assertFalse(stateMachine.canFire(OrderState.COMPLETED, OrderEvent.PAY));
    }

    @Test
    @DisplayName("Action 回调执行")
    void testActionCallback() {
        boolean[] called = {false};
        StateMachine<OrderState, OrderEvent> m = StateMachineBuilder.<OrderState, OrderEvent>builder()
                .initialState(OrderState.CREATED)
                .transition()
                    .from(OrderState.CREATED).on(OrderEvent.PAY).to(OrderState.PAID)
                    .action(ctx -> called[0] = true)
                    .and()
                .build();

        m.fire(OrderEvent.PAY, StateContext.<OrderState, OrderEvent>builder()
                .source(OrderState.CREATED).event(OrderEvent.PAY).build());

        assertTrue(called[0], "action 回调应该被执行");
    }
}
