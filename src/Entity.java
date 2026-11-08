package com.team.auction.model;
import java.io.Serializable;
import java.time.LocalDateTime;

public class Entity implements Serializable{
    public static final long SerializableUID = 1L;

    protected String id;
    protected LocalDateTime createdAt;

    public Entity(){
        this.createdAt = LocalDateTime.now;
    }

    public Entity (String id) {
        this.id = id;
        if (createdAt != null) {
            this.createdAt = createdAt;
        } else {
            this.createdAt = LocalDateTime.now();
        }

    }

    public void getID(){
        return id;
    }

    public void setID(){
        this.id = id;
    }

    public LocalDateTime getCreatedAt(){
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt){
        this.createdAt = createdAt;
    }
    
}
