package com.giaihung.luascript.impl;

import com.giaihung.luascript.model.Product;
import com.giaihung.luascript.repository.ProductRepository;
import com.giaihung.luascript.service.ProductService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Service
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    // private final RedisTemplate<String, Object> redisTemplate;
    private final StringRedisTemplate stringRedisTemplate;

    @Autowired
    public ProductServiceImpl(ProductRepository productRepository,
                              StringRedisTemplate stringRedisTemplate) {
        this.productRepository = productRepository;
        this.stringRedisTemplate = stringRedisTemplate;
    }

    // Normal decrease - NOT atomic, prone to race conditions
    @Override
    public Product decreaseQuantityNormal(String id) {
        Optional<Product> productOpt = productRepository.findById(id);
        if (productOpt.isPresent()) {
            Product product = productOpt.get();
            if (product.getQuantity() > 0) {
                product.setQuantity(product.getQuantity() - 1);
                return productRepository.save(product);
            } else {
                throw new RuntimeException("Cannot decrease quantity below zero for product: " + id);
            }
        }
        throw new RuntimeException("Product not found with id: " + id);
    }

    // Lua script decrease - ATOMIC operation (working with Redis Hashes)
    @Override
    public Product decreaseQuantityWithLua(String id) {
        String key = "products:" + id;

        // Lua script that works with Redis Hashes and returns just the updated product data
        String luaScript = """
            -- Check if the hash exists
            if redis.call('EXISTS', KEYS[1]) == 0 then
                return 'ERROR:NOT_FOUND'
            end
            
            -- Get the current quantity
            local current_quantity = redis.call('HGET', KEYS[1], 'quantity')
            if not current_quantity or tonumber(current_quantity) <= 0 then
                return 'ERROR:INSUFFICIENT_QUANTITY'
            end
            
            -- Decrease quantity by 1
            local new_quantity = tonumber(current_quantity) - 1
            redis.call('HSET', KEYS[1], 'quantity', new_quantity)
            
            -- Return success indicator
            return 'SUCCESS'
            """;

        DefaultRedisScript<String> script = new DefaultRedisScript<>();
        script.setScriptText(luaScript);
        script.setResultType(String.class);

        try {
            String result = stringRedisTemplate.execute(script, Collections.singletonList(key));

            if ("ERROR:NOT_FOUND".equals(result)) {
                throw new RuntimeException("Product not found with id: " + id);
            } else if ("ERROR:INSUFFICIENT_QUANTITY".equals(result)) {
                throw new RuntimeException("Cannot decrease quantity below zero for product: " + id);
            } else if (!"SUCCESS".equals(result)) {
                throw new RuntimeException("Unknown error executing Lua script: " + result);
            }

            // After successful update, fetch the updated product using Spring Data Redis
            return productRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Product not found after update: " + id));

        } catch (Exception e) {
            throw new RuntimeException("Error executing Lua script: " + e.getMessage(), e);
        }
    }

    @Override
    public Product save(Product product) {
        return productRepository.save(product);
    }

    @Override
    public Optional<Product> findById(String id) {
        return productRepository.findById(id);
    }

    @Override
    public List<Product> findAll() {
        Iterable<Product> products = productRepository.findAll();
        List<Product> productList = new ArrayList<>();
        products.forEach(productList::add);
        return productList;
    }

    @Override
    public Product update(String id, Product productDetails) {
        Optional<Product> existingProductOpt = productRepository.findById(id);
        if (existingProductOpt.isPresent()) {
            Product existingProduct = existingProductOpt.get();
            existingProduct.setName(productDetails.getName());
            existingProduct.setDescription(productDetails.getDescription());
            existingProduct.setPrice(productDetails.getPrice());
            existingProduct.setQuantity(productDetails.getQuantity());
            return productRepository.save(existingProduct);
        }
        throw new RuntimeException("Product not found with id: " + id);
    }

    @Override
    public void deleteById(String id) {
        productRepository.deleteById(id);
    }

    @Override
    public boolean existsById(String id) {
        return productRepository.existsById(id);
    }
}
