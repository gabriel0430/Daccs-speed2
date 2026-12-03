/*
 * Serveur Encodage - protocole OBEP (Online Books Encoding Protocol)
 *
 *  - serveur de CONNEXIONS : un client garde sa connexion du LOGIN au LOGOUT ;
 *  - multi-threads POSIX, modèle « pool de threads » : N threads créés au
 *    démarrage attendent qu'une connexion soit déposée dans une file ;
 *  - PORT_ENCODING et THREAD_POOL_SIZE lus dans config.txt.
 *
 * Trame : une requête = une ligne texte terminée par '\n', champs séparés par '#'
 *   LOGIN#login#password                         -> oui | non
 *   LOGOUT                                       -> deconnecte (puis fermeture)
 *   GET_AUTHORS                                  -> id;nom;prenom ... puis END
 *   GET_SUBJECTS                                 -> id;nom ... puis END
 *   ADD_AUTHOR#nom#prenom                        -> id | -1 (déjà existant)
 *   ADD_SUBJECT#nom                              -> id | -1 (déjà existant)
 *   ADD_BOOK#auteur#sujet#titre#isbn#pages#stock#prix#annee -> id | -1
 * Toute commande autre que LOGIN/LOGOUT exige d'être loggé.
 */
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <pthread.h>
#include <mysql.h>
#include "../Socket/socket.h"

#define MAX_QUEUE     100
#define TAILLE_LIGNE  1024
#define MAX_CHAMPS    10
#define TAILLE_CHAMP  100

/* ------------------------------------------------------------ configuration */
typedef struct {
    int  port;
    int  poolSize;
    char dbHost[64];
    char dbUser[64];
    char dbPassword[64];
    char dbName[64];
} CONFIG;

static CONFIG config = { 5000, 4, "localhost", "Student", "PassStudent1_", "PourStudent" };

/* ------------------------------------------- file des connexions à traiter */
static int clientQueue[MAX_QUEUE];
static int queueDebut = 0, queueFin = 0, queueNb = 0;
static pthread_mutex_t mutexQueue = PTHREAD_MUTEX_INITIALIZER;
static pthread_cond_t  condQueue  = PTHREAD_COND_INITIALIZER;

/* Lit config.txt (lignes CLE=VALEUR). Les clés absentes gardent leur valeur par défaut. */
static int lireConfiguration(const char* fichier) {
    FILE* f = fopen(fichier, "r");
    if (!f) return -1;

    char ligne[256];
    while (fgets(ligne, sizeof(ligne), f)) {
        ligne[strcspn(ligne, "\r\n")] = '\0';
        char* egal = strchr(ligne, '=');
        if (!egal || ligne[0] == '#') continue;
        *egal = '\0';
        const char* cle = ligne;
        const char* val = egal + 1;

        if      (strcmp(cle, "PORT_ENCODING") == 0)    config.port = atoi(val);
        else if (strcmp(cle, "THREAD_POOL_SIZE") == 0) config.poolSize = atoi(val);
        else if (strcmp(cle, "DB_HOST") == 0)     snprintf(config.dbHost, sizeof(config.dbHost), "%s", val);
        else if (strcmp(cle, "DB_USER") == 0)     snprintf(config.dbUser, sizeof(config.dbUser), "%s", val);
        else if (strcmp(cle, "DB_PASSWORD") == 0) snprintf(config.dbPassword, sizeof(config.dbPassword), "%s", val);
        else if (strcmp(cle, "DB_NAME") == 0)     snprintf(config.dbName, sizeof(config.dbName), "%s", val);
    }
    fclose(f);

    if (config.port <= 0 || config.poolSize <= 0) {
        fprintf(stderr, "Valeurs invalides dans %s\n", fichier);
        return -1;
    }
    return 0;
}

