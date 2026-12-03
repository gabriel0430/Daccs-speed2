package model.dao;

import model.entity.Client;

import java.io.IOException;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ClientDAO {

    private static ClientDAO instance;
    private final Connection connection;

    private ClientDAO() throws IOException, SQLException {
        connection = ConnectDB.getInstance().getConnection();
    }

    // Une seule instance de ClientDAO
    public static synchronized ClientDAO getInstance()
            throws IOException, SQLException {

        if (instance == null) {
            instance = new ClientDAO();
        }

        return instance;
    }

    private Client map(ResultSet result) throws SQLException {
        return new Client(
                result.getInt("id"),
                result.getString("last_name"),
                result.getString("first_name")
        );
    }

    // CREATE : ajouter un client (l'id généré est le numéro de client)
    public int insert(Client client) throws SQLException {

        String sql = "INSERT INTO clients (last_name, first_name) VALUES (?, ?)";

        synchronized (connection) {
            try (PreparedStatement statement =
                         connection.prepareStatement(
                                 sql, Statement.RETURN_GENERATED_KEYS)) {

                statement.setString(1, client.getLastName());
                statement.setString(2, client.getFirstName());

                if (statement.executeUpdate() == 0) {
                    return -1;
                }

                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (keys.next()) {
                        int id = keys.getInt(1);
                        client.setId(id);
                        return id;
                    }
                }
            }
        }

        return -1;
    }

    // READ : un client par son numéro
    public Client findById(int id) throws SQLException {

        String sql = "SELECT id, last_name, first_name FROM clients WHERE id = ?";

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

    // READ : un client par nom ET prénom (exacts) ; null si inconnu
    public Client findByName(String lastName, String firstName)
            throws SQLException {

        String sql = "SELECT id, last_name, first_name FROM clients "
                + "WHERE last_name = ? AND first_name = ?";

        synchronized (connection) {
            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setString(1, lastName);
                statement.setString(2, firstName);

                try (ResultSet result = statement.executeQuery()) {
                    if (result.next()) {
                        return map(result);
                    }
                }
            }
        }

        return null;
    }

    // READ : tous les clients
    public List<Client> findAll() throws SQLException {

        List<Client> clients = new ArrayList<>();

        String sql = "SELECT id, last_name, first_name FROM clients "
                + "ORDER BY last_name, first_name";

        synchronized (connection) {
            try (PreparedStatement statement =
                         connection.prepareStatement(sql);
                 ResultSet result = statement.executeQuery()) {

                while (result.next()) {
                    clients.add(map(result));
                }
            }
        }

        return clients;
    }

    // UPDATE : modifier un client
    public boolean update(Client client) throws SQLException {

        String sql = "UPDATE clients SET last_name = ?, first_name = ? WHERE id = ?";

        synchronized (connection) {
            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setString(1, client.getLastName());
                statement.setString(2, client.getFirstName());
                statement.setInt(3, client.getId());

                return statement.executeUpdate() > 0;
            }
        }
    }

    // DELETE : supprimer un client
    public boolean delete(int id) throws SQLException {

        String sql = "DELETE FROM clients WHERE id = ?";

        synchronized (connection) {
            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setInt(1, id);

                return statement.executeUpdate() > 0;
            }
        }
    }
}
