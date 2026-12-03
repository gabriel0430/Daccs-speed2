package model.dao;

import model.entity.Author;
import model.viewmodel.AuthorSearchVM;

import java.io.IOException;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class AuthorDAO {

    private static AuthorDAO instance;
    private final Connection connection;

    private AuthorDAO() throws IOException, SQLException {
        connection = ConnectDB.getInstance().getConnection();
    }

    // Une seule instance de AuthorDAO
    public static synchronized AuthorDAO getInstance()
            throws IOException, SQLException {

        if (instance == null) {
            instance = new AuthorDAO();
        }

        return instance;
    }

    private static final String COLUMNS =
            "id, last_name, first_name, birth_date";

    private Author map(ResultSet result) throws SQLException {
        Date date = result.getDate("birth_date");
        LocalDate birthDate = (date == null) ? null : date.toLocalDate();

        return new Author(
                result.getInt("id"),
                result.getString("last_name"),
                result.getString("first_name"),
                birthDate
        );
    }

    private void setBirthDate(PreparedStatement statement, int index,
                              LocalDate birthDate) throws SQLException {
        if (birthDate == null) {
            statement.setNull(index, Types.DATE);
        } else {
            statement.setDate(index, Date.valueOf(birthDate));
        }
    }

    // CREATE : ajouter un auteur
    public int insert(Author author) throws SQLException {

        String sql = "INSERT INTO authors (last_name, first_name, birth_date) "
                + "VALUES (?, ?, ?)";

        synchronized (connection) {
            try (PreparedStatement statement =
                         connection.prepareStatement(
                                 sql, Statement.RETURN_GENERATED_KEYS)) {

                statement.setString(1, author.getLastName());
                statement.setString(2, author.getFirstName());
                setBirthDate(statement, 3, author.getBirthDate());

                if (statement.executeUpdate() == 0) {
                    return -1;
                }

                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (keys.next()) {
                        int id = keys.getInt(1);
                        author.setId(id);
                        return id;
                    }
                }
            }
        }

        return -1;
    }

    // READ : un auteur par son identifiant
    public Author findById(int id) throws SQLException {

        String sql = "SELECT " + COLUMNS + " FROM authors WHERE id = ?";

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

    // READ : tous les auteurs
    public List<Author> findAll() throws SQLException {

        List<Author> authors = new ArrayList<>();

        String sql = "SELECT " + COLUMNS
                + " FROM authors ORDER BY last_name, first_name";

        synchronized (connection) {
            try (PreparedStatement statement =
                         connection.prepareStatement(sql);
                 ResultSet result = statement.executeQuery()) {

                while (result.next()) {
                    authors.add(map(result));
                }
            }
        }

        return authors;
    }

    // UPDATE : modifier un auteur
    public boolean update(Author author) throws SQLException {

        String sql = "UPDATE authors SET last_name = ?, first_name = ?, "
                + "birth_date = ? WHERE id = ?";

        synchronized (connection) {
            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setString(1, author.getLastName());
                statement.setString(2, author.getFirstName());
                setBirthDate(statement, 3, author.getBirthDate());
                statement.setInt(4, author.getId());

                return statement.executeUpdate() > 0;
            }
        }
    }

    // DELETE : supprimer un auteur
    public boolean delete(int id) throws SQLException {

        String sql = "DELETE FROM authors WHERE id = ?";

        synchronized (connection) {
            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setInt(1, id);

                return statement.executeUpdate() > 0;
            }
        }
    }

    // SEARCH : id exact, nom et prénom en LIKE
    public List<Author> search(AuthorSearchVM vm) throws SQLException {

        List<Author> authors = new ArrayList<>();
        List<Object> params = new ArrayList<>();

        StringBuilder sql = new StringBuilder(
                "SELECT " + COLUMNS + " FROM authors WHERE 1=1");

        if (vm != null) {
            if (vm.getId() != null) {
                sql.append(" AND id = ?");
                params.add(vm.getId());
            }
            if (SqlUtil.present(vm.getLastName())) {
                sql.append(" AND last_name LIKE ?");
                params.add(SqlUtil.contient(vm.getLastName()));
            }
            if (SqlUtil.present(vm.getFirstName())) {
                sql.append(" AND first_name LIKE ?");
                params.add(SqlUtil.contient(vm.getFirstName()));
            }
        }
        sql.append(" ORDER BY last_name, first_name");

        synchronized (connection) {
            try (PreparedStatement statement =
                         connection.prepareStatement(sql.toString())) {

                for (int i = 0; i < params.size(); i++) {
                    statement.setObject(i + 1, params.get(i));
                }

                try (ResultSet result = statement.executeQuery()) {
                    while (result.next()) {
                        authors.add(map(result));
                    }
                }
            }
        }

        return authors;
    }
}
