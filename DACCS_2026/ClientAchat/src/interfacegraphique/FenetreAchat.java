package interfacegraphique;

import bspp.*;
import model.entity.Book;
import reseau.ConnexionBSPP;
import model.viewmodel.BookSearchVM;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/** Application Achat du vendeur (Swing) : un client à la fois devant le vendeur. */
public class FenetreAchat extends JFrame {

    private static final long serialVersionUID = 1L;

    private final transient ConnexionBSPP connexion;

    // --- état de la session ---
    private int numeroClient = -1;            // -1 : aucun client en cours
    private transient List<Book> resultats = new ArrayList<>();
    private transient List<LigneCaddy> panier = new ArrayList<>();
    private BookSearchVM derniereRecherche = new BookSearchVM();
    private boolean occupe = false;           // une requête est en cours

    // --- client ---
    private final JTextField tfNom = champ("tfNom");
    private final JTextField tfPrenom = champ("tfPrenom");
    private final JCheckBox cbNouveau = new JCheckBox("Nouveau client");
    private final JButton btClient = bouton("btClient", "Valider le client");
    private final JLabel lbClient = new JLabel("Aucun client en cours");

    // --- recherche ---
    private final JTextField tfTitre = champ("tfTitre");
    private final JTextField tfAuteurNom = champ("tfAuteurNom");
    private final JTextField tfAuteurPrenom = champ("tfAuteurPrenom");
    private final JTextField tfSujet = champ("tfSujet");
    private final JTextField tfPrixMax = champ("tfPrixMax");
    private final JButton btRechercher = bouton("btRechercher", "Rechercher");
    private final JButton btToutAfficher = bouton("btToutAfficher", "Tout afficher");
    private final JSpinner spQuantite = new JSpinner(new SpinnerNumberModel(1, 1, 999, 1));
    private final JButton btAjouter = bouton("btAjouter", "Ajouter au panier");

    private final DefaultTableModel modeleLivres = modele(
            "Id", "Titre", "Auteur", "Sujet", "Prix", "Stock");
    private final JTable tableLivres = new JTable(modeleLivres);

    // --- panier ---
    private final DefaultTableModel modelePanier = modele(
            "Id", "Titre", "Auteur", "Prix", "Quantité", "Sous-total");
    private final JTable tablePanier = new JTable(modelePanier);
    private final JLabel lbTotal = new JLabel("Total : 0,00 €");
    private final JButton btSupprimer = bouton("btSupprimer", "Supprimer la ligne");
    private final JButton btVider = bouton("btVider", "Vider le panier");
    private final JButton btPayer = bouton("btPayer", "Payer");
    private final JButton btAnnuler = bouton("btAnnuler", "Annuler");

    private final JLabel lbStatut = new JLabel(" ");

