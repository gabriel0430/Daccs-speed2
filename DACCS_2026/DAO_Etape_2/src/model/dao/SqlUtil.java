package model.dao;

/** Petits utilitaires SQL communs aux DAO. */
final class SqlUtil {

    private SqlUtil() {
    }

    /** true si la chaîne contient quelque chose (critère à appliquer). */
    static boolean present(String s) {
        return s != null && !s.trim().isEmpty();
    }

    /** Motif LIKE "contient" : %, _ et \ saisis par l'utilisateur sont neutralisés. */
    static String contient(String s) {
        String propre = s.trim()
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + propre + "%";
    }
}
