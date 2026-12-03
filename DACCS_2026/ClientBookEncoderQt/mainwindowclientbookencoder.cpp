#include "mainwindowclientbookencoder.h"
#include "ui_mainwindowclientbookencoder.h"
#include "unistd.h"
#include <QApplication>
#include <QInputDialog>
#include <QMessageBox>
#include <iostream>
#include <fstream>
#include <sstream>
#include <iomanip>
#include <cstdlib>
#include "../Socket/socket.h"
using namespace std;

MainWindowClientBookEncoder::MainWindowClientBookEncoder(QWidget *parent)
    : QMainWindow(parent)
    , ui(new Ui::MainWindowClientBookEncoder)
    , sClient(-1)
{
    ui->setupUi(this);
    ::close(2);

    //this->setFixedSize(1068, 301);

    // Configuration de la table des employes (Personnel Garage)
    ui->tableWidgetEncodedBooks->setColumnCount(9);
    ui->tableWidgetEncodedBooks->setRowCount(0);
    QStringList labelsTableEmployes;
    labelsTableEmployes << "Id" << "Titre" << "Auteur" << "Sujet" << "ISBN" << "Pages" << "Année" << "Prix" << "Stock";
    ui->tableWidgetEncodedBooks->setHorizontalHeaderLabels(labelsTableEmployes);
    ui->tableWidgetEncodedBooks->horizontalHeader()->setVisible(true);
    ui->tableWidgetEncodedBooks->horizontalHeader()->setStretchLastSection(true);
    ui->tableWidgetEncodedBooks->verticalHeader()->setVisible(false);
    ui->tableWidgetEncodedBooks->horizontalHeader()->setStyleSheet("background-color: lightyellow");
    int columnWidths[] = {35, 250, 200, 200, 150, 50, 50, 50, 40};
    for (int col = 0; col < 9; ++col)
        ui->tableWidgetEncodedBooks->setColumnWidth(col, columnWidths[col]);

    this->logoutOk();
}

MainWindowClientBookEncoder::~MainWindowClientBookEncoder() {
    deconnecterServeur();
    delete ui;
}

///////////////////////////////////////////////////////////////////////////////////////////////////////////////
///// Fonctions utiles Table des livres encodés (ne pas modifier) ////////////////////////////////////////////
/////////////////////////////////////////////////////////////////////////////////////////////////////////////
void MainWindowClientBookEncoder::addTupleTableBooks(int id,
                                                     string title,
                                                     string author,
                                                     string subject,
                                                     string isbn,
                                                     int pageCount,
                                                     int publishYear,
                                                     float price,
                                                     int stockQuantity)
{
    int nb = ui->tableWidgetEncodedBooks->rowCount();
    nb++;
    ui->tableWidgetEncodedBooks->setRowCount(nb);
    ui->tableWidgetEncodedBooks->setRowHeight(nb-1,10);

    // id
    QTableWidgetItem *item = new QTableWidgetItem;
    item->setFlags(item->flags() & ~Qt::ItemIsSelectable);
    item->setTextAlignment(Qt::AlignCenter);
    item->setText(QString::number(id));
    ui->tableWidgetEncodedBooks->setItem(nb-1,0,item);

    // title
    item = new QTableWidgetItem;
    item->setFlags(item->flags() & ~Qt::ItemIsSelectable);
    item->setText(QString::fromStdString(title));
    ui->tableWidgetEncodedBooks->setItem(nb-1,1,item);

    // author
    item = new QTableWidgetItem;
    item->setFlags(item->flags() & ~Qt::ItemIsSelectable);
    item->setTextAlignment(Qt::AlignCenter);
    item->setText(QString::fromStdString(author));
    ui->tableWidgetEncodedBooks->setItem(nb-1,2,item);

    // subject
    item = new QTableWidgetItem;
    item->setFlags(item->flags() & ~Qt::ItemIsSelectable);
    item->setTextAlignment(Qt::AlignCenter);
    item->setText(QString::fromStdString(subject));
    ui->tableWidgetEncodedBooks->setItem(nb-1,3,item);

    // isbn
    item = new QTableWidgetItem;
    item->setFlags(item->flags() & ~Qt::ItemIsSelectable);
    item->setTextAlignment(Qt::AlignCenter);
    item->setText(QString::fromStdString(isbn));
    ui->tableWidgetEncodedBooks->setItem(nb-1,4,item);

    // pageCount
    item = new QTableWidgetItem;
    item->setFlags(item->flags() & ~Qt::ItemIsSelectable);
    item->setTextAlignment(Qt::AlignCenter);
    item->setText(QString::number(pageCount));
    ui->tableWidgetEncodedBooks->setItem(nb-1,5,item);

    // publishYear
    item = new QTableWidgetItem;
    item->setFlags(item->flags() & ~Qt::ItemIsSelectable);
    item->setTextAlignment(Qt::AlignCenter);
    item->setText(QString::number(publishYear));
    ui->tableWidgetEncodedBooks->setItem(nb-1,6,item);

    // price
    item = new QTableWidgetItem;
    item->setFlags(item->flags() & ~Qt::ItemIsSelectable);
    item->setTextAlignment(Qt::AlignCenter);
    item->setText(QString::number(price));
    ui->tableWidgetEncodedBooks->setItem(nb-1,7,item);

    // stockQuantity
    item = new QTableWidgetItem;
    item->setFlags(item->flags() & ~Qt::ItemIsSelectable);
    item->setTextAlignment(Qt::AlignCenter);
    item->setText(QString::number(stockQuantity));
    ui->tableWidgetEncodedBooks->setItem(nb-1,8,item);
}

