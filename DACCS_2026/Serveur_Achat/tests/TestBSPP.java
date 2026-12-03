import bspp.*;
import model.dao.*;
import model.entity.*;
import model.viewmodel.BookSearchVM;

import java.io.*;
import java.math.BigDecimal;
import java.net.Socket;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Test de bout en bout : le serveur Achat doit DEJA tourner.
 * Usage : java TestBSPP [hote] [port]
 * Les données de test sont créées via les DAO puis supprimées à la fin.
 */
public class TestBSPP {

    static int ok = 0, ko = 0;
    static String hote = "localhost";
    static int port = 5001;

    static void check(String nom, boolean condition) {
        if (condition) { ok++; System.out.println("  [OK] " + nom); }
        else           { ko++; System.out.println("  [ECHEC] " + nom); }
    }

    // Une requête = une connexion
    static Reponse envoyer(Requete requete) throws Exception {
        try (Socket s = new Socket(hote, port)) {
            ObjectOutputStream out = new ObjectOutputStream(s.getOutputStream());
            out.flush();
            ObjectInputStream in = new ObjectInputStream(s.getInputStream());
            out.writeObject(requete);
            out.flush();
            return (Reponse) in.readObject();
        }
    }

    static ReponseCaddy add(int client, int livre, int q) throws Exception {
        return (ReponseCaddy) envoyer(new RequeteAddCaddyItem(client, livre, q));
    }

    static ReponseCaddy del(int client, int livre, int q) throws Exception {
        return (ReponseCaddy) envoyer(new RequeteDelCaddyItem(client, livre, q));
    }

    static int numero(String nom, String prenom, boolean nouveau) throws Exception {
        ReponseClient r = (ReponseClient) envoyer(new RequeteClient(nom, prenom, nouveau));
        return r.isOk() ? r.getNumeroClient() : -1;
    }

