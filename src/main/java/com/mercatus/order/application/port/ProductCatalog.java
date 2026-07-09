package com.mercatus.order.application.port;

import com.mercatus.order.domain.valueobject.ProductId;

/**
 * Anticorruption layer toward ProductContext.
 * OrderContext never trusts client-supplied price or product name.
 */
public interface ProductCatalog {

    ProductSnapshot requireProduct(ProductId productId);

    void deductStock(ProductId productId, int quantity);

    void releaseStock(ProductId productId, int quantity);
}
