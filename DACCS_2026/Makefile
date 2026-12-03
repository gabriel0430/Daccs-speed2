# =============================================================================
#  Projet DACSC 2026-2027 - Makefile unique (étapes 1 et 2)
#
#  make            : compile tout et prépare le dossier dist/
#  make clean      : supprime tout ce qui a été généré (build/ et dist/)
#  make help       : liste des cibles
#
#  Tout ce qui est généré va dans build/ (fichiers intermédiaires) et dist/
#  (programmes prêts à copier sur les VM / la machine Windows). Les sources
#  ne sont jamais polluées par des binaires.
# =============================================================================
.RECIPEPREFIX = >
.DEFAULT_GOAL := all

CC    = gcc
CXX   = g++
JAVAC = javac --release 11 -encoding UTF-8
JAR   = jar

BUILD = build
DIST  = dist

MYSQL_CFLAGS := $(shell mysql_config --cflags 2>/dev/null)
MYSQL_LIBS   := $(shell mysql_config --libs 2>/dev/null)
QT_PKG       ?= $(shell pkg-config --exists Qt5Widgets 2>/dev/null && echo Qt5Widgets || echo Qt6Widgets)

MYSQL_JAR = JARs/mysql-connector-j-8.0.32.jar

SOCKET = Socket/socket.cpp Socket/socket.h

# Sources Java (partagées entre plusieurs programmes)
ENTITY_SRC = $(wildcard DAO_Etape_2/src/model/entity/*.java) $(wildcard DAO_Etape_2/src/model/viewmodel/*.java)
DAO_SRC    = $(wildcard DAO_Etape_2/src/model/dao/*.java)
BSPP_SRC   = $(wildcard Protocole_BSPP/src/bspp/*.java)

.PHONY: all etape1 etape2 bd serveur qt client-encodage achat client-achat tests \
        test-socket test-dao test-bspp \
        run-bd run-serveur run-qt run-client-encodage run-achat run-client-achat \
        clean help

all: etape1 etape2

etape1: bd serveur qt
etape2: client-encodage achat client-achat

# ----------------------------------------------------------------- Etape 1 (C/C++)
bd: $(DIST)/CreationBD/CreationBD
$(DIST)/CreationBD/CreationBD: BD_Books/CreationBD.cpp
> mkdir -p $(@D)
> $(CXX) $< -o $@ $(MYSQL_CFLAGS) $(MYSQL_LIBS)

serveur: $(DIST)/ServeurEncodage/serveur_encodage
$(DIST)/ServeurEncodage/serveur_encodage: Serveur_Etape_1/server_encodage.c Serveur_Etape_1/config.txt $(SOCKET)
> mkdir -p $(BUILD) $(@D)
> $(CC)  -Wall -c Serveur_Etape_1/server_encodage.c -o $(BUILD)/server_encodage.o $(MYSQL_CFLAGS)
> $(CXX) -Wall -c Socket/socket.cpp -o $(BUILD)/socket.o
> $(CXX) $(BUILD)/server_encodage.o $(BUILD)/socket.o -o $@ $(MYSQL_LIBS) -lpthread
> cp Serveur_Etape_1/config.txt $(@D)/

QT_DIR = ClientBookEncoderQt
qt: $(DIST)/ClientEncodageQt/client_encodage_qt
$(DIST)/ClientEncodageQt/client_encodage_qt: $(wildcard $(QT_DIR)/*.cpp) $(wildcard $(QT_DIR)/*.h) $(QT_DIR)/config_client.txt $(SOCKET)
> mkdir -p $(@D)
> $(CXX) -std=c++17 -fPIC $(wildcard $(QT_DIR)/*.cpp) Socket/socket.cpp -I $(QT_DIR) -o $@ \
    $(shell pkg-config --cflags --libs $(QT_PKG))
> cp $(QT_DIR)/config_client.txt $(@D)/

# ----------------------------------------------------------------- Etape 2 (Java)
# Client Encodage Java (Swing) : jar exécutable sous Windows/Linux
client-encodage: $(DIST)/ClientEncodageJava/ClientEncodage.jar
$(DIST)/ClientEncodageJava/ClientEncodage.jar: $(wildcard ClientEncodageJava/src/*/*.java) ClientEncodageJava/config_client.txt
> rm -rf $(BUILD)/client-encodage && mkdir -p $(BUILD)/client-encodage $(@D)
> $(JAVAC) -d $(BUILD)/client-encodage $(filter %.java,$^)
> $(JAR) cfe $@ interfacegraphique.FenetrePrincipale -C $(BUILD)/client-encodage .
> cp ClientEncodageJava/config_client.txt $(@D)/

