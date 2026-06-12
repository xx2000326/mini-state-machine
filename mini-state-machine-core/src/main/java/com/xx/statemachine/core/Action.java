package com.xx.statemachine.core;

/**
 * 动作接口，状态转换时执行的回调逻辑
 *
 * @param <S> 状态类型
 * @param <E> 事件类型
 */
@FunctionalInterface
public interface Action<S, E> {

    /**
     * 执行动作
     *
     * @param context 状态上下文
     */
    void execute(StateContext<S, E> context);
}
