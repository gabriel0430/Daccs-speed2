package reseau;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class ConnexionServeur {
    private Socket socket;
    private BufferedReader entree;
    private BufferedWriter sortie;

    public void connecter(String hote, int port) throws IOException {
        fermer();
        socket = new Socket();
        socket.connect(new InetSocketAddress(hote, port), 4000);
        socket.setSoTimeout(10000);   // pas de blocage infini si le serveur ne répond pas
        entree = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        sortie = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
    }

    public boolean estConnecte() { return socket != null && socket.isConnected() && !socket.isClosed(); }
    
    public void envoyer(String requete) throws IOException {
        if (!estConnecte()) throw new IOException("Aucune connexion au serveur.");
        sortie.write(requete);
        sortie.write("\n");
        sortie.flush();
    }

    public String lireLigne() throws IOException {
        if (!estConnecte()) throw new IOException("Aucune connexion au serveur.");
        String ligne = entree.readLine();
        if (ligne == null) throw new IOException("Le serveur a fermé la connexion.");
        return ligne;
    }

    public List<String[]> lireListe() throws IOException {
        List<String[]> lignes = new ArrayList<>();
        String ligne;
        while (!(ligne = lireLigne()).equals("END")) lignes.add(ligne.split(";", -1));
        return lignes;
    }
    
    public void fermer() {
        try { if (entree != null) entree.close(); } catch (IOException ignored) {}
        try { if (sortie != null) sortie.close(); } catch (IOException ignored) {}
        try { if (socket != null) socket.close(); } catch (IOException ignored) {}
        entree = null; sortie = null; socket = null;
    }
}
