package com.example.kindergarten.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "notification_preference")
public class NotificationPreference {
    @Id
    @Column(name = "user_id")
    private UUID userId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "user_id")
    private AppUser user;

    @Column(name = "nap_ended", nullable = false)
    private boolean napEnded = true;

    @Column(name = "new_message", nullable = false)
    private boolean newMessage = true;

    @Column(name = "new_note", nullable = false)
    private boolean newNote = true;

    @Column(name = "new_photo", nullable = false)
    private boolean newPhoto = true;

    protected NotificationPreference() {
    }

    public NotificationPreference(AppUser user) {
        this.user = user;
    }

    public UUID getUserId() {
        return userId;
    }

    public AppUser getUser() {
        return user;
    }

    public boolean isNapEnded() {
        return napEnded;
    }

    public void setNapEnded(boolean napEnded) {
        this.napEnded = napEnded;
    }

    public boolean isNewMessage() {
        return newMessage;
    }

    public void setNewMessage(boolean newMessage) {
        this.newMessage = newMessage;
    }

    public boolean isNewNote() {
        return newNote;
    }

    public void setNewNote(boolean newNote) {
        this.newNote = newNote;
    }

    public boolean isNewPhoto() {
        return newPhoto;
    }

    public void setNewPhoto(boolean newPhoto) {
        this.newPhoto = newPhoto;
    }
}
