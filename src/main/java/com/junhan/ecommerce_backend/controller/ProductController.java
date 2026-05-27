package com.junhan.ecommerce_backend.controller;

import com.junhan.ecommerce_backend.entity.Product;
import com.junhan.ecommerce_backend.service.ProductService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import cn.dev33.satoken.stp.StpUtil;

@RestController
@RequestMapping("/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    public List<Product> getAllProducts() {
        return productService.getAllProducts();
    }

    @GetMapping("/{id}")
    public Product getProductById(@PathVariable Long id) {
        return productService.getProductById(id);
    }

    @PostMapping
    public Product createProduct(@RequestBody Product product) {
        StpUtil.checkLogin();
        StpUtil.checkRole("SELLER");
        return productService.createProduct(product);
    }

    @PutMapping("/{id}")
    public Product updateProduct(@PathVariable Long id, @RequestBody Product updatedProduct) {
        StpUtil.checkLogin();
        StpUtil.checkRole("SELLER");
        return productService.updateProduct(id, updatedProduct);
    }

    @DeleteMapping("/{id}")
    public void deleteProduct(@PathVariable Long id) {
        StpUtil.checkLogin();
        StpUtil.checkRole("SELLER");
        productService.deleteProduct(id);
    }
}