    public static void main(String[] args) throws Exception {
        if (args.length > 0) hote = args[0];
        if (args.length > 1) port = Integer.parseInt(args[1]);

        BookDAO bookDAO = BookDAO.getInstance();
        BookSearchVM crit;
        String tag = "ZZBSPP" + System.currentTimeMillis() % 100000;

        // ---- préparation (DAO) ----
        int sid = SubjectDAO.getInstance().insert(new Subject(tag + "-sujet"));
        int aid = AuthorDAO.getInstance().insert(new Author(tag + "Hugo", tag + "Victor", LocalDate.of(1802, 2, 26)));
        int bid = bookDAO.insert(new Book(aid, sid, tag + " Les Miserables", "978-" + tag, 1500, 5,
                new BigDecimal("12.50"), 1862));
        List<Integer> clients = new ArrayList<>();

        try {
            System.out.println("== CLIENT ==");
            ReponseClient rc = (ReponseClient) envoyer(new RequeteClient(tag + "Durand", "Marie", true));
            check("nouveau client créé", rc.isOk() && rc.getNumeroClient() > 0 && !rc.isDejaExistant());
            int cid = rc.getNumeroClient();
            clients.add(cid);
            rc = (ReponseClient) envoyer(new RequeteClient(tag + "Durand", "Marie", true));
            check("même nom annoncé 'nouveau' -> numéro existant", rc.isOk() && rc.getNumeroClient() == cid && rc.isDejaExistant());
            rc = (ReponseClient) envoyer(new RequeteClient(tag + "Durand", "Marie", false));
            check("client existant retrouvé", rc.isOk() && rc.getNumeroClient() == cid);
            rc = (ReponseClient) envoyer(new RequeteClient(tag + "Inconnu", "X", false));
            check("client inconnu non 'nouveau' -> erreur", !rc.isOk());
            rc = (ReponseClient) envoyer(new RequeteClient("  ", "", true));
            check("nom vide refusé", !rc.isOk());

            System.out.println("== SELECT_BOOK ==");
            ReponseSelectBook rs = (ReponseSelectBook) envoyer(new RequeteSelectBook(
                    new BookSearchVM(null, tag, null, null, null, null)));
            check("recherche par titre", rs.isOk() && rs.getLivres().size() == 1);
            check("noms auteur/sujet présents", rs.getLivres().get(0).getAuthorName().contains(tag + "Victor")
                    && rs.getLivres().get(0).getSubjectName().equals(tag + "-sujet"));
            rs = (ReponseSelectBook) envoyer(new RequeteSelectBook(
                    new BookSearchVM(null, tag, null, null, null, new BigDecimal("12.49"))));
            check("prix max exclut le livre", rs.getLivres().isEmpty());

            System.out.println("== ADD_CADDY_ITEM ==");
            ReponseCaddy r = add(cid, bid, 2);
            check("ajout de 2", r.isOk() && r.getLignes().size() == 1 && r.getTotal().compareTo(new BigDecimal("25.00")) == 0);
            check("stock 5 -> 3", bookDAO.findById(bid).getStockQuantity() == 3);
            r = add(cid, bid, 9);
            check("9 demandés pour 3 en stock : refus", !r.isOk() && bookDAO.findById(bid).getStockQuantity() == 3);
            r = add(cid, bid, 1);
            check("ajout du même livre : lignes cumulées (qté 3)", r.isOk() && r.getLignes().size() == 1 && r.getLignes().get(0).getQuantite() == 3);
            check("stock 3 -> 2", bookDAO.findById(bid).getStockQuantity() == 2);
            check("quantité 0 refusée", !add(cid, bid, 0).isOk());
            check("livre inconnu refusé", !add(cid, 999999, 1).isOk());
            check("client inconnu refusé", !add(999999, bid, 1).isOk());

            System.out.println("== DEL_CADDY_ITEM ==");
            r = del(cid, bid, 1);
            check("retrait de 1 : qté 2, stock 3", r.isOk() && r.getLignes().get(0).getQuantite() == 2 && bookDAO.findById(bid).getStockQuantity() == 3);
            r = del(cid, bid, 10);
            check("retrait de 10 sur 2 : ligne supprimée, stock 5", r.isOk() && r.getLignes().isEmpty() && bookDAO.findById(bid).getStockQuantity() == 5);
            check("retrait d'un livre absent du panier refusé", !del(cid, bid, 1).isOk());

            System.out.println("== CANCEL_CADDY ==");
            add(cid, bid, 2);
            check("stock 3 avant annulation", bookDAO.findById(bid).getStockQuantity() == 3);
            ReponseCancelCaddy rcan = (ReponseCancelCaddy) envoyer(new RequeteCancelCaddy(cid));
            check("annulation ok", rcan.isOk());
            check("stock remis à 5", bookDAO.findById(bid).getStockQuantity() == 5);
            check("plus de panier en cours", CaddyDAO.getInstance().findOpenByClient(cid) == null);
            check("annuler sans panier : ok sans effet", ((ReponseCancelCaddy) envoyer(new RequeteCancelCaddy(cid))).isOk());

            System.out.println("== PAY_CADDY ==");
            check("payer un panier vide refusé", !((ReponsePayCaddy) envoyer(new RequetePayCaddy(cid))).isOk());
            add(cid, bid, 2);
            ReponsePayCaddy rp = (ReponsePayCaddy) envoyer(new RequetePayCaddy(cid));
            check("paiement ok, montant 25.00", rp.isOk() && rp.getMontant().compareTo(new BigDecimal("25.00")) == 0);
            check("panier flaggé payé en BD", CaddyDAO.getInstance().findAll().stream()
                    .anyMatch(c -> c.getClientId() == cid && c.isPayed()));
            check("le stock reste décrémenté (3)", bookDAO.findById(bid).getStockQuantity() == 3);
            check("payer 2 fois refusé", !((ReponsePayCaddy) envoyer(new RequetePayCaddy(cid))).isOk());
            r = add(cid, bid, 1);
            check("nouvel achat après paiement = nouveau panier", r.isOk() && r.getLignes().size() == 1 && r.getLignes().get(0).getQuantite() == 1);
            envoyer(new RequeteCancelCaddy(cid));   // remet 1 en stock -> 3

            System.out.println("== Concurrence : 12 acheteurs, 3 exemplaires ==");
            int dispo = bookDAO.findById(bid).getStockQuantity();
            AtomicInteger reussis = new AtomicInteger();
            Thread[] threads = new Thread[12];
            int[] ids = new int[12];
            for (int i = 0; i < 12; i++) {
                ids[i] = numero(tag + "Acheteur" + i, "Test", true);
                clients.add(ids[i]);
            }
            for (int i = 0; i < 12; i++) {
                final int c = ids[i];
                threads[i] = new Thread(() -> {
                    try { if (add(c, bid, 1).isOk()) reussis.incrementAndGet(); }
                    catch (Exception e) { e.printStackTrace(); }
                });
            }
            for (Thread t : threads) t.start();
            for (Thread t : threads) t.join();
            check("exactement " + dispo + " ventes réussies (" + reussis.get() + ")", reussis.get() == dispo);
            check("stock final 0, jamais négatif", bookDAO.findById(bid).getStockQuantity() == 0);

            System.out.println("== Robustesse ==");
            try (Socket s = new Socket(hote, port)) {
                ObjectOutputStream out = new ObjectOutputStream(s.getOutputStream());
                out.flush();
                ObjectInputStream in = new ObjectInputStream(s.getInputStream());
                out.writeObject(new java.util.Date());   // objet non autorisé
                out.flush();
                Object rep = in.readObject();
                check("objet non autorisé -> ReponseErreur", rep instanceof ReponseErreur);
            } catch (Exception e) {
                check("objet non autorisé -> rejeté (" + e.getClass().getSimpleName() + ")", true);
            }
            try (Socket s = new Socket(hote, port)) { /* connexion muette puis fermée */ }
            check("le serveur répond encore après une connexion muette", numero(tag + "Durand", "Marie", false) == cid);

        } finally {
            System.out.println("== Nettoyage ==");
            for (int c : clients) envoyer(new RequeteCancelCaddy(c));
            for (Caddy cad : CaddyDAO.getInstance().findAll()) {
                if (clients.contains(cad.getClientId())) {
                    CaddyItemDAO.getInstance().deleteByCaddy(cad.getId());
                    CaddyDAO.getInstance().delete(cad.getId());
                }
            }
            for (int c : clients) ClientDAO.getInstance().delete(c);
            bookDAO.delete(bid);
            AuthorDAO.getInstance().delete(aid);
            SubjectDAO.getInstance().delete(sid);
            ConnectDB.getInstance().close();
        }

        System.out.println("\nRésultat : " + ok + " OK, " + ko + " échec(s)");
        System.exit(ko == 0 ? 0 : 1);
    }
}
