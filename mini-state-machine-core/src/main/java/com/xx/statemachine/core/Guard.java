package com.xx.statemachine.core;

/**
 * 守卫条件接口，用于判断是否允许状态转换
 *
 * @param <S> 状态类型
 * @param <E> 事件类型
 */
@FunctionalInterface
public interface Guard<S, E> {

    /**
     * 判断是否允许执行此次状态转换
     *
     * @param context 状态上下文
     * @return true 表示允许转换，false 表示拒绝
     */
    boolean evaluate(StateContext<S, E> context);
}
