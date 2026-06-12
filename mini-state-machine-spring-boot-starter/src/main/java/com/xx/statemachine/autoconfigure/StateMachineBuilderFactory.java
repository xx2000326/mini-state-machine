package com.xx.statemachine.autoconfigure;

import com.xx.statemachine.builder.StateMachineBuilder;

/**
 * StateMachineBuilder 工厂，统一注入全局配置（verboseLog / throwExceptionOnNotFound）
 */
public class StateMachineBuilderFactory {

    private final StateMachineProperties properties;

    public StateMachineBuilderFactory(StateMachineProperties properties) {
        this.properties = properties;
    }

    /**
     * 创建已预设全局配置的 Builder
     *
     * @param <S> 状态类型
     * @param <E> 事件类型
     * @return 预配置的 StateMachineBuilder
     */
    public <S, E> StateMachineBuilder<S, E> newBuilder() {
        return StateMachineBuilder.<S, E>builder()
                .verboseLog(properties.isVerboseLog())
                .throwExceptionOnNotFound(properties.isThrowExceptionOnNotFound());
    }
}
