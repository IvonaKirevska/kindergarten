package com.example.kindergarten.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

@Embeddable
public class ParentChildId implements Serializable {
    @Column(name = "parent_id")
    private UUID parentId;

    @Column(name = "child_id")
    private UUID childId;

    protected ParentChildId() {
    }

    public ParentChildId(UUID parentId, UUID childId) {
        this.parentId = parentId;
        this.childId = childId;
    }

    public UUID getParentId() {
        return parentId;
    }

    public UUID getChildId() {
        return childId;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ParentChildId that)) {
            return false;
        }
        return Objects.equals(parentId, that.parentId)
                && Objects.equals(childId, that.childId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(parentId, childId);
    }
}
