package com.xx.statemachine.interfaces;

/**
 * @author xiaoxuan
 * @version v1.0
 * @Description: 状态转换携带参数
 * @Date: 2026/6/12 13:33
 */
@SuppressWarnings("unused")
public interface StateContext<S extends State<S>> {
    /**
     * 获取当前状态
     * @return 当前状态
     */
    S getCurrentState();
}
