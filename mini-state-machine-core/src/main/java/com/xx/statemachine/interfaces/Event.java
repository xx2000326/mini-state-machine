package com.xx.statemachine.interfaces;

/**
 * @author xiaoxuan
 * @version v1.0
 * @Description: 状态转换事件
 * @Date: 2026/6/12 13:33
 */
@SuppressWarnings("unused")
public interface Event<E> {
    /**
     * 获取事件
     * @return 事件
     */
    E getEventValue();

    /**
     * 获取事件名称
     * @return 获取事件名称
     */
    String getEventName();
}
