package model.dao;

import model.entity.Caddy;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CaddyDAO {

    private static CaddyDAO instance;
    private final Connection connection;

    private CaddyDAO() throws IOException, SQLException {
        connection = ConnectDB.getInstance().getConnection();
    }

    // Une seule instance de CaddyDAO
    public static synchronized CaddyDAO getInstance()
            throws IOException, SQLException {

        if (instance == null) {
            instance = new CaddyDAO();
        }

        return instance;
    }

    private static final String COLUMNS = "id, client_id, date, amount, payed";

    private Caddy map(ResultSet result) throws SQLException {
        Timestamp date = result.getTimestamp("date");

        return new Caddy(
                result.getInt("id"),
                result.getInt("client_id"),
                date == null ? null : date.toLocalDateTime(),
                result.getBigDecimal("amount"),
                result.getBoolean("payed")
        );
    }

    // CREATE : créer un panier (la date est posée par la BD)
    public int insert(Caddy caddy) throws SQLException {

        String sql = "INSERT INTO caddies (client_id, amount, payed) "
                + "VALUES (?, ?, ?)";

        synchronized (connection) {
            try (PreparedStatement statement =
                         connection.prepareStatement(
                                 sql, Statement.RETURN_GENERATED_KEYS)) {

                statement.setInt(1, caddy.getClientId());
                statement.setBigDecimal(2,
                        caddy.getAmount() == null ? BigDecimal.ZERO : caddy.getAmount());
                statement.setBoolean(3, caddy.isPayed());

                if (statement.executeUpdate() == 0) {
                    return -1;
                }

                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (keys.next()) {
                        int id = keys.getInt(1);
                        caddy.setId(id);
                        return id;
                    }
                }
            }
        }

        return -1;
    }

    // READ : un panier par son identifiant
    public Caddy findById(int id) throws SQLException {

        String sql = "SELECT " + COLUMNS + " FROM caddies WHERE id = ?";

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

    // READ : tous les paniers
    public List<Caddy> findAll() throws SQLException {

        List<Caddy> caddies = new ArrayList<>();

        String sql = "SELECT " + COLUMNS + " FROM caddies ORDER BY id";

        synchronized (connection) {
            try (PreparedStatement statement =
                         connection.prepareStatement(sql);
                 ResultSet result = statement.executeQuery()) {

                while (result.next()) {
                    caddies.add(map(result));
                }
            }
        }

        return caddies;
    }

    // READ : le panier non payé d'un client (le plus récent) ; null s'il n'y en a pas
    public Caddy findOpenByClient(int clientId) throws SQLException {

        String sql = "SELECT " + COLUMNS + " FROM caddies "
                + "WHERE client_id = ? AND payed = FALSE "
                + "ORDER BY id DESC LIMIT 1";

        synchronized (connection) {
            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setInt(1, clientId);

                try (ResultSet result = statement.executeQuery()) {
                    if (result.next()) {
                        return map(result);
                    }
                }
            }
        }

        return null;
    }

    // UPDATE : modifier un panier
    public boolean update(Caddy caddy) throws SQLException {

        String sql = "UPDATE caddies SET client_id = ?, amount = ?, payed = ? "
                + "WHERE id = ?";

        synchronized (connection) {
            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setInt(1, caddy.getClientId());
                statement.setBigDecimal(2, caddy.getAmount());
                statement.setBoolean(3, caddy.isPayed());
                statement.setInt(4, caddy.getId());

                return statement.executeUpdate() > 0;
            }
        }
    }

    // UPDATE : fixer le montant du panier
    public boolean updateAmount(int caddyId, BigDecimal amount)
            throws SQLException {

        String sql = "UPDATE caddies SET amount = ? WHERE id = ?";

        synchronized (connection) {
            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setBigDecimal(1, amount);
                statement.setInt(2, caddyId);

                return statement.executeUpdate() > 0;
            }
        }
    }

    // UPDATE : marquer le panier comme payé (refuse un panier déjà payé)
    public boolean markPayed(int caddyId, BigDecimal amount)
            throws SQLException {

        String sql = "UPDATE caddies SET payed = TRUE, amount = ? "
                + "WHERE id = ? AND payed = FALSE";

        synchronized (connection) {
            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setBigDecimal(1, amount);
                statement.setInt(2, caddyId);

                return statement.executeUpdate() > 0;
            }
        }
    }

    // DELETE : supprimer un panier (supprimer d'abord ses items : CaddyItemDAO.deleteByCaddy)
    public boolean delete(int id) throws SQLException {

        String sql = "DELETE FROM caddies WHERE id = ?";

        synchronized (connection) {
            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setInt(1, id);

                return statement.executeUpdate() > 0;
            }
        }
    }
}
