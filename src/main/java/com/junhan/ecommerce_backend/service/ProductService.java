package com.junhan.ecommerce_backend.service;

import cn.dev33.satoken.stp.StpUtil;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.junhan.ecommerce_backend.entity.Product;
import com.junhan.ecommerce_backend.repository.ProductRepository;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

@Service
public class ProductService {

    private static final String PRODUCT_CACHE_KEY = "products:all";

    private final ProductRepository productRepository;
    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    public ProductService(
            ProductRepository productRepository,
            StringRedisTemplate stringRedisTemplate,
            ObjectMapper objectMapper
    ) {
        this.productRepository = productRepository;
        this.stringRedisTemplate = stringRedisTemplate;
        this.objectMapper = objectMapper;
    }

    public List<Product> getAllProducts() {
        String cached = stringRedisTemplate.opsForValue().get(PRODUCT_CACHE_KEY);

        if (cached != null && !cached.isBlank()) {
            try {
                return objectMapper.readValue(cached, new TypeReference<List<Product>>() {});
            } catch (Exception e) {
                // 缓存坏了就忽略，继续查数据库
            }
        }

        List<Product> products = productRepository.findAll();

        try {
            String json = objectMapper.writeValueAsString(products);
            stringRedisTemplate.opsForValue().set(PRODUCT_CACHE_KEY, json, Duration.ofMinutes(10));
        } catch (Exception e) {
            // 缓存写失败不影响主流程
        }

        return products;
    }

    public Product getProductById(Long id) {
        Optional<Product> product = productRepository.findById(id);
        return product.orElseThrow(() -> new RuntimeException("Product not found"));
    }

    public Product createProduct(Product product) {
        Product saved = productRepository.save(product);
        stringRedisTemplate.delete(PRODUCT_CACHE_KEY); // 数据变了，删缓存
        return saved;
    }

    public Product updateProduct(Long id, Product updatedProduct) {
        Long currentUserId = StpUtil.getLoginIdAsLong();

        Product product = productRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Product not found"));
        if (!product.getSellerId().equals(currentUserId)) {
            throw new RuntimeException("You are not the owner of this product");
        }
        product.setSellerId(updatedProduct.getSellerId());
        product.setName(updatedProduct.getName());
        product.setDescription(updatedProduct.getDescription());
        product.setPrice(updatedProduct.getPrice());
        product.setStock(updatedProduct.getStock());

        Product saved = productRepository.save(product);
        stringRedisTemplate.delete(PRODUCT_CACHE_KEY); // 数据变了，删缓存
        return saved;
    }

    public void deleteProduct(Long id) {
        productRepository.deleteById(id);
        stringRedisTemplate.delete(PRODUCT_CACHE_KEY); // 数据变了，删缓存
    }
}