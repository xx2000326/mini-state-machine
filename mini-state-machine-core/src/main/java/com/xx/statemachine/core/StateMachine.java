package com.xx.statemachine.core;

/**
 * 状态机核心接口
 *
 * @param <S> 状态类型
 * @param <E> 事件类型
 */
public interface StateMachine<S, E> {

    /**
     * 触发事件，执行状态转换
     *
     * @param event   触发的事件
     * @param context 状态上下文
     * @return 转换后的新状态
     */
    S fire(E event, StateContext<S, E> context);

    /**
     * 判断当前状态下是否可以触发指定事件
     *
     * @param currentState 当前状态
     * @param event        事件
     * @return true 表示可以触发
     */
    boolean canFire(S currentState, E event);

    /**
     * 获取状态机 ID（用于多状态机场景区分）
     *
     * @return 状态机 ID
     */
    String getMachineId();

    /**
     * 获取初始状态
     *
     * @return 初始状态
     */
    S getInitialState();
}
