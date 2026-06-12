package com.xx.statemachine.core;

/**
 * 状态机监听器接口，监听状态转换事件
 *
 * @param <S> 状态类型
 * @param <E> 事件类型
 */
public interface StateMachineListener<S, E> {

    /**
     * 状态转换成功时回调
     *
     * @param context 状态上下文（包含 source、target、event）
     */
    default void onTransition(StateContext<S, E> context) {
    }

    /**
     * 状态转换失败时回调
     *
     * @param context 状态上下文
     * @param e       失败异常
     */
    default void onTransitionFailed(StateContext<S, E> context, Exception e) {
    }

    /**
     * 守卫条件不满足时回调
     *
     * @param context 状态上下文
     */
    default void onGuardRejected(StateContext<S, E> context) {
    }
}
