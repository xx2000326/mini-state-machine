package com.xx.statemachine.processor;

import cn.hutool.core.collection.CollUtil;
import com.xx.statemachine.abstracts.AbstractStateMachine;
import com.xx.statemachine.annotations.StateMachineListener;
import com.xx.statemachine.annotations.StateMachines;
import com.xx.statemachine.autoconfigure.StateMachineProperties;
import com.xx.statemachine.event.SpringEventPublisherListener;
import com.xx.statemachine.interfaces.StateTransitionListener;
import com.xx.statemachine.registry.StateMachineRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.core.annotation.AnnotationUtils;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 状态机后置处理器，在 Spring 容器刷新完成后执行：
 * <ol>
 *   <li>扫描所有标注 {@code @StateMachines} 的 Bean</li>
 *   <li>调用 {@code machine.init()} 完成状态机初始化</li>
 *   <li>将标注 {@code @StateMachineListener(machineName)} 的监听器自动绑定到对应状态机</li>
 *   <li>若配置 {@code mini-state-machine.enable-spring-events=true}，自动注册 Spring 事件发布监听器</li>
 *   <li>将状态机注册到 {@link StateMachineRegistry}</li>
 * </ol>
 */
@Slf4j
@RequiredArgsConstructor
public class StateMachinePostProcessor implements ApplicationListener<ContextRefreshedEvent> {

    private final ApplicationContext applicationContext;
    private final ApplicationEventPublisher eventPublisher;
    private final StateMachineRegistry registry;
    private final StateMachineProperties properties;

    @Override
    public void onApplicationEvent(ContextRefreshedEvent event) {
        // 防止父子容器重复触发（只处理触发事件的那个容器）
        if (event.getApplicationContext() != this.applicationContext) {
            return;
        }
        processStateMachines();
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private void processStateMachines() {
        // 扫描所有 @StateMachines Bean
        Map<String, Object> machineBeans = applicationContext.getBeansWithAnnotation(StateMachines.class);
        log.info("[mini-state-machine] 扫描到 @StateMachines Bean: {} 个", machineBeans.size());

        // 扫描所有 StateTransitionListener Bean，按 @StateMachineListener.value() 分组
        Map<String, List<StateTransitionListener>> listenerMap = applicationContext
                .getBeansOfType(StateTransitionListener.class)
                .values().stream()
                .filter(bean -> bean.getClass().isAnnotationPresent(StateMachineListener.class))
                .collect(Collectors.groupingBy(
                        bean -> bean.getClass().getAnnotation(StateMachineListener.class).value()));
        log.info("[mini-state-machine] 扫描到 @StateMachineListener Bean: {} 个，覆盖状态机: {}",
                listenerMap.values().stream().mapToInt(List::size).sum(), listenerMap.keySet());

        for (Map.Entry<String, Object> entry : machineBeans.entrySet()) {
            Object bean = entry.getValue();
            StateMachines annotation = AnnotationUtils.findAnnotation(bean.getClass(), StateMachines.class);
            if (annotation == null || !(bean instanceof AbstractStateMachine<?, ?, ?> machine)) {
                log.warn("[mini-state-machine] Bean [{}] 标注了 @StateMachines 但不是 AbstractStateMachine 子类，已跳过",
                        entry.getKey());
                continue;
            }

            String machineName = annotation.name();

            // 初始化状态机（内部有防重复保护）
            machine.init();

            // 绑定对应的 StateTransitionListener
            List<StateTransitionListener> listeners = listenerMap.get(machineName);
            if (CollUtil.isNotEmpty(listeners)) {
                listeners.forEach(machine::addListener);
                log.info("[mini-state-machine] 状态机 [{}] 绑定监听器: {} 个", machineName, listeners.size());
            }

            // 若开启 Spring 事件发布，自动注册桥接监听器
            if (properties.isEnableSpringEvents()) {
                machine.addListener(new SpringEventPublisherListener<>(eventPublisher, machineName));
                log.info("[mini-state-machine] 状态机 [{}] 已开启 Spring ApplicationEvent 发布", machineName);
            }

            // 注册到 Registry
            registry.register(machineName, machine);
            log.info("[mini-state-machine] 状态机 [{}] 注册完成，初始状态: {}", machineName, machine.getInitialState());
        }
    }
}
