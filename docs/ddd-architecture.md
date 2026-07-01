# Mercatus MVP — DDD 架构设计方案

## 1. 限界上下文划分（Bounded Context）

```
┌─────────────────────────────────────────────────────────────────┐
│                        Mercatus System                        │
│                                                                 │
│  ┌──────────┐  ┌──────────┐  ┌──────────┐  ┌──────────────┐   │
│  │   用户    │  │   商品    │  │  购物车   │  │    订单      │   │
│  │ Context  │  │ Context  │  │ Context  │  │   Context    │   │
│  │          │  │          │  │          │  │              │   │
│  │ 注册/认证 │  │ 浏览/搜索 │  │ 加购/调整 │  │ 创建/支付    │   │
│  │ 个人信息  │  │ 库存管理  │  │ 合并/清空 │  │ 发货/取消    │   │
│  └────┬─────┘  └────┬─────┘  └────┬─────┘  └──────┬───────┘   │
│       │             │             │               │            │
│       │        上下文映射 (Context Map)            │            │
│       │             │             │               │            │
└───────┼─────────────┼─────────────┼───────────────┼────────────┘
```

### 1.1 上下文定义

| 限界上下文 | 包路径 | 核心职责 | 对外暴露的能力 |
|-----------|--------|---------|--------------|
| **UserContext** | `com.mercatus.user` | 用户注册、登录认证、个人信息管理 | 用户身份验证、用户基本信息查询 |
| **ProductContext** | `com.mercatus.product` | 商品 CRUD、库存增减、商品搜索 | 商品信息查询、库存扣减/释放 |
| **CartContext** | `com.mercatus.cart` | 购物车加购、数量调整、移除、清空 | 购物车快照读取 |
| **OrderContext** | `com.mercatus.order` | 下单、支付状态流转、发货、取消 | 订单状态查询 |

### 1.2 上下文映射关系

| 上游 (Upstream) | 下游 (Downstream) | 关系模式 | 说明 |
|----------------|-----------------|---------|------|
| ProductContext | CartContext | OHS/PL + ACL | 购物车加购时通过防腐层获取商品快照，不依赖商品实时价格 |
| ProductContext | OrderContext | OHS/PL + ACL | 下单时验证库存并扣减，通过防腐层隔离商品模型差异 |
| CartContext | OrderContext | OHS/PL | 下单时读取购物车快照生成订单项 |
| UserContext | OrderContext | OHS/PL | 下单时验证用户身份、获取收货地址 |
| OrderContext | CartContext | 事件驱动 | 订单创建成功后发布 `OrderCreated` 事件，CartContext 监听并清空购物车 |
| OrderContext | ProductContext | 事件驱动 | 订单取消后发布 `OrderCancelled` 事件，ProductContext 监听并释放库存 |

> **OHS/PL** = Open Host Service / Published Language
> **ACL** = Anticorruption Layer（防腐层）

---

## 2. 战术设计 — 领域模型识别

### 2.1 UserContext

```
User (Aggregate Root)
 ├── UserId (Value Object) — UUID 标识
 ├── Username (Value Object) — 含格式校验规则
 ├── Email (Value Object) — 含格式校验
 ├── Phone (Value Object) — 含格式校验
 ├── Password (Value Object) — 加密存储，不含明文
 └── Address (Value Object) — 收货地址，含省/市/区/详细地址/邮编
```

**设计理由：**
- Email/Phone 各自拥有格式不变式（invariant），封装为值对象后校验逻辑内聚，避免 User 聚合中出现散落的校验代码。
- Address 是不可变的地址快照，作为值对象天然合适——修改地址本质是替换为新值对象，而非原地修改。
- Password 封装加密逻辑，User 聚合根只暴露 `changePassword(rawPassword)` 方法，不暴露加密细节。

### 2.2 ProductContext

```
Product (Aggregate Root)
 ├── ProductId (Value Object)
 ├── ProductName (Value Object) — 含长度/敏感词校验
 ├── Description (Value Object)
 ├── Money (Value Object) — 价格，含币种+金额，封装精度运算
 ├── Stock (Value Object) — 库存数量，含非负不变式
 └── ProductStatus (Value Object) — 上架/下架
```

**设计理由：**
- Money 是 DDD 经典值对象——价格本身无独立身份，且需要封装金额精度（避免浮点陷阱）和币种一致性校验。
- MVP 阶段库存不独立为聚合，直接作为 Product 的属性，由 Product 聚合根保护其不变式（不能超卖）。`deductStock()` 方法内聚在 Product 中。
- 若后续库存成为独立关注点（如多仓库、预扣/确认分离），可拆分为独立的 Stock 聚合。

### 2.3 CartContext

