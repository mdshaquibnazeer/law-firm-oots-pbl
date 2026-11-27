package com.lawfirm.model;

import java.io.Serializable;
import java.time.LocalDateTime;

/** Parent of every stored record: a stable id and timestamps (inheritance). */
public abstract class Entity implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    protected Entity(String id) {
        this.id = id;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = this.createdAt;
    }

    public String getId() { return id; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    protected void touch() { updatedAt = LocalDateTime.now(); }
}
