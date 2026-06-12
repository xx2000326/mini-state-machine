package com.xx.statemachine;

import com.xx.statemachine.abstracts.AbstractStateMachine;
import com.xx.statemachine.exception.StateMachineException;
import com.xx.statemachine.interfaces.State;
import com.xx.statemachine.interfaces.Event;
import com.xx.statemachine.interfaces.StateContext;
import com.xx.statemachine.interfaces.StateTransitionListener;
import com.xx.statemachine.interfaces.Action;
import com.xx.statemachine.interfaces.Condition;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 订单状态机单元测试
 */
@DisplayName("订单状态机测试")
class OrderStateMachineTest {

    // ==================== 状态定义 ====================

    @Getter
    @AllArgsConstructor
    enum OrderState implements State<OrderState> {
        CREATED("CREATED", "已创建"),
        PAID("PAID", "已支付"),
        SHIPPED("SHIPPED", "已发货"),
        COMPLETED("COMPLETED", "已完成"),
        CANCELLED("CANCELLED", "已取消");

        private final String stateValue;
        private final String stateName;

        @Override
        public String getStateName() {
            return this.stateName;
        }

        @Override
        public OrderState getStateValue() {
            return this;
        }
    }

    // ==================== 事件定义 ====================

    @Getter
    @AllArgsConstructor
    enum OrderEvent implements Event<OrderEvent> {
        PAY("PAY", "支付"),
        SHIP("SHIP", "发货"),
        COMPLETE("COMPLETE", "确认收货"),
        CANCEL("CANCEL", "取消");

        private final String eventValue;
        private final String eventName;

        @Override
        public OrderEvent getEventValue() {
            return this;
        }

        @Override
        public String getEventName() {
            return this.eventName;
        }
    }

    // ==================== 上下文定义 ====================

    static class OrderContext implements StateContext<OrderState> {
        private final OrderState currentState;

        OrderContext(OrderState state) {
            this.currentState = state;
        }

        @Override
        public OrderState getCurrentState() {
            return currentState;
        }
    }

    // ==================== 状态机定义 ====================

    static class OrderStateMachine extends AbstractStateMachine<OrderState, OrderEvent, OrderContext> {

        OrderStateMachine() {
            super(OrderState.CREATED, "order-machine");
        }

        @Override
        protected void doInit() {
            addTransition(OrderState.CREATED, OrderState.PAID, OrderEvent.PAY);
            addTransition(OrderState.PAID, OrderState.SHIPPED, OrderEvent.SHIP);
            addTransition(OrderState.SHIPPED, OrderState.COMPLETED, OrderEvent.COMPLETE);
            // 已创建、已支付 均可取消
            addTransition(OrderState.CREATED, OrderState.CANCELLED, OrderEvent.CANCEL);
            addTransition(OrderState.PAID, OrderState.CANCELLED, OrderEvent.CANCEL);
        }

        @Override
        public OrderContext getContext(Map<String, Object> contextMap) {
            return new OrderContext((OrderState) contextMap.get("state"));
        }
    }

    // ==================== 测试准备 ====================

    private OrderStateMachine stateMachine;

    @BeforeEach
    void setUp() {
        stateMachine = new OrderStateMachine();
        stateMachine.init();
    }

    /** 统一打印状态转换结果 */
    private static void printTransition(String testName, Object from, Object event, Object to) {
        System.out.printf("[%-30s] %s --[%s]--> %s%n", testName, from, event, to);
    }

    /** 统一打印异常场景结果 */
    private static void printException(String testName, Object from, Object event, String msg) {
        System.out.printf("[%-30s] %s --[%s]--> ✗ 异常: %s%n", testName, from, event, msg);
    }

    // ==================== 基础流程测试 ====================

    @Test
    @DisplayName("正常支付：CREATED -> PAID")
    void testPay() {
        OrderState from = OrderState.CREATED;
        OrderState result = stateMachine.fire(OrderEvent.PAY, new OrderContext(from));
        printTransition("testPay", from, OrderEvent.PAY, result);
        assertEquals(OrderState.PAID, result);
    }

    @Test
    @DisplayName("完整流程：CREATED -> PAID -> SHIPPED -> COMPLETED")
    void testFullFlow() {
        OrderState state = OrderState.CREATED;
        System.out.printf("[%-30s] 初始状态: %s%n", "testFullFlow", state);

        OrderState prev = state;
        state = stateMachine.fire(OrderEvent.PAY, new OrderContext(state));
        printTransition("testFullFlow", prev, OrderEvent.PAY, state);
        assertEquals(OrderState.PAID, state);

        prev = state;
        state = stateMachine.fire(OrderEvent.SHIP, new OrderContext(state));
        printTransition("testFullFlow", prev, OrderEvent.SHIP, state);
        assertEquals(OrderState.SHIPPED, state);

        prev = state;
        state = stateMachine.fire(OrderEvent.COMPLETE, new OrderContext(state));
        printTransition("testFullFlow", prev, OrderEvent.COMPLETE, state);
        assertEquals(OrderState.COMPLETED, state);
    }

