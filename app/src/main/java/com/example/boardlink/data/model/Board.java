package com.example.boardlink.data.model;

public class Board {
    private String id;
    private String name;
    private String family; // e.g., ESP32, STM32
    private String protocol; // e.g., Wi-Fi, BLE, UART
    private String status; // "available", "in-use", "maintenance", "archived"
    private String createdBy; // UID of admin who created this board
    private long createdAt; // Epoch milliseconds
    private long updatedAt; // Epoch milliseconds

    public Board() {
        // Required empty constructor for Firestore
    }

    public Board(String id, String name, String family, String protocol, String status) {
        this.id = id;
        this.name = name;
        this.family = family;
        this.protocol = protocol;
        this.status = status;
    }

    public Board(String id, String name, String family, String protocol, String status,
                 String createdBy, long createdAt, long updatedAt) {
        this.id = id;
        this.name = name;
        this.family = family;
        this.protocol = protocol;
        this.status = status;
        this.createdBy = createdBy;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getFamily() { return family; }
    public void setFamily(String family) { this.family = family; }

    public String getProtocol() { return protocol; }
    public void setProtocol(String protocol) { this.protocol = protocol; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }
}
