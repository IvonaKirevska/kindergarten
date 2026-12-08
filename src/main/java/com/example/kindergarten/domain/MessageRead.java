package com.example.kindergarten.domain;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(name = "message_read")
public class MessageRead {
    @EmbeddedId
    private MessageReadId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("messageId")
    @JoinColumn(name = "message_id", nullable = false)
    private Message message;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("userId")
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    @CreationTimestamp
    @Column(name = "read_at", nullable = false)
    private Instant readAt;

    protected MessageRead() {
    }

    public MessageRead(Message message, AppUser user) {
        this.message = message;
        this.user = user;
    }

    public MessageReadId getId() {
        return id;
    }

    public Message getMessage() {
        return message;
    }

    public AppUser getUser() {
        return user;
    }

    public Instant getReadAt() {
        return readAt;
    }
}