    @Test
    @DisplayName("取消订单：CREATED 状态可取消")
    void testCancelFromCreated() {
        OrderState from = OrderState.CREATED;
        OrderState result = stateMachine.fire(OrderEvent.CANCEL, new OrderContext(from));
        printTransition("testCancelFromCreated", from, OrderEvent.CANCEL, result);
        assertEquals(OrderState.CANCELLED, result);
    }

    @Test
    @DisplayName("取消订单：PAID 状态可取消")
    void testCancelFromPaid() {
        OrderState from = OrderState.PAID;
        OrderState result = stateMachine.fire(OrderEvent.CANCEL, new OrderContext(from));
        printTransition("testCancelFromPaid", from, OrderEvent.CANCEL, result);
        assertEquals(OrderState.CANCELLED, result);
    }

    @Test
    @DisplayName("初始状态正确")
    void testInitialState() {
        OrderState initial = stateMachine.getInitialState();
        System.out.printf("[%-30s] 初始状态: %s%n", "testInitialState", initial);
        assertEquals(OrderState.CREATED, initial);
    }

    // ==================== 异常场景测试 ====================

    @Test
    @DisplayName("非法转换：COMPLETED 无法触发 CANCEL，抛出 StateMachineException")
    void testIllegalTransition() {
        OrderState from = OrderState.COMPLETED;
        StateMachineException ex = assertThrows(StateMachineException.class,
                () -> stateMachine.fire(OrderEvent.CANCEL, new OrderContext(from)));
        printException("testIllegalTransition", from, OrderEvent.CANCEL, ex.getMessage());
    }

    @Test
    @DisplayName("Condition 守卫不满足：抛出 StateMachineException")
    void testConditionRejected() {
        OrderStateMachine m = new OrderStateMachine() {
            @Override
            protected void doInit() {
                Condition<OrderState, OrderEvent, OrderContext> neverPass =
                        (from, to, event, ctx) -> false;
                addTransition(OrderState.CREATED, OrderState.PAID, OrderEvent.PAY, neverPass);
            }
        };
        m.init();

        OrderState from = OrderState.CREATED;
        StateMachineException ex = assertThrows(StateMachineException.class,
                () -> m.fire(OrderEvent.PAY, new OrderContext(from)));
        printException("testConditionRejected", from, OrderEvent.PAY, ex.getMessage());
    }

    @Test
    @DisplayName("Condition 歧义：同一 from+event 多条 transition 均满足，抛出 StateMachineException 含歧义")
    void testAmbiguousConditions() {
        OrderStateMachine m = new OrderStateMachine() {
            @Override
            protected void doInit() {
                Condition<OrderState, OrderEvent, OrderContext> alwaysTrue =
                        (from, to, event, ctx) -> true;
                addTransition(OrderState.CREATED, OrderState.PAID, OrderEvent.PAY, alwaysTrue);
                addTransition(OrderState.CREATED, OrderState.CANCELLED, OrderEvent.PAY, alwaysTrue);
            }
        };
        m.init();

        OrderState from = OrderState.CREATED;
        StateMachineException ex = assertThrows(StateMachineException.class,
                () -> m.fire(OrderEvent.PAY, new OrderContext(from)));
        printException("testAmbiguousConditions", from, OrderEvent.PAY, ex.getMessage());
        assertTrue(ex.getMessage().contains("歧义"), "异常信息应包含歧义");
    }

    // ==================== Action 测试 ====================

    @Test
    @DisplayName("Action 回调正常执行")
    void testActionCallback() {
        boolean[] called = {false};
        OrderStateMachine m = new OrderStateMachine() {
            @Override
            protected void doInit() {
                Action<OrderState, OrderEvent, OrderContext> markCalled =
                        (from, to, event, ctx) -> called[0] = true;
                addTransition(OrderState.CREATED, OrderState.PAID, OrderEvent.PAY, markCalled);
            }
        };
        m.init();

        OrderState from = OrderState.CREATED;
        OrderState result = m.fire(OrderEvent.PAY, new OrderContext(from));
        printTransition("testActionCallback", from, OrderEvent.PAY, result);
        System.out.printf("[%-30s] Action 是否执行: %s%n", "testActionCallback", called[0]);
        assertTrue(called[0], "action 回调应该被执行");
    }