```
Cart (Aggregate Root)
 ├── CartId (Value Object)
 ├── UserId (Value Object) — 所属用户
 └── CartItem (Entity) — 购物车项
      ├── CartItemId (Value Object)
      ├── ProductId (Value Object)
      ├── ProductName (Value Object) — 商品快照
      ├── Money (Value Object) — 加购时价格快照
      └── Quantity (Value Object) — 数量，含最小值/最大值不变式
```

**设计理由：**
- CartItem 是**实体**而非值对象：同一商品可能以不同规格加入购物车，需要靠 ID 区分；且数量会变化，具有可变状态。
- ProductName 和 Money 是**快照**——购物车不依赖商品上下文的实时价格，避免跨聚合强一致性依赖。用户结算时以订单创建时刻的商品价格为准。
- Quantity 封装为值对象，将"最小1件、最大99件"等业务规则内聚，而非散落在 Service 中。

### 2.4 OrderContext

```
Order (Aggregate Root)
 ├── OrderId (Value Object)
 ├── UserId (Value Object)
 ├── OrderStatus (Value Object) — 待支付/已支付/已发货/已完成/已取消
 ├── Address (Value Object) — 下单时地址快照，不可变
 ├── Money (Value Object) — 订单总金额
 ├── CreatedAt / PaidAt / ShippedAt (Value Object)
 └── OrderItem (Entity)
      ├── OrderItemId (Value Object)
      ├── ProductId (Value Object)
      ├── ProductName (Value Object) — 下单时快照
      ├── Money (Value Object) — 单价快照
      ├── Quantity (Value Object)
      └── Money (subtotal) — 小计，由单价×数量计算得出
```

**关键设计决策：**

| 决策 | 选择 | 理由 |
|------|------|------|
| Order 与 OrderItem 的关系 | Order 是聚合根，OrderItem 是实体 | OrderItem 没有独立生命周期，必须依附于 Order。外部只能通过 Order 操作 OrderItem |
| Address 的设计 | 值对象 | 下单后地址不可变，修改地址本质是替换为新值对象 |
| Money 的设计 | 值对象 | 封装金额精度运算，避免浮点陷阱；价格计算逻辑内聚 |
| OrderStatus 的设计 | 值对象 + 状态机 | 状态流转逻辑内聚在 Order 聚合根的方法中（`pay()`, `ship()`, `cancel()`），而非外部 Service 驱动 |
| 商品信息的存储 | 快照值对象 | 订单创建后商品价格/名称不应随商品变更而变化，必须保存快照 |

---

## 3. 核心领域事件（Domain Events）

### 3.1 事件清单

| 上下文 | 事件名称 | 触发时机 | 含义 |
|-------|---------|---------|------|
| User | `UserRegistered` | 用户注册成功 | 新用户入驻 |
| Product | `ProductCreated` | 商品上架 | 新商品可售 |
| Product | `StockDeducted` | 库存扣减成功 | 订单占用库存 |
| Product | `StockReleased` | 库存释放 | 订单取消归还库存 |
| Cart | `CartItemAdded` | 商品加入购物车 | — |
| Cart | `CartCleared` | 购物车清空 | 下单成功后触发 |
| Order | `OrderCreated` | 订单创建成功 | 用户下单 |
| Order | `OrderPaid` | 订单支付成功 | 支付回调确认 |
| Order | `OrderShipped` | 订单已发货 | 商家发货 |
| Order | `OrderDelivered` | 订单已送达 | 确认收货 |
| Order | `OrderCancelled` | 订单已取消 | 用户/系统取消 |

### 3.2 跨上下文联动

```
                    ┌─────────────────────────┐
                    │     OrderCreated         │
                    │  (订单已创建)             │
                    └───────┬────────┬─────────┘
                            │        │
              ┌─────────────▼──┐  ┌──▼──────────────┐
              │ ProductContext │  │   CartContext    │
              │ 扣减库存       │  │   清空购物车      │
              │ StockDeducted │  │   CartCleared    │
              └────────────────┘  └─────────────────┘

                    ┌─────────────────────────┐
                    │     OrderPaid            │
                    │  (订单已支付)             │
                    └───────────┬──────────────┘
                                │
                    ┌───────────▼──────────────┐
                    │  确认库存占用（如需）      │
                    │  触发发货流程准备          │
                    └──────────────────────────┘

                    ┌─────────────────────────┐
                    │   OrderCancelled         │
                    │  (订单已取消)             │
                    └───────────┬──────────────┘
                                │
                    ┌───────────▼──────────────┐
                    │   ProductContext          │
                    │   释放库存                │
                    │   StockReleased          │
                    └──────────────────────────┘
```

### 3.3 MVP 阶段事件机制建议

