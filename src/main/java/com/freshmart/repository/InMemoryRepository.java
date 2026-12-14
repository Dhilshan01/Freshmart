package com.freshmart.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Shared in-memory implementation of {@link Repository}.
 * Subclasses decide which Map implementation to use (createStore) and how
 * to read an entity's key (getId), so each repository gets the structure that
 * suits its data while the CRUD code is written once.
 *
 * @param <T> entity type
 */
public abstract class InMemoryRepository<T> implements Repository<T> {

    protected final Map<String, T> store = createStore();

    /** Factory method: the concrete map type (HashMap, TreeMap, LinkedHashMap...). */
    protected abstract Map<String, T> createStore();

    /** The unique key of an entity. */
    protected abstract String getId(T entity);

    @Override
    public void save(T entity) {
        store.put(normaliseKey(getId(entity)), entity);
    }

    @Override
    public Optional<T> findById(String id) {
        return id == null ? Optional.empty() : Optional.ofNullable(store.get(normaliseKey(id)));
    }

    @Override
    public List<T> findAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public boolean deleteById(String id) {
        return id != null && store.remove(normaliseKey(id)) != null;
    }

    @Override
    public boolean existsById(String id) {
        return id != null && store.containsKey(normaliseKey(id));
    }

    @Override
    public int count() {
        return store.size();
    }

    /** Keys are stored upper-case and trimmed so look-ups are case-insensitive. */
    protected String normaliseKey(String id) {
        return id.trim().toUpperCase();
    }
}
