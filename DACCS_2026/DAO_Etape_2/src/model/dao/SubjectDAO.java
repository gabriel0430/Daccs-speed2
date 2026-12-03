package model.dao;

import model.entity.Subject;
import model.viewmodel.SubjectSearchVM;

import java.io.IOException;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SubjectDAO {

    private static SubjectDAO instance;
    private final Connection connection;

    private SubjectDAO() throws IOException, SQLException {
        connection = ConnectDB.getInstance().getConnection();
    }

    // Une seule instance de SubjectDAO
    public static synchronized SubjectDAO getInstance()
            throws IOException, SQLException {

        if (instance == null) {
            instance = new SubjectDAO();
        }

        return instance;
    }

    private Subject map(ResultSet result) throws SQLException {
        return new Subject(result.getInt("id"), result.getString("name"));
    }

    // CREATE : ajouter un sujet
    public int insert(Subject subject) throws SQLException {

        String sql = "INSERT INTO subjects (name) VALUES (?)";

        synchronized (connection) {
            try (PreparedStatement statement =
                         connection.prepareStatement(
                                 sql, Statement.RETURN_GENERATED_KEYS)) {

                statement.setString(1, subject.getName());

                int affectedRows = statement.executeUpdate();

                if (affectedRows == 0) {
                    return -1;
                }

                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (keys.next()) {
                        int id = keys.getInt(1);
                        subject.setId(id);
                        return id;
                    }
                }
            }
        }

        return -1;
    }

    // READ : rechercher un sujet par son identifiant
    public Subject findById(int id) throws SQLException {

        String sql = "SELECT id, name FROM subjects WHERE id = ?";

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

    // READ : récupérer tous les sujets
    public List<Subject> findAll() throws SQLException {

        List<Subject> subjects = new ArrayList<>();

        String sql = "SELECT id, name FROM subjects ORDER BY name";

        synchronized (connection) {
            try (PreparedStatement statement =
                         connection.prepareStatement(sql);
                 ResultSet result = statement.executeQuery()) {

                while (result.next()) {
                    subjects.add(map(result));
                }
            }
        }

        return subjects;
    }

    // UPDATE : modifier un sujet
    public boolean update(Subject subject) throws SQLException {

        String sql = "UPDATE subjects SET name = ? WHERE id = ?";

        synchronized (connection) {
            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setString(1, subject.getName());
                statement.setInt(2, subject.getId());

                return statement.executeUpdate() > 0;
            }
        }
    }

    // DELETE : supprimer un sujet
    public boolean delete(int id) throws SQLException {

        String sql = "DELETE FROM subjects WHERE id = ?";

        synchronized (connection) {
            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setInt(1, id);

                return statement.executeUpdate() > 0;
            }
        }
    }

    // SEARCH : rechercher un sujet par son nom exact
    public List<Subject> findByName(String name) throws SQLException {
        return search(new SubjectSearchVM(null, name));
    }

    // SEARCH : recherche selon les critères du SearchVM (id et nom exact)
    public List<Subject> search(SubjectSearchVM vm) throws SQLException {

        List<Subject> subjects = new ArrayList<>();
        List<Object> params = new ArrayList<>();

        StringBuilder sql = new StringBuilder(
                "SELECT id, name FROM subjects WHERE 1=1");

        if (vm != null) {
            if (vm.getId() != null) {
                sql.append(" AND id = ?");
                params.add(vm.getId());
            }
            if (SqlUtil.present(vm.getName())) {
                sql.append(" AND name = ?");
                params.add(vm.getName());
            }
        }
        sql.append(" ORDER BY name");

        synchronized (connection) {
            try (PreparedStatement statement =
                         connection.prepareStatement(sql.toString())) {

                for (int i = 0; i < params.size(); i++) {
                    statement.setObject(i + 1, params.get(i));
                }

                try (ResultSet result = statement.executeQuery()) {
                    while (result.next()) {
                        subjects.add(map(result));
                    }
                }
            }
        }

        return subjects;
    }
}
