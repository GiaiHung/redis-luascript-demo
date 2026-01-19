/*
 * Ant Group
 * Copyright (c) 2004-2026 All Rights Reserved.
 */
package com.giaihung.luascript.service;

import com.giaihung.luascript.model.Product;

import java.util.List;
import java.util.Optional;

/**
 * @author mark.hungtruong
 * @version ProductService.java, v 0.1 2026年01月18日 8:49 AM mark.hungtruong
 */
public interface ProductService {
    Product save(Product product);
    Optional<Product> findById(String id);
    List<Product> findAll();
    Product update(String id, Product product);
    void deleteById(String id);
    boolean existsById(String id);
    Product decreaseQuantityNormal(String id);
    Product decreaseQuantityWithLua(String id);
}