///////////////////////////////////////////////////////////////////////////////////////////////////////////////
void MainWindowClientBookEncoder::clearTableBooks() {
    ui->tableWidgetEncodedBooks->setRowCount(0);
}

///////////////////////////////////////////////////////////////////////////////////////////////////////////////
///// Fonctions utiles des comboboxes (ne pas modifier) //////////////////////////////////////////////////////
/////////////////////////////////////////////////////////////////////////////////////////////////////////////
void MainWindowClientBookEncoder::addComboBoxAuthors(string author){
    ui->comboBoxAuthors->addItem(QString::fromStdString(author));
}

string MainWindowClientBookEncoder::getSelectionAuthor() const {
    return ui->comboBoxAuthors->currentText().toStdString();
}

void MainWindowClientBookEncoder::clearComboBoxAuthors() {
    ui->comboBoxAuthors->clear();
}

void MainWindowClientBookEncoder::addComboBoxSubjects(string subject){
    ui->comboBoxSubjects->addItem(QString::fromStdString(subject));
}

string MainWindowClientBookEncoder::getSelectionSubject() const {
    return ui->comboBoxSubjects->currentText().toStdString();
}

void MainWindowClientBookEncoder::clearComboBoxSubjects() {
    ui->comboBoxSubjects->clear();
}

///////////////////////////////////////////////////////////////////////////////////////////////////////////////
///// Fonction utiles de la fenêtre (ne pas modifier) ////////////////////////////////////////////////////////
/////////////////////////////////////////////////////////////////////////////////////////////////////////////
string MainWindowClientBookEncoder::getTitle() const {
    return ui->lineEditTitle->text().toStdString();
}

string MainWindowClientBookEncoder::getIsbn() const {
    return ui->lineEditIsbn->text().toStdString();
}

int MainWindowClientBookEncoder::getPageCount() const {
    return ui->spinBoxPageCount->value();
}

float MainWindowClientBookEncoder::getPrice() const {
    return ui->doubleSpinBoxPrice->value();
}

int MainWindowClientBookEncoder::getPublishYear() const {
    return ui->spinBoxPublishYear->value();
}

