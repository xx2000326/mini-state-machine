package com.xx.statemachine.autoconfigure;

import com.xx.statemachine.processor.StateMachinePostProcessor;
import com.xx.statemachine.registry.StateMachineRegistry;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;

/**
 * mini-state-machine Spring Boot 自动配置
 * <p>
 * 引入 starter 后自动完成：
 * <ol>
 *   <li>注册 {@link StateMachineRegistry} Bean</li>
 *   <li>注册 {@link StateMachinePostProcessor}，扫描所有 {@code @StateMachines} Bean，
 *       自动调用 init()、绑定监听器并注册到 Registry</li>
 * </ol>
 */
@AutoConfiguration
@EnableConfigurationProperties(StateMachineProperties.class)
public class StateMachineAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public StateMachineRegistry stateMachineRegistry() {
        return new StateMachineRegistry();
    }

    @Bean
    @ConditionalOnMissingBean
    public StateMachinePostProcessor stateMachinePostProcessor(
            ApplicationContext applicationContext,
            ApplicationEventPublisher eventPublisher,
            StateMachineRegistry registry,
            StateMachineProperties properties) {
        return new StateMachinePostProcessor(applicationContext, eventPublisher, registry, properties);
    }
}