/* ------------------------------------------------------------- base de données */
static MYSQL* connecterBD(void) {
    MYSQL* conn = mysql_init(NULL);
    if (!conn) return NULL;
    if (!mysql_real_connect(conn, config.dbHost, config.dbUser, config.dbPassword,
                            config.dbName, 0, NULL, 0)) {
        fprintf(stderr, "[Serveur Encodage] Connexion MySQL impossible : %s\n", mysql_error(conn));
        mysql_close(conn);
        return NULL;
    }
    mysql_set_character_set(conn, "utf8mb4");
    return conn;
}

/* Chaque thread du pool possède SA connexion MySQL (une connexion MySQL ne doit pas
   être utilisée par deux threads en même temps) : aucun mutex n'est donc nécessaire
   autour des requêtes. Si la connexion a été perdue, on la recrée. */
static MYSQL* verifierBD(MYSQL* conn) {
    if (conn && mysql_ping(conn) == 0) return conn;
    if (conn) mysql_close(conn);
    return connecterBD();
}

/* Exécute un INSERT ; retourne l'id généré, ou -1 (doublon, clé étrangère inexistante...). */
static long inserer(MYSQL* conn, const char* requete) {
    if (mysql_query(conn, requete) != 0) {
        fprintf(stderr, "[Serveur Encodage] Erreur SQL : %s\n", mysql_error(conn));
        return -1;
    }
    return (long) mysql_insert_id(conn);
}

/* Échappe une chaîne pour l'insérer entre quotes dans une requête SQL
   (protection contre l'injection SQL). dest doit faire 2*strlen(src)+1 octets. */
static void echapper(MYSQL* conn, char* dest, const char* src) {
    mysql_real_escape_string(conn, dest, src, strlen(src));
}

/* ----------------------------------------------------------------- outils */
static void envoyerLigne(int sock, const char* ligne) {
    envoyerDonnees(sock, ligne, strlen(ligne));
    envoyerDonnees(sock, "\n", 1);
}

static void envoyerEntier(int sock, long valeur) {
    char rep[32];
    snprintf(rep, sizeof(rep), "%ld", valeur);
    envoyerLigne(sock, rep);
}

/* Découpe la ligne sur '#' (modifie la ligne). Retourne le nombre de champs. */
static int decouper(char* ligne, char* champs[], int max) {
    int nb = 0;
    char* p = ligne;
    while (nb < max) {
        champs[nb++] = p;
        char* diese = strchr(p, '#');
        if (!diese) break;
        *diese = '\0';
        p = diese + 1;
    }
    return nb;
}

/* Champ texte valide : non vide et pas trop long. */
static int texteValide(const char* s) {
    size_t n = strlen(s);
    return n > 0 && n < TAILLE_CHAMP;
}

/* Conversion stricte texte -> entier (refuse "12abc", "", ...). */
static int lireEntier(const char* s, int* resultat) {
    char* fin;
    long v = strtol(s, &fin, 10);
    if (*s == '\0' || *fin != '\0') return 0;
    *resultat = (int) v;
    return 1;
}

static int lireReel(const char* s, double* resultat) {
    char* fin;
    double v = strtod(s, &fin);
    if (*s == '\0' || *fin != '\0') return 0;
    *resultat = v;
    return 1;
}

/* --------------------------------------------------- traitement des commandes */
static int traiterLogin(MYSQL* conn, int sock, char* champs[], int nb) {
    int ok = 0;
    if (conn && nb == 3 && texteValide(champs[1]) && texteValide(champs[2])) {
        char login[2 * TAILLE_CHAMP + 1], password[2 * TAILLE_CHAMP + 1];
        echapper(conn, login, champs[1]);
        echapper(conn, password, champs[2]);

        char requete[512];
        snprintf(requete, sizeof(requete),
                 "SELECT id FROM employees WHERE login='%s' AND password='%s'", login, password);
        if (mysql_query(conn, requete) == 0) {
            MYSQL_RES* res = mysql_store_result(conn);
            if (res) {
                ok = mysql_num_rows(res) > 0;
                mysql_free_result(res);
            }
        }
    }
    envoyerLigne(sock, ok ? "oui" : "non");
    return ok;
}