int MainWindowClientBookEncoder::getStockQuantity() const {
    return ui->spinBoxStockQuantity->value();
}

void MainWindowClientBookEncoder::loginOk() {
    ui->pushButtonClear->setEnabled(true);
    ui->pushButtonAddBook->setEnabled(true);
    ui->pushButtonAddAuthor->setEnabled(true);
    ui->pushButtonAddSubject->setEnabled(true);
    ui->actionLogin->setEnabled(false);
    ui->actionLogout->setEnabled(true);
}

void MainWindowClientBookEncoder::logoutOk() {
    ui->pushButtonClear->setEnabled(false);
    ui->pushButtonAddBook->setEnabled(false);
    ui->pushButtonAddAuthor->setEnabled(false);
    ui->pushButtonAddSubject->setEnabled(false);
    ui->actionLogin->setEnabled(true);
    ui->actionLogout->setEnabled(false);
}
///////////////////////////////////////////////////////////////////////////////////////////////////////////////
///// Fonctions permettant d'afficher des boites de dialogue (ne pas modifier) ///////////////////////////////
/////////////////////////////////////////////////////////////////////////////////////////////////////////////
void MainWindowClientBookEncoder::dialogMessage(const string& title,const string& message) {
   QMessageBox::information(this,QString::fromStdString(title),QString::fromStdString(message));
}

/////////////////////////////////////////////////////////////////////////////////////////////////////////////
void MainWindowClientBookEncoder::dialogError(const string& title,const string& message) {
   QMessageBox::critical(this,QString::fromStdString(title),QString::fromStdString(message));
}

/////////////////////////////////////////////////////////////////////////////////////////////////////////////
string MainWindowClientBookEncoder::dialogInputText(const string& title,const string& question) {
    return QInputDialog::getText(this,QString::fromStdString(title),QString::fromStdString(question)).toStdString();
}

/////////////////////////////////////////////////////////////////////////////////////////////////////////////
int MainWindowClientBookEncoder::dialogInputInt(const string& title,const string& question) {
    return QInputDialog::getInt(this,QString::fromStdString(title),QString::fromStdString(question));
}

///////////////////////////////////////////////////////////////////////////////////////////////////////////////
///// Communication avec le serveur Encodage (protocole OBEP) /////////////////////////////////////////////////
/////////////////////////////////////////////////////////////////////////////////////////////////////////////
bool MainWindowClientBookEncoder::connecterServeur() {
    string host = "127.0.0.1";
    int port = 5000;

    // Fichier de configuration (dossier courant) : SERVER_HOST=... / PORT_ENCODING=...
    ifstream f("config_client.txt");
    string ligne;
    while (getline(f, ligne)) {
        size_t egal = ligne.find('=');
        if (egal == string::npos) continue;
        string cle = ligne.substr(0, egal);
        string val = ligne.substr(egal + 1);
        if (!val.empty() && val.back() == '\r') val.pop_back();
        if (cle == "SERVER_HOST") host = val;
        else if (cle == "PORT_ENCODING") port = atoi(val.c_str());
    }

    sClient = connecterClient(host.c_str(), port);
    return sClient >= 0;
}

void MainWindowClientBookEncoder::deconnecterServeur() {
    fermerSocket(sClient);
    sClient = -1;
}

bool MainWindowClientBookEncoder::envoyerRequete(const string& requete) {
    if (sClient < 0) return false;
    string msg = requete + "\n";
    return envoyerDonnees(sClient, msg.c_str(), msg.size()) >= 0;
}

// Lit une ligne complète de réponse (le découpage est fait par la librairie de sockets)
bool MainWindowClientBookEncoder::lireLigne(string& ligne) {
    if (sClient < 0) return false;
    char buffer[1024];
    if (recevoirLigne(sClient, buffer, sizeof(buffer)) <= 0) return false;
    ligne = buffer;
    return true;
}

