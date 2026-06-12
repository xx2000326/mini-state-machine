package com.xx.statemachine.event;

import com.xx.statemachine.interfaces.State;
import com.xx.statemachine.interfaces.StateContext;
import com.xx.statemachine.interfaces.StateTransitionListener;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;

/**
 * 将 StateTransitionListener 事件桥接为 Spring ApplicationEvent，
 * 业务方可直接用 @EventListener(StateTransitionEvent.class) 监听状态转换，无需实现监听器接口
 */
@Slf4j
@RequiredArgsConstructor
public class SpringEventPublisherListener<S extends State<S>, E, C extends StateContext<S>>
        implements StateTransitionListener<S, E, C> {

    private final ApplicationEventPublisher eventPublisher;
    private final String stateMachineName;

    @Override
    public void successTransition(S from, S to, E event, C context) {
        eventPublisher.publishEvent(
                new StateTransitionEvent<>(this, stateMachineName, from, to, event, context, true));
    }

    @Override
    public void failTransition(S from, S to, E event, C context, Exception cause) {
        eventPublisher.publishEvent(
                new StateTransitionEvent<>(this, stateMachineName, from, to, event, context, cause));
    }
}
