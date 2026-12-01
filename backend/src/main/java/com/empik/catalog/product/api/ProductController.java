package com.empik.catalog.product.api;

import com.empik.catalog.product.api.dto.ProductListItem;
import com.empik.catalog.product.api.dto.ProductResponse;
import com.empik.catalog.product.api.dto.ProductWriteRequest;
import com.empik.catalog.product.application.ProductFilterFactory;
import com.empik.catalog.product.application.ProductQueryService;
import com.empik.catalog.product.application.ProductService;
import com.empik.catalog.product.domain.ProductStatus;
import com.empik.catalog.shared.Page;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService products;
    private final ProductQueryService queries;

    public ProductController(ProductService products, ProductQueryService queries) {
        this.products = products;
        this.queries = queries;
    }

    @GetMapping
    public Page<ProductListItem> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) ProductStatus status,
            @RequestParam(required = false) UUID attrId,
            @RequestParam(required = false) UUID dictValueId,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) String order,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        var filter = ProductFilterFactory.normalize(
                q, categoryId, status, attrId, dictValueId, sort, order, page, size);
        return queries.list(filter).map(ProductListItem::from);
    }

    @GetMapping("/{id}")
    public ProductResponse get(@PathVariable UUID id) {
        return ProductResponse.from(queries.detail(queries.get(id)));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse create(@RequestBody ProductWriteRequest body) {
        return ProductResponse.from(queries.detail(products.create(body.toCommand(false))));
    }

    @PutMapping("/{id}")
    public ProductResponse update(@PathVariable UUID id, @RequestBody ProductWriteRequest body) {
        return ProductResponse.from(queries.detail(products.update(id, body.toCommand(true))));
    }
}