| 场景 | 一致性要求 | 实现方式 |
|------|-----------|---------|
| 下单 → 扣减库存 | **强一致**（库存扣减失败则下单失败） | 进程内同步调用（应用服务编排） |
| 下单 → 清空购物车 | 最终一致 | 进程内事件异步处理 |
| 支付成功 → 发货准备 | 最终一致 | 进程内事件异步处理 |
| 订单取消 → 释放库存 | 最终一致 | 进程内事件异步处理 |

> MVP 阶段采用**进程内事件总线**即可，无需引入 Kafka/RabbitMQ 等分布式消息中间件。
> 后续规模增长时，可平滑替换为消息队列，领域层代码无需修改。

---

## 4. 订单聚合 — Java 代码结构

### 4.1 包结构

```
com.mercatus.order/
├── domain/
│   ├── aggregate/
│   │   └── Order.java                    # 聚合根
│   ├── entity/
│   │   └── OrderItem.java                # 实体
│   ├── valueobject/
│   │   ├── OrderId.java                  # 订单 ID
│   │   ├── OrderStatus.java              # 订单状态 + 状态机
│   │   ├── Money.java                    # 金额（通用值对象）
│   │   └── Address.java                  # 收货地址
│   ├── event/
│   │   ├── DomainEvent.java              # 领域事件基类
│   │   ├── OrderCreatedEvent.java        # 订单已创建
│   │   ├── OrderPaidEvent.java           # 订单已支付
│   │   ├── OrderShippedEvent.java        # 订单已发货
│   │   ├── OrderDeliveredEvent.java      # 订单已送达
│   │   └── OrderCancelledEvent.java      # 订单已取消
│   ├── service/
│   │   └── OrderDomainService.java       # 领域服务
│   └── repository/
│       └── OrderRepository.java          # 仓储接口
├── application/
│   ├── service/
│   │   └── OrderApplicationService.java  # 应用服务（编排）
│   ├── dto/
│   │   ├── CreateOrderCommand.java       # 创建订单命令
│   │   └── OrderRepresentation.java      # 订单展示 DTO
│   └── event/
│       └── OrderEventHandler.java        # 事件处理器（跨上下文联动）
├── infrastructure/
│   ├── persistence/
│   │   ├── JpaOrderRepository.java       # 仓储实现（JPA）
│   │   └── OrderPO.java                  # 持久化对象（DO）
│   └── messaging/
│       └── DomainEventPublisherImpl.java # 事件发布实现
└── interfaces/
    └── rest/
        └── OrderController.java          # REST 接口
```

### 4.2 值对象 — Money

```java
package com.mercatus.order.domain.valueobject;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Money 值对象 — DDD 经典值对象，封装金额与币种。
 * 以 BigDecimal 存储金额（分为单位），避免浮点精度陷阱。
 * 所有金额运算必须通过此类型完成。
 */
public record Money(BigDecimal amount, String currency) {

    public Money {
        Objects.requireNonNull(amount, "amount must not be null");
        Objects.requireNonNull(currency, "currency must not be null");
        if (amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("money amount cannot be negative");
        }
    }

    public static Money of(long cents, String currency) {
        return new Money(BigDecimal.valueOf(cents, 2), currency);
    }

    public static Money ofYuan(double yuan, String currency) {
        return new Money(BigDecimal.valueOf(yuan).setScale(2, RoundingMode.HALF_UP), currency);
    }

    public static Money zero(String currency) {
        return new Money(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP), currency);
    }

    public boolean isZero() {
        return amount.compareTo(BigDecimal.ZERO) == 0;
    }

    public Money add(Money other) {
        requireSameCurrency(other);
        return new Money(amount.add(other.amount), currency);
    }

    public Money subtract(Money other) {
        requireSameCurrency(other);
        return new Money(amount.subtract(other.amount), currency);
    }

    public Money multiply(int factor) {
        return new Money(amount.multiply(BigDecimal.valueOf(factor)), currency);
    }

    private void requireSameCurrency(Money other) {
        if (!currency.equals(other.currency)) {
            throw new IllegalArgumentException(
                "currency mismatch: " + currency + " vs " + other.currency);
        }
    }
}
```

### 4.3 值对象 — Address

```java
package com.mercatus.order.domain.valueobject;

import java.util.Objects;

/**
 * Address 值对象 — 收货地址，不可变。
 * 下单时作为快照存入订单，后续地址变更不影响已下订单。
 */
public record Address(
    String province,
    String city,
    String district,
    String detail,
    String postalCode
) {
    public Address {
        Objects.requireNonNull(province, "province must not be null");
        Objects.requireNonNull(city, "city must not be null");
        Objects.requireNonNull(detail, "detail must not be null");
    }

    public String fullAddress() {
        return province + city + district + detail;
    }
}
```

