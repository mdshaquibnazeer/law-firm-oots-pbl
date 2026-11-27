package com.lawfirm.store;

import com.lawfirm.exception.NotFoundException;
import com.lawfirm.model.Entity;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** Generic in-memory collection for any Entity type (generics). */
public class Repository<T extends Entity> implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String label;
    private final String prefix;
    private final Map<String, T> items = new LinkedHashMap<>();
    private int counter = 0;

    public Repository(String label, String prefix) { this.label = label; this.prefix = prefix; }

    public String nextId() { counter++; return String.format("%s-%04d", prefix, counter); }
    public T save(T item) { items.put(item.getId(), item); return item; }
    public T get(String id) {
        T item = id == null ? null : items.get(id.trim().toUpperCase());
        if (item == null) throw new NotFoundException(label, id);
        return item;
    }
    public void remove(String id) { items.remove(id); }
    public boolean exists(String id) { return id != null && items.containsKey(id.trim().toUpperCase()); }
    public List<T> all() { return new ArrayList<>(items.values()); }
    public List<T> filter(Predicate<T> test) { return items.values().stream().filter(test).collect(java.util.stream.Collectors.toList()); }
    public long count(Predicate<T> test) { return items.values().stream().filter(test).count(); }
}
