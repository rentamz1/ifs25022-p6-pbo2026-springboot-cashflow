package org.delcom.ifs25022springbootcashflow.adapter.repository;

import org.delcom.ifs25022springbootcashflow.domain.repository.IRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.function.BiConsumer;

public abstract class InMemoryRepository<T, ID> implements IRepository<T, ID> {
    protected final Map<ID, T> values = new LinkedHashMap<>();
    protected final AtomicInteger sequence = new AtomicInteger(0);
    private final Function<T, ID> idGetter;
    private final BiConsumer<T, ID> idSetter;

    protected InMemoryRepository(Function<T, ID> idGetter, BiConsumer<T, ID> idSetter) {
        this.idGetter = idGetter;
        this.idSetter = idSetter;
    }

    @SuppressWarnings("unchecked")
    protected void assignId(T entity) {
        ID id = idGetter.apply(entity);
        if (id == null) {
            ID generated = (ID) Integer.valueOf(sequence.incrementAndGet());
            idSetter.accept(entity, generated);
        }
    }

    @Override
    public T save(T entity) {
        ID id = idGetter.apply(entity);
        if (id == null) {
            id = (ID) Integer.valueOf(sequence.incrementAndGet());
            idSetter.accept(entity, id);
        }
        values.put(id, entity);
        return entity;
    }

    @Override
    public Optional<T> findById(ID id) {
        return Optional.ofNullable(values.get(id));
    }

    @Override
    public List<T> findAll() {
        return new ArrayList<>(values.values());
    }

    @Override
    public void deleteById(ID id) {
        values.remove(id);
    }

    public void clear() {
        values.clear();
        sequence.set(0);
    }
}
