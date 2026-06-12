package com.xx.statemachine.exception;

/**
 * 未找到对应转换规则异常
 */
public class TransitionNotFoundException extends StateMachineException {

    public TransitionNotFoundException(Object state, Object event) {
        super(String.format("未找到转换规则：当前状态 [%s] 无法处理事件 [%s]", state, event));
    }
}
