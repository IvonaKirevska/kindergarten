package com.example.kindergarten.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "meal_entry")
public class MealEntry {
    public enum MealType {
        BREAKFAST, SNACK, LUNCH, AFTERNOON_SNACK
    }

    public enum AmountEaten {
        ALL, MOST, SOME, NONE
    }

    @Id
    @UuidGenerator
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "kindergarten_id", nullable = false)
    private Kindergarten kindergarten;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "child_id", nullable = false)
    private Child child;

    @Column(name = "eaten_at", nullable = false)
    private Instant eatenAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "meal_type", nullable = false)
    private MealType mealType;

    @Enumerated(EnumType.STRING)
    @Column(name = "amount_eaten", nullable = false)
    private AmountEaten amountEaten;

    @Column
    private String note;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private AppUser createdBy;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected MealEntry() {
    }

    public MealEntry(Kindergarten kindergarten, Child child, Instant eatenAt,
                     MealType mealType, AmountEaten amountEaten) {
        this.kindergarten = kindergarten;
        this.child = child;
        this.eatenAt = eatenAt;
        this.mealType = mealType;
        this.amountEaten = amountEaten;
    }

    public UUID getId() {
        return id;
    }

    public Kindergarten getKindergarten() {
        return kindergarten;
    }

    public Child getChild() {
        return child;
    }

    public Instant getEatenAt() {
        return eatenAt;
    }

    public MealType getMealType() {
        return mealType;
    }

    public AmountEaten getAmountEaten() {
        return amountEaten;
    }

    public void setAmountEaten(AmountEaten amountEaten) {
        this.amountEaten = amountEaten;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public AppUser getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(AppUser createdBy) {
        this.createdBy = createdBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