### 4.4 值对象 — OrderId

```java
package com.mercatus.order.domain.valueobject;

import java.util.Objects;
import java.util.UUID;

/**
 * OrderId 值对象 — 订单唯一标识。
 */
public record OrderId(String value) {

    public OrderId {
        Objects.requireNonNull(value, "orderId must not be null");
    }

    public static OrderId generate() {
        return new OrderId(UUID.randomUUID().toString());
    }

    public static OrderId of(String value) {
        return new OrderId(value);
    }
}
```

### 4.5 值对象 — OrderStatus（含状态机）

```java
package com.mercatus.order.domain.valueobject;

import java.util.Map;
import java.util.Set;

/**
 * OrderStatus 值对象 — 订单状态，内嵌状态机规则。
 * 状态流转逻辑封装在此，而非散落在 Service 中。
 */
public enum OrderStatus {

    PENDING_PAYMENT("待支付"),
    PAID("已支付"),
    SHIPPED("已发货"),
    DELIVERED("已送达"),
    CANCELLED("已取消");

    private final String label;

    /**
     * 状态机：定义每个状态允许的合法转换。
     * Key = 当前状态, Value = 允许转换到的状态集合。
     */
    private static final Map<OrderStatus, Set<OrderStatus>> TRANSITIONS = Map.of(
        PENDING_PAYMENT, Set.of(PAID, CANCELLED),
        PAID,           Set.of(SHIPPED, CANCELLED),
        SHIPPED,        Set.of(DELIVERED),
        DELIVERED,      Set.of(),
        CANCELLED,      Set.of()
    );

    OrderStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    /**
     * 校验状态转换是否合法，不合法则抛出异常。
     * 由 Order 聚合根在业务方法中调用，保护状态不变式。
     */
    public OrderStatus transitionTo(OrderStatus target) {
        Set<OrderStatus> allowed = TRANSITIONS.get(this);
        if (allowed == null || !allowed.contains(target)) {
            throw new IllegalStateException(
                "invalid status transition: " + this.label + " -> " + target.label);
        }
        return target;
    }
}
```

### 4.6 实体 — OrderItem

```java
package com.mercatus.order.domain.entity;

import com.mercatus.order.domain.valueobject.Money;
import com.mercatus.order.domain.valueobject.OrderId;
import com.mercatus.order.domain.valueobject.OrderItemId;
import com.mercatus.order.domain.valueobject.ProductId;

import java.util.Objects;

/**
 * OrderItem 实体 — 订单项，依附于 Order 聚合根。
 * 没有独立生命周期，外部只能通过 Order 访问。
 */
public class OrderItem {

    private final OrderItemId orderItemId;
    private final ProductId productId;
    private final String productName;   // 商品名称快照
    private final Money unitPrice;      // 单价快照
    private final int quantity;

    // ========== 构造器 ==========

    OrderItem(OrderItemId orderItemId, ProductId productId,
              String productName, Money unitPrice, int quantity) {
        this.orderItemId = Objects.requireNonNull(orderItemId);
        this.productId = Objects.requireNonNull(productId);
        this.productName = Objects.requireNonNull(productName);
        this.unitPrice = Objects.requireNonNull(unitPrice);
        if (quantity <= 0) {
            throw new IllegalArgumentException("quantity must be positive");
        }
        this.quantity = quantity;
    }

    // ========== 业务方法 ==========

    /**
     * 计算小计 — 业务逻辑内聚在实体中。
     */
    public Money subtotal() {
        return unitPrice.multiply(quantity);
    }

    // ========== 访问器（只读） ==========

    public OrderItemId orderItemId() { return orderItemId; }
    public ProductId productId()     { return productId; }
    public String productName()      { return productName; }
    public Money unitPrice()         { return unitPrice; }
    public int quantity()            { return quantity; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof OrderItem that)) return false;
        return orderItemId.equals(that.orderItemId);
    }

    @Override
    public int hashCode() {
        return orderItemId.hashCode();
    }
}
```

### 4.7 聚合根 — Order

