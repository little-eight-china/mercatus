package com.mercatus.order.infrastructure.catalog;

import com.mercatus.order.application.port.ProductCatalog;
import com.mercatus.order.application.port.ProductSnapshot;
import com.mercatus.order.domain.exception.InsufficientStockException;
import com.mercatus.order.domain.exception.ProductNotFoundException;
import com.mercatus.order.domain.valueobject.Money;
import com.mercatus.order.domain.valueobject.ProductId;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory ProductContext stand-in for MVP.
 * Owns authoritative price and stock; OrderContext must not trust client prices.
 */
@Component
public class InMemoryProductCatalog implements ProductCatalog {

    private final Map<String, MutableProduct> products = new ConcurrentHashMap<>();

    public InMemoryProductCatalog() {
        seed("product-001", "iPhone 16 Pro", "8999.00", 50);
        seed("product-002", "AirPods Pro 2", "1999.00", 100);
        seed("product-003", "MacBook Pro 14", "14999.00", 20);
        seed("product-004", "iPad Air M2", "4799.00", 40);
        seed("product-005", "Apple Watch Ultra 2", "2999.00", 30);
        seed("product-006", "MagSafe 充电器", "299.00", 200);
        seed("product-007", "HomePod 2", "2299.00", 25);
    }

    private void seed(String id, String name, String priceYuan, int stock) {
        products.put(id, new MutableProduct(id, name, Money.ofYuan(priceYuan, "CNY"), stock));
    }

    @Override
    public ProductSnapshot requireProduct(ProductId productId) {
        MutableProduct product = products.get(productId.value());
        if (product == null) {
            throw new ProductNotFoundException(productId.value());
        }
        return product.snapshot();
    }

    @Override
    public void deductStock(ProductId productId, int quantity) {
        MutableProduct product = products.get(productId.value());
        if (product == null) {
            throw new ProductNotFoundException(productId.value());
        }
        synchronized (product) {
            if (product.stock < quantity) {
                throw new InsufficientStockException(productId.value());
            }
            product.stock -= quantity;
        }
    }

    @Override
    public void releaseStock(ProductId productId, int quantity) {
        MutableProduct product = products.get(productId.value());
        if (product == null) {
            return;
        }
        synchronized (product) {
            product.stock += quantity;
        }
    }

    private static final class MutableProduct {
        private final String id;
        private final String name;
        private final Money unitPrice;
        private int stock;

        private MutableProduct(String id, String name, Money unitPrice, int stock) {
            this.id = id;
            this.name = name;
            this.unitPrice = unitPrice;
            this.stock = stock;
        }

        private ProductSnapshot snapshot() {
            return new ProductSnapshot(ProductId.of(id), name, unitPrice, stock);
        }
    }
}
