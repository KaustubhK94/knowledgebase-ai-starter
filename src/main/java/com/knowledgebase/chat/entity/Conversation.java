package com.knowledgebase.chat.entity;


import jakarta.persistence.*;
import java.time.LocalDateTime;


@Entity
@Table(name="Conversations")

public class Conversation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    public Conversation(String title){
        this.title = title;
        this.createdAt = LocalDateTime.now();
    }

    public Long getID(){
        return id;
    }

    public void setID(long id){
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}