```java
package com.mercatus.order.domain.aggregate;

import com.mercatus.order.domain.entity.OrderItem;
import com.mercatus.order.domain.event.*;
import com.mercatus.order.domain.valueobject.*;

import java.time.Instant;
import java.util.*;

/**
 * Order 聚合根 — 订单领域的核心聚合。
 *
 * 充血模型：所有业务逻辑（计算总价、支付、发货、取消、修改地址）
 * 均内聚在聚合根的方法中，而非写在 Service 里。
 *
 * 聚合根的职责：
 * 1. 保护内部不变式（状态流转规则、金额一致性）
 * 2. 管理内部实体的生命周期
 * 3. 发布领域事件
 */
public class Order {

    // ========== 标识与状态 ==========
    private final OrderId orderId;
    private OrderStatus status;
    private final UserId userId;
    private Address shippingAddress;
    private Money totalAmount;
    private final Instant createdAt;
    private Instant paidAt;
    private Instant shippedAt;

    // ========== 内部实体集合 ==========
    private final List<OrderItem> items;

    // ========== 领域事件 ==========
    private final List<DomainEvent> domainEvents;

    // ========== 工厂方法 ==========

    /**
     * 创建订单 — 工厂方法，封装创建逻辑与不变式校验。
     *
     * @param userId     用户 ID
     * @param address    收货地址
     * @param itemInputs 订单项输入
     * @return 新创建的 Order 聚合根
     */
    public static Order create(UserId userId, Address address, List<OrderItemInput> itemInputs) {
        Objects.requireNonNull(userId, "userId must not be null");
        Objects.requireNonNull(address, "address must not be null");
        if (itemInputs == null || itemInputs.isEmpty()) {
            throw new IllegalArgumentException("order must contain at least one item");
        }

        Order order = new Order();
        order.orderId = OrderId.generate();
        order.status = OrderStatus.PENDING_PAYMENT;
        order.userId = userId;
        order.shippingAddress = address;
        order.createdAt = Instant.now();
        order.domainEvents = new ArrayList<>();
        order.items = new ArrayList<>();

        for (OrderItemInput input : itemInputs) {
            OrderItem item = new OrderItem(
                OrderItemId.generate(),
                input.productId(),
                input.productName(),
                input.unitPrice(),
                input.quantity()
            );
            order.items.add(item);
        }

        // 计算总金额 — 业务逻辑内聚在聚合根中
        order.totalAmount = order.calculateTotal();

        // 发布领域事件
        order.registerEvent(new OrderCreatedEvent(order.orderId, userId, order.totalAmount));

        return order;
    }

    // ========== 业务方法（充血模型核心） ==========

    /**
     * 支付 — 状态流转 + 业务校验 + 事件发布，全部内聚。
     */
    public void pay() {
        this.status = status.transitionTo(OrderStatus.PAID);
        this.paidAt = Instant.now();
        registerEvent(new OrderPaidEvent(orderId, userId, totalAmount));
    }

    /**
     * 发货 — 只有已支付状态才能发货。
     */
    public void ship() {
        this.status = status.transitionTo(OrderStatus.SHIPPED);
        this.shippedAt = Instant.now();
        registerEvent(new OrderShippedEvent(orderId, userId, shippingAddress));
    }

    /**
     * 确认收货。
     */
    public void deliver() {
        this.status = status.transitionTo(OrderStatus.DELIVERED);
        registerEvent(new OrderDeliveredEvent(orderId, userId));
    }

    /**
     * 取消订单 — 待支付和已支付状态均可取消。
     * 取消后发布事件，通知库存释放。
     */
    public void cancel() {
        this.status = status.transitionTo(OrderStatus.CANCELLED);
        registerEvent(new OrderCancelledEvent(orderId, userId, items));
    }

    /**
     * 修改收货地址 — 仅在待支付状态下允许修改。
     * 不可变值对象替换：创建新 Address 替换旧值。
     */
    public void changeShippingAddress(Address newAddress) {
        Objects.requireNonNull(newAddress, "address must not be null");
        if (status != OrderStatus.PENDING_PAYMENT) {
            throw new IllegalStateException("cannot change address after payment");
        }
        this.shippingAddress = newAddress;
    }

    // ========== 内部业务计算 ==========

    /**
     * 计算订单总金额 — 聚合根保护金额一致性不变式。
     * 总金额 = 所有 OrderItem 的 subtotal 之和。
     */
    private Money calculateTotal() {
        Money total = Money.zero(items.getFirst().unitPrice().currency());
        for (OrderItem item : items) {
            total = total.add(item.subtotal());
        }
        return total;
    }

    // ========== 领域事件管理 ==========

    private void registerEvent(DomainEvent event) {
        domainEvents.add(event);
    }

    public List<DomainEvent> domainEvents() {
        return Collections.unmodifiableList(domainEvents);
    }

    public void clearDomainEvents() {
        domainEvents.clear();
    }

    // ========== 访问器（只读） ==========

    public OrderId orderId()         { return orderId; }
    public OrderStatus status()      { return status; }
    public UserId userId()           { return userId; }
    public Address shippingAddress() { return shippingAddress; }
    public Money totalAmount()       { return totalAmount; }
    public Instant createdAt()       { return createdAt; }
    public Instant paidAt()          { return paidAt; }
    public Instant shippedAt()       { return shippedAt; }
    public List<OrderItem> items()   { return Collections.unmodifiableList(items); }

    // ========== 私有构造器（强制使用工厂方法） ==========

    private Order() {}
}
```