// Lit des lignes "a;b;c" jusqu'à la ligne END.
bool MainWindowClientBookEncoder::lireListe(vector<vector<string>>& lignes) {
    lignes.clear();
    string ligne;
    while (lireLigne(ligne)) {
        if (ligne == "END") return true;
        vector<string> champs;
        stringstream ss(ligne);
        string c;
        while (getline(ss, c, ';')) champs.push_back(c);
        lignes.push_back(champs);
    }
    return false;
}

// '#' est le séparateur du protocole : interdit dans les données
bool MainWindowClientBookEncoder::champValide(const string& s) const {
    return !s.empty() && s.find('#') == string::npos && s.find('\n') == string::npos;
}

// Le serveur ne répond plus : retour à l'état « non loggé »
void MainWindowClientBookEncoder::connexionPerdue() {
    deconnecterServeur();
    clearComboBoxAuthors();
    clearComboBoxSubjects();
    idAuthors.clear();
    idSubjects.clear();
    logoutOk();
    dialogError("Erreur", "Communication avec le serveur perdue. Reconnectez-vous.");
}

void MainWindowClientBookEncoder::chargerAuteurs() {
    clearComboBoxAuthors();
    idAuthors.clear();
    vector<vector<string>> lignes;
    if (!envoyerRequete("GET_AUTHORS") || !lireListe(lignes)) {
        dialogError("Erreur", "Impossible de récupérer les auteurs");
        return;
    }
    for (auto& l : lignes) {
        if (l.size() < 3) continue;
        idAuthors.push_back(atoi(l[0].c_str()));
        addComboBoxAuthors(l[1] + " " + l[2]);
    }
}

void MainWindowClientBookEncoder::chargerSujets() {
    clearComboBoxSubjects();
    idSubjects.clear();
    vector<vector<string>> lignes;
    if (!envoyerRequete("GET_SUBJECTS") || !lireListe(lignes)) {
        dialogError("Erreur", "Impossible de récupérer les sujets");
        return;
    }
    for (auto& l : lignes) {
        if (l.size() < 2) continue;
        idSubjects.push_back(atoi(l[0].c_str()));
        addComboBoxSubjects(l[1]);
    }
}

///////////////////////////////////////////////////////////////////////////////////////////////////////////////
///// Fonctions gestion des boutons et items de menu //////////////////////////////////////////////////////////
/////////////////////////////////////////////////////////////////////////////////////////////////////////////
void MainWindowClientBookEncoder::on_pushButtonAddAuthor_clicked() {
    string lastName = this->dialogInputText("Nouvel auteur", "Nom ?");
    if (lastName.empty()) return;
    string firstName = this->dialogInputText("Nouvel auteur", "Prénom ?");
    if (firstName.empty()) return;
    if (!champValide(lastName) || !champValide(firstName)) {
        dialogError("Erreur", "Champ invalide (le caractère # est interdit)");
        return;
    }

    string rep;
    if (!envoyerRequete("ADD_AUTHOR#" + lastName + "#" + firstName) || !lireLigne(rep)) {
        connexionPerdue();
        return;
    }
    int id = atoi(rep.c_str());
    if (id == -1) {
        dialogError("Erreur", "Auteur déjà existant ou erreur d'ajout");
        return;
    }
    idAuthors.push_back(id);
    addComboBoxAuthors(lastName + " " + firstName);
    ui->comboBoxAuthors->setCurrentIndex(ui->comboBoxAuthors->count() - 1);
}

void MainWindowClientBookEncoder::on_pushButtonAddSubject_clicked() {
    string name = this->dialogInputText("Nouveau sujet", "Nom ?");
    if (name.empty()) return;
    if (!champValide(name)) {
        dialogError("Erreur", "Champ invalide (le caractère # est interdit)");
        return;
    }

    string rep;
    if (!envoyerRequete("ADD_SUBJECT#" + name) || !lireLigne(rep)) {
        connexionPerdue();
        return;
    }
    int id = atoi(rep.c_str());
    if (id == -1) {
        dialogError("Erreur", "Sujet déjà existant ou erreur d'ajout");
        return;
    }
    idSubjects.push_back(id);
    addComboBoxSubjects(name);
    ui->comboBoxSubjects->setCurrentIndex(ui->comboBoxSubjects->count() - 1);
}

