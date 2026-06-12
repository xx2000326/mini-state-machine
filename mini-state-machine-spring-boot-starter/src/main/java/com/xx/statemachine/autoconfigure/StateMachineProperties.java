package com.xx.statemachine.autoconfigure;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * mini-state-machine 配置属性
 */
@Data
@ConfigurationProperties(prefix = "mini-state-machine")
public class StateMachineProperties {

    /**
     * 是否自动将状态转换结果发布为 Spring ApplicationEvent
     * 开启后业务方可直接用 @EventListener(StateTransitionEvent.class) 监听，无需实现监听器接口
     */
    private boolean enableSpringEvents = false;
}
