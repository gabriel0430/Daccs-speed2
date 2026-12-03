import model.dao.*;
import model.entity.*;
import model.viewmodel.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/** Teste tous les DAO et les SearchVM. Nettoie ce qu'il crée. */
public class TestDAO {

    static int ok = 0, ko = 0;

    static void check(String nom, boolean condition) {
        if (condition) { ok++; System.out.println("  [OK] " + nom); }
        else           { ko++; System.out.println("  [ECHEC] " + nom); }
    }

    public static void main(String[] args) throws Exception {

        ConnectDB db = ConnectDB.getInstance();
        SubjectDAO subjectDAO = SubjectDAO.getInstance();
        AuthorDAO authorDAO = AuthorDAO.getInstance();
        BookDAO bookDAO = BookDAO.getInstance();
        ClientDAO clientDAO = ClientDAO.getInstance();
        CaddyDAO caddyDAO = CaddyDAO.getInstance();
        CaddyItemDAO itemDAO = CaddyItemDAO.getInstance();

        String tag = "ZZTEST" + System.currentTimeMillis() % 100000;

        System.out.println("== Instances uniques ==");
        check("SubjectDAO singleton", subjectDAO == SubjectDAO.getInstance());
        check("BookDAO singleton", bookDAO == BookDAO.getInstance());
        check("ConnectDB singleton (connexion unique)", db == ConnectDB.getInstance());
        check("les entités implémentent Entity", new Author() instanceof Entity && new Book() instanceof Entity
                && new Subject() instanceof Entity && new Client() instanceof Entity
                && new Caddy() instanceof Entity && new CaddyItem() instanceof Entity);

        System.out.println("== Subject ==");
        Subject s = new Subject(tag + "-sujet");
        int sid = subjectDAO.insert(s);
        check("insert subject", sid > 0 && s.getId() == sid);
        check("insert doublon -> exception",
                tryInsertFails(() -> subjectDAO.insert(new Subject(tag + "-sujet"))));
        check("findById", subjectDAO.findById(sid).getName().equals(tag + "-sujet"));
        check("search nom exact",
                subjectDAO.search(new SubjectSearchVM(null, tag + "-sujet")).size() == 1);
        check("search nom partiel = rien (exact)",
                subjectDAO.search(new SubjectSearchVM(null, tag)).isEmpty());
        check("search id", subjectDAO.search(new SubjectSearchVM(sid, null)).size() == 1);
        s.setName(tag + "-sujet2");
        check("update", subjectDAO.update(s) && subjectDAO.findById(sid).getName().endsWith("2"));

        System.out.println("== Author ==");
        Author a = new Author(tag + "Dupont", tag + "Jean", LocalDate.of(1970, 5, 17));
        int aid = authorDAO.insert(a);
        check("insert author", aid > 0);
        check("findById + date", authorDAO.findById(aid).getBirthDate().equals(LocalDate.of(1970, 5, 17)));
        check("search nom LIKE", authorDAO.search(new AuthorSearchVM(null, "upon", null)).stream()
                .anyMatch(x -> x.getId() == aid));
        check("search prénom LIKE", authorDAO.search(new AuthorSearchVM(null, null, tag + "Je")).size() == 1);
        check("search nom+prénom incohérents = rien",
                authorDAO.search(new AuthorSearchVM(null, tag + "Dupont", "Zzzz")).isEmpty());
        check("search % saisi n'est pas un joker",
                authorDAO.search(new AuthorSearchVM(null, tag + "%", null)).isEmpty());
        a.setFirstName(tag + "Jacques");
        check("update", authorDAO.update(a) && authorDAO.findById(aid).getFirstName().endsWith("Jacques"));
        Author sansDate = new Author(tag + "Anonyme", "X", null);
        int aid2 = authorDAO.insert(sansDate);
        check("birthDate null accepté", aid2 > 0 && authorDAO.findById(aid2).getBirthDate() == null);

        System.out.println("== Book ==");
        Book b = new Book(aid, sid, tag + " Les Misérables", "978-" + tag, 1500, 5,
                new BigDecimal("12.50"), 1862);
        int bid = bookDAO.insert(b);
        check("insert book", bid > 0);
        check("insert auteur inexistant -> exception",
                tryInsertFails(() -> bookDAO.insert(new Book(999999, sid, "x", "y", 1, 1, BigDecimal.ONE, 2000))));
        Book lu = bookDAO.findById(bid);
        check("findById (prix BigDecimal)", lu.getPrice().compareTo(new BigDecimal("12.50")) == 0);
        check("search titre LIKE", bookDAO.search(bvm(null, "misérab", null, null, null, null)).size() == 1);
        check("search auteur nom LIKE", bookDAO.search(bvm(null, tag, tag + "Dup", null, null, null)).size() == 1);
        check("search auteur prénom LIKE", bookDAO.search(bvm(null, tag, null, tag + "Jacq", null, null)).size() == 1);
        check("search sujet LIKE", bookDAO.search(bvm(null, null, null, null, tag + "-sujet2", null)).size() == 1);
        check("search prix max inclus (12.50)", bookDAO.search(bvm(null, tag, null, null, null, "12.50")).size() == 1);
        check("search prix max exclu (12.49)", bookDAO.search(bvm(null, tag, null, null, null, "12.49")).isEmpty());
        check("search id", bookDAO.search(bvm(bid, null, null, null, null, null)).size() == 1);
        check("search combiné", bookDAO.search(bvm(null, "misér", tag + "Dup", null, tag + "-sujet2", "20")).size() == 1);
        check("search vm vide = tous", bookDAO.search(new BookSearchVM()).size() == bookDAO.findAll().size());
        check("search null = tous", bookDAO.search(null).size() == bookDAO.findAll().size());
        lu.setPageCount(1600);
        check("update", bookDAO.update(lu) && bookDAO.findById(bid).getPageCount() == 1600);

        System.out.println("== Stock atomique ==");
        check("retrait 2 sur 5", bookDAO.updateStock(bid, -2) && bookDAO.findById(bid).getStockQuantity() == 3);
        check("retrait 4 sur 3 refusé", !bookDAO.updateStock(bid, -4) && bookDAO.findById(bid).getStockQuantity() == 3);
        check("ajout 2", bookDAO.updateStock(bid, 2) && bookDAO.findById(bid).getStockQuantity() == 5);
        check("livre inconnu refusé", !bookDAO.updateStock(999999, -1));

        // 12 threads veulent chacun 1 exemplaire, il n'y en a que 5
        AtomicInteger reussis = new AtomicInteger();
        Thread[] threads = new Thread[12];
        for (int i = 0; i < threads.length; i++) {
            threads[i] = new Thread(() -> {
                try { if (bookDAO.updateStock(bid, -1)) reussis.incrementAndGet(); }
                catch (Exception e) { e.printStackTrace(); }
            });
            threads[i].start();
        }
        for (Thread t : threads) t.join();
        check("concurrence : exactement 5 ventes sur 12 (" + reussis.get() + ")", reussis.get() == 5);
        check("concurrence : stock final = 0", bookDAO.findById(bid).getStockQuantity() == 0);
        bookDAO.updateStock(bid, 5);

        System.out.println("== Client ==");
        Client c = new Client(tag + "Martin", "Paul");
        int cid = clientDAO.insert(c);
        check("insert client", cid > 0);
        check("findByName exact", clientDAO.findByName(tag + "Martin", "Paul").getId() == cid);
        check("findByName inconnu = null", clientDAO.findByName(tag + "Nobody", "Paul") == null);
        check("doublon client -> exception", tryInsertFails(() -> clientDAO.insert(new Client(tag + "Martin", "Paul"))));

        System.out.println("== Caddy / CaddyItem ==");
        Caddy cad = new Caddy(cid);
        int cadId = caddyDAO.insert(cad);
        check("insert caddy", cadId > 0);
        Caddy cl = caddyDAO.findById(cadId);
        check("date posée par la BD", cl.getDate() != null && !cl.isPayed());
        check("findOpenByClient", caddyDAO.findOpenByClient(cid).getId() == cadId);
        int itemId = itemDAO.insert(new CaddyItem(cadId, bid, 2));
        check("insert item", itemId > 0);
        check("findByCaddy", itemDAO.findByCaddy(cadId).size() == 1);
        check("findByCaddyAndBook", itemDAO.findByCaddyAndBook(cadId, bid).getQuantity() == 2);
        CaddyItem it = itemDAO.findById(itemId);
        it.setQuantity(3);
        check("update item", itemDAO.update(it) && itemDAO.findById(itemId).getQuantity() == 3);

        // Transaction réussie : stock -3 + item mis à jour
        db.transaction(() -> {
            bookDAO.updateStock(bid, -3);
            caddyDAO.updateAmount(cadId, new BigDecimal("37.50"));
            return null;
        });
        check("transaction commit", bookDAO.findById(bid).getStockQuantity() == 2
                && caddyDAO.findById(cadId).getAmount().compareTo(new BigDecimal("37.50")) == 0);

        // Transaction échouée : tout doit être annulé
        try {
            db.transaction(() -> {
                bookDAO.updateStock(bid, -1);
                itemDAO.insert(new CaddyItem(cadId, 999999, 1)); // livre inexistant -> exception
                return null;
            });
        } catch (Exception e) { /* attendu */ }
        check("transaction rollback (stock inchangé)", bookDAO.findById(bid).getStockQuantity() == 2);
        check("autocommit rétabli", db.getConnection().getAutoCommit());

        check("markPayed", caddyDAO.markPayed(cadId, new BigDecimal("37.50")) && caddyDAO.findById(cadId).isPayed());
        check("markPayed 2e fois refusé", !caddyDAO.markPayed(cadId, new BigDecimal("1")));
        check("plus de panier ouvert", caddyDAO.findOpenByClient(cid) == null);

        System.out.println("== Suppressions (nettoyage) ==");
        check("deleteByCaddy", itemDAO.deleteByCaddy(cadId) == 1);
        check("delete caddy", caddyDAO.delete(cadId));
        check("delete client", clientDAO.delete(cid));
        check("delete book", bookDAO.delete(bid));
        check("delete author", authorDAO.delete(aid) && authorDAO.delete(aid2));
        check("delete subject", subjectDAO.delete(sid));
        check("delete inexistant = false", !subjectDAO.delete(sid));

        db.close();
        System.out.println("\nRésultat : " + ok + " OK, " + ko + " échec(s)");
        System.exit(ko == 0 ? 0 : 1);
    }

    static BookSearchVM bvm(Integer id, String title, String ln, String fn, String subj, String max) {
        return new BookSearchVM(id, title, ln, fn, subj, max == null ? null : new BigDecimal(max));
    }

    interface Insertion { int run() throws Exception; }

    static boolean tryInsertFails(Insertion i) {
        try { i.run(); return false; } catch (Exception e) { return true; }
    }
}