void MainWindowClientBookEncoder::on_pushButtonAddBook_clicked() {
    int ia = ui->comboBoxAuthors->currentIndex();
    int is = ui->comboBoxSubjects->currentIndex();
    if (ia < 0 || is < 0 || ia >= (int)idAuthors.size() || is >= (int)idSubjects.size()) {
        dialogError("Erreur", "Sélectionnez un auteur et un sujet");
        return;
    }
    string title = getTitle();
    string isbn = getIsbn();
    if (!champValide(title) || !champValide(isbn)) {
        dialogError("Erreur", "Titre/ISBN vide ou contenant #");
        return;
    }

    // ostringstream : le prix est toujours écrit avec un point (9.70), jamais une virgule
    ostringstream req;
    req << "ADD_BOOK#" << idAuthors[ia] << "#" << idSubjects[is] << "#"
        << title << "#" << isbn << "#" << getPageCount() << "#" << getStockQuantity() << "#"
        << fixed << setprecision(2) << getPrice() << "#" << getPublishYear();

    string rep;
    if (!envoyerRequete(req.str()) || !lireLigne(rep)) {
        connexionPerdue();
        return;
    }
    int id = atoi(rep.c_str());
    if (id == -1) {
        dialogError("Erreur", "Le livre n'a pas pu être ajouté");
        return;
    }
    addTupleTableBooks(id, title, getSelectionAuthor(), getSelectionSubject(), isbn,
                       getPageCount(), getPublishYear(), getPrice(), getStockQuantity());
}

void MainWindowClientBookEncoder::on_pushButtonClear_clicked() {
    ui->lineEditTitle->clear();
    ui->lineEditIsbn->clear();
    ui->spinBoxPageCount->setValue(0);
    ui->doubleSpinBoxPrice->setValue(0);
    ui->spinBoxPublishYear->setValue(0);
    ui->spinBoxStockQuantity->setValue(0);
}

void MainWindowClientBookEncoder::on_actionLogin_triggered() {
    string login = this->dialogInputText("Entrée en session", "Login ?");
    if (login.empty()) return;
    string password = this->dialogInputText("Entrée en session", "Password ?");
    if (password.empty()) return;
    if (!champValide(login) || !champValide(password)) {
        dialogError("Erreur", "Champ invalide (le caractère # est interdit)");
        return;
    }
    if (!connecterServeur()) {
        dialogError("Erreur", "Impossible de se connecter au serveur");
        return;
    }

    string rep;
    if (!envoyerRequete("LOGIN#" + login + "#" + password) || !lireLigne(rep)) {
        dialogError("Erreur", "Communication avec le serveur perdue");
        deconnecterServeur();
        return;
    }
    if (rep != "oui") {
        dialogError("Login", "Login ou mot de passe incorrect");
        deconnecterServeur();
        return;
    }

    this->loginOk();
    chargerAuteurs();
    chargerSujets();
}

void MainWindowClientBookEncoder::on_actionLogout_triggered() {
    string rep;
    if (envoyerRequete("LOGOUT")) lireLigne(rep);   // "deconnecte"
    deconnecterServeur();
    clearComboBoxAuthors();
    clearComboBoxSubjects();
    idAuthors.clear();
    idSubjects.clear();
    clearTableBooks();
    this->logoutOk();
}

void MainWindowClientBookEncoder::on_actionQuitter_triggered(){
    string rep;
    if (envoyerRequete("LOGOUT")) lireLigne(rep);
    deconnecterServeur();
    QApplication::exit(0);
}
