package com.xx.statemachine.abstracts;


import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.xx.statemachine.exception.StateMachineException;
import com.xx.statemachine.interfaces.*;
import com.xx.statemachine.transition.Transition;
import lombok.extern.slf4j.Slf4j;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * @author xiaoxuan
 * @version v1.0
 * @Description: 抽象状态机
 * @Date: 2026/6/12 14:18
 */
@Slf4j
@SuppressWarnings("unused")
public abstract class AbstractStateMachine<S extends State<S>, E extends Event<E>, C extends StateContext<S>> {

    private final S initialState;
    private final String name;
    private final Map<String, List<Transition<S, E, C>>> transitions = new ConcurrentHashMap<>();
    private final List<StateTransitionListener<S, E, C>> listeners = new CopyOnWriteArrayList<>();
    /** 防止 init() 重复调用 */
    private final AtomicBoolean initialized = new AtomicBoolean(false);

    public AbstractStateMachine(S initialState, String name) {
        this.initialState = initialState;
        this.name = name;
    }

    public S getInitialState() {
        return initialState;
    }

    public String getName() {
        return name;
    }

    /** 返回只读视图，防止外部直接修改内部结构 */
    public Map<String, List<Transition<S, E, C>>> getTransitions() {
        return Collections.unmodifiableMap(transitions);
    }

    /**
     * 初始化状态机，只允许执行一次
     */
    public final void init() {
        if (!initialized.compareAndSet(false, true)) {
            log.warn("状态机[{}] 已初始化，重复调用 init() 被忽略", name);
            return;
        }
        doInit();
    }

    /**
     * 子类实现具体的初始化逻辑（注册 transition）
     */
    protected abstract void doInit();

    /**
     * 构建状态转换键
     */
    private String buildTransitionKey(S from, E event) {
        return from.getStateValue() + ":" + event.getEventValue();
    }

    public void addTransition(Transition<S, E, C> transition) {
        String key = buildTransitionKey(transition.getFrom(), transition.getEvent());
        transitions.computeIfAbsent(key, k -> new CopyOnWriteArrayList<>()).add(transition);
    }

    public void addTransition(S from, S to, E event) {
        addTransition(new Transition<>(from, to, event));
    }

    public void addTransition(S from, S to, E event, Condition<S, E, C> condition) {
        addTransition(new Transition<>(from, to, event, condition));
    }

    public void addTransition(S from, S to, E event, Action<S, E, C> action) {
        addTransition(new Transition<>(from, to, event, action));
    }

    public void addTransition(S from, S to, E event, Action<S, E, C> action, Condition<S, E, C> condition) {
        addTransition(new Transition<>(from, to, event, action, condition));
    }

    public S fire(E event, C context) {
        S currentState = context.getCurrentState();
        String key = buildTransitionKey(currentState, event);
        List<Transition<S, E, C>> candidates = this.transitions.get(key);

        if (CollectionUtil.isEmpty(candidates)) {
            String errorMsg = String.format("状态机[%s]: 从状态[%s]无法通过事件[%s]进行转换", name, currentState, event);
            log.error(errorMsg);
            throw new StateMachineException(errorMsg);
        }

        // key 已限定了 from+event，filter 只需判断 condition
        List<Transition<S, E, C>> matched = candidates.stream()
                .filter(t -> {
                    if (ObjectUtil.isNotNull(t.getCondition())) {
                        return t.getCondition().evaluate(currentState, t.getTo(), event, context);
                    }
                    return true;
                })
                .toList();

        if (matched.isEmpty()) {
            throw new StateMachineException(
                    String.format("状态机[%s]: 从状态[%s]无法通过事件[%s]进行转换", name, currentState, event));
        }
        if (matched.size() > 1) {
            throw new StateMachineException(
                    String.format("状态机[%s]: 从状态[%s]通过事件[%s]匹配到多条转换规则，条件配置存在歧义", name, currentState, event));
        }

        Transition<S, E, C> transition = matched.getFirst();
        S to = transition.getTo();

        boolean before = this.before(currentState, to, event, context);
        if (!before) {
            log.warn("状态机[{}] 事件[{}] 被前置监听器拦截，保持当前状态[{}]", name, event, currentState);
            StateMachineException intercepted = new StateMachineException(
                    String.format("状态机[%s]: 状态转换被拦截", name));
            // 通知监听器感知到拦截事件
            fail(currentState, to, event, context, intercepted);
            return currentState;
        }

        try {
            transition.execute(context);
            success(currentState, to, event, context);
            return to;
        } catch (Exception e) {
            log.error("状态机[{}]: 状态转换执行失败", name, e);
            StateMachineException exception = (e instanceof StateMachineException se)
                    ? se
                    : new StateMachineException(String.format("状态机[%s]: 状态转换执行失败", name));
            // 无论何种异常，都通知监听器
            fail(currentState, to, event, context, exception);
            throw exception;
        }
    }

