package interfacegraphique;

import reseau.ConnexionServeur;
import javax.swing.*;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.*;
import java.util.*;

public class FenetrePrincipale extends JFrame {
    private final ConnexionServeur serveur = new ConnexionServeur();
    private final java.util.List<Integer> idAuteurs = new ArrayList<>();
    private final java.util.List<Integer> idSujets = new ArrayList<>();

    private final JTextField titre = new JTextField(), isbn = new JTextField();
    private final JSpinner pages = new JSpinner(new SpinnerNumberModel(0, 0, 100000, 1));
    private final JSpinner annee = new JSpinner(new SpinnerNumberModel(1900, 0, 3000, 1));
    private final JSpinner prix = new JSpinner(new SpinnerNumberModel(0.00, 0.00, 1000000.00, 0.10));
    private final JSpinner stock = new JSpinner(new SpinnerNumberModel(0, 0, 1000000, 1));
    private final JComboBox<String> auteurs = new JComboBox<>(), sujets = new JComboBox<>();
    private final JButton ajouterAuteur = new JButton("Ajouter"), ajouterSujet = new JButton("Ajouter");
    private final JButton vider = new JButton("Vider les champs"), ajouterLivre = new JButton("Ajouter nouveau livre");
    private final DefaultTableModel modele = new DefaultTableModel(
        new Object[]{"Id","Titre","Auteur","Sujet","ISBN","Pages","Année","Prix","Stock"}, 0) {
        public boolean isCellEditable(int r, int c) { return false; }
    };
    private JMenuItem connexion, deconnexion;

    public FenetrePrincipale() {
        super("Application Encodage");
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setSize(1068, 338);
        setResizable(false);
        setLocationRelativeTo(null);
        JPanel p = new JPanel(null);
        p.setBackground(new Color(239,239,239));
        setContentPane(p);
        construireMenu();
        construireFormulaire(p);
        construireTable(p);
        activer(false);
        addWindowListener(new java.awt.event.WindowAdapter() {
            public void windowClosing(java.awt.event.WindowEvent e) { deconnecter(); dispose(); }
        });
    }

    private void construireMenu() {
        JMenuBar bar = new JMenuBar();
        JMenu session = new JMenu("Session");
        connexion = new JMenuItem("Login");
        deconnexion = new JMenuItem("Logout");
        JMenuItem quitter = new JMenuItem("Quitter");
        connexion.addActionListener(e -> connecter());
        deconnexion.addActionListener(e -> deconnecter());
        quitter.addActionListener(e -> { deconnecter(); dispose(); });
        session.add(connexion); session.add(deconnexion); session.addSeparator(); session.add(quitter);
        bar.add(session); setJMenuBar(bar);
    }

    private JLabel label(String s, int x, int y, int w, int h) {
        JLabel l = new JLabel(s); l.setBounds(x,y,w,h);
        l.setFont(new Font("SansSerif", Font.PLAIN, 14)); return l;
    }

    private void construireFormulaire(JPanel p) {
        p.add(label("Titre :",6,8,55,24)); titre.setBounds(66,10,461,25); p.add(titre);
        p.add(label("ISBN :",6,38,55,24)); isbn.setBounds(66,40,331,25); p.add(isbn);
        // format "0" : pas de séparateur de milliers (1504 et non 1,504)
        pages.setEditor(new JSpinner.NumberEditor(pages,"0"));
        annee.setEditor(new JSpinner.NumberEditor(annee,"0"));
        stock.setEditor(new JSpinner.NumberEditor(stock,"0"));
        p.add(label("Pages :",6,69,55,24)); pages.setBounds(66,71,80,25); p.add(pages);
        p.add(label("Prix :",6,100,55,24)); prix.setBounds(66,102,80,25);
        prix.setEditor(new JSpinner.NumberEditor(prix,"0.00")); p.add(prix);
        JLabel lAnnee = label("Année de publication :",150,69,160,24);
        lAnnee.setHorizontalAlignment(SwingConstants.RIGHT); p.add(lAnnee);
        annee.setBounds(316,71,81,25); p.add(annee);
        JLabel lStock = label("Stock :",150,100,160,24);
        lStock.setHorizontalAlignment(SwingConstants.RIGHT); p.add(lStock);
        stock.setBounds(316,102,81,25); p.add(stock);

        vider.setBounds(406,40,121,81); vider.setBackground(new Color(255,184,70));
        vider.setForeground(Color.WHITE); vider.setFocusPainted(false);
        vider.setBorder(new LineBorder(new Color(195,130,35))); vider.addActionListener(e -> viderChamps()); p.add(vider);

        p.add(label("Auteur :",546,8,65,24)); auteurs.setBounds(616,10,291,25); p.add(auteurs);
        ajouterAuteur.setBounds(926,10,131,25); ajouterAuteur.addActionListener(e -> ajouterAuteur()); p.add(ajouterAuteur);
        p.add(label("Sujet :",546,48,65,24)); sujets.setBounds(616,50,291,25); p.add(sujets);
        ajouterSujet.setBounds(926,50,131,25); ajouterSujet.addActionListener(e -> ajouterSujet()); p.add(ajouterSujet);

        ajouterLivre.setBounds(546,90,511,31); ajouterLivre.setBackground(new Color(176,255,176));
        ajouterLivre.setForeground(new Color(120,190,120)); ajouterLivre.setFocusPainted(false);
        ajouterLivre.setBorder(new LineBorder(new Color(110,205,110)));
        ajouterLivre.addActionListener(e -> ajouterLivre()); p.add(ajouterLivre);
    }

