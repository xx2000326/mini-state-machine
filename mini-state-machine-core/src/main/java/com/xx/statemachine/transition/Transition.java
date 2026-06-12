package com.xx.statemachine.transition;


import com.xx.statemachine.interfaces.Action;
import com.xx.statemachine.interfaces.Condition;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

import java.util.Objects;

/**
 * @author xiaoxuan
 * @version v1.0
 * @Description: 状态转换
 * @Date: 2026/6/12 14:01
 */
@Getter
@ToString
@EqualsAndHashCode(of = {"from", "to", "event"})
@SuppressWarnings("unused")
public class Transition<S, E, C> {
    private final S from;
    private final S to;
    private final E event;
    private Action<S, E, C> action;
    private Condition<S, E, C> condition;

    public Transition(S from, S to, E event) {
        this.from = Objects.requireNonNull(from, "源状态不能为空");
        this.to = Objects.requireNonNull(to, "目标状态不能为空");
        this.event = Objects.requireNonNull(event, "事件不能为空");
    }

    public Transition(S from, S to, E event, Action<S, E, C> action) {
        this(from, to, event);
        this.action = action;
    }

    public Transition(S from, S to, E event, Condition<S, E, C> condition) {
        this(from, to, event);
        this.condition = condition;
    }

    public Transition(S from, S to, E event, Action<S, E, C> action, Condition<S, E, C> condition) {
        this(from, to, event);
        this.action = action;
        this.condition = condition;
    }

    /**
     * 验证转换条件
     * @return boolean
     */
    public boolean validate(C context) {
        if (condition != null) {
            return condition.evaluate(from, to, event, context);
        }
        return true;
    }

    /**
     * 执行动作
     */
    public void execute(C context) {
        if (action != null) {
            action.execute(from, to, event, context);
        }
    }
}
