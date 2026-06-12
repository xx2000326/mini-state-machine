package com.xx.statemachine.autoconfigure;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * mini-state-machine 配置属性
 */
@Data
@ConfigurationProperties(prefix = "mini-state-machine")
public class StateMachineProperties {

    /**
     * 是否开启详细日志（调试模式）
     */
    private boolean verboseLog = false;

    /**
     * 未找到转换规则时是否抛出异常（默认 true）
     * 设为 false 时，无匹配规则将静默返回当前状态
     */
    private boolean throwExceptionOnNotFound = true;
}
