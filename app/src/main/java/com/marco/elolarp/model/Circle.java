package com.marco.elolarp.model;

public class Circle {
    private long circleId;
    private String name;
    private long createdAt;

    public Circle(long circleId, String name, long createdAt) {
        this.circleId = circleId;
        this.name = name;
        this.createdAt = createdAt;
    }

    public long getCircleId() {
        return circleId;
    }

    public void setCircleId(long circleId) {
        this.circleId = circleId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }
}
