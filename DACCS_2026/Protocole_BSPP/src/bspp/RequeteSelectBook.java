package bspp;

import model.viewmodel.BookSearchVM;

/** SELECT_BOOK : critères de recherche de livres. */
public class RequeteSelectBook implements Requete {

    private static final long serialVersionUID = 1L;

    private final BookSearchVM criteres;

    public RequeteSelectBook(BookSearchVM criteres) {
        this.criteres = criteres;
    }

    public BookSearchVM getCriteres() { return criteres; }
}
