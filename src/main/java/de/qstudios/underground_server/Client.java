package de.qstudios.underground_server;

public class Client {
    private final String id;
    private String name;

    public Client(String id) {
        this.id = id;
        this.name = "null"; // Standardwert
    }

    public String getId() {
        return id;
    }

    public String id() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}