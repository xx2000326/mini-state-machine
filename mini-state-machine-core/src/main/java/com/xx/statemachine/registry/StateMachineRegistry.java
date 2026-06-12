package com.xx.statemachine.registry;

import com.xx.statemachine.abstracts.AbstractStateMachine;
import com.xx.statemachine.interfaces.Event;
import com.xx.statemachine.interfaces.State;
import com.xx.statemachine.interfaces.StateContext;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 状态机注册中心，由 starter 自动配置为 Bean
 */
@SuppressWarnings("unchecked")
public class StateMachineRegistry {

    private final Map<String, AbstractStateMachine<?, ?, ?>> stateMachines = new ConcurrentHashMap<>();

    public <S extends State<S>, E extends Event<E>, C extends StateContext<S>> void register(
            String name, AbstractStateMachine<S, E, C> stateMachine) {
        if (stateMachines.containsKey(name)) {
            throw new IllegalStateException("状态机已存在: " + name);
        }
        stateMachines.put(name, stateMachine);
    }

    public <S extends State<S>, E extends Event<E>, C extends StateContext<S>> AbstractStateMachine<S, E, C> getStateMachine(
            String name) {
        AbstractStateMachine<?, ?, ?> stateMachine = stateMachines.get(name);
        if (stateMachine == null) {
            throw new IllegalArgumentException("状态机不存在: " + name);
        }
        return (AbstractStateMachine<S, E, C>) stateMachine;
    }

    public boolean contains(String name) {
        return stateMachines.containsKey(name);
    }

    public Set<String> getAllNames() {
        return Collections.unmodifiableSet(stateMachines.keySet());
    }

    public AbstractStateMachine<?, ?, ?> remove(String name) {
        return stateMachines.remove(name);
    }
}

