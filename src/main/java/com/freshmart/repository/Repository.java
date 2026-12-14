package com.freshmart.repository;

import java.util.List;
import java.util.Optional;

/**
 * Generic data-access contract. Services depend on this abstraction, so the
 * in-memory storage could later be replaced by a database without changing them.
 *
 * @param <T> entity type
 */
public interface Repository<T> {

    void save(T entity);

    Optional<T> findById(String id);

    List<T> findAll();

    boolean deleteById(String id);

    boolean existsById(String id);

    int count();
}