/* GET_AUTHORS et GET_SUBJECTS : une ligne par tuple (colonnes séparées par ';'), puis END */
static void envoyerListe(MYSQL* conn, int sock, const char* requete) {
    if (conn && mysql_query(conn, requete) == 0) {
        MYSQL_RES* res = mysql_store_result(conn);
        if (res) {
            unsigned int nbColonnes = mysql_num_fields(res);
            MYSQL_ROW row;
            while ((row = mysql_fetch_row(res))) {
                char ligne[TAILLE_LIGNE] = "";
                for (unsigned int i = 0; i < nbColonnes; i++) {
                    if (i > 0) strncat(ligne, ";", sizeof(ligne) - strlen(ligne) - 1);
                    strncat(ligne, row[i] ? row[i] : "", sizeof(ligne) - strlen(ligne) - 1);
                }
                envoyerLigne(sock, ligne);
            }
            mysql_free_result(res);
        }
    }
    envoyerLigne(sock, "END");
}

static void traiterAddAuthor(MYSQL* conn, int sock, char* champs[], int nb) {
    long id = -1;
    if (conn && nb == 3 && texteValide(champs[1]) && texteValide(champs[2])) {
        char nom[2 * TAILLE_CHAMP + 1], prenom[2 * TAILLE_CHAMP + 1];
        echapper(conn, nom, champs[1]);
        echapper(conn, prenom, champs[2]);

        char requete[512];
        snprintf(requete, sizeof(requete),
                 "INSERT INTO authors (last_name, first_name) VALUES ('%s', '%s')", nom, prenom);
        id = inserer(conn, requete);   // -1 si déjà existant (contrainte UNIQUE)
    }
    envoyerEntier(sock, id);
}

static void traiterAddSubject(MYSQL* conn, int sock, char* champs[], int nb) {
    long id = -1;
    if (conn && nb == 2 && texteValide(champs[1])) {
        char nom[2 * TAILLE_CHAMP + 1];
        echapper(conn, nom, champs[1]);

        char requete[512];
        snprintf(requete, sizeof(requete), "INSERT INTO subjects (name) VALUES ('%s')", nom);
        id = inserer(conn, requete);   // -1 si déjà existant (contrainte UNIQUE)
    }
    envoyerEntier(sock, id);
}

static void traiterAddBook(MYSQL* conn, int sock, char* champs[], int nb) {
    long id = -1;
    int auteur, sujet, pages, stock, annee;
    double prix;

    if (conn && nb == 9
        && lireEntier(champs[1], &auteur) && lireEntier(champs[2], &sujet)
        && texteValide(champs[3]) && texteValide(champs[4])
        && lireEntier(champs[5], &pages) && lireEntier(champs[6], &stock)
        && lireReel(champs[7], &prix) && lireEntier(champs[8], &annee)
        && pages >= 0 && stock >= 0 && prix >= 0) {

        char titre[2 * TAILLE_CHAMP + 1], isbn[2 * TAILLE_CHAMP + 1];
        echapper(conn, titre, champs[3]);
        echapper(conn, isbn, champs[4]);

        char requete[1024];
        snprintf(requete, sizeof(requete),
                 "INSERT INTO books (author_id, subject_id, title, isbn, page_count, "
                 "stock_quantity, price, publish_year) "
                 "VALUES (%d, %d, '%s', '%s', %d, %d, %.2f, %d)",
                 auteur, sujet, titre, isbn, pages, stock, prix, annee);
        id = inserer(conn, requete);   // -1 si auteur ou sujet inexistant (clés étrangères)
    }
    envoyerEntier(sock, id);
}

