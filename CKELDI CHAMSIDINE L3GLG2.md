# BiblioJDBCL3 - Gestion des livres (Licence 3)

Application Java en mode console qui gère le fonds de livres de la bibliothèque universitaire
et les emprunts des étudiants. Toute la persistance passe par **JDBC pur** (`java.sql.*`),
sans ORM.

- **Étudiant** : `<Prénom NOM>` - **Classe** : `<classe>`
- **Java** 21 - **Build** Maven - **SGBD** PostgreSQL 15+ (MySQL 8+ en option) - **Tests** JUnit

## Fonctionnalités

| Module | Contenu |
|---|---|
| 1. Catégories | ajout, modification, suppression (refusée si elle contient des livres), liste avec nombre de livres |
| 2. Auteurs | CRUD, recherche partielle par nom, livres d'un auteur |
| 3. Livres | CRUD, recherche (titre, ISBN, auteur, catégorie), détail avec auteur et catégorie, pagination par 10 |
| 4. Étudiants | CRUD, recherche par matricule ou nom, historique des emprunts |
| 5. Emprunts | emprunt et retour en transaction, emprunts en cours et en retard, pénalité de 100 FCFA par jour |
| 6. Statistiques | 5 livres les plus empruntés, emprunts par catégorie, 5 étudiants les plus actifs, taux d'occupation (calculés en SQL) |

Règles d'un emprunt : au moins un exemplaire disponible, moins de 3 emprunts en cours,
aucun emprunt en retard. Durée du prêt : 14 jours.

## Prérequis

- JDK 17 ou supérieur (le projet est compilé en Java 21)
- Maven 3.9+ (ou celui d'IntelliJ IDEA)
- Docker (recommandé) **ou** un PostgreSQL / MySQL installé

## Installation

### 1. Créer la base de données

Avec Docker, depuis la racine du projet :

```bash
docker compose up -d postgres
```

Le schéma (`sql/schema-postgres.sql`) et les données d'exemple (`sql/data.sql`) sont chargés au
premier démarrage. La base est publiée sur le port **5433** de la machine (pour ne pas entrer en
conflit avec un PostgreSQL local sur le port 5432).

Pour repartir d'une base neuve : `docker compose down -v`, puis `docker compose up -d postgres`.

Sans Docker : créer l'utilisateur `biblio` et la base `biblio_l3`, puis exécuter dans l'ordre
`sql/schema-postgres.sql` et `sql/data.sql`.

### 2. Configurer la connexion

Les paramètres ne sont jamais écrits dans le code : ils sont lus dans
`src/main/resources/db.properties`, qui n'est pas versionné (voir `.gitignore`).

```bash
cp src/main/resources/db.example.properties src/main/resources/db.properties
```

Puis éditer `db.properties` : avec le `docker-compose.yml` fourni, l'utilisateur et le mot de
passe sont `biblio`.

```properties
db.url=jdbc:postgresql://localhost:5433/biblio_l3
db.user=biblio
db.password=biblio
```

### 3. Lancer l'application

- **IntelliJ IDEA** : ouvrir `Main.java` et cliquer sur la flèche verte.
- **Maven** : `mvn compile exec:java`

Le menu principal s'affiche dans la console : taper le numéro du module, puis Entrée.

### 4. Construire et tester

```bash
mvn clean package
```

Cette commande compile le projet et exécute les tests. Les tests de service sans base s'exécutent
toujours ; les tests d'intégration (emprunts, retours, **rollback**) utilisent la base configurée
dans `db.properties` et créent puis suppriment leurs propres données. Si la base est injoignable,
ils sont ignorés au lieu d'échouer.

## Utiliser MySQL (facultatif)

1. Démarrer la base : `docker compose up -d mysql` (schéma `sql/schema-mysql.sql`, port 3306).
2. Ajouter le driver dans `pom.xml` :

```xml
<dependency>
    <groupId>com.mysql</groupId>
    <artifactId>mysql-connector-j</artifactId>
    <version>9.1.0</version>
    <scope>runtime</scope>
</dependency>
```

3. Dans `db.properties`, remplacer l'URL par `jdbc:mysql://localhost:3306/biblio_l3`.

Le code Java ne change pas : seul `db.properties` (et le driver) diffère.

## Architecture

Chaque couche n'appelle que celle du dessous :
`présentation (ui)` -> `service` -> `DAO` -> `base de données`. Aucune requête SQL en dehors des DAO.

```
biblio-l3/
├── pom.xml
├── docker-compose.yml
├── sql/                     schema-postgres.sql, schema-mysql.sql, data.sql
└── src/
    ├── main/java/sn/isi/biblio/
    │   ├── Main.java
    │   ├── config/          DatabaseConnection (lit db.properties)
    │   ├── model/           Category, Author, Book, Student, Loan
    │   ├── dao/             interfaces + implémentations JDBC, statistiques
    │   ├── service/         règles métier, validation, transactions
    │   ├── ui/              menus console
    │   └── exception/       DaoException, BusinessRuleException
    ├── main/resources/      db.example.properties (db.properties est local)
    └── test/java/sn/isi/biblio/   tests JUnit
```

## Choix techniques

- **Requêtes paramétrées uniquement** (`PreparedStatement`), ressources fermées par `try-with-resources`.
- **Transactions** : l'emprunt et le retour utilisent `setAutoCommit(false)`, `commit()` et `rollback()`.
  La même `Connection` est passée aux deux DAO concernés (emprunt et stock).
- **Stock sans conflit** : `UPDATE ... WHERE available_copies > 0` rend le contrôle et la décrémentation
  atomiques. La ligne de l'étudiant est verrouillée (`SELECT ... FOR UPDATE`) pendant un emprunt,
  ce qui empêche de dépasser 3 emprunts en cours.
- **Une requête avec `JOIN`** pour afficher un livre avec son auteur et sa catégorie.
- **Exceptions** : les `SQLException` sont converties en `DaoException` (non vérifiée) ; l'interface
  affiche un message lisible, jamais une pile d'appels.
- **Statistiques** calculées en SQL (`GROUP BY`, `COUNT`, `JOIN`).

## Données d'exemple

`sql/data.sql` contient 5 catégories, 10 auteurs, 30 livres, 15 étudiants et 20 emprunts, dont 3 en retard.
Les dates sont fixes : avec le temps, de plus en plus d'emprunts en cours deviennent des emprunts en
retard. Pour retrouver un jeu de test sain, enregistrer de nouveaux emprunts depuis le menu.
