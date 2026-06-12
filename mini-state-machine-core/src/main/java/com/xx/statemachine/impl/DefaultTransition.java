package com.xx.statemachine.impl;

import com.xx.statemachine.core.Action;
import com.xx.statemachine.core.Guard;
import com.xx.statemachine.core.StateContext;
import com.xx.statemachine.core.Transition;
import lombok.Builder;
import lombok.Singular;

import java.util.List;

/**
 * 状态转换规则默认实现
 *
 * @param <S> 状态类型
 * @param <E> 事件类型
 */
@Builder
public class DefaultTransition<S, E> implements Transition<S, E> {

    /** 来源状态集合（支持多来源） */
    @Singular("source")
    private final List<S> sources;

    /** 触发事件 */
    private final E event;

    /** 目标状态 */
    private final S target;

    /** 守卫条件，为 null 时默认放行 */
    private final Guard<S, E> guard;

    /** 转换前动作 */
    private final Action<S, E> preAction;

    /** 主动作 */
    private final Action<S, E> action;

    /** 转换后动作 */
    private final Action<S, E> postAction;

    @Override
    public List<S> getSources() {
        return sources;
    }

    @Override
    public E getEvent() {
        return event;
    }

    @Override
    public S getTarget() {
        return target;
    }

    @Override
    public boolean isAllowed(StateContext<S, E> context) {
        if (guard == null) {
            return true;
        }
        return guard.evaluate(context);
    }

    @Override
    public void execute(StateContext<S, E> context) {
        if (preAction != null) {
            preAction.execute(context);
        }
        if (action != null) {
            action.execute(context);
        }
        if (postAction != null) {
            postAction.execute(context);
        }
    }
}
