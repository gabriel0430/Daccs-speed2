#include "socket.h"
#include <sys/types.h>
#include <sys/socket.h>
#include <netinet/in.h>
#include <arpa/inet.h>
#include <netdb.h>
#include <unistd.h>
#include <cerrno>
#include <cstring>
#include <cstdio>

int creerSocketServeur(int port) {
    int srvSocket = socket(AF_INET, SOCK_STREAM, 0);
    if (srvSocket < 0) {
        perror("Erreur creation socket serveur");
        return -1;
    }
    // Permet de relancer le serveur directement sur le même port après un arrêt
    int opt = 1;
    setsockopt(srvSocket, SOL_SOCKET, SO_REUSEADDR, &opt, sizeof(opt));

    struct sockaddr_in address;
    std::memset(&address, 0, sizeof(address));
    address.sin_family = AF_INET;
    address.sin_addr.s_addr = htonl(INADDR_ANY);
    address.sin_port = htons(port);

    if (bind(srvSocket, (struct sockaddr*)&address, sizeof(address)) < 0) {
        perror("Erreur bind");
        close(srvSocket);
        return -1;
    }
    if (listen(srvSocket, SOMAXCONN) < 0) {
        perror("Erreur listen");
        close(srvSocket);
        return -1;
    }
    return srvSocket;
}

int accepterConnexion(int socketServeur) {
    struct sockaddr_in cliAddress;
    socklen_t cliLen = sizeof(cliAddress);
    int clientSocket;
    do {
        clientSocket = accept(socketServeur, (struct sockaddr*)&cliAddress, &cliLen);
    } while (clientSocket < 0 && errno == EINTR);   // interrompu par un signal : on recommence

    if (clientSocket < 0) {
        perror("Erreur accept");
        return -1;
    }
    return clientSocket;
}

int connecterClient(const char* hoteServeur, int port) {
    struct sockaddr_in servAddress;
    std::memset(&servAddress, 0, sizeof(servAddress));
    servAddress.sin_family = AF_INET;
    servAddress.sin_port = htons(port);

    // Adresse IP (ex. 192.168.56.10) ou, à défaut, nom d'hôte (ex. localhost)
    if (inet_pton(AF_INET, hoteServeur, &servAddress.sin_addr) <= 0) {
        struct addrinfo hints, *res = NULL;
        std::memset(&hints, 0, sizeof(hints));
        hints.ai_family = AF_INET;
        hints.ai_socktype = SOCK_STREAM;
        if (getaddrinfo(hoteServeur, NULL, &hints, &res) != 0 || res == NULL) {
            fprintf(stderr, "Adresse du serveur invalide : %s\n", hoteServeur);
            return -1;
        }
        servAddress.sin_addr = ((struct sockaddr_in*)res->ai_addr)->sin_addr;
        freeaddrinfo(res);
    }

    int cliSocket = socket(AF_INET, SOCK_STREAM, 0);
    if (cliSocket < 0) {
        perror("Erreur creation socket client");
        return -1;
    }
    if (connect(cliSocket, (struct sockaddr*)&servAddress, sizeof(servAddress)) < 0) {
        perror("Erreur connect");
        close(cliSocket);
        return -1;
    }
    return cliSocket;
}

int envoyerDonnees(int socket, const void* donnees, size_t taille) {
    const char* p = (const char*) donnees;
    size_t envoye = 0;
    while (envoye < taille) {
        // MSG_NOSIGNAL : si le correspondant a fermé, send() retourne -1
        // au lieu d'envoyer SIGPIPE (qui tuerait tout le processus).
        ssize_t n = send(socket, p + envoye, taille - envoye, MSG_NOSIGNAL);
        if (n < 0) {
            if (errno == EINTR) continue;
            return -1;
        }
        envoye += (size_t) n;
    }
    return (int) envoye;
}

int recevoirDonnees(int socket, void* buffer, size_t tailleMax) {
    ssize_t n;
    do {
        n = recv(socket, buffer, tailleMax, 0);
    } while (n < 0 && errno == EINTR);
    return (int) n;
}

int recevoirLigne(int socket, char* buffer, size_t tailleMax) {
    if (tailleMax == 0) return -1;
    size_t lus = 0, consommes = 0;
    // Lecture caractère par caractère : simple, et on ne consomme jamais
    // les octets de la ligne suivante (pas besoin de tampon par socket).
    while (true) {
        char c;
        int n = recevoirDonnees(socket, &c, 1);
        if (n <= 0) {
            buffer[0] = '\0';
            return n;              // 0 : fermé proprement, -1 : erreur
        }
        if (c == '\n') { consommes = lus + 1; break; }
        if (lus >= tailleMax - 1) {
            buffer[0] = '\0';
            return -1;             // ligne trop longue
        }
        buffer[lus++] = c;
    }
    if (lus > 0 && buffer[lus - 1] == '\r') lus--;
    buffer[lus] = '\0';
    return (int) consommes;
}

void fermerSocket(int socket) {
    if (socket >= 0) close(socket);
}
