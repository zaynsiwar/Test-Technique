# Application de Réservation de Vols

Ce guide explique comment installer et lancer l'application de réservation de vols.

## Prérequis

- **Node.js**: Version 18.x ou supérieure.
- **npm**: Doit être installé (généralement inclus avec Node.js).
- **Java JDK**: Nécessaire si vous utilisez le backend Spring Boot.

## Installation

1.  Ouvrez un terminal à la racine du projet.
2.  Installez toutes les dépendances nécessaires avec la commande :
    npm install
 

## Exécution de l'application

Pour que l'application fonctionne, vous devez lancer **un backend** et **le frontend** dans deux terminaux séparés.

### 1. Lancer le Backend

Choisissez l'une des deux options suivantes.

#### Option A : Backend principal (Spring Boot)

1.  Ouvrez votre projet backend Spring Boot dans votre IDE (comme IntelliJ).
2.  Lancez l'application : mvn spring-boot:run
3.  Le serveur démarrera sur `http://localhost:8080`


### 2. Lancer le Frontend (Angular)

1.  Ouvrez un **second terminal** à la racine du projet.
2.  Exécutez la commande de démarrage : npx nx serve flight-app
3.  Ouvrez votre navigateur et allez sur `http://localhost:4200`