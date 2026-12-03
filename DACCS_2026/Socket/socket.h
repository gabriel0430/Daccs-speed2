#ifndef SOCKET_H
#define SOCKET_H

/*
 * Petite librairie de sockets TCP, générique et abstraite :
 *  - générique : aucune notion de livre/auteur, réutilisable telle quelle ;
 *  - abstraite : l'appelant ne manipule jamais sockaddr_in, htons, etc.
 * Toutes les fonctions retournent -1 en cas d'erreur.
 */

#include <stddef.h>

#ifdef __cplusplus
extern "C" {
#endif

/* Serveur : crée une socket d'écoute sur le port donné (toutes interfaces). */
int creerSocketServeur(int port);

/* Serveur : attend un client et retourne la socket de service. */
int accepterConnexion(int socketServeur);

/* Client : se connecte au serveur (adresse IPv4 ou nom d'hôte). */
int connecterClient(const char* hoteServeur, int port);

/* Envoie EXACTEMENT taille octets (boucle tant que tout n'est pas parti).
   Retourne taille, ou -1 si la connexion est rompue. */
int envoyerDonnees(int socket, const void* donnees, size_t taille);

/* Reçoit au plus tailleMax octets (ce qui est disponible).
   Retourne le nombre d'octets lus, 0 si le correspondant a fermé, -1 si erreur. */
int recevoirDonnees(int socket, void* buffer, size_t tailleMax);

/* Reçoit une ligne terminée par '\n' (TCP est un flux : une ligne peut arriver
   en plusieurs morceaux, ou collée à la suivante). Le '\n' (et un éventuel '\r')
   est retiré et la chaîne est terminée par '\0'.
   Retourne le nombre d'octets consommés '\n' compris (donc >= 1, même pour une
   ligne vide), 0 si la connexion est fermée, -1 si erreur ou ligne trop longue. */
int recevoirLigne(int socket, char* buffer, size_t tailleMax);

void fermerSocket(int socket);

#ifdef __cplusplus
}
#endif

#endif
