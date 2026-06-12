package com.xx.statemachine.interfaces;


/**
 * @author xiaoxuan
 * @version v1.0
 * @Description: 状态转换条件接口，用于判断是否允许状态转换
 * @Date: 2026/6/12 13:33
 */
@FunctionalInterface
public interface Condition<S, E, C> {
    /**
     * 评估条件
     *
     * @param from   状态转换前的状态
     * @param to     状态转换后的状态
     * @param event  触发的事件
     * @param context 状态转换上下文
     * @return 是否允许状态转换
     */
    boolean evaluate(S from, S to, E event, C context);
}
