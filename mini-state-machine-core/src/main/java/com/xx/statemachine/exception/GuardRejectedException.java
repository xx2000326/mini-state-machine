package com.xx.statemachine.exception;

/**
 * 守卫条件不满足异常
 */
public class GuardRejectedException extends StateMachineException {

    public GuardRejectedException(Object state, Object event) {
        super(String.format("守卫条件不满足，拒绝状态转换：当前状态 [%s]，事件 [%s]", state, event));
    }
}
