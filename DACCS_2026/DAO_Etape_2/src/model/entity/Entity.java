package model.entity;

/**
 * Contrat commun de tous les objets métiers (« object mapping » de la BD) :
 * chaque entité est identifiée par son id (clé primaire).
 */
public interface Entity {

    int getId();

    void setId(int id);
}
