package com.example.boardlink.data.model;

public class Board {
    private String id;
    private String name;
    private String family;
    private boolean isAvailable;

    public Board(String id, String name, String family, boolean isAvailable) {
        this.id = id;
        this.name = name;
        this.family = family;
        this.isAvailable = isAvailable;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getFamily() { return family; }
    public void setFamily(String family) { this.family = family; }

    public boolean isAvailable() { return isAvailable; }
    public void setAvailable(boolean available) { isAvailable = available; }
}