### 4.8 订单项输入记录（创建订单时的参数）

```java
package com.mercatus.order.domain.aggregate;

import com.mercatus.order.domain.valueobject.Money;
import com.mercatus.order.domain.valueobject.ProductId;

/**
 * 创建订单时传入的订单项参数。
 * 不属于领域模型，仅作为 Order.create() 的输入载体。
 */
public record OrderItemInput(
    ProductId productId,
    String productName,
    Money unitPrice,
    int quantity
) {}
```

### 4.9 领域事件基类与具体事件

```java
package com.mercatus.order.domain.event;

import java.time.Instant;

/**
 * 领域事件基类。
 */
public interface DomainEvent {
    Instant occurredAt();
}
```

```java
package com.mercatus.order.domain.event;

import com.mercatus.order.domain.valueobject.Money;
import com.mercatus.order.domain.valueobject.OrderId;
import com.mercatus.order.domain.valueobject.UserId;

import java.time.Instant;

public record OrderCreatedEvent(
    OrderId orderId,
    UserId userId,
    Money totalAmount,
    Instant occurredAt
) implements DomainEvent {

    public OrderCreatedEvent(OrderId orderId, UserId userId, Money totalAmount) {
        this(orderId, userId, totalAmount, Instant.now());
    }
}
```

```java
package com.mercatus.order.domain.event;

import com.mercatus.order.domain.valueobject.Money;
import com.mercatus.order.domain.valueobject.OrderId;
import com.mercatus.order.domain.valueobject.UserId;

import java.time.Instant;

public record OrderPaidEvent(
    OrderId orderId,
    UserId userId,
    Money totalAmount,
    Instant occurredAt
) implements DomainEvent {

    public OrderPaidEvent(OrderId orderId, UserId userId, Money totalAmount) {
        this(orderId, userId, totalAmount, Instant.now());
    }
}
```

```java
package com.mercatus.order.domain.event;

import com.mercatus.order.domain.valueobject.Address;
import com.mercatus.order.domain.valueobject.OrderId;
import com.mercatus.order.domain.valueobject.UserId;

import java.time.Instant;

public record OrderShippedEvent(
    OrderId orderId,
    UserId userId,
    Address shippingAddress,
    Instant occurredAt
) implements DomainEvent {

    public OrderShippedEvent(OrderId orderId, UserId userId, Address shippingAddress) {
        this(orderId, userId, shippingAddress, Instant.now());
    }
}
```

```java
package com.mercatus.order.domain.event;

import com.mercatus.order.domain.valueobject.OrderId;
import com.mercatus.order.domain.valueobject.UserId;

import java.time.Instant;

public record OrderDeliveredEvent(
    OrderId orderId,
    UserId userId,
    Instant occurredAt
) implements DomainEvent {

    public OrderDeliveredEvent(OrderId orderId, UserId userId) {
        this(orderId, userId, Instant.now());
    }
}
```

```java
package com.mercatus.order.domain.event;

import com.mercatus.order.domain.entity.OrderItem;
import com.mercatus.order.domain.valueobject.OrderId;
import com.mercatus.order.domain.valueobject.UserId;

import java.time.Instant;
import java.util.List;

public record OrderCancelledEvent(
    OrderId orderId,
    UserId userId,
    List<OrderItem> items,
    Instant occurredAt
) implements DomainEvent {

    public OrderCancelledEvent(OrderId orderId, UserId userId, List<OrderItem> items) {
        this(orderId, userId, items, Instant.now());
    }
}
```

### 4.10 仓储接口

```java
package com.mercatus.order.domain.repository;

import com.mercatus.order.domain.aggregate.Order;
import com.mercatus.order.domain.valueobject.OrderId;
import com.mercatus.order.domain.valueobject.UserId;

import java.util.List;
import java.util.Optional;

/**
 * Order 仓储接口 — 定义在领域层，实现在基础设施层。
 *
 * 仓储只负责聚合根的持久化与重建，不包含任何业务逻辑。
 * 仓储的入参和出参都是领域对象（聚合根/值对象），不暴露持久化细节。
 */
public interface OrderRepository {

    Order save(Order order);

    Optional<Order> findById(OrderId orderId);

    List<Order> findByUserId(UserId userId);
}
```

### 4.11 领域服务

