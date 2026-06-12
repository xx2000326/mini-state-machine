package com.xx.statemachine.autoconfigure;

import com.xx.statemachine.builder.StateMachineBuilder;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * mini-state-machine Spring Boot 自动配置类
 */
@AutoConfiguration
@EnableConfigurationProperties(StateMachineProperties.class)
public class StateMachineAutoConfiguration {

    /**
     * 提供默认的 StateMachineBuilder Bean（如用户未自定义则注入此默认实例）
     * 业务方通常直接通过 StateMachineBuilder.builder() 静态方法构建，
     * 此 Bean 仅作为通用扩展入口，方便框架层统一注入配置。
     */
    @Bean
    @ConditionalOnMissingBean
    public StateMachineBuilderFactory stateMachineBuilderFactory(StateMachineProperties properties) {
        return new StateMachineBuilderFactory(properties);
    }
}