/* ------------------------------------------------- dialogue avec un client */
static MYSQL* gererClient(int sock, MYSQL* conn) {
    char ligne[TAILLE_LIGNE];
    int estLogge = 0;

    while (recevoirLigne(sock, ligne, sizeof(ligne)) > 0) {
        char* champs[MAX_CHAMPS];
        int nb = decouper(ligne, champs, MAX_CHAMPS);
        const char* cmd = champs[0];

        printf("[Serveur Encodage] %lu : %s\n", (unsigned long) pthread_self(), cmd);  // jamais le mot de passe
        fflush(stdout);

        conn = verifierBD(conn);

        if (strcmp(cmd, "LOGIN") == 0) {
            estLogge = traiterLogin(conn, sock, champs, nb);
        }
        else if (strcmp(cmd, "LOGOUT") == 0) {
            envoyerLigne(sock, "deconnecte");
            break;
        }
        else if (strcmp(cmd, "GET_AUTHORS") == 0) {
            if (estLogge) envoyerListe(conn, sock, "SELECT id, last_name, first_name FROM authors ORDER BY last_name, first_name");
            else          envoyerLigne(sock, "END");
        }
        else if (strcmp(cmd, "GET_SUBJECTS") == 0) {
            if (estLogge) envoyerListe(conn, sock, "SELECT id, name FROM subjects ORDER BY name");
            else          envoyerLigne(sock, "END");
        }
        else if (strcmp(cmd, "ADD_AUTHOR") == 0) {
            if (estLogge) traiterAddAuthor(conn, sock, champs, nb); else envoyerEntier(sock, -1);
        }
        else if (strcmp(cmd, "ADD_SUBJECT") == 0) {
            if (estLogge) traiterAddSubject(conn, sock, champs, nb); else envoyerEntier(sock, -1);
        }
        else if (strcmp(cmd, "ADD_BOOK") == 0) {
            if (estLogge) traiterAddBook(conn, sock, champs, nb); else envoyerEntier(sock, -1);
        }
        else {
            envoyerLigne(sock, "COMMANDE_INCONNUE");
        }
    }
    fermerSocket(sock);
    return conn;
}

/* ------------------------------------------------------------ pool de threads */
static void* threadTravail(void* arg) {
    (void) arg;
    mysql_thread_init();
    MYSQL* conn = connecterBD();

    while (1) {
        // Attente d'une connexion dans la file (sans consommer de CPU)
        pthread_mutex_lock(&mutexQueue);
        while (queueNb == 0)
            pthread_cond_wait(&condQueue, &mutexQueue);
        int sock = clientQueue[queueDebut];
        queueDebut = (queueDebut + 1) % MAX_QUEUE;
        queueNb--;
        pthread_mutex_unlock(&mutexQueue);

        conn = gererClient(sock, conn);
    }
    return NULL;
}

int main(void) {
    if (lireConfiguration("config.txt") != 0)
        fprintf(stderr, "config.txt introuvable ou invalide : valeurs par defaut utilisees\n");

    // Doit être appelé une fois, avant la création des threads
    if (mysql_library_init(0, NULL, NULL) != 0) {
        fprintf(stderr, "Initialisation de la librairie MySQL impossible\n");
        return 1;
    }

    int sockEcoute = creerSocketServeur(config.port);
    if (sockEcoute < 0) {
        fprintf(stderr, "Impossible d'ecouter sur le port %d\n", config.port);
        return 1;
    }
    printf("[Serveur Encodage] Demarre sur le port %d (pool de %d threads)\n", config.port, config.poolSize);
    fflush(stdout);

    pthread_t* threads = (pthread_t*) malloc(config.poolSize * sizeof(pthread_t));
    for (int i = 0; i < config.poolSize; i++)
        pthread_create(&threads[i], NULL, threadTravail, NULL);

    // Thread principal = thread d'écoute : accepte et dépose dans la file
    while (1) {
        int sock = accepterConnexion(sockEcoute);
        if (sock < 0) continue;

        pthread_mutex_lock(&mutexQueue);
        if (queueNb < MAX_QUEUE) {
            clientQueue[queueFin] = sock;
            queueFin = (queueFin + 1) % MAX_QUEUE;
            queueNb++;
            pthread_cond_signal(&condQueue);
        } else {
            fprintf(stderr, "File d'attente saturee, connexion refusee\n");
            fermerSocket(sock);
        }
        pthread_mutex_unlock(&mutexQueue);
    }
}
