package com.example.kindergarten.domain;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;

@Entity
@Table(name = "parent_child")
public class ParentChild {
    @EmbeddedId
    private ParentChildId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("parentId")
    @JoinColumn(name = "parent_id", nullable = false)
    private AppUser parent;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("childId")
    @JoinColumn(name = "child_id", nullable = false)
    private Child child;

    @Column
    private String relationship;

    protected ParentChild() {
    }

    public ParentChild(AppUser parent, Child child, String relationship) {
        this.parent = parent;
        this.child = child;
        this.relationship = relationship;
    }

    public ParentChildId getId() {
        return id;
    }

    public AppUser getParent() {
        return parent;
    }

    public Child getChild() {
        return child;
    }

    public String getRelationship() {
        return relationship;
    }

    public void setRelationship(String relationship) {
        this.relationship = relationship;
    }
}
