package model.dao;

import model.entity.Book;
import model.viewmodel.BookSearchVM;

import java.io.IOException;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class BookDAO {

    private static BookDAO instance;
    private final Connection connection;

    private BookDAO() throws IOException, SQLException {
        connection = ConnectDB.getInstance().getConnection();
    }

    // Une seule instance de BookDAO
    public static synchronized BookDAO getInstance()
            throws IOException, SQLException {

        if (instance == null) {
            instance = new BookDAO();
        }

        return instance;
    }

    private static final String COLUMNS =
            "b.id, b.author_id, b.subject_id, b.title, b.isbn, "
          + "b.page_count, b.stock_quantity, b.price, b.publish_year, "
          + "CONCAT(a.first_name, ' ', a.last_name) AS author_name, "
          + "s.name AS subject_name";

    private static final String FROM_JOIN =
            " FROM books b "
          + "JOIN authors a ON b.author_id = a.id "
          + "JOIN subjects s ON b.subject_id = s.id";

    private Book map(ResultSet result) throws SQLException {
        Book book = new Book(
                result.getInt("id"),
                result.getInt("author_id"),
                result.getInt("subject_id"),
                result.getString("title"),
                result.getString("isbn"),
                result.getInt("page_count"),
                result.getInt("stock_quantity"),
                result.getBigDecimal("price"),
                result.getInt("publish_year")
        );
        book.setAuthorName(result.getString("author_name"));
        book.setSubjectName(result.getString("subject_name"));
        return book;
    }

    // CREATE : ajouter un livre (retourne -1 si échec, par exemple auteur inexistant)
    public int insert(Book book) throws SQLException {

        String sql = "INSERT INTO books (author_id, subject_id, title, isbn, "
                + "page_count, stock_quantity, price, publish_year) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        synchronized (connection) {
            try (PreparedStatement statement =
                         connection.prepareStatement(
                                 sql, Statement.RETURN_GENERATED_KEYS)) {

                statement.setInt(1, book.getAuthorId());
                statement.setInt(2, book.getSubjectId());
                statement.setString(3, book.getTitle());
                statement.setString(4, book.getIsbn());
                statement.setInt(5, book.getPageCount());
                statement.setInt(6, book.getStockQuantity());
                statement.setBigDecimal(7, book.getPrice());
                statement.setInt(8, book.getPublishYear());

                if (statement.executeUpdate() == 0) {
                    return -1;
                }

                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (keys.next()) {
                        int id = keys.getInt(1);
                        book.setId(id);
                        return id;
                    }
                }
            }
        }

        return -1;
    }

    // READ : un livre par son identifiant
    public Book findById(int id) throws SQLException {

        String sql = "SELECT " + COLUMNS + FROM_JOIN + " WHERE b.id = ?";

        synchronized (connection) {
            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setInt(1, id);

                try (ResultSet result = statement.executeQuery()) {
                    if (result.next()) {
                        return map(result);
                    }
                }
            }
        }

        return null;
    }

    // READ : tous les livres
    public List<Book> findAll() throws SQLException {
        return search(null);
    }

    // UPDATE : modifier un livre
    public boolean update(Book book) throws SQLException {

        String sql = "UPDATE books SET author_id = ?, subject_id = ?, "
                + "title = ?, isbn = ?, page_count = ?, stock_quantity = ?, "
                + "price = ?, publish_year = ? WHERE id = ?";

        synchronized (connection) {
            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setInt(1, book.getAuthorId());
                statement.setInt(2, book.getSubjectId());
                statement.setString(3, book.getTitle());
                statement.setString(4, book.getIsbn());
                statement.setInt(5, book.getPageCount());
                statement.setInt(6, book.getStockQuantity());
                statement.setBigDecimal(7, book.getPrice());
                statement.setInt(8, book.getPublishYear());
                statement.setInt(9, book.getId());

                return statement.executeUpdate() > 0;
            }
        }
    }

    // DELETE : supprimer un livre
    public boolean delete(int id) throws SQLException {

        String sql = "DELETE FROM books WHERE id = ?";

        synchronized (connection) {
            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setInt(1, id);

                return statement.executeUpdate() > 0;
            }
        }
    }

    /**
     * Modifie le stock de façon atomique : stock = stock + delta.
     * delta négatif = retrait. Si le stock deviendrait négatif, rien n'est
     * modifié et la méthode retourne false (stock insuffisant ou livre inconnu).
     * La vérification et la modification sont faites dans UNE seule requête SQL,
     * donc deux ventes simultanées ne peuvent pas vendre le dernier exemplaire deux fois.
     */
    public boolean updateStock(int bookId, int delta) throws SQLException {

        String sql = "UPDATE books SET stock_quantity = stock_quantity + ? "
                + "WHERE id = ? AND stock_quantity + ? >= 0";

        synchronized (connection) {
            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setInt(1, delta);
                statement.setInt(2, bookId);
                statement.setInt(3, delta);

                return statement.executeUpdate() > 0;
            }
        }
    }

    // SEARCH : id, titre (LIKE), auteur nom/prénom (LIKE), sujet (LIKE), prix maximum
    public List<Book> search(BookSearchVM vm) throws SQLException {

        List<Book> books = new ArrayList<>();
        List<Object> params = new ArrayList<>();

        StringBuilder sql = new StringBuilder(
                "SELECT " + COLUMNS + FROM_JOIN + " WHERE 1=1");

        if (vm != null) {
            if (vm.getId() != null) {
                sql.append(" AND b.id = ?");
                params.add(vm.getId());
            }
            if (SqlUtil.present(vm.getTitle())) {
                sql.append(" AND b.title LIKE ?");
                params.add(SqlUtil.contient(vm.getTitle()));
            }
            if (SqlUtil.present(vm.getAuthorLastName())) {
                sql.append(" AND a.last_name LIKE ?");
                params.add(SqlUtil.contient(vm.getAuthorLastName()));
            }
            if (SqlUtil.present(vm.getAuthorFirstName())) {
                sql.append(" AND a.first_name LIKE ?");
                params.add(SqlUtil.contient(vm.getAuthorFirstName()));
            }
            if (SqlUtil.present(vm.getSubjectName())) {
                sql.append(" AND s.name LIKE ?");
                params.add(SqlUtil.contient(vm.getSubjectName()));
            }
            if (vm.getMaxPrice() != null) {
                sql.append(" AND b.price <= ?");
                params.add(vm.getMaxPrice());
            }
        }
        sql.append(" ORDER BY b.title");

        synchronized (connection) {
            try (PreparedStatement statement =
                         connection.prepareStatement(sql.toString())) {

                for (int i = 0; i < params.size(); i++) {
                    statement.setObject(i + 1, params.get(i));
                }

                try (ResultSet result = statement.executeQuery()) {
                    while (result.next()) {
                        books.add(map(result));
                    }
                }
            }
        }

        return books;
    }
}
