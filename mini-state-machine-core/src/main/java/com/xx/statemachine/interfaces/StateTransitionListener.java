package com.xx.statemachine.interfaces;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * @author xiaoxuan
 * @version v1.0
 * @Description: 状态转化监听器
 * @Date: 2026/6/12 13:33
 */
@SuppressWarnings("unused")
public interface StateTransitionListener<S, E, C> {
    Logger log = LoggerFactory.getLogger(StateTransitionListener.class);

    default Boolean beforeTransition(S from, S to,E event, C context) {
        log.debug("[{}] 状态转换开始：{} --[{}]--> {}", context.getClass().getSimpleName(), from, event, to);
        return true;
    }

    default void successTransition(S from, S to,E event, C context) {
        log.debug("[{}] 状态转换成功：{} --[{}]--> {}", context.getClass().getSimpleName(), from, event, to);
    }

    default void failTransition(S from, S to,E event, C context, Exception cause) {
        log.debug("[{}] 状态转换失败：{} --[{}]--> {}", context.getClass().getSimpleName(), from, event, to);
    }
}
