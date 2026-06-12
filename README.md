# mini-state-machine

[![Maven Central](https://img.shields.io/maven-central/v/com.xx/mini-state-machine.svg)](https://search.maven.org/artifact/com.xx/mini-state-machine)
[![License](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)
[![Java](https://img.shields.io/badge/Java-21-orange.svg)](https://openjdk.org/projects/jdk/21/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.x-brightgreen.svg)](https://spring.io/projects/spring-boot)

一个轻量级、易扩展的 Java 状态机框架，支持作为 Spring Boot Starter 集成到任意项目中。

---

## 特性

- **轻量级**：无冗余依赖，核心代码简洁高效
- **类型安全**：基于泛型设计，状态与事件均支持自定义类型（枚举/字符串/整型等）
- **Builder 模式**：流式 API，直观定义状态转换规则
- **守卫条件（Guard）**：支持条件判断，满足条件才允许状态转换
- **动作回调（Action）**：转换前/后可执行自定义业务逻辑
- **Spring Boot Starter**：零配置自动接入 Spring 容器，开箱即用
- **线程安全**：状态机实例支持并发访问
- **可扩展**：持久化、监听器、分布式扩展点预留

---

## 快速开始

### 引入依赖

```xml
<dependency>
    <groupId>com.xx</groupId>
    <artifactId>mini-state-machine-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

### 定义状态与事件

```java
// 状态枚举
public enum OrderState {
    CREATED,    // 已创建
    PAID,       // 已支付
    SHIPPED,    // 已发货
    COMPLETED,  // 已完成
    CANCELLED   // 已取消
}

// 事件枚举
public enum OrderEvent {
    PAY,      // 支付
    SHIP,     // 发货
    COMPLETE, // 确认收货
    CANCEL    // 取消
}
```

### 构建状态机

```java
@Configuration
public class OrderStateMachineConfig {

    @Bean
    public StateMachine<OrderState, OrderEvent> orderStateMachine() {
        return StateMachineBuilder.<OrderState, OrderEvent>builder()
            .initialState(OrderState.CREATED)
            // 支付：已创建 -> 已支付
            .transition()
                .from(OrderState.CREATED)
                .on(OrderEvent.PAY)
                .to(OrderState.PAID)
                .action(ctx -> orderService.handlePayment(ctx))
                .and()
            // 发货：已支付 -> 已发货
            .transition()
                .from(OrderState.PAID)
                .on(OrderEvent.SHIP)
                .to(OrderState.SHIPPED)
                .guard(ctx -> warehouseService.hasStock(ctx.getTarget()))
                .action(ctx -> warehouseService.dispatch(ctx))
                .and()
            // 完成：已发货 -> 已完成
            .transition()
                .from(OrderState.SHIPPED)
                .on(OrderEvent.COMPLETE)
                .to(OrderState.COMPLETED)
                .and()
            // 取消：已创建/已支付 -> 已取消
            .transition()
                .fromAny(OrderState.CREATED, OrderState.PAID)
                .on(OrderEvent.CANCEL)
                .to(OrderState.CANCELLED)
                .and()
            .build();
    }
}
```

### 触发状态转换

```java
@Service
public class OrderService {

    @Autowired
    private StateMachine<OrderState, OrderEvent> orderStateMachine;

    public void pay(Order order) {
        StateContext<OrderState, OrderEvent> context = StateContext.<OrderState, OrderEvent>builder()
            .currentState(order.getState())
            .payload(order)
            .build();

        OrderState newState = orderStateMachine.fire(OrderEvent.PAY, context);
        order.setState(newState);
        orderRepository.save(order);
    }
}
```

---

## 核心概念

| 概念 | 说明 |
|------|------|
| **State**（状态） | 业务对象所处的阶段，可以是枚举、字符串等任意类型 |
| **Event**（事件） | 触发状态转换的动作 |
| **Transition**（转换） | 描述「在某状态下，收到某事件，转换到某状态」的规则 |
| **Guard**（守卫） | 转换的前置条件，返回 `false` 时拒绝转换 |
| **Action**（动作） | 状态转换时执行的回调逻辑（支持转换前/转换后） |
| **StateContext**（上下文） | 携带当前状态、触发事件、业务对象等信息 |
| **StateMachine**（状态机） | 核心接口，负责管理转换规则并处理事件 |

---

## 架构设计

```
mini-state-machine
├── core                          # 核心接口与模型
│   ├── StateMachine.java         # 状态机核心接口
│   ├── State.java                # 状态接口
│   ├── Transition.java           # 转换接口
│   ├── Guard.java                # 守卫条件接口
│   ├── Action.java               # 动作接口
│   └── StateContext.java         # 上下文对象
├── builder                       # Builder 构建器
│   ├── StateMachineBuilder.java  # 状态机构建器
│   └── TransitionBuilder.java   # 转换规则构建器
├── impl                          # 核心实现
│   ├── DefaultStateMachine.java  # 状态机默认实现
│   └── DefaultTransition.java   # 转换规则默认实现
├── exception                     # 异常定义
│   ├── StateMachineException.java
│   └── TransitionNotFoundException.java
└── autoconfigure                 # Spring Boot 自动配置
    ├── StateMachineAutoConfiguration.java
    └── StateMachineProperties.java
```

---

## 进阶用法

### 守卫条件（Guard）

```java
.transition()
    .from(OrderState.PAID)
    .on(OrderEvent.SHIP)
    .to(OrderState.SHIPPED)
    .guard(ctx -> {
        Order order = ctx.getPayload(Order.class);
        return order.getTotalAmount().compareTo(BigDecimal.ZERO) > 0;
    })
```

### 转换前后动作（Action）

```java
.transition()
    .from(OrderState.CREATED)
    .on(OrderEvent.PAY)
    .to(OrderState.PAID)
    .preAction(ctx -> log.info("开始处理支付，订单号：{}", ctx.getPayload(Order.class).getId()))
    .action(ctx -> paymentService.process(ctx.getPayload(Order.class)))
    .postAction(ctx -> notifyService.sendPaySuccess(ctx.getPayload(Order.class)))
```

### 监听器（Listener）

```java
@Component
public class OrderStateMachineListener implements StateMachineListener<OrderState, OrderEvent> {

    @Override
    public void onTransition(StateContext<OrderState, OrderEvent> context) {
        log.info("状态转换：{} --[{}]--> {}",
            context.getSource(), context.getEvent(), context.getTarget());
    }

    @Override
    public void onTransitionFailed(StateContext<OrderState, OrderEvent> context, Exception e) {
        log.error("状态转换失败：{}", e.getMessage());
    }
}
```

---

## 配置项

```yaml
mini-state-machine:
  # 是否开启详细日志
  verbose-log: false
  # 未找到转换规则时是否抛出异常（默认 true）
  throw-exception-on-not-found: true
```

---

## 模块说明

| 模块 | 说明 |
|------|------|
| `mini-state-machine-core` | 核心接口与实现，无 Spring 依赖，可独立使用 |
| `mini-state-machine-spring-boot-starter` | Spring Boot 自动配置模块，引入即用 |

---

## 环境要求

- Java 21+
- Maven 3.8+
- Spring Boot 3.x（使用 Starter 时）

---

## 路线图

- [x] 核心状态机引擎
- [x] Builder 流式 API
- [x] Guard 守卫条件
- [x] Action 动作回调
- [x] Spring Boot Starter 自动配置
- [ ] 状态机持久化（JPA / Redis）
- [ ] 可视化状态图导出（PlantUML / Mermaid）
- [ ] 分布式状态机支持
- [ ] Spring Boot 3 Actuator 监控端点

---

## 贡献

欢迎提交 Issue 和 PR！请先阅读 [贡献指南](CONTRIBUTING.md)。

---

## License

[MIT License](LICENSE) © 2026 xx