    @Test
    @DisplayName("Action 抛出异常后，监听器 failTransition 应触发")
    void testActionExceptionNotifiesListener() {
        boolean[] failCalled = {false};

        OrderStateMachine m = new OrderStateMachine() {
            @Override
            protected void doInit() {
                Action<OrderState, OrderEvent, OrderContext> throwingAction =
                        (from, to, event, ctx) -> { throw new RuntimeException("action 异常"); };
                addTransition(OrderState.CREATED, OrderState.PAID, OrderEvent.PAY, throwingAction);
            }
        };
        m.init();
        m.addListener(new StateTransitionListener<>() {
            @Override
            public void failTransition(OrderState from, OrderState to, OrderEvent event,
                                       OrderContext ctx, Exception cause) {
                failCalled[0] = true;
            }
        });

        OrderState from = OrderState.CREATED;
        StateMachineException ex = assertThrows(StateMachineException.class,
                () -> m.fire(OrderEvent.PAY, new OrderContext(from)));
        printException("testActionException", from, OrderEvent.PAY, ex.getMessage());
        System.out.printf("[%-30s] failTransition 是否触发: %s%n", "testActionException", failCalled[0]);
        assertTrue(failCalled[0], "action 异常后 failTransition 应被调用");
    }

    // ==================== 监听器测试 ====================

    @Test
    @DisplayName("监听器 successTransition 正常触发，参数正确")
    void testListenerSuccess() {
        boolean[] called = {false};
        stateMachine.addListener(new StateTransitionListener<>() {
            @Override
            public void successTransition(OrderState from, OrderState to, OrderEvent event, OrderContext ctx) {
                called[0] = true;
                assertEquals(OrderState.CREATED, from);
                assertEquals(OrderState.PAID, to);
                assertEquals(OrderEvent.PAY, event);
            }
        });

        OrderState from = OrderState.CREATED;
        OrderState result = stateMachine.fire(OrderEvent.PAY, new OrderContext(from));
        printTransition("testListenerSuccess", from, OrderEvent.PAY, result);
        System.out.printf("[%-30s] successTransition 是否触发: %s%n", "testListenerSuccess", called[0]);
        assertTrue(called[0], "监听器 successTransition 应该被调用");
    }

    @Test
    @DisplayName("监听器 beforeTransition 返回 false 拦截转换，保持当前状态")
    void testListenerIntercept() {
        stateMachine.addListener(new StateTransitionListener<>() {
            @Override
            public Boolean beforeTransition(OrderState from, OrderState to, OrderEvent event, OrderContext ctx) {
                return false;
            }
        });

        OrderState from = OrderState.CREATED;
        OrderState result = stateMachine.fire(OrderEvent.PAY, new OrderContext(from));
        System.out.printf("[%-30s] %s --[%s]--> %s（被拦截，未转换）%n",
                "testListenerIntercept", from, OrderEvent.PAY, result);
        assertEquals(OrderState.CREATED, result);
    }

    @Test
    @DisplayName("监听器 beforeTransition 拦截后，failTransition 应被通知")
    void testListenerInterceptNotifiesFail() {
        boolean[] failCalled = {false};
        stateMachine.addListener(new StateTransitionListener<>() {
            @Override
            public Boolean beforeTransition(OrderState from, OrderState to, OrderEvent event, OrderContext ctx) {
                return false;
            }

            @Override
            public void failTransition(OrderState from, OrderState to, OrderEvent event,
                                       OrderContext ctx, Exception cause) {
                failCalled[0] = true;
            }
        });

        OrderState from = OrderState.CREATED;
        OrderState result = stateMachine.fire(OrderEvent.PAY, new OrderContext(from));
        System.out.printf("[%-30s] %s --[%s]--> %s（被拦截）, failTransition 触发: %s%n",
                "testListenerInterceptFail", from, OrderEvent.PAY, result, failCalled[0]);
        assertTrue(failCalled[0], "拦截后 failTransition 应被通知");
    }

    // ==================== init() 防重测试 ====================

    @Test
    @DisplayName("init() 幂等：重复调用不会重复注册 transition")
    void testInitIdempotent() {
        int countBefore = stateMachine.getTransitions().values().stream().mapToInt(List::size).sum();
        System.out.printf("[%-30s] init() 前 transition 数量: %d%n", "testInitIdempotent", countBefore);

        assertDoesNotThrow(() -> stateMachine.init());
        assertDoesNotThrow(() -> stateMachine.init());

        int countAfter = stateMachine.getTransitions().values().stream().mapToInt(List::size).sum();
        System.out.printf("[%-30s] 重复 init() 后 transition 数量: %d%n", "testInitIdempotent", countAfter);
        assertEquals(countBefore, countAfter, "重复 init() 不应增加 transition 数量");
    }
}
