package model.dao;

import model.entity.CaddyItem;

import java.io.IOException;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CaddyItemDAO {

    private static CaddyItemDAO instance;
    private final Connection connection;

    private CaddyItemDAO() throws IOException, SQLException {
        connection = ConnectDB.getInstance().getConnection();
    }

    // Une seule instance de CaddyItemDAO
    public static synchronized CaddyItemDAO getInstance()
            throws IOException, SQLException {

        if (instance == null) {
            instance = new CaddyItemDAO();
        }

        return instance;
    }

    private static final String COLUMNS = "id, caddy_id, book_id, quantity";

    private CaddyItem map(ResultSet result) throws SQLException {
        return new CaddyItem(
                result.getInt("id"),
                result.getInt("caddy_id"),
                result.getInt("book_id"),
                result.getInt("quantity")
        );
    }

    // CREATE : ajouter une ligne de panier
    public int insert(CaddyItem item) throws SQLException {

        String sql = "INSERT INTO caddy_items (caddy_id, book_id, quantity) "
                + "VALUES (?, ?, ?)";

        synchronized (connection) {
            try (PreparedStatement statement =
                         connection.prepareStatement(
                                 sql, Statement.RETURN_GENERATED_KEYS)) {

                statement.setInt(1, item.getCaddyId());
                statement.setInt(2, item.getBookId());
                statement.setInt(3, item.getQuantity());

                if (statement.executeUpdate() == 0) {
                    return -1;
                }

                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (keys.next()) {
                        int id = keys.getInt(1);
                        item.setId(id);
                        return id;
                    }
                }
            }
        }

        return -1;
    }

    // READ : une ligne par son identifiant
    public CaddyItem findById(int id) throws SQLException {

        String sql = "SELECT " + COLUMNS + " FROM caddy_items WHERE id = ?";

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

    // READ : toutes les lignes
    public List<CaddyItem> findAll() throws SQLException {

        List<CaddyItem> items = new ArrayList<>();

        String sql = "SELECT " + COLUMNS + " FROM caddy_items ORDER BY id";

        synchronized (connection) {
            try (PreparedStatement statement =
                         connection.prepareStatement(sql);
                 ResultSet result = statement.executeQuery()) {

                while (result.next()) {
                    items.add(map(result));
                }
            }
        }

        return items;
    }

    // READ : les lignes d'un panier
    public List<CaddyItem> findByCaddy(int caddyId) throws SQLException {

        List<CaddyItem> items = new ArrayList<>();

        String sql = "SELECT " + COLUMNS
                + " FROM caddy_items WHERE caddy_id = ? ORDER BY id";

        synchronized (connection) {
            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setInt(1, caddyId);

                try (ResultSet result = statement.executeQuery()) {
                    while (result.next()) {
                        items.add(map(result));
                    }
                }
            }
        }

        return items;
    }

    // READ : la ligne d'un panier pour un livre donné ; null s'il n'y en a pas
    public CaddyItem findByCaddyAndBook(int caddyId, int bookId)
            throws SQLException {

        String sql = "SELECT " + COLUMNS
                + " FROM caddy_items WHERE caddy_id = ? AND book_id = ?";

        synchronized (connection) {
            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setInt(1, caddyId);
                statement.setInt(2, bookId);

                try (ResultSet result = statement.executeQuery()) {
                    if (result.next()) {
                        return map(result);
                    }
                }
            }
        }

        return null;
    }

    // UPDATE : modifier une ligne
    public boolean update(CaddyItem item) throws SQLException {

        String sql = "UPDATE caddy_items SET caddy_id = ?, book_id = ?, "
                + "quantity = ? WHERE id = ?";

        synchronized (connection) {
            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setInt(1, item.getCaddyId());
                statement.setInt(2, item.getBookId());
                statement.setInt(3, item.getQuantity());
                statement.setInt(4, item.getId());

                return statement.executeUpdate() > 0;
            }
        }
    }

    // DELETE : supprimer une ligne
    public boolean delete(int id) throws SQLException {

        String sql = "DELETE FROM caddy_items WHERE id = ?";

        synchronized (connection) {
            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setInt(1, id);

                return statement.executeUpdate() > 0;
            }
        }
    }

    // DELETE : supprimer toutes les lignes d'un panier (retourne le nombre de lignes supprimées)
    public int deleteByCaddy(int caddyId) throws SQLException {

        String sql = "DELETE FROM caddy_items WHERE caddy_id = ?";

        synchronized (connection) {
            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setInt(1, caddyId);

                return statement.executeUpdate();
            }
        }
    }
}
