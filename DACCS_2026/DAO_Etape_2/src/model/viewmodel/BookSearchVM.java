package model.viewmodel;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * Critères de recherche d'un livre. null (ou chaîne vide) = critère ignoré.
 * title, authorLastName, authorFirstName, subjectName : LIKE.
 * maxPrice : prix inférieur ou égal.
 */
public class BookSearchVM implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer id;
    private String title;
    private String authorLastName;
    private String authorFirstName;
    private String subjectName;
    private BigDecimal maxPrice;

    public BookSearchVM() {
    }

    public BookSearchVM(Integer id, String title, String authorLastName,
                        String authorFirstName, String subjectName,
                        BigDecimal maxPrice) {
        this.id = id;
        this.title = title;
        this.authorLastName = authorLastName;
        this.authorFirstName = authorFirstName;
        this.subjectName = subjectName;
        this.maxPrice = maxPrice;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getAuthorLastName() { return authorLastName; }
    public void setAuthorLastName(String authorLastName) { this.authorLastName = authorLastName; }

    public String getAuthorFirstName() { return authorFirstName; }
    public void setAuthorFirstName(String authorFirstName) { this.authorFirstName = authorFirstName; }

    public String getSubjectName() { return subjectName; }
    public void setSubjectName(String subjectName) { this.subjectName = subjectName; }

    public BigDecimal getMaxPrice() { return maxPrice; }
    public void setMaxPrice(BigDecimal maxPrice) { this.maxPrice = maxPrice; }
}
