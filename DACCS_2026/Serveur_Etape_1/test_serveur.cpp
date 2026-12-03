// Client de test en mode texte pour le serveur Encodage (protocole OBEP).
// Usage : ./test_serveur [ip_serveur] [port]      (défaut : 127.0.0.1 5000)
// Tapez une requête par ligne (ex. LOGIN#admin#password, GET_AUTHORS, LOGOUT).
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <iostream>
#include <string>
#include "../Socket/socket.h"

int main(int argc, char* argv[]) {
    const char* ip = argc > 1 ? argv[1] : "127.0.0.1";
    int port = argc > 2 ? atoi(argv[2]) : 5000;

    int sock = connecterClient(ip, port);
    if (sock < 0) {
        fprintf(stderr, "Connexion a %s:%d impossible\n", ip, port);
        return 1;
    }
    printf("Connecte a %s:%d. Tapez vos requetes (Ctrl+D pour quitter).\n", ip, port);

    std::string requete;
    char ligne[1024];
    while (std::cout << "> " << std::flush, std::getline(std::cin, requete)) {
        if (requete.empty()) continue;
        requete += "\n";
        if (envoyerDonnees(sock, requete.c_str(), requete.size()) < 0) break;

        // Les commandes GET_ renvoient plusieurs lignes terminées par END
        bool liste = requete.compare(0, 4, "GET_") == 0;
        int n;
        while ((n = recevoirLigne(sock, ligne, sizeof(ligne))) > 0) {
            printf("  %s\n", ligne);
            if (!liste || strcmp(ligne, "END") == 0) break;
        }
        if (n <= 0) { printf("Connexion fermee par le serveur\n"); break; }
        if (requete == "LOGOUT\n") break;
    }
    fermerSocket(sock);
    return 0;
}
