package com.xx.statemachine.event;


import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.springframework.context.ApplicationEvent;

/**
 * @author xiaoxuan
 * @version v1.0
 * @Description:
 * @Date: 2026/6/12 16:18
 */
@Getter
@Setter
@ToString
public class StateTransitionEvent<S, E, C> extends ApplicationEvent {

    private final S from;
    private final S to;
    private final E event;
    private final C context;
    private final String stateMachineName;
    private final boolean success;
    private final Exception exception;

    public StateTransitionEvent(Object source,String stateMachineName, S from, S to, E event, C context, boolean success) {
        super(source);
        this.from = from;
        this.to = to;
        this.event = event;
        this.context = context;
        this.stateMachineName = stateMachineName;
        this.success = success;
        this.exception = null;
    }

    public StateTransitionEvent(Object source,String stateMachineName, S from, S to, E event, C context,
                                Exception exception) {
        super(source);
        this.stateMachineName = stateMachineName;
        this.from = from;
        this.to = to;
        this.event = event;
        this.context = context;
        this.success = false;
        this.exception = exception;
    }
}
