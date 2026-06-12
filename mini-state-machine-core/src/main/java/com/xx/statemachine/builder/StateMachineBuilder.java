package com.xx.statemachine.builder;

import com.xx.statemachine.core.Action;
import com.xx.statemachine.core.Guard;
import com.xx.statemachine.core.StateMachine;
import com.xx.statemachine.core.StateMachineListener;
import com.xx.statemachine.core.Transition;
import com.xx.statemachine.impl.DefaultStateMachine;
import com.xx.statemachine.impl.DefaultTransition;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * 状态机 Builder，提供流式 API 构建状态机
 *
 * @param <S> 状态类型
 * @param <E> 事件类型
 */
public class StateMachineBuilder<S, E> {

    private String machineId = UUID.randomUUID().toString();
    private S initialState;
    private final List<Transition<S, E>> transitions = new ArrayList<>();
    private final List<StateMachineListener<S, E>> listeners = new ArrayList<>();
    private boolean throwExceptionOnNotFound = true;
    private boolean verboseLog = false;

    private StateMachineBuilder() {
    }

    public static <S, E> StateMachineBuilder<S, E> builder() {
        return new StateMachineBuilder<>();
    }

    public StateMachineBuilder<S, E> machineId(String machineId) {
        this.machineId = machineId;
        return this;
    }

    public StateMachineBuilder<S, E> initialState(S initialState) {
        this.initialState = initialState;
        return this;
    }

    public StateMachineBuilder<S, E> throwExceptionOnNotFound(boolean throwException) {
        this.throwExceptionOnNotFound = throwException;
        return this;
    }

    public StateMachineBuilder<S, E> verboseLog(boolean verboseLog) {
        this.verboseLog = verboseLog;
        return this;
    }

    public StateMachineBuilder<S, E> listener(StateMachineListener<S, E> listener) {
        this.listeners.add(listener);
        return this;
    }

    /**
     * 开始定义一条转换规则
     */
    public TransitionBuilder<S, E> transition() {
        return new TransitionBuilder<>(this);
    }

    /**
     * 直接添加一个已构建好的转换规则
     */
    public StateMachineBuilder<S, E> addTransition(Transition<S, E> transition) {
        this.transitions.add(transition);
        return this;
    }

    /**
     * 构建并返回状态机实例
     */
    public StateMachine<S, E> build() {
        if (initialState == null) {
            throw new IllegalStateException("initialState 不能为空");
        }
        return new DefaultStateMachine<>(machineId, initialState, transitions, listeners,
                throwExceptionOnNotFound, verboseLog);
    }

    /**
     * 转换规则内部 Builder
     */
    public static class TransitionBuilder<S, E> {

        private final StateMachineBuilder<S, E> parent;
        private final List<S> sources = new ArrayList<>();
        private E event;
        private S target;
        private Guard<S, E> guard;
        private Action<S, E> preAction;
        private Action<S, E> action;
        private Action<S, E> postAction;

        private TransitionBuilder(StateMachineBuilder<S, E> parent) {
            this.parent = parent;
        }

        public TransitionBuilder<S, E> from(S source) {
            this.sources.add(source);
            return this;
        }

        @SafeVarargs
        public final TransitionBuilder<S, E> fromAny(S... sources) {
            this.sources.addAll(Arrays.asList(sources));
            return this;
        }

        public TransitionBuilder<S, E> on(E event) {
            this.event = event;
            return this;
        }

        public TransitionBuilder<S, E> to(S target) {
            this.target = target;
            return this;
        }

        public TransitionBuilder<S, E> guard(Guard<S, E> guard) {
            this.guard = guard;
            return this;
        }

        public TransitionBuilder<S, E> preAction(Action<S, E> preAction) {
            this.preAction = preAction;
            return this;
        }

        public TransitionBuilder<S, E> action(Action<S, E> action) {
            this.action = action;
            return this;
        }

        public TransitionBuilder<S, E> postAction(Action<S, E> postAction) {
            this.postAction = postAction;
            return this;
        }

        /**
         * 结束本条规则定义，返回父 Builder 继续链式调用
         */
        public StateMachineBuilder<S, E> and() {
            if (sources.isEmpty()) {
                throw new IllegalStateException("transition 必须指定 from 状态");
            }
            if (event == null) {
                throw new IllegalStateException("transition 必须指定 on 事件");
            }
            if (target == null) {
                throw new IllegalStateException("transition 必须指定 to 目标状态");
            }
            DefaultTransition<S, E> transition = DefaultTransition.<S, E>builder()
                    .sources(sources)
                    .event(event)
                    .target(target)
                    .guard(guard)
                    .preAction(preAction)
                    .action(action)
                    .postAction(postAction)
                    .build();
            parent.transitions.add(transition);
            return parent;
        }
    }
}
