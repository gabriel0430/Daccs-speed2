package bspp;

import model.entity.Book;

import java.util.ArrayList;
import java.util.List;

/** Liste des livres répondant aux critères. */
public class ReponseSelectBook extends ReponseBase {

    private static final long serialVersionUID = 1L;

    private final ArrayList<Book> livres;

    public ReponseSelectBook(boolean ok, String message, List<Book> livres) {
        super(ok, message);
        this.livres = new ArrayList<>(livres);
    }

    public List<Book> getLivres() { return livres; }
}
