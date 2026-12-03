package serveur;

import bspp.*;
import model.dao.*;
import model.entity.*;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Logique du protocole BSPP : transforme une Requete en Reponse en utilisant les DAO.
 * Une seule instance est partagée par tous les threads du pool : elle ne contient
 * aucun état modifiable (tout l'état est en base), donc elle est thread-safe.
 * Chaque opération qui modifie plusieurs tables est une transaction (tout ou rien).
 */
public class TraiteurBSPP {

    private final ConnectDB db;
    private final BookDAO bookDAO;
    private final ClientDAO clientDAO;
    private final CaddyDAO caddyDAO;
    private final CaddyItemDAO itemDAO;

    public TraiteurBSPP() throws IOException, SQLException {
        db = ConnectDB.getInstance();
        bookDAO = BookDAO.getInstance();
        clientDAO = ClientDAO.getInstance();
        caddyDAO = CaddyDAO.getInstance();
        itemDAO = CaddyItemDAO.getInstance();
    }

    public Reponse traiter(Requete requete) {
        try {
            if (requete instanceof RequeteClient)
                return client((RequeteClient) requete);
            if (requete instanceof RequeteSelectBook)
                return selectBook((RequeteSelectBook) requete);
            if (requete instanceof RequeteAddCaddyItem)
                return addCaddyItem((RequeteAddCaddyItem) requete);
            if (requete instanceof RequeteDelCaddyItem)
                return delCaddyItem((RequeteDelCaddyItem) requete);
            if (requete instanceof RequeteCancelCaddy)
                return cancelCaddy((RequeteCancelCaddy) requete);
            if (requete instanceof RequetePayCaddy)
                return payCaddy((RequetePayCaddy) requete);

            return new ReponseErreur("Requête inconnue");

        } catch (SQLException e) {
            System.err.println("[Serveur Achat] Erreur SQL : " + e.getMessage());
            return new ReponseErreur("Erreur de base de données");
        } catch (RuntimeException e) {
            System.err.println("[Serveur Achat] Erreur interne : " + e);
            return new ReponseErreur("Erreur interne du serveur");
        }
    }

    // ---------------------------------------------------------------- CLIENT
    private Reponse client(RequeteClient r) throws SQLException {

        String nom = nettoyer(r.getNom());
        String prenom = nettoyer(r.getPrenom());

        if (nom.isEmpty() || prenom.isEmpty()) {
            return new ReponseClient(false, "Nom et prénom obligatoires", -1, false);
        }

        return db.transaction(() -> {
            Client existant = clientDAO.findByName(nom, prenom);

            // Client déjà encodé : on retourne son numéro, qu'il ait été annoncé
            // comme nouveau ou non
            if (existant != null) {
                return new ReponseClient(true, "Client existant",
                        existant.getId(), true);
            }

            if (!r.isNouveau()) {
                return new ReponseClient(false, "Client inconnu", -1, false);
            }

            Client nouveau = new Client(nom, prenom);
            int id = clientDAO.insert(nouveau);
            if (id < 0) {
                return new ReponseClient(false, "Création impossible", -1, false);
            }
            return new ReponseClient(true, "Nouveau client créé", id, false);
        });
    }

    // ----------------------------------------------------------- SELECT_BOOK
    private Reponse selectBook(RequeteSelectBook r) throws SQLException {
        List<Book> livres = bookDAO.search(r.getCriteres());
        return new ReponseSelectBook(true, livres.size() + " livre(s)", livres);
    }

    // ------------------------------------------------------- ADD_CADDY_ITEM
    private Reponse addCaddyItem(RequeteAddCaddyItem r) throws SQLException {

        if (r.getQuantite() <= 0) {
            return new ReponseAddCaddyItem(false, "Quantité invalide",
                    new ArrayList<>(), BigDecimal.ZERO);
        }

        return db.transaction(() -> {

            if (clientDAO.findById(r.getIdClient()) == null) {
                return vide(false, "Client inconnu");
            }
            if (bookDAO.findById(r.getIdLivre()) == null) {
                return vide(false, "Livre inconnu");
            }

            // Vérification ET mise à jour du stock en une seule requête SQL :
            // false si le stock est insuffisant (rien n'est modifié)
            if (!bookDAO.updateStock(r.getIdLivre(), -r.getQuantite())) {
                Caddy caddy = caddyDAO.findOpenByClient(r.getIdClient());
                return panierAddDel(false, "Stock insuffisant", caddy, true);
            }

            // Premier caddy_item : on crée aussi le caddy
            Caddy caddy = caddyDAO.findOpenByClient(r.getIdClient());
            if (caddy == null) {
                caddy = new Caddy(r.getIdClient());
                caddyDAO.insert(caddy);
            }

            CaddyItem item = itemDAO.findByCaddyAndBook(caddy.getId(), r.getIdLivre());
            if (item == null) {
                itemDAO.insert(new CaddyItem(caddy.getId(), r.getIdLivre(), r.getQuantite()));
            } else {
                item.setQuantity(item.getQuantity() + r.getQuantite());
                itemDAO.update(item);
            }

            return panierAddDel(true, "Livre ajouté au panier", caddy, true);
        });
    }

    // ------------------------------------------------------- DEL_CADDY_ITEM
    private Reponse delCaddyItem(RequeteDelCaddyItem r) throws SQLException {

        if (r.getQuantite() <= 0) {
            return new ReponseDelCaddyItem(false, "Quantité invalide",
                    new ArrayList<>(), BigDecimal.ZERO);
        }

        return db.transaction(() -> {

            Caddy caddy = caddyDAO.findOpenByClient(r.getIdClient());
            if (caddy == null) {
                return panierAddDel(false, "Aucun panier en cours", null, false);
            }

            CaddyItem item = itemDAO.findByCaddyAndBook(caddy.getId(), r.getIdLivre());
            if (item == null) {
                return panierAddDel(false, "Ce livre n'est pas dans le panier", caddy, false);
            }

            // On ne peut pas retirer plus que ce qui est dans le panier
            int aRetirer = Math.min(r.getQuantite(), item.getQuantity());

            bookDAO.updateStock(r.getIdLivre(), aRetirer);   // remise en stock

            if (aRetirer >= item.getQuantity()) {
                itemDAO.delete(item.getId());
            } else {
                item.setQuantity(item.getQuantity() - aRetirer);
                itemDAO.update(item);
            }

            return panierAddDel(true, "Panier mis à jour", caddy, false);
        });
    }

    // ---------------------------------------------------------- CANCEL_CADDY
    private Reponse cancelCaddy(RequeteCancelCaddy r) throws SQLException {

        return db.transaction(() -> {

            Caddy caddy = caddyDAO.findOpenByClient(r.getIdClient());
            if (caddy == null) {
                return new ReponseCancelCaddy(true, "Aucun panier à annuler");
            }

            // Remise en stock de tous les livres du panier
            for (CaddyItem item : itemDAO.findByCaddy(caddy.getId())) {
                bookDAO.updateStock(item.getBookId(), item.getQuantity());
            }
            itemDAO.deleteByCaddy(caddy.getId());
            caddyDAO.delete(caddy.getId());

            return new ReponseCancelCaddy(true, "Panier annulé");
        });
    }

    // ------------------------------------------------------------ PAY_CADDY
    private Reponse payCaddy(RequetePayCaddy r) throws SQLException {

        return db.transaction(() -> {

            Caddy caddy = caddyDAO.findOpenByClient(r.getIdClient());
            if (caddy == null) {
                return new ReponsePayCaddy(false, "Aucun panier en cours", BigDecimal.ZERO);
            }

            List<CaddyItem> items = itemDAO.findByCaddy(caddy.getId());
            if (items.isEmpty()) {
                return new ReponsePayCaddy(false, "Le panier est vide", BigDecimal.ZERO);
            }

            BigDecimal total = calculerTotal(items);

            // Le stock a déjà été décrémenté à l'ajout : on flagge juste « payé »
            if (!caddyDAO.markPayed(caddy.getId(), total)) {
                return new ReponsePayCaddy(false, "Panier déjà payé", BigDecimal.ZERO);
            }

            return new ReponsePayCaddy(true, "Paiement enregistré", total);
        });
    }

    // ------------------------------------------------------------- outils
    private static String nettoyer(String s) {
        return s == null ? "" : s.trim();
    }

    private Reponse vide(boolean ok, String message) {
        return new ReponseAddCaddyItem(ok, message, new ArrayList<>(), BigDecimal.ZERO);
    }

    private BigDecimal calculerTotal(List<CaddyItem> items) throws SQLException {
        BigDecimal total = BigDecimal.ZERO;
        for (CaddyItem item : items) {
            Book livre = bookDAO.findById(item.getBookId());
            total = total.add(livre.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
        }
        return total;
    }

    /**
     * Construit la réponse ADD/DEL avec le contenu à jour du panier.
     * Si le panier existe, son montant en base est recalculé et mis à jour.
     */
    private Reponse panierAddDel(boolean ok, String message, Caddy caddy,
                                 boolean ajout) throws SQLException {

        List<LigneCaddy> lignes = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        if (caddy != null) {
            List<CaddyItem> items = itemDAO.findByCaddy(caddy.getId());
            for (CaddyItem item : items) {
                Book livre = bookDAO.findById(item.getBookId());
                LigneCaddy ligne = new LigneCaddy(livre, item.getQuantity());
                lignes.add(ligne);
                total = total.add(ligne.getSousTotal());
            }
            if (ok) {
                caddyDAO.updateAmount(caddy.getId(), total);
            }
        }

        return ajout
                ? new ReponseAddCaddyItem(ok, message, lignes, total)
                : new ReponseDelCaddyItem(ok, message, lignes, total);
    }
}
