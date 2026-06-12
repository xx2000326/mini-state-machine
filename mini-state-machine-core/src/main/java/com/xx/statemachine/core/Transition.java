package com.xx.statemachine.core;

/**
 * 状态转换接口，描述「在某状态下，收到某事件，转换到某状态」的规则
 *
 * @param <S> 状态类型
 * @param <E> 事件类型
 */
public interface Transition<S, E> {

    /**
     * 获取来源状态集合
     *
     * @return 来源状态列表
     */
    java.util.List<S> getSources();

    /**
     * 获取触发事件
     *
     * @return 事件
     */
    E getEvent();

    /**
     * 获取目标状态
     *
     * @return 目标状态
     */
    S getTarget();

    /**
     * 判断当前上下文是否满足转换条件（守卫）
     *
     * @param context 上下文
     * @return true 表示允许转换
     */
    boolean isAllowed(StateContext<S, E> context);

    /**
     * 执行转换动作
     *
     * @param context 上下文
     */
    void execute(StateContext<S, E> context);
}
