package model.viewmodel;

import java.io.Serializable;

/** Critères de recherche d'un auteur : id, nom et prénom (LIKE). null = ignoré. */
public class AuthorSearchVM implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer id;
    private String lastName;
    private String firstName;

    public AuthorSearchVM() {
    }

    public AuthorSearchVM(Integer id, String lastName, String firstName) {
        this.id = id;
        this.lastName = lastName;
        this.firstName = firstName;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }

    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }
}
