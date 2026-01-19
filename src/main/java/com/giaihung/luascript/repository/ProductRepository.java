/*
 * Ant Group
 * Copyright (c) 2004-2026 All Rights Reserved.
 */
package com.giaihung.luascript.repository;

import com.giaihung.luascript.model.Product;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

/**
 * @author mark.hungtruong
 * @version ProductRepository.java, v 0.1 2026年01月18日 8:48 AM mark.hungtruong
 */
@Repository
public interface ProductRepository extends CrudRepository<Product, String> {
    // Spring Data Redis provides all CRUD operations automatically
}