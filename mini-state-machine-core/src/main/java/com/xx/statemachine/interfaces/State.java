package com.xx.statemachine.interfaces;

/**
 * @author xiaoxuan
 * @version v1.0
 * @Description: 状态
 * @Date: 2026/6/12 13:33
 */
@SuppressWarnings("unused")
public interface State<E> {
    /**
     * 获取状态值
     * @return 状态值
     */
    E getStateValue();

    /**
     * 获取状态名称
     * @return 状态名称
     */
    String getStateName();
}
