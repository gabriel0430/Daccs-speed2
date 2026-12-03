package reseau;

import bspp.*;
import model.viewmodel.BookSearchVM;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Properties;

/**
 * Communication avec le serveur Achat (protocole BSPP).
 * Le serveur est un serveur de REQUÊTES : une connexion est ouverte pour chaque
 * requête, puis refermée dès que la réponse est reçue.
 * Aucune dépendance à Swing : cette classe pourrait être réutilisée telle quelle.
 */
public class ConnexionBSPP {

    private static final int TIMEOUT_CONNEXION_MS = 5_000;
    private static final int TIMEOUT_LECTURE_MS = 15_000;

    private final String hote;
    private final int port;

    public ConnexionBSPP(String hote, int port) {
        this.hote = hote;
        this.port = port;
    }

    /** Lit SERVER_HOST et PORT_PAYMENT dans config_client.properties (dossier courant). */
    public static ConnexionBSPP depuisConfiguration() {
        String hote = "127.0.0.1";
        int port = 5001;

        Properties p = new Properties();
        try (FileInputStream f = new FileInputStream("config_client.properties")) {
            p.load(f);
            hote = p.getProperty("SERVER_HOST", hote).trim();
            port = Integer.parseInt(p.getProperty("PORT_PAYMENT", String.valueOf(port)).trim());
        } catch (IOException | NumberFormatException e) {
            System.err.println("config_client.properties illisible, valeurs par defaut : "
                    + hote + ":" + port);
        }
        return new ConnexionBSPP(hote, port);
    }

    public String getAdresse() {
        return hote + ":" + port;
    }

    /** Envoie une requête et retourne la réponse (une connexion par requête). */
    public Reponse envoyer(Requete requete) throws IOException {

        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(hote, port), TIMEOUT_CONNEXION_MS);
            socket.setSoTimeout(TIMEOUT_LECTURE_MS);

            // Flux de sortie créé et vidé en premier des deux côtés (voir ServeurAchat)
            ObjectOutputStream sortie = new ObjectOutputStream(socket.getOutputStream());
            sortie.flush();
            ObjectInputStream entree = new ObjectInputStream(socket.getInputStream());

            sortie.writeObject(requete);
            sortie.flush();

            Object lu = entree.readObject();
            if (lu instanceof Reponse) {
                return (Reponse) lu;
            }
            throw new IOException("Réponse inattendue du serveur");

        } catch (ClassNotFoundException e) {
            throw new IOException("Réponse illisible : " + e.getMessage(), e);
        }
    }

    // ------------------------------------------------ une méthode par commande
    public ReponseClient client(String nom, String prenom, boolean nouveau) throws IOException {
        return (ReponseClient) typee(envoyer(new RequeteClient(nom, prenom, nouveau)));
    }

    public ReponseSelectBook selectBook(BookSearchVM criteres) throws IOException {
        return (ReponseSelectBook) typee(envoyer(new RequeteSelectBook(criteres)));
    }

    public ReponseAddCaddyItem addCaddyItem(int idClient, int idLivre, int quantite) throws IOException {
        return (ReponseAddCaddyItem) typee(envoyer(new RequeteAddCaddyItem(idClient, idLivre, quantite)));
    }

    public ReponseDelCaddyItem delCaddyItem(int idClient, int idLivre, int quantite) throws IOException {
        return (ReponseDelCaddyItem) typee(envoyer(new RequeteDelCaddyItem(idClient, idLivre, quantite)));
    }

    public ReponseCancelCaddy cancelCaddy(int idClient) throws IOException {
        return (ReponseCancelCaddy) typee(envoyer(new RequeteCancelCaddy(idClient)));
    }

    public ReponsePayCaddy payCaddy(int idClient) throws IOException {
        return (ReponsePayCaddy) typee(envoyer(new RequetePayCaddy(idClient)));
    }

    // Une ReponseErreur (requête rejetée par le serveur) devient une IOException lisible
    private Reponse typee(Reponse reponse) throws IOException {
        if (reponse instanceof ReponseErreur) {
            throw new IOException(reponse.getMessage());
        }
        return reponse;
    }
}
