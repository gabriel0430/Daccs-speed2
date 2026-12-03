// Test élémentaire de la librairie : un serveur (thread) et un client dans le même programme.
#include <iostream>
#include <thread>
#include <chrono>
#include <cstring>
#include "socket.h"

static const int PORT_TEST = 8080;

void serveurTest() {
    int srv = creerSocketServeur(PORT_TEST);
    if (srv < 0) return;

    int cli = accepterConnexion(srv);
    if (cli >= 0) {
        char ligne[256];
        // Les deux lignes ont été envoyées en un seul envoi : recevoirLigne doit les séparer
        while (recevoirLigne(cli, ligne, sizeof(ligne)) > 0) {
            std::cout << "[Serveur] Ligne recue : " << ligne << std::endl;
            const char* reponse = "Bien recu\n";
            envoyerDonnees(cli, reponse, std::strlen(reponse));
        }
        fermerSocket(cli);
    }
    fermerSocket(srv);
}

int main() {
    std::thread t(serveurTest);
    std::this_thread::sleep_for(std::chrono::milliseconds(300));

    int s = connecterClient("127.0.0.1", PORT_TEST);
    if (s < 0) { t.join(); return 1; }

    const char* deuxLignes = "Bonjour serveur\nDeuxieme ligne\n";
    envoyerDonnees(s, deuxLignes, std::strlen(deuxLignes));

    char rep[256];
    for (int i = 0; i < 2 && recevoirLigne(s, rep, sizeof(rep)) > 0; i++)
        std::cout << "[Client] Reponse : " << rep << std::endl;

    fermerSocket(s);
    t.join();
    std::cout << "Test termine." << std::endl;
    return 0;
}