    private void construireTable(JPanel p) {
        JLabel entete = label("Liste des livres encodés lors de cette session :",6,150,600,25);
        entete.setForeground(new Color(34,79,143)); entete.setFont(new Font("SansSerif",Font.BOLD,17)); p.add(entete);
        JTable table = new JTable(modele); table.setRowHeight(23); table.setFillsViewportHeight(true);
        table.setFont(new Font("SansSerif",Font.PLAIN,13)); table.setGridColor(new Color(205,205,190));
        table.getTableHeader().setBackground(new Color(255,255,238));
        table.getTableHeader().setFont(new Font("SansSerif",Font.PLAIN,13));
        table.getTableHeader().setReorderingAllowed(false);
        int[] widths={35,250,200,200,150,50,50,50,65};
        for(int i=0;i<widths.length;i++) table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        JScrollPane sp = new JScrollPane(table); sp.setBounds(6,176,1051,98);
        sp.setBorder(new LineBorder(new Color(190,190,190))); p.add(sp);
    }

    private Properties configuration() {
        Properties p = new Properties();
        try (FileInputStream in = new FileInputStream("config_client.txt")) { p.load(in); }
        catch(IOException ignored) {}
        return p;
    }
    private boolean valide(String s) {
        // '#' sépare les champs et '\n' termine la requête : interdits dans les données
        return s != null && !s.trim().isEmpty() && !s.contains("#") && !s.contains("\n") && !s.contains("\r");
    }
    private void connecter() {
        JTextField login = new JTextField(); JPasswordField mdp = new JPasswordField();
        JPanel panneau = new JPanel(new GridLayout(2,2,8,8));
        panneau.add(new JLabel("Login :")); panneau.add(login);
        panneau.add(new JLabel("Mot de passe :")); panneau.add(mdp);
        if(JOptionPane.showConfirmDialog(this,panneau,"Entrée en session",
                JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)!=JOptionPane.OK_OPTION) return;
        String l=login.getText().trim(), m=new String(mdp.getPassword());
        if(!valide(l)||!valide(m)){ erreur("Erreur","Login ou mot de passe invalide."); return; }
        try {
            Properties c=configuration();
            serveur.connecter(c.getProperty("SERVER_HOST","127.0.0.1").trim(),
                    Integer.parseInt(c.getProperty("PORT_ENCODING","5000").trim()));
            serveur.envoyer("LOGIN#"+l+"#"+m);
            if(!"oui".equals(serveur.lireLigne())) {
                serveur.fermer(); erreur("Login","Login ou mot de passe incorrect."); return;
            }
            activer(true); viderDonnees();
            chargerAuteurs(); chargerSujets();
            message("Connexion","Connexion réussie.");
        } catch(Exception ex) { serveur.fermer(); erreur("Connexion impossible",ex.getMessage()); }
    }
    private void chargerAuteurs() throws IOException {
        auteurs.removeAllItems(); idAuteurs.clear(); serveur.envoyer("GET_AUTHORS");
        for(String[] l:serveur.lireListe()) if(l.length>=3) {
            try { idAuteurs.add(Integer.parseInt(l[0])); auteurs.addItem(l[1]+" "+l[2]); }
            catch(NumberFormatException ignored) {}
        }
    }
    private void chargerSujets() throws IOException {
        sujets.removeAllItems(); idSujets.clear(); serveur.envoyer("GET_SUBJECTS");
        for(String[] l:serveur.lireListe()) if(l.length>=2) {
            try { idSujets.add(Integer.parseInt(l[0])); sujets.addItem(l[1]); }
            catch(NumberFormatException ignored) {}
        }
    }
    private void ajouterAuteur() {
        String nom=JOptionPane.showInputDialog(this,"Nom ?","Nouvel auteur",JOptionPane.QUESTION_MESSAGE);
        if(nom==null||nom.trim().isEmpty()) return;
        String prenom=JOptionPane.showInputDialog(this,"Prénom ?","Nouvel auteur",JOptionPane.QUESTION_MESSAGE);
        if(prenom==null||prenom.trim().isEmpty()) return;
        nom=nom.trim(); prenom=prenom.trim();
        if(!valide(nom)||!valide(prenom)){ erreur("Erreur","Le caractère # est interdit."); return; }
        try {
            serveur.envoyer("ADD_AUTHOR#"+nom+"#"+prenom);
            int id=Integer.parseInt(serveur.lireLigne());
            if(id==-1){ erreur("Erreur","Auteur déjà existant ou erreur d'ajout."); return; }
            idAuteurs.add(id); auteurs.addItem(nom+" "+prenom); auteurs.setSelectedIndex(auteurs.getItemCount()-1);
        } catch(IOException ex){ connexionPerdue(ex); }
        catch(NumberFormatException ex){ erreur("Erreur","Réponse inattendue du serveur."); }
    }
    private void ajouterSujet() {
        String nom=JOptionPane.showInputDialog(this,"Nom ?","Nouveau sujet",JOptionPane.QUESTION_MESSAGE);
        if(nom==null||nom.trim().isEmpty()) return;
        nom=nom.trim(); if(!valide(nom)){ erreur("Erreur","Le caractère # est interdit."); return; }
        try {
            serveur.envoyer("ADD_SUBJECT#"+nom); int id=Integer.parseInt(serveur.lireLigne());
            if(id==-1){ erreur("Erreur","Sujet déjà existant ou erreur d'ajout."); return; }
            idSujets.add(id); sujets.addItem(nom); sujets.setSelectedIndex(sujets.getItemCount()-1);
        } catch(IOException ex){ connexionPerdue(ex); }
        catch(NumberFormatException ex){ erreur("Erreur","Réponse inattendue du serveur."); }
    }
    private void ajouterLivre() {
        int ia=auteurs.getSelectedIndex(), is=sujets.getSelectedIndex();
        if(ia<0||is<0||ia>=idAuteurs.size()||is>=idSujets.size()){
            erreur("Erreur","Sélectionnez un auteur et un sujet."); return;
        }
        String t=titre.getText().trim(), i=isbn.getText().trim();
        if(!valide(t)||!valide(i)){ erreur("Erreur","Titre/ISBN vide ou contenant #."); return; }
        int nb=(Integer)pages.getValue(), st=(Integer)stock.getValue(), an=(Integer)annee.getValue();
        double pr=((Number)prix.getValue()).doubleValue();
        String prixTexte=String.format(Locale.US,"%.2f",pr);
        String req="ADD_BOOK#"+idAuteurs.get(ia)+"#"+idSujets.get(is)+"#"+t+"#"+i+"#"+nb+"#"+st+"#"+prixTexte+"#"+an;
        try {
            serveur.envoyer(req); int id=Integer.parseInt(serveur.lireLigne());
            if(id==-1){ erreur("Erreur","Le livre n'a pas pu être ajouté."); return; }
            modele.addRow(new Object[]{id,t,auteurs.getSelectedItem(),sujets.getSelectedItem(),i,nb,an,prixTexte,st});
        } catch(IOException ex){ connexionPerdue(ex); }
        catch(NumberFormatException ex){ erreur("Erreur","Réponse inattendue du serveur."); }
    }
    private void viderChamps() {
        titre.setText(""); isbn.setText(""); pages.setValue(0); prix.setValue(0.00);
        annee.setValue(0); stock.setValue(0);
    }
    private void viderDonnees() {
        auteurs.removeAllItems(); sujets.removeAllItems(); idAuteurs.clear(); idSujets.clear();
        modele.setRowCount(0); viderChamps();
    }
    private void activer(boolean actif) {
        titre.setEnabled(actif); isbn.setEnabled(actif); pages.setEnabled(actif);
        prix.setEnabled(actif); annee.setEnabled(actif); stock.setEnabled(actif);
        auteurs.setEnabled(actif); sujets.setEnabled(actif); ajouterAuteur.setEnabled(actif);
        ajouterSujet.setEnabled(actif); vider.setEnabled(actif); ajouterLivre.setEnabled(actif);
        connexion.setEnabled(!actif); deconnexion.setEnabled(actif);
    }
    // Le serveur ne répond plus : retour à l'état « non loggé »
    private void connexionPerdue(IOException ex) {
        serveur.fermer(); viderDonnees(); activer(false);
        erreur("Connexion perdue", ex.getMessage() + "\nReconnectez-vous.");
    }
    private void deconnecter() {
        if(serveur.estConnecte()) {
            try { serveur.envoyer("LOGOUT"); serveur.lireLigne(); } catch(IOException ignored) {}
        }
        serveur.fermer(); viderDonnees(); activer(false);
    }
    private void message(String t,String m){ JOptionPane.showMessageDialog(this,m,t,JOptionPane.INFORMATION_MESSAGE); }
    private void erreur(String t,String m){ JOptionPane.showMessageDialog(this,m,t,JOptionPane.ERROR_MESSAGE); }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new FenetrePrincipale().setVisible(true));
    }
}