# Serveur Achat : DAO + protocole BSPP + serveur ; le driver MySQL est copié à côté du jar
ACHAT_JAR = $(DIST)/ServeurAchat/ServeurAchat.jar
achat: $(ACHAT_JAR)
$(ACHAT_JAR): $(ENTITY_SRC) $(DAO_SRC) $(BSPP_SRC) $(wildcard Serveur_Achat/src/serveur/*.java) Serveur_Achat/config/serveur_achat.properties
> rm -rf $(BUILD)/achat && mkdir -p $(BUILD)/achat $(@D)
> $(JAVAC) -cp $(MYSQL_JAR) -d $(BUILD)/achat $(filter %.java,$^)
> printf 'Main-Class: serveur.ServeurAchat\nClass-Path: mysql-connector-j-8.0.32.jar\n' > $(BUILD)/achat.mf
> $(JAR) cfm $@ $(BUILD)/achat.mf -C $(BUILD)/achat .
> cp $(MYSQL_JAR) Serveur_Achat/config/serveur_achat.properties $(@D)/

# Client Achat (vendeur) : n'a besoin ni des DAO ni de JDBC
client-achat: $(DIST)/ClientAchat/ClientAchat.jar
$(DIST)/ClientAchat/ClientAchat.jar: $(ENTITY_SRC) $(BSPP_SRC) $(wildcard ClientAchat/src/*/*.java) ClientAchat/config_client.properties
> rm -rf $(BUILD)/client-achat && mkdir -p $(BUILD)/client-achat $(@D)
> $(JAVAC) -d $(BUILD)/client-achat $(filter %.java,$^)
> $(JAR) cfe $@ interfacegraphique.FenetreAchat -C $(BUILD)/client-achat .
> cp ClientAchat/config_client.properties $(@D)/

# ----------------------------------------------------------------------- Tests
tests: $(BUILD)/test_socket $(BUILD)/test_serveur $(BUILD)/tests-java

$(BUILD)/test_socket: Socket/test_socket.cpp $(SOCKET)
> mkdir -p $(BUILD)
> $(CXX) -std=c++17 Socket/test_socket.cpp Socket/socket.cpp -o $@ -lpthread

$(BUILD)/test_serveur: Serveur_Etape_1/test_serveur.cpp $(SOCKET)
> mkdir -p $(BUILD)
> $(CXX) -std=c++17 Serveur_Etape_1/test_serveur.cpp Socket/socket.cpp -o $@

$(BUILD)/tests-java: $(ENTITY_SRC) $(DAO_SRC) $(BSPP_SRC) DAO_Etape_2/tests/TestDAO.java Serveur_Achat/tests/TestBSPP.java
> rm -rf $@ && mkdir -p $@
> $(JAVAC) -cp $(MYSQL_JAR) -d $@ $^

test-socket: $(BUILD)/test_socket
> ./$(BUILD)/test_socket

# Teste tous les DAO directement sur la BD (à lancer sur la VM serveur)
test-dao: $(BUILD)/tests-java
> java -cp $(BUILD)/tests-java:$(MYSQL_JAR) TestDAO

# Teste le serveur Achat de bout en bout (le serveur doit tourner). make test-bspp HOTE=192.168.x.x
HOTE ?= localhost
test-bspp: $(BUILD)/tests-java
> java -cp $(BUILD)/tests-java:$(MYSQL_JAR) TestBSPP $(HOTE) 5001

# --------------------------------------------------------------------- Lancement
# Chaque programme est lancé depuis son dossier dist/ (il y trouve sa configuration)
run-bd: bd
> cd $(DIST)/CreationBD && ./CreationBD
run-serveur: serveur
> cd $(DIST)/ServeurEncodage && ./serveur_encodage
run-qt: qt
> cd $(DIST)/ClientEncodageQt && ./client_encodage_qt
run-client-encodage: client-encodage
> cd $(DIST)/ClientEncodageJava && java -jar ClientEncodage.jar
run-achat: achat
> cd $(DIST)/ServeurAchat && java -jar ServeurAchat.jar
run-client-achat: client-achat
> cd $(DIST)/ClientAchat && java -jar ClientAchat.jar

clean:
> rm -rf $(BUILD) $(DIST)

help:
> @echo "make | make etape1 | make etape2 | make clean"
> @echo "Programmes : bd serveur qt client-encodage achat client-achat"
> @echo "Lancement  : run-bd run-serveur run-qt run-client-encodage run-achat run-client-achat"
> @echo "Tests      : test-socket test-dao test-bspp [HOTE=ip]   (+ build/test_serveur ip port)"
