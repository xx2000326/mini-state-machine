# mini-state-machine

[![Maven Central](https://img.shields.io/maven-central/v/com.xx/mini-state-machine.svg)](https://search.maven.org/artifact/com.xx/mini-state-machine)
[![License](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)
[![Java](https://img.shields.io/badge/Java-21-orange.svg)](https://openjdk.org/projects/jdk/21/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.x-brightgreen.svg)](https://spring.io/projects/spring-boot)

一个轻量级、易扩展的 Java 状态机框架，支持作为 Spring Boot Starter 集成到任意项目中。

---

## 特性

- **轻量级**：核心无冗余依赖，可脱离 Spring 独立使用
- **类型安全**：基于泛型设计，状态与事件实现接口约束，编译期校验
- **模板方法**：继承 `AbstractStateMachine`，在 `doInit()` 中注册转换规则，结构清晰
- **Condition 守卫**：同一 `from+event` 支持多条转换规则按条件路由，冲突时快速失败
- **Action 回调**：转换成功后执行自定义业务逻辑
- **监听器机制**：`beforeTransition` 可拦截转换，`successTransition` / `failTransition` 感知结果
- **Spring Boot Starter**：注解驱动，零配置自动扫描、初始化、注册，开箱即用
- **Spring 事件桥接**：可选开启，状态转换结果自动发布为 `ApplicationEvent`
- **线程安全引擎**：状态机本身无状态，并发调用 `fire()` 安全；业务层需配合**状态乐观锁**保证端到端一致性

---

## 模块说明

| 模块 | 说明 |
|------|------|
| `mini-state-machine-core` | 核心接口与实现，无 Spring 依赖，可独立使用 |
| `mini-state-machine-spring-boot-starter` | Spring Boot 自动配置模块，引入即用 |

---

## 快速开始

### 1. 引入依赖

```xml
<dependency>
    <groupId>com.xx</groupId>
    <artifactId>mini-state-machine-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

> 若仅需核心能力（不依赖 Spring），可只引入 `mini-state-machine-core`。

---

### 2. 定义状态与事件

状态和事件分别实现 `State<S>` 和 `Event<E>` 接口（推荐使用枚举）：

```java
@Getter
@AllArgsConstructor
public enum OrderState implements State<OrderState> {
    CREATED("CREATED", "已创建"),
    PAID   ("PAID",    "已支付"),
    SHIPPED("SHIPPED", "已发货"),
    COMPLETED("COMPLETED", "已完成"),
    CANCELLED("CANCELLED", "已取消");

    private final String stateValue;
    private final String stateName;
}

@Getter
@AllArgsConstructor
public enum OrderEvent implements Event<OrderEvent> {
    PAY     ("PAY",      "支付"),
    SHIP    ("SHIP",     "发货"),
    COMPLETE("COMPLETE", "确认收货"),
    CANCEL  ("CANCEL",   "取消");

    private final String eventValue;
    private final String eventName;
}
```

---

### 3. 定义上下文

上下文实现 `StateContext<S>` 接口，用于携带当前状态及业务数据：

```java
@Getter
@AllArgsConstructor
public class OrderContext implements StateContext<OrderState> {
    private final OrderState currentState;
    private final Order order;   // 可携带任意业务对象
}
```

---

### 4. 定义状态机

继承 `AbstractStateMachine`，在 `doInit()` 中注册转换规则，并标注 `@StateMachines`：

```java
@StateMachines(name = "orderMachine")   // 注册到容器，name 为全局唯一标识
public class OrderStateMachine extends AbstractStateMachine<OrderState, OrderEvent, OrderContext> {

    public OrderStateMachine() {
        super(OrderState.CREATED, "orderMachine");
    }

    @Override
    protected void doInit() {
        // 无条件转换
        addTransition(OrderState.CREATED,  OrderState.PAID,      OrderEvent.PAY);
        addTransition(OrderState.PAID,     OrderState.SHIPPED,   OrderEvent.SHIP);
        addTransition(OrderState.SHIPPED,  OrderState.COMPLETED, OrderEvent.COMPLETE);
        addTransition(OrderState.CREATED,  OrderState.CANCELLED, OrderEvent.CANCEL);
        addTransition(OrderState.PAID,     OrderState.CANCELLED, OrderEvent.CANCEL);

        // 带 Condition 的条件转换（同一 from+event 按条件路由）
        Condition<OrderState, OrderEvent, OrderContext> vipCondition =
                (from, to, event, ctx) -> ctx.getOrder().isVip();
        addTransition(OrderState.PAID, OrderState.SHIPPED, OrderEvent.SHIP, vipCondition);

        // 带 Action 的转换
        Action<OrderState, OrderEvent, OrderContext> notifyAction =
                (from, to, event, ctx) -> notifyService.send(ctx.getOrder());
        addTransition(OrderState.SHIPPED, OrderState.COMPLETED, OrderEvent.COMPLETE, notifyAction);
    }

    @Override
    public OrderContext getContext(Map<String, Object> contextMap) {
        return new OrderContext(
                (OrderState) contextMap.get("state"),
                (Order) contextMap.get("order")
        );
    }
}
```

---

### 5. 注册监听器（可选）

实现 `StateTransitionListener` 接口并标注 `@StateMachineListener`，Starter 会自动绑定到对应状态机：

```java
@Component
@StateMachineListener("orderMachine")   // 与 @StateMachines(name) 对应
public class OrderTransitionListener
        implements StateTransitionListener<OrderState, OrderEvent, OrderContext> {

    @Override
    public Boolean beforeTransition(OrderState from, OrderState to,
                                    OrderEvent event, OrderContext ctx) {
        log.info("准备转换：{} --[{}]--> {}", from, event, to);
        return true;  // 返回 false 可拦截此次转换
    }

    @Override
    public void successTransition(OrderState from, OrderState to,
                                  OrderEvent event, OrderContext ctx) {
        log.info("转换成功：{} --[{}]--> {}", from, event, to);
    }

    @Override
    public void failTransition(OrderState from, OrderState to,
                               OrderEvent event, OrderContext ctx, Exception cause) {
        log.error("转换失败：{} --[{}]--> {}，原因：{}", from, event, to, cause.getMessage());
    }
}
```

---

### 6. 触发状态转换

通过 `StateMachineRegistry` 获取状态机并触发事件：

```java
@Service
@RequiredArgsConstructor
public class OrderService {

    private final StateMachineRegistry registry;
    private final OrderRepository orderRepository;

    public void pay(Long orderId) {
        Order order = orderRepository.findById(orderId);

        // 获取状态机
        AbstractStateMachine<OrderState, OrderEvent, OrderContext> machine =
                registry.getStateMachine("orderMachine");

        // 触发状态转换，返回新状态
        OrderState newState = machine.fire(
                OrderEvent.PAY,
                new OrderContext(order.getState(), order)
        );

        // 持久化新状态（建议配合状态乐观锁，见下文）
        order.setState(newState);
        orderRepository.save(order);
    }
}
```

---

## 配置项

```yaml
mini-state-machine:
  # 是否将状态转换结果自动发布为 Spring ApplicationEvent（默认 false）
  # 开启后可用 @EventListener(StateTransitionEvent.class) 监听，无需实现监听器接口
  enable-spring-events: false
```

---

## 核心概念

| 概念 | 接口/类 | 说明 |
|------|---------|------|
| **State** | `State<S>` | 业务状态，实现 `getStateValue()` / `getStateName()` |
| **Event** | `Event<E>` | 触发转换的事件，实现 `getEventValue()` / `getEventName()` |
| **StateContext** | `StateContext<S>` | 携带当前状态及业务数据，每次 `fire()` 时传入 |
| **Transition** | `Transition<S,E,C>` | 转换规则：`from + event → to`，可附加 Condition / Action |
| **Condition** | `Condition<S,E,C>` | 转换守卫，返回 `false` 时拒绝本条规则，路由到下一条 |
| **Action** | `Action<S,E,C>` | 转换成功时执行的回调逻辑 |
| **StateTransitionListener** | `StateTransitionListener<S,E,C>` | 监听 before / success / fail 三个时机 |
| **StateMachineRegistry** | `StateMachineRegistry` | 状态机注册中心，按 name 存取状态机实例 |

---

## 架构设计

```
mini-state-machine
├── mini-state-machine-core                      # 纯 Java 核心，无 Spring 依赖
│   ├── interfaces/
│   │   ├── State.java                           # 状态接口
│   │   ├── Event.java                           # 事件接口
│   │   ├── StateContext.java                    # 上下文接口
│   │   ├── Condition.java                       # 守卫条件接口
│   │   ├── Action.java                          # 动作接口
│   │   └── StateTransitionListener.java         # 监听器接口
│   ├── abstracts/
│   │   └── AbstractStateMachine.java            # 状态机抽象基类（核心引擎）
│   ├── transition/
│   │   └── Transition.java                      # 转换规则实体
│   ├── registry/
│   │   └── StateMachineRegistry.java            # 状态机注册中心
│   ├── annotations/
│   │   ├── StateMachines.java                   # 标注状态机 Bean
│   │   └── StateMachineListener.java            # 标注监听器 Bean
│   └── exception/
│       └── StateMachineException.java           # 统一异常
│
└── mini-state-machine-spring-boot-starter       # Spring Boot 自动配置
    ├── autoconfigure/
    │   ├── StateMachineAutoConfiguration.java   # 自动配置入口
    │   └── StateMachineProperties.java          # 配置属性
    ├── processor/
    │   └── StateMachinePostProcessor.java       # 容器启动后自动扫描、init()、绑定监听器
    └── event/
        ├── StateTransitionEvent.java            # Spring 转换事件
        └── SpringEventPublisherListener.java    # 桥接监听器 → ApplicationEvent
```

---

## 线程安全与并发控制

### 状态机引擎是无状态的

`AbstractStateMachine` 本身**不存储任何业务实体的状态**，`fire()` 接收 `StateContext`（含当前状态）进来，返回新状态出去，本质是一个纯函数。`transitions` 规则表在 `init()` 后只读，底层使用 `ConcurrentHashMap` + `CopyOnWriteArrayList`，**多线程并发调用 `fire()` 完全安全**。

### 业务层必须配合状态乐观锁

真正的并发危险在于**读-判断-写**三步之间的空隙：

```
线程1：读订单 → state=CREATED → fire(PAY) → 准备写 state=PAID
线程2：读订单 → state=CREATED → fire(PAY) → 准备写 state=PAID
                                                      ↑ 两者都能通过状态机，订单被支付两次
```

推荐用**状态本身作为天然乐观锁**，在 SQL 的 WHERE 条件中校验原始状态：

```sql
-- 只有当 state 仍为预期值时才更新，否则影响行数为 0
UPDATE orders
SET state = 'PAID'
WHERE id = ? AND state = 'CREATED'
```

```java
// MyBatis Mapper
@Update("UPDATE orders SET state = #{newState} " +
        "WHERE id = #{id} AND state = #{expectedState}")
int compareAndSwapState(@Param("id") Long id,
                        @Param("expectedState") String expectedState,
                        @Param("newState") String newState);

// 业务层
public void pay(Long orderId) {
    Order order = orderRepository.findById(orderId);
    OrderState currentState = order.getState();

    // 状态机计算新状态
    OrderState newState = machine.fire(OrderEvent.PAY, new OrderContext(currentState, order));

    // 用原始状态做 CAS，影响行数为 0 说明发生了并发竞争
    int affected = orderMapper.compareAndSwapState(orderId, currentState.name(), newState.name());
    if (affected == 0) {
        throw new StateMachineException("订单状态已变更，请刷新后重试");
    }
}
```

> **与 `@Version` 对比**：`@Version` 感知行的任意字段变更；状态乐观锁只感知状态变化，对状态机场景语义更精准，且无需额外字段。

---

### ⚠️ ABA 问题：环形状态机需引入版本号

当状态机存在**环形流转**时（如 `RUNNING → PAUSED → RUNNING`），仅靠状态做 CAS 会产生 ABA 问题：

```
线程1：读到 state=RUNNING → 准备转 PAUSED（尚未写入）
线程2：RUNNING → PAUSED → RUNNING（已完成两次转换）
线程1：执行 WHERE state=RUNNING → 成功！但实际已经历了一轮完整循环
```

**解决方案：加 `version` 版本号字段**，每次状态转换时版本号 +1：

```sql
-- 同时校验状态和版本号，彻底消除 ABA
UPDATE orders
SET state = ?, version = version + 1
WHERE id = ? AND state = ? AND version = ?
```

```java
// 同时传入 expectedState 和 expectedVersion 做双重校验
int affected = orderMapper.compareAndSwapStateWithVersion(
        orderId,
        currentState.name(), newState.name(),
        currentVersion         // 期望的版本号
);
```

| 场景 | 推荐方案 |
|------|---------|
| 单向流转（订单、审批流等） | **状态乐观锁**（无需额外字段，语义清晰） |
| 环形/可逆状态机 | **状态 + version 双重校验**（彻底防 ABA） |
| 多字段并发修改 | `@Version` 通用乐观锁 |

---

## 环境要求

- Java 21+
- Maven 3.8+
- Spring Boot 3.x（使用 Starter 时）

---

## 路线图

- [x] 核心状态机引擎（AbstractStateMachine + Condition + Action）
- [x] 监听器机制（before / success / fail 三时机）
- [x] Spring Boot Starter 自动配置（扫描、init、绑定监听器、Registry）
- [x] Spring ApplicationEvent 桥接（可选开启）
- [ ] 状态乐观锁工具类封装（开箱即用的 CAS 更新支持）
- [ ] 状态机可视化导出（Mermaid 流程图）
- [ ] 分布式状态机支持（Redis 持久化 + 分布式锁）
- [ ] Spring Boot Actuator 监控端点

---

## 贡献

欢迎提交 Issue 和 PR！请先阅读 [贡献指南](CONTRIBUTING.md)。

---

## License

[MIT License](LICENSE) © 2026 xx