```java
package com.mercatus.order.domain.service;

import com.mercatus.order.domain.aggregate.Order;
import com.mercatus.order.domain.aggregate.OrderItemInput;
import com.mercatus.order.domain.valueobject.Address;
import com.mercatus.order.domain.valueobject.UserId;

import java.util.List;

/**
 * OrderDomainService — 领域服务。
 *
 * 当业务逻辑不适合放在单个聚合根中时，使用领域服务。
 * 典型场景：跨聚合的协调逻辑、需要注入仓储/外部服务的领域逻辑。
 *
 * 注意：领域服务仍然是领域层的一部分，不依赖基础设施。
 */
public interface OrderDomainService {

    /**
     * 创建订单 — 协调库存校验与订单创建。
     *
     * 库存校验需要跨聚合（Product），因此放在领域服务中编排：
     * 1. 校验库存是否充足（调用 Product 上下文的防腐层接口）
     * 2. 创建 Order 聚合根
     * 3. 返回创建结果
     *
     * @param userId     用户 ID
     * @param address    收货地址
     * @param itemInputs 订单项输入
     * @return 创建成功的 Order 聚合根
     * @throws InsufficientStockException 库存不足时抛出
     */
    Order createOrder(UserId userId, Address address, List<OrderItemInput> itemInputs);
}
```

```java
package com.mercatus.order.domain.service;

/**
 * 库存不足异常 — 领域异常，属于领域层。
 */
public class InsufficientStockException extends RuntimeException {

    private final String productId;

    public InsufficientStockException(String productId) {
        super("insufficient stock for product: " + productId);
        this.productId = productId;
    }

    public String productId() {
        return productId;
    }
}
```

### 4.12 应用服务（编排层）

```java
package com.mercatus.order.application.service;

import com.mercatus.order.application.dto.CreateOrderCommand;
import com.mercatus.order.application.dto.OrderRepresentation;
import com.mercatus.order.domain.aggregate.Order;
import com.mercatus.order.domain.aggregate.OrderItemInput;
import com.mercatus.order.domain.event.DomainEvent;
import com.mercatus.order.domain.repository.OrderRepository;
import com.mercatus.order.domain.service.OrderDomainService;
import com.mercatus.order.domain.valueobject.OrderId;
import com.mercatus.order.domain.valueobject.UserId;
import com.mercatus.order.infrastructure.messaging.DomainEventPublisher;

import java.util.List;

/**
 * OrderApplicationService — 应用服务。
 *
 * 职责：编排领域对象完成用例，不包含业务逻辑。
 * 典型流程：
 *   1. 接收外部请求（Command/DTO）
 *   2. 转换为领域对象
 *   3. 调用领域服务/聚合根执行业务逻辑
 *   4. 持久化聚合根
 *   5. 发布领域事件
 *   6. 返回结果
 */
public class OrderApplicationService {

    private final OrderDomainService orderDomainService;
    private final OrderRepository orderRepository;
    private final DomainEventPublisher eventPublisher;

    public OrderApplicationService(OrderDomainService orderDomainService,
                                   OrderRepository orderRepository,
                                   DomainEventPublisher eventPublisher) {
        this.orderDomainService = orderDomainService;
        this.orderRepository = orderRepository;
        this.eventPublisher = eventPublisher;
    }

    /**
     * 创建订单用例。
     */
    public OrderId createOrder(CreateOrderCommand command) {
        // 1. DTO → 领域对象
        UserId userId = UserId.of(command.userId());
        Address address = new Address(
            command.province(), command.city(),
            command.district(), command.detail(), command.postalCode()
        );
        List<OrderItemInput> itemInputs = command.items().stream()
            .map(item -> new OrderItemInput(
                ProductId.of(item.productId()),
                item.productName(),
                Money.ofYuan(item.unitPrice(), "CNY"),
                item.quantity()
            ))
            .toList();

        // 2. 调用领域服务（内含库存校验 + 订单创建）
        Order order = orderDomainService.createOrder(userId, address, itemInputs);

        // 3. 持久化
        orderRepository.save(order);

        // 4. 发布领域事件
        publishEvents(order);

        return order.orderId();
    }

    /**
     * 支付用例。
     */
    public void payOrder(String orderId) {
        Order order = orderRepository.findById(OrderId.of(orderId))
            .orElseThrow(() -> new IllegalArgumentException("order not found: " + orderId));

        // 调用聚合根的业务方法
        order.pay();

        orderRepository.save(order);
        publishEvents(order);
    }

    /**
     * 发货用例。
     */
    public void shipOrder(String orderId) {
        Order order = orderRepository.findById(OrderId.of(orderId))
            .orElseThrow(() -> new IllegalArgumentException("order not found: " + orderId));

        order.ship();

        orderRepository.save(order);
        publishEvents(order);
    }

    /**
     * 取消订单用例。
     */
    public void cancelOrder(String orderId) {
        Order order = orderRepository.findById(OrderId.of(orderId))
            .orElseThrow(() -> new IllegalArgumentException("order not found: " + orderId));

        order.cancel();

        orderRepository.save(order);
        publishEvents(order);
    }

    /**
     * 查询订单。
     */
    public OrderRepresentation getOrder(String orderId) {
        Order order = orderRepository.findById(OrderId.of(orderId))
            .orElseThrow(() -> new IllegalArgumentException("order not found: " + orderId));
        return OrderRepresentation.from(order);
    }

    // ========== 内部方法 ==========

    private void publishEvents(Order order) {
        List<DomainEvent> events = order.domainEvents();
        eventPublisher.publishAll(events);
        order.clearDomainEvents();
    }
}
```

