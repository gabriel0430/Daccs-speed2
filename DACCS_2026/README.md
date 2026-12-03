# Projet DACSC 2026-2027 — Étapes 1 et 2

## Contenu

| Dossier | Rôle | Tourne sur |
|---|---|---|
| `Socket/` | Librairie de sockets C/C++ générique + `test_socket.cpp` | — |
| `BD_Books/` | `CreationBD` : crée et remplit la base MySQL | VM serveur |
| `Serveur_Etape_1/` | Serveur Encodage C (OBEP, pool de threads) + `config.txt` + client texte `test_serveur.cpp` | VM serveur |
| `ClientBookEncoderQt/` | Client Encodage Qt + `config_client.txt` | VM client |
| `ClientEncodageJava/` | Client Encodage Java Swing + `config_client.txt` | Windows / VM client |
| `DAO_Etape_2/` | Entités, DAO JDBC, SearchVM + `tests/TestDAO.java` | (librairie) |
| `Protocole_BSPP/` | Classes sérialisées Requete/Reponse du protocole BSPP | (librairie) |
| `Serveur_Achat/` | Serveur Achat Java (BSPP, pool de threads) + `tests/TestBSPP.java` | VM serveur |
| `ClientAchat/` | Client Achat Java Swing (vendeur) + `config_client.properties` | Windows / VM client |
| `JARs/` | Driver MySQL (JDBC), Gson et Bouncy Castle (étape 3) | — |

## Compiler

```bash
make            # tout compiler → dossier dist/ (un sous-dossier par programme, avec sa config)
make tests      # programmes de test → build/
make clean      # supprime build/ et dist/
```

Prérequis VM Linux : `g++`, `mysql_config` (paquet mysql-devel), Qt5 (`qt5-qtbase-devel`), JDK ≥ 11.

## Lancer la démo (2 VM)

VM serveur (ex. 192.168.56.10) :
```bash
sudo firewall-cmd --add-port=5000/tcp --add-port=5001/tcp     # ouvrir les ports
make run-bd            # (ré)initialise la base
make run-serveur       # serveur Encodage, port 5000
make run-achat         # serveur Achat, port 5001 (autre terminal)
```

VM client : mettre l'IP du serveur dans `dist/*/config_client.*` (SERVER_HOST=...), puis
```bash
make run-qt  |  make run-client-encodage  |  make run-client-achat
```
Sous Windows : copier `dist/ClientEncodageJava` ou `dist/ClientAchat` et double-cliquer sur le `.jar`
(ou `java -jar ClientAchat.jar` dans le dossier, pour que la config soit trouvée).

Employé de test : `admin` / `password`.

## Tests

```bash
make test-socket                       # librairie de sockets
./build/test_serveur 192.168.56.10     # dialogue OBEP à la main (LOGIN#admin#password, GET_AUTHORS...)
make test-dao                          # tous les DAO + SearchVM + concurrence (VM serveur)
make test-bspp HOTE=192.168.56.10      # serveur Achat de bout en bout (serveur lancé)
```
