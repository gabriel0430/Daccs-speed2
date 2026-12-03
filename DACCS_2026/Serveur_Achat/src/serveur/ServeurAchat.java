package serveur;

import bspp.Reponse;
import bspp.ReponseErreur;
import bspp.Requete;
import model.dao.ConnectDB;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Properties;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

/**
 * Serveur Achat (protocole BSPP).
 *  - serveur de REQUÊTES : une connexion = une requête = une réponse, puis fermeture
 *  - modèle « pool de threads » : un thread d'écoute (main) accepte les connexions
 *    et les dépose dans une file ; N threads de travail, créés une fois pour toutes,
 *    prennent les connexions dans la file et les traitent.
 * Configuration : fichier .properties (PORT_PAYMENT, THREAD_POOL_SIZE, db.url, db.user, db.password).
 */
public class ServeurAchat {

    private static final int TAILLE_FILE = 100;
    private static final int TIMEOUT_CLIENT_MS = 10_000;

    // Seules ces classes peuvent être désérialisées (protection contre les objets piégés)
    private static final String FILTRE =
            "bspp.*;model.entity.*;model.viewmodel.*;java.lang.*;java.util.*;java.math.*;!*";

    private final BlockingQueue<Socket> file = new ArrayBlockingQueue<>(TAILLE_FILE);
    private final TraiteurBSPP traiteur;
    private final int port;
    private final int taillePool;

    public ServeurAchat(Properties config) throws Exception {
        this.port = lireEntier(config, "PORT_PAYMENT", 5001);
        this.taillePool = lireEntier(config, "THREAD_POOL_SIZE", 4);

        // Connexion BD unique, créée avec les paramètres du fichier .properties
        ConnectDB.getInstance(config);
        this.traiteur = new TraiteurBSPP();
    }

    private static int lireEntier(Properties p, String cle, int defaut) {
        try {
            int v = Integer.parseInt(p.getProperty(cle, "").trim());
            return v > 0 ? v : defaut;
        } catch (NumberFormatException e) {
            return defaut;
        }
    }

    public void demarrer() throws IOException {
        try (ServerSocket serveur = new ServerSocket(port)) {

            System.out.println("[Serveur Achat] Demarre sur le port " + port
                    + " (pool de " + taillePool + " threads)");

            for (int i = 0; i < taillePool; i++) {
                Thread t = new Thread(this::boucleTravail, "worker-" + i);
                t.setDaemon(true);
                t.start();
            }

            // Thread d'écoute
            while (true) {
                Socket client = serveur.accept();
                client.setSoTimeout(TIMEOUT_CLIENT_MS);
                if (!file.offer(client)) {
                    System.err.println("[Serveur Achat] File saturee, connexion rejetee");
                    fermer(client);
                }
            }
        }
    }

    // Un thread de travail : prend une connexion, traite UNE requête, referme
    private void boucleTravail() {
        while (true) {
            Socket client;
            try {
                client = file.take();
            } catch (InterruptedException e) {
                return;
            }
            traiterConnexion(client);
        }
    }

    private void traiterConnexion(Socket client) {
        try (Socket socket = client) {

            // Le flux de sortie est créé (et vidé) en premier des deux côtés,
            // sinon les deux ObjectInputStream s'attendraient mutuellement
            ObjectOutputStream sortie = new ObjectOutputStream(socket.getOutputStream());
            sortie.flush();
            ObjectInputStream entree = new ObjectInputStream(socket.getInputStream());
            entree.setObjectInputFilter(
                    java.io.ObjectInputFilter.Config.createFilter(FILTRE));

            Reponse reponse;
            try {
                Object lu = entree.readObject();
                if (lu instanceof Requete) {
                    System.out.println("[Serveur Achat] " + Thread.currentThread().getName()
                            + " : " + lu.getClass().getSimpleName());
                    reponse = traiteur.traiter((Requete) lu);
                } else {
                    reponse = new ReponseErreur("Requête invalide");
                }
            } catch (ClassNotFoundException | InvalidClassException e) {
                reponse = new ReponseErreur("Requête invalide");
            }

            sortie.writeObject(reponse);
            sortie.flush();

        } catch (IOException e) {
            System.err.println("[Serveur Achat] Connexion abandonnee ("
                    + (e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName()) + ")");
        }
    }

    private static void fermer(Socket s) {
        try { s.close(); } catch (IOException ignore) { }
    }

    // ------------------------------------------------------------------ main
    public static void main(String[] args) {
        String[] chemins = args.length > 0
                ? new String[]{args[0]}
                : new String[]{"serveur_achat.properties",
                               "config/serveur_achat.properties",
                               "Serveur_Achat/config/serveur_achat.properties"};

        Properties config = new Properties();
        boolean charge = false;
        for (String chemin : chemins) {
            File f = new File(chemin);
            if (f.isFile()) {
                try (FileInputStream in = new FileInputStream(f)) {
                    config.load(in);
                    charge = true;
                    break;
                } catch (IOException e) {
                    System.err.println("Lecture impossible : " + chemin);
                }
            }
        }
        if (!charge) {
            System.err.println("Fichier de configuration introuvable : serveur_achat.properties");
            System.exit(1);
        }

        try {
            new ServeurAchat(config).demarrer();
        } catch (Exception e) {
            System.err.println("Erreur fatale : " + e);
            e.printStackTrace();
            System.exit(1);
        }
    }
}
