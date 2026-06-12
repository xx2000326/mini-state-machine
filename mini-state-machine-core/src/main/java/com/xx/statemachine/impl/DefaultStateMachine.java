package com.xx.statemachine.impl;

import com.xx.statemachine.core.StateContext;
import com.xx.statemachine.core.StateMachine;
import com.xx.statemachine.core.StateMachineListener;
import com.xx.statemachine.core.Transition;
import com.xx.statemachine.exception.GuardRejectedException;
import com.xx.statemachine.exception.TransitionNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 状态机默认实现（线程安全）
 *
 * @param <S> 状态类型
 * @param <E> 事件类型
 */
public class DefaultStateMachine<S, E> implements StateMachine<S, E> {

    private static final Logger log = LoggerFactory.getLogger(DefaultStateMachine.class);

    private final String machineId;
    private final S initialState;
    private final List<Transition<S, E>> transitions;
    private final List<StateMachineListener<S, E>> listeners;
    private final boolean throwExceptionOnNotFound;
    private final boolean verboseLog;

    public DefaultStateMachine(String machineId,
                               S initialState,
                               List<Transition<S, E>> transitions,
                               List<StateMachineListener<S, E>> listeners,
                               boolean throwExceptionOnNotFound,
                               boolean verboseLog) {
        this.machineId = machineId;
        this.initialState = initialState;
        this.transitions = new ArrayList<>(transitions);
        this.listeners = new CopyOnWriteArrayList<>(listeners);
        this.throwExceptionOnNotFound = throwExceptionOnNotFound;
        this.verboseLog = verboseLog;
    }

    @Override
    public S fire(E event, StateContext<S, E> context) {
        S currentState = context.getSource();
        if (verboseLog) {
            log.debug("[{}] 触发事件：{} @ 状态：{}", machineId, event, currentState);
        }

        Transition<S, E> matched = findTransition(currentState, event);

        if (matched == null) {
            if (throwExceptionOnNotFound) {
                TransitionNotFoundException ex = new TransitionNotFoundException(currentState, event);
                notifyFailed(context, ex);
                throw ex;
            }
            log.warn("[{}] 未找到转换规则：state={}, event={}", machineId, currentState, event);
            return currentState;
        }

        if (!matched.isAllowed(context)) {
            GuardRejectedException ex = new GuardRejectedException(currentState, event);
            notifyGuardRejected(context);
            if (throwExceptionOnNotFound) {
                throw ex;
            }
            log.warn("[{}] 守卫条件拒绝：state={}, event={}", machineId, currentState, event);
            return currentState;
        }

        context.setTarget(matched.getTarget());

        try {
            matched.execute(context);
            notifyTransition(context);
            if (verboseLog) {
                log.debug("[{}] 状态转换成功：{} --[{}]--> {}", machineId, currentState, event, matched.getTarget());
            }
        } catch (Exception e) {
            notifyFailed(context, e);
            throw e;
        }

        return matched.getTarget();
    }

    @Override
    public boolean canFire(S currentState, E event) {
        return findTransition(currentState, event) != null;
    }

    @Override
    public String getMachineId() {
        return machineId;
    }

    @Override
    public S getInitialState() {
        return initialState;
    }

    /**
     * 查找匹配的转换规则（先找来源状态，再找事件）
     */
    private Transition<S, E> findTransition(S currentState, E event) {
        for (Transition<S, E> t : transitions) {
            if (t.getSources().contains(currentState) && Objects.equals(t.getEvent(), event)) {
                return t;
            }
        }
        return null;
    }

    private void notifyTransition(StateContext<S, E> context) {
        for (StateMachineListener<S, E> listener : listeners) {
            try {
                listener.onTransition(context);
            } catch (Exception e) {
                log.error("[{}] 监听器执行异常", machineId, e);
            }
        }
    }

    private void notifyFailed(StateContext<S, E> context, Exception e) {
        for (StateMachineListener<S, E> listener : listeners) {
            try {
                listener.onTransitionFailed(context, e);
            } catch (Exception ex) {
                log.error("[{}] 监听器执行异常", machineId, ex);
            }
        }
    }

    private void notifyGuardRejected(StateContext<S, E> context) {
        for (StateMachineListener<S, E> listener : listeners) {
            try {
                listener.onGuardRejected(context);
            } catch (Exception e) {
                log.error("[{}] 监听器执行异常", machineId, e);
            }
        }
    }
}