    /**
     * 获取状态转换上下文
     */
    public abstract C getContext(Map<String, Object> contextMap);

    /**
     * 添加状态转换监听器
     */
    public void addListener(StateTransitionListener<S, E, C> listener) {
        listeners.add(listener);
    }

    /**
     * 移除状态转换监听器
     */
    public void removeListener(StateTransitionListener<S, E, C> listener) {
        listeners.remove(listener);
    }

    /**
     * 通过事件名称查找事件（仅支持枚举类型的 Event）
     *
     * @param eventName 事件名称
     * @return 匹配的事件，未找到返回 null
     * @throws IllegalStateException 当 E 不是枚举类型时
     */
    @SuppressWarnings("unchecked")
    public E getEvent(String eventName) {
        Class<E> eventClass = resolveEventClass();
        if (eventClass == null || !eventClass.isEnum()) {
            throw new IllegalStateException(
                    String.format("状态机[%s]: Event 泛型不是枚举类型，不支持按名称查找", name));
        }
        for (E e : eventClass.getEnumConstants()) {
            if (e.getEventName().equals(eventName)) {
                return e;
            }
        }
        log.warn("状态机[{}]: 未找到事件名称 [{}]", name, eventName);
        return null;
    }

    /**
     * 向上遍历继承链，安全解析 Event 泛型的实际类型，兼容多层继承场景
     */
    @SuppressWarnings("unchecked")
    private Class<E> resolveEventClass() {
        Class<?> clazz = getClass();
        while (clazz != null && clazz != AbstractStateMachine.class) {
            Type superType = clazz.getGenericSuperclass();
            if (superType instanceof ParameterizedType pt) {
                Type[] args = pt.getActualTypeArguments();
                if (args.length >= 2 && args[1] instanceof Class) {
                    return (Class<E>) args[1];
                }
            }
            clazz = clazz.getSuperclass();
        }
        return null;
    }

    private boolean before(S from, S to, E event, C context) {
        for (StateTransitionListener<S, E, C> listener : listeners) {
            try {
                Boolean result = listener.beforeTransition(from, to, event, context);
                if (!Boolean.TRUE.equals(result)) {
                    return false;
                }
            } catch (Exception e) {
                log.error("before 监听器执行异常: {}", listener.getClass().getName(), e);
                return false;
            }
        }
        return true;
    }

    private void success(S from, S to, E event, C context) {
        for (StateTransitionListener<S, E, C> listener : listeners) {
            try {
                listener.successTransition(from, to, event, context);
            } catch (Exception e) {
                log.error("success 监听器执行异常: {}", listener.getClass().getName(), e);
            }
        }
    }

    private void fail(S from, S to, E event, C context, Exception cause) {
        for (StateTransitionListener<S, E, C> listener : listeners) {
            try {
                listener.failTransition(from, to, event, context, cause);
            } catch (Exception e) {
                log.error("fail 监听器执行异常: {}", listener.getClass().getName(), e);
            }
        }
    }
}

