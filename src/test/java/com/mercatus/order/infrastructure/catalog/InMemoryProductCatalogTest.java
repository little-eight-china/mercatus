package com.mercatus.order.infrastructure.catalog;

import com.mercatus.order.domain.exception.InsufficientStockException;
import com.mercatus.order.domain.valueobject.ProductId;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class InMemoryProductCatalogTest {

    @Test
    void deductAndReleaseStock() {
        InMemoryProductCatalog catalog = new InMemoryProductCatalog();
        ProductId id = ProductId.of("product-001");
        int before = catalog.requireProduct(id).availableStock();

        catalog.deductStock(id, 2);
        assertEquals(before - 2, catalog.requireProduct(id).availableStock());

        catalog.releaseStock(id, 2);
        assertEquals(before, catalog.requireProduct(id).availableStock());
    }

    @Test
    void deductFailsWhenInsufficient() {
        InMemoryProductCatalog catalog = new InMemoryProductCatalog();
        ProductId id = ProductId.of("product-001");
        int stock = catalog.requireProduct(id).availableStock();
        assertThrows(InsufficientStockException.class,
            () -> catalog.deductStock(id, stock + 1));
    }
}
