package com.xx.statemachine.interfaces;

/**
 * @author xiaoxuan
 * @version v1.0
 * @Description: 状态转换接口
 * @Date: 2026/6/12 13:33
 */
@FunctionalInterface
public interface Action<S, E, C> {
    /**
     * 执行状态转换逻辑
     *
     * @param from   转换前的状态
     * @param to     转换后的状态
     * @param event  触发的事件
     * @param context 状态转换上下文
     */
    void execute(S from, S to, E event, C context);
}