### 4.13 跨上下文事件处理器

```java
package com.mercatus.order.application.event;

import com.mercatus.order.domain.event.OrderCancelledEvent;
import com.mercatus.order.domain.event.OrderCreatedEvent;

/**
 * OrderEventHandler — 处理订单领域事件触发的跨上下文联动。
 *
 * 注意：此处理器属于应用层，负责跨上下文的协调。
 * 领域事件由领域层发布，应用层决定如何响应。
 */
public class OrderEventHandler {

    private final StockService stockService;       // ProductContext 的防腐层接口
    private final CartService cartService;         // CartContext 的防腐层接口

    public OrderEventHandler(StockService stockService, CartService cartService) {
        this.stockService = stockService;
        this.cartService = cartService;
    }

    /**
     * 订单创建 → 扣减库存（强一致，已在领域服务中同步完成，此处为兜底确认）
     * 订单创建 → 清空购物车（最终一致）
     */
    public void onOrderCreated(OrderCreatedEvent event) {
        // 清空购物车 — 最终一致
        cartService.clearCart(event.userId());
    }

    /**
     * 订单取消 → 释放库存（最终一致）
     */
    public void onOrderCancelled(OrderCancelledEvent event) {
        for (var item : event.items()) {
            stockService.releaseStock(item.productId(), item.quantity());
        }
    }
}
```

### 4.14 防腐层接口（ACL）

```java
package com.mercatus.order.application.service;

import com.mercatus.order.domain.valueobject.ProductId;
import com.mercatus.order.domain.valueobject.UserId;

/**
 * StockService — ProductContext 的防腐层接口。
 * 定义在 OrderContext 的应用层，隔离对商品上下文的直接依赖。
 */
public interface StockService {
    /**
     * 扣减库存（同步调用，强一致）
     * @return true 扣减成功, false 库存不足
     */
    boolean deductStock(ProductId productId, int quantity);

    /**
     * 释放库存（异步调用，最终一致）
     */
    void releaseStock(ProductId productId, int quantity);
}
```

```java
package com.mercatus.order.application.service;

import com.mercatus.order.domain.valueobject.UserId;

/**
 * CartService — CartContext 的防腐层接口。
 */
public interface CartService {
    void clearCart(UserId userId);
}
```

---

## 5. 关键设计原则总结

### 5.1 充血模型 vs 贫血模型

| 维度 | 贫血模型（反模式） | 充血模型（本方案） |
|------|-----------------|-----------------|
| 业务逻辑位置 | Service 层 | 聚合根/实体方法 |
| 状态变更方式 | `order.setStatus(PAID)` | `order.pay()` |
| 校验逻辑位置 | Service 层散落 | 值对象/聚合根内聚 |
| 总金额计算 | Service 中遍历计算 | `calculateTotal()` 内聚在 Order |
| 地址修改 | `order.setAddress(newAddr)` | `order.changeShippingAddress(newAddr)` |

### 5.2 聚合边界原则

- **跨聚合引用**：只通过 ID 引用，不持有其他聚合根的对象引用。Order 中存储 `UserId` 值对象，而非 `User` 实体。
- **事务边界**：一次事务只修改一个聚合根。跨聚合的联动通过领域事件实现最终一致性。
- **快照原则**：Order 中保存商品名称/价格的快照，不依赖 Product 聚合的实时状态。

### 5.3 分层职责

| 层 | 职责 | 不做什么 |
|----|------|---------|
| **Interfaces** | 接收 HTTP/gRPC 请求，参数校验，调用应用服务 | 不包含业务逻辑 |
| **Application** | 编排用例，DTO 转换，事件发布，事务管理 | 不包含业务规则 |
| **Domain** | 业务规则，领域模型，领域事件，仓储接口 | 不依赖任何基础设施 |
| **Infrastructure** | 仓储实现，消息发布，外部 API 调用 | 不包含业务逻辑 |