    public FenetreAchat(ConnexionBSPP connexion) {
        super("Application Achat - Vendeur");
        this.connexion = connexion;
        construireInterface();
        brancherActions();
        majEtat();

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosing(java.awt.event.WindowEvent e) { quitter(); }
        });
        setSize(1100, 720);
        setLocationRelativeTo(null);
    }

    // ================================================================ interface
    private static JTextField champ(String nom) {
        JTextField tf = new JTextField();
        tf.setName(nom);
        return tf;
    }

    private static JButton bouton(String nom, String texte) {
        JButton b = new JButton(texte);
        b.setName(nom);
        return b;
    }

    private static DefaultTableModel modele(String... colonnes) {
        return new DefaultTableModel(colonnes, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
    }

    private void construireInterface() {
        JPanel racine = new JPanel(new BorderLayout(8, 8));
        racine.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        // ---- bandeau client ----
        JPanel client = new JPanel(new GridBagLayout());
        client.setBorder(BorderFactory.createTitledBorder("Client"));
        GridBagConstraints c = contraintes();
        placer(client, c, 0, 0, 0, new JLabel("Nom :"));
        placer(client, c, 1, 0, 1, tfNom);
        placer(client, c, 2, 0, 0, new JLabel("Prénom :"));
        placer(client, c, 3, 0, 1, tfPrenom);
        placer(client, c, 4, 0, 0, cbNouveau);
        placer(client, c, 5, 0, 0, btClient);
        lbClient.setFont(lbClient.getFont().deriveFont(Font.BOLD));
        lbClient.setName("lbClient");
        c.gridwidth = 6;
        placer(client, c, 0, 1, 1, lbClient);
        c.gridwidth = 1;

        // ---- recherche ----
        JPanel recherche = new JPanel(new BorderLayout(4, 4));
        recherche.setBorder(BorderFactory.createTitledBorder("Recherche de livres"));

        JPanel criteres = new JPanel(new GridBagLayout());
        GridBagConstraints k = contraintes();
        placer(criteres, k, 0, 0, 0, new JLabel("Titre :"));
        placer(criteres, k, 1, 0, 1, tfTitre);
        placer(criteres, k, 2, 0, 0, new JLabel("Sujet :"));
        placer(criteres, k, 3, 0, 1, tfSujet);
        placer(criteres, k, 0, 1, 0, new JLabel("Auteur (nom) :"));
        placer(criteres, k, 1, 1, 1, tfAuteurNom);
        placer(criteres, k, 2, 1, 0, new JLabel("Auteur (prénom) :"));
        placer(criteres, k, 3, 1, 1, tfAuteurPrenom);
        placer(criteres, k, 0, 2, 0, new JLabel("Prix max (€) :"));
        placer(criteres, k, 1, 2, 1, tfPrixMax);
        JPanel boutonsRecherche = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        boutonsRecherche.add(btToutAfficher);
        boutonsRecherche.add(btRechercher);
        k.gridwidth = 2;
        placer(criteres, k, 2, 2, 1, boutonsRecherche);
        k.gridwidth = 1;

        tableLivres.setName("tableLivres");
        tableLivres.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tableLivres.getColumnModel().getColumn(0).setMaxWidth(50);
        tableLivres.getColumnModel().getColumn(4).setMaxWidth(80);
        tableLivres.getColumnModel().getColumn(5).setMaxWidth(60);

        JPanel ajout = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 2));
        ajout.add(new JLabel("Quantité :"));
        spQuantite.setName("spQuantite");
        ajout.add(spQuantite);
        ajout.add(btAjouter);

        recherche.add(criteres, BorderLayout.NORTH);
        recherche.add(new JScrollPane(tableLivres), BorderLayout.CENTER);
        recherche.add(ajout, BorderLayout.SOUTH);

        // ---- panier ----
        JPanel zonePanier = new JPanel(new BorderLayout(4, 4));
        zonePanier.setBorder(BorderFactory.createTitledBorder("Panier du client"));
        tablePanier.setName("tablePanier");
        tablePanier.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tablePanier.getColumnModel().getColumn(0).setMaxWidth(50);
        tablePanier.getColumnModel().getColumn(4).setMaxWidth(80);

        lbTotal.setName("lbTotal");
        lbTotal.setFont(lbTotal.getFont().deriveFont(Font.BOLD, 16f));

        btPayer.setBackground(new Color(140, 230, 140));
        btAnnuler.setBackground(new Color(255, 190, 80));

        JPanel bas = new JPanel(new BorderLayout());
        JPanel boutonsPanier = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 2));
        boutonsPanier.add(btSupprimer);
        boutonsPanier.add(btVider);
        boutonsPanier.add(btAnnuler);
        boutonsPanier.add(btPayer);
        bas.add(lbTotal, BorderLayout.WEST);
        bas.add(boutonsPanier, BorderLayout.EAST);

        zonePanier.add(new JScrollPane(tablePanier), BorderLayout.CENTER);
        zonePanier.add(bas, BorderLayout.SOUTH);

        // ---- assemblage ----
        JSplitPane centre = new JSplitPane(JSplitPane.VERTICAL_SPLIT, recherche, zonePanier);
        centre.setResizeWeight(0.58);
        centre.setBorder(null);

        lbStatut.setName("lbStatut");
        lbStatut.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 4));

        racine.add(client, BorderLayout.NORTH);
        racine.add(centre, BorderLayout.CENTER);
        racine.add(lbStatut, BorderLayout.SOUTH);
        setContentPane(racine);
    }

    private static GridBagConstraints contraintes() {
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 4, 3, 4);
        c.fill = GridBagConstraints.HORIZONTAL;
        return c;
    }

    private static void placer(JPanel p, GridBagConstraints c, int x, int y, double poids, Component comp) {
        c.gridx = x; c.gridy = y; c.weightx = poids;
        p.add(comp, c);
    }

    // ================================================================== actions
    private void brancherActions() {
        btClient.addActionListener(e -> actionClient());
        btRechercher.addActionListener(e -> actionRechercher());
        btToutAfficher.addActionListener(e -> {
            tfTitre.setText(""); tfSujet.setText(""); tfAuteurNom.setText("");
            tfAuteurPrenom.setText(""); tfPrixMax.setText("");
            actionRechercher();
        });
        btAjouter.addActionListener(e -> actionAjouter());
        btSupprimer.addActionListener(e -> actionSupprimer());
        btVider.addActionListener(e -> actionVider());
        btPayer.addActionListener(e -> actionPayer());
        btAnnuler.addActionListener(e -> actionAnnuler());

        // Entrée dans un champ de recherche = Rechercher
        for (JTextField tf : new JTextField[]{tfTitre, tfSujet, tfAuteurNom, tfAuteurPrenom, tfPrixMax})
            tf.addActionListener(e -> actionRechercher());
        // Entrée dans nom / prénom = Valider le client
        tfNom.addActionListener(e -> actionClient());
        tfPrenom.addActionListener(e -> actionClient());

        // les boutons dépendent de la sélection
        tableLivres.getSelectionModel().addListSelectionListener(e -> majEtat());
        tablePanier.getSelectionModel().addListSelectionListener(e -> majEtat());
    }

    /** Active / désactive les contrôles selon l'état de la session. */
    private void majEtat() {
        boolean client = numeroClient > 0;
        boolean panierNonVide = !panier.isEmpty();

        tfNom.setEnabled(!client && !occupe);
        tfPrenom.setEnabled(!client && !occupe);
        cbNouveau.setEnabled(!client && !occupe);
        btClient.setEnabled(!client && !occupe);

        btRechercher.setEnabled(!occupe);
        btToutAfficher.setEnabled(!occupe);
        btAjouter.setEnabled(client && !occupe && tableLivres.getSelectedRow() >= 0);
        spQuantite.setEnabled(client && !occupe);

        btSupprimer.setEnabled(client && !occupe && tablePanier.getSelectedRow() >= 0);
        btVider.setEnabled(client && !occupe && panierNonVide);
        btPayer.setEnabled(client && !occupe && panierNonVide);
        btAnnuler.setEnabled(client && !occupe);

        setCursor(occupe ? Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR) : Cursor.getDefaultCursor());
    }

    /** Exécute un appel réseau hors du thread graphique, puis traite le résultat dans ce thread. */
    private <T> void appeler(Callable<T> tache, Consumer<T> succes) {
        occupe = true;
        majEtat();
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception {
                return tache.call();
            }
            @Override protected void done() {
                occupe = false;
                try {
                    succes.accept(get());
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause() != null ? e.getCause() : e;
                    statut("Erreur : " + cause.getMessage());
                    erreur(cause instanceof IOException
                            ? "Communication impossible avec le serveur (" + connexion.getAdresse() + ")\n"
                              + cause.getMessage()
                            : String.valueOf(cause));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                majEtat();
            }
        }.execute();
    }

    // ---- CLIENT ----
    private void actionClient() {
        String nom = tfNom.getText().trim();
        String prenom = tfPrenom.getText().trim();
        if (nom.isEmpty() || prenom.isEmpty()) {
            erreur("Encodez le nom et le prénom du client");
            return;
        }
        boolean nouveau = cbNouveau.isSelected();

        appeler(() -> connexion.client(nom, prenom, nouveau), r -> {
            if (!r.isOk()) {
                statut(r.getMessage());
                erreur(r.getMessage());
                return;
            }
            numeroClient = r.getNumeroClient();
            lbClient.setText("Client n° " + numeroClient + " : " + prenom + " " + nom
                    + (r.isDejaExistant() ? " (déjà enregistré)" : " (nouveau client)"));
            statut(r.getMessage());
            afficherPanier(new ArrayList<>(), BigDecimal.ZERO);
        });
    }

    // ---- SELECT_BOOK ----
    private void actionRechercher() {
        BookSearchVM criteres = new BookSearchVM();
        criteres.setTitle(tfTitre.getText().trim());
        criteres.setSubjectName(tfSujet.getText().trim());
        criteres.setAuthorLastName(tfAuteurNom.getText().trim());
        criteres.setAuthorFirstName(tfAuteurPrenom.getText().trim());

        String prix = tfPrixMax.getText().trim().replace(',', '.');
        if (!prix.isEmpty()) {
            try {
                BigDecimal max = new BigDecimal(prix);
                if (max.signum() < 0) throw new NumberFormatException();
                criteres.setMaxPrice(max);
            } catch (NumberFormatException e) {
                erreur("Prix maximum invalide : " + tfPrixMax.getText());
                return;
            }
        }
        derniereRecherche = criteres;
        lancerRecherche(criteres, true);
    }

    private void lancerRecherche(BookSearchVM criteres, boolean avecMessage) {
        appeler(() -> connexion.selectBook(criteres), r -> {
            afficherLivres(r.getLivres());
            if (avecMessage) statut(r.getMessage());
        });
    }

    // ---- ADD_CADDY_ITEM ----
    private void actionAjouter() {
        int ligne = tableLivres.getSelectedRow();
        if (ligne < 0 || numeroClient < 0) return;
        Book livre = resultats.get(ligne);
        int quantite = ((Number) spQuantite.getValue()).intValue();
        int client = numeroClient;

        appeler(() -> connexion.addCaddyItem(client, livre.getId(), quantite), r -> {
            afficherPanier(r.getLignes(), r.getTotal());
            statut(r.getMessage());
            if (!r.isOk()) {
                erreur(r.getMessage() + " : « " + livre.getTitle() + " »");
            }
            lancerRecherche(derniereRecherche, false);   // stock à jour
        });
    }

    // ---- DEL_CADDY_ITEM ----
    private void actionSupprimer() {
        int ligne = tablePanier.getSelectedRow();
        if (ligne < 0 || numeroClient < 0) return;
        LigneCaddy lc = panier.get(ligne);
        int client = numeroClient;

        // on retire toute la quantité de cette ligne
        appeler(() -> connexion.delCaddyItem(client, lc.getLivre().getId(), lc.getQuantite()), r -> {
            afficherPanier(r.getLignes(), r.getTotal());
            statut(r.getMessage());
            if (!r.isOk()) erreur(r.getMessage());
            lancerRecherche(derniereRecherche, false);
        });
    }

    // ---- vider : le panier est supprimé, mais le client reste devant le vendeur ----
    private void actionVider() {
        if (numeroClient < 0) return;
        if (JOptionPane.showConfirmDialog(this, "Vider complètement le panier ?",
                "Vider le panier", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        int client = numeroClient;

        appeler(() -> connexion.cancelCaddy(client), r -> {
            statut(r.getMessage());
            if (!r.isOk()) { erreur(r.getMessage()); return; }
            afficherPanier(new ArrayList<>(), BigDecimal.ZERO);
            lancerRecherche(derniereRecherche, false);
        });
    }

    // ---- PAY_CADDY : fin de session ----
    private void actionPayer() {
        if (numeroClient < 0 || panier.isEmpty()) return;
        String montant = formatEuro(totalAffiche());
        if (JOptionPane.showConfirmDialog(this, "Confirmer le paiement de " + montant + " ?",
                "Payer", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        int client = numeroClient;

        appeler(() -> connexion.payCaddy(client), r -> {
            if (!r.isOk()) {
                statut(r.getMessage());
                erreur(r.getMessage());
                return;
            }
            JOptionPane.showMessageDialog(this,
                    "Paiement de " + formatEuro(r.getMontant()) + " enregistré.\nMerci !",
                    "Paiement", JOptionPane.INFORMATION_MESSAGE);
            nouvelleSession("Paiement enregistré : " + formatEuro(r.getMontant()));
            lancerRecherche(derniereRecherche, false);
        });
    }

    // ---- CANCEL_CADDY : fin de session ----
    private void actionAnnuler() {
        if (numeroClient < 0) return;
        if (!panier.isEmpty() && JOptionPane.showConfirmDialog(this,
                "Annuler l'achat ? Le panier sera supprimé.",
                "Annuler", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        int client = numeroClient;

        appeler(() -> connexion.cancelCaddy(client), r -> {
            if (!r.isOk()) { statut(r.getMessage()); erreur(r.getMessage()); return; }
            nouvelleSession("Achat annulé");
            lancerRecherche(derniereRecherche, false);
        });
    }

    /** Remet l'application à zéro : prête pour le client suivant. */
    private void nouvelleSession(String message) {
        numeroClient = -1;
        tfNom.setText("");
        tfPrenom.setText("");
        cbNouveau.setSelected(false);
        lbClient.setText("Aucun client en cours");
        afficherPanier(new ArrayList<>(), BigDecimal.ZERO);
        statut(message + " - prêt pour le client suivant");
        tfNom.requestFocusInWindow();
    }

    private void quitter() {
        if (numeroClient > 0 && !panier.isEmpty()) {
            int choix = JOptionPane.showConfirmDialog(this,
                    "Un panier est en cours.\nL'annuler avant de quitter (les livres retournent en stock) ?",
                    "Quitter", JOptionPane.YES_NO_CANCEL_OPTION);
            if (choix == JOptionPane.CANCEL_OPTION || choix == JOptionPane.CLOSED_OPTION) return;
            if (choix == JOptionPane.YES_OPTION) {
                try { connexion.cancelCaddy(numeroClient); }
                catch (IOException e) { erreur("Annulation impossible : " + e.getMessage()); return; }
            }
        }
        dispose();
        System.exit(0);
    }

    // ================================================================ affichage
    private void afficherLivres(List<Book> livres) {
        // le livre sélectionné le reste après un rafraîchissement (stock mis à jour)
        int selectionne = tableLivres.getSelectedRow();
        int idSelectionne = (selectionne >= 0 && selectionne < resultats.size())
                ? resultats.get(selectionne).getId() : -1;

        resultats = new ArrayList<>(livres);
        modeleLivres.setRowCount(0);
        for (Book b : livres) {
            modeleLivres.addRow(new Object[]{b.getId(), b.getTitle(), b.getAuthorName(),
                    b.getSubjectName(), formatEuro(b.getPrice()), b.getStockQuantity()});
        }

        for (int i = 0; i < livres.size(); i++) {
            if (livres.get(i).getId() == idSelectionne) {
                tableLivres.setRowSelectionInterval(i, i);
                break;
            }
        }
        majEtat();
    }

    private void afficherPanier(List<LigneCaddy> lignes, BigDecimal total) {
        panier = new ArrayList<>(lignes);
        modelePanier.setRowCount(0);
        for (LigneCaddy l : lignes) {
            Book b = l.getLivre();
            modelePanier.addRow(new Object[]{b.getId(), b.getTitle(), b.getAuthorName(),
                    formatEuro(b.getPrice()), l.getQuantite(), formatEuro(l.getSousTotal())});
        }
        lbTotal.setText("Total : " + formatEuro(total));
        majEtat();
    }

    private BigDecimal totalAffiche() {
        BigDecimal total = BigDecimal.ZERO;
        for (LigneCaddy l : panier) total = total.add(l.getSousTotal());
        return total;
    }

    private static String formatEuro(BigDecimal montant) {
        return String.format(java.util.Locale.FRANCE, "%,.2f €", montant);
    }

    private void statut(String message) {
        lbStatut.setText(message);
    }

    private void erreur(String message) {
        JOptionPane.showMessageDialog(this, message, "Erreur", JOptionPane.ERROR_MESSAGE);
    }

    // ===================================================================== main
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            FenetreAchat fenetre = new FenetreAchat(ConnexionBSPP.depuisConfiguration());
            fenetre.setVisible(true);
            fenetre.lancerRecherche(fenetre.derniereRecherche, true);   // catalogue affiché au démarrage
        });
    }
}
