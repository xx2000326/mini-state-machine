package com.xx.statemachine.core;

import lombok.Builder;
import lombok.Getter;

/**
 * 状态转换上下文，携带当前状态、触发事件及业务载荷
 *
 * @param <S> 状态类型
 * @param <E> 事件类型
 */
@Getter
@Builder
public class StateContext<S, E> {

    /** 当前状态（转换前） */
    private final S source;

    /** 目标状态（转换后，由状态机填充） */
    private S target;

    /** 触发的事件 */
    private final E event;

    /** 业务载荷（如订单对象等） */
    private final Object payload;

    /**
     * 获取业务载荷并转换为指定类型
     *
     * @param clazz 目标类型
     * @param <T>   目标类型泛型
     * @return 转换后的载荷对象
     */
    @SuppressWarnings("unchecked")
    public <T> T getPayload(Class<T> clazz) {
        return (T) payload;
    }

    /**
     * 填充目标状态（由状态机内部调用）
     *
     * @param target 目标状态
     */
    public void setTarget(S target) {
        this.target = target;
    }
}
