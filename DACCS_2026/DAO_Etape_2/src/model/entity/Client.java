package model.entity;

import java.io.Serializable;

public class Client implements Serializable, Entity {

    private static final long serialVersionUID = 1L;

    private int id;
    private String lastName;
    private String firstName;

    public Client() {
    }

    public Client(int id, String lastName, String firstName) {
        this.id = id;
        this.lastName = lastName;
        this.firstName = firstName;
    }

    public Client(String lastName, String firstName) {
        this.lastName = lastName;
        this.firstName = firstName;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }

    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }

    @Override
    public String toString() {
        return firstName + " " + lastName + " (n° " + id + ")";
    }
}
