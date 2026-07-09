-- Seed demo orders (H2). Product catalog is in-memory (InMemoryProductCatalog).

INSERT INTO orders (id, order_id, user_id, status, province, city, district, detail, postal_code,
                    total_amount, currency, created_at, paid_at, shipped_at, version)
VALUES
(1, 'order-001', 'user-001', 'PENDING_PAYMENT',
 '广东省', '深圳市', '南山区', '科技园路1号', '518000',
 10998.00, 'CNY', '2025-07-01T10:00:00Z', NULL, NULL, 0),
(2, 'order-002', 'user-001', 'PAID',
 '北京市', '北京市', '海淀区', '中关村大街2号', '100080',
 14999.00, 'CNY', '2025-06-28T14:30:00Z', '2025-06-28T14:35:00Z', NULL, 0),
(3, 'order-003', 'user-002', 'SHIPPED',
 '上海市', '上海市', '浦东新区', '陆家嘴环路100号', '200120',
 4799.00, 'CNY', '2025-06-25T09:00:00Z', '2025-06-25T09:10:00Z', '2025-06-26T08:00:00Z', 0),
(4, 'order-004', 'user-002', 'DELIVERED',
 '浙江省', '杭州市', '西湖区', '文三路500号', '310012',
 3298.00, 'CNY', '2025-06-20T11:00:00Z', '2025-06-20T11:05:00Z', '2025-06-21T10:00:00Z', 0),
(5, 'order-005', 'user-003', 'CANCELLED',
 '江苏省', '南京市', '鼓楼区', '中山路88号', '210008',
 2299.00, 'CNY', '2025-06-15T16:00:00Z', NULL, NULL, 0);

INSERT INTO order_items (order_id, order_item_id, product_id, product_name, unit_price, quantity)
VALUES
(1, 'item-001', 'product-001', 'iPhone 16 Pro', 8999.00, 1),
(1, 'item-002', 'product-002', 'AirPods Pro 2', 1999.00, 1),
(2, 'item-003', 'product-003', 'MacBook Pro 14', 14999.00, 1),
(3, 'item-004', 'product-004', 'iPad Air M2', 4799.00, 1),
(4, 'item-005', 'product-005', 'Apple Watch Ultra 2', 2999.00, 1),
(4, 'item-006', 'product-006', 'MagSafe 充电器', 299.00, 1),
(5, 'item-007', 'product-007', 'HomePod 2', 2299.00, 1);

-- Avoid IDENTITY collision with seeded primary keys
ALTER TABLE orders ALTER COLUMN id RESTART WITH 100;
