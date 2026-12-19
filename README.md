<div align="center">

# 🏦 E-Bank MA - Architecture Microservices & Agentic AI

> Une plateforme bancaire complète combinant Spring Cloud, Spring AI et Angular.

[![Java](https://img.shields.io/badge/Java-21-ED8B00?style=flat-square&logo=openjdk)](#)
[![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.1.1-6DB33F?style=flat-square&logo=spring)](#)
[![Angular](https://img.shields.io/badge/Angular-21-DD0031?style=flat-square&logo=angular)](#)
[![Spring AI](https://img.shields.io/badge/Spring_AI-2.0.1-6DB33F?style=flat-square)](#)
[![MCP](https://img.shields.io/badge/MCP-Protocol-blue?style=flat-square)](#)

</div>

---

## 📖 Overview

Ce projet est une application bancaire distribuée construite sur une **architecture microservices**. Il intègre un **Agent Conversationnel Intelligent (Chatbot)** capable d'interagir avec les données bancaires réelles via le protocole **MCP (Model Context Protocol)** et **Spring AI**.

L'objectif est de démontrer comment connecter un LLM (Large Language Model) à des services métiers tout en gardant une architecture découplée.

---

## ✨ Fonctionnalités Principales

*   **Architecture Microservices** : Découpage en services métiers (Clients, Comptes) et services d'infrastructure (Gateway, Discovery).
*   **Service Discovery (Eureka)** : Enregistrement automatique et découverte des services.
*   **API Gateway (Spring Cloud)** : Point d'entrée unique (port 9999) avec gestion du CORS et du routage.
*   **Agent IA (Spring AI + MCP)** : Le bot utilise des outils (Tools) exposés par les microservices pour répondre aux questions (ex: "Liste des clients").
*   **Communication Inter-services** : Utilisation d'OpenFeign et Resilience4j entre les services.
*   **Bots Multi-plateformes** : Intégration de Discord et Telegram.
*   **Frontend Angular** : Interface moderne avec affichage Markdown et streaming des réponses.

---

## 🏗️ Architecture du Projet

```mermaid
%%{init: {'flowchart': {'layout': 'elk'}}}%%
graph TD
    Angular[Angular Frontend<br/>Port: 4200] --> Gateway[API Gateway<br/>Port: 9999]
    Gateway --> Customer[Customer Service<br/>Port: 8056]
    Gateway --> Ebank[Ebank Service<br/>Port: 8059]
    Gateway --> Bot[Ebank Bot<br/>Port: 8058]
    
    Bot -->|MCP Client| Customer
    Bot -->|MCP Client| Ebank
    Bot -->|Spring AI| LLM[Ollama / Groq / OpenAI]
    
    Customer --> Eureka[Discovery Service<br/>Port: 8761]
    Ebank --> Eureka
    Ebank -.->|Feign| Customer
    Bot --> Eureka
    Gateway --> Eureka
```
### Ports des Services

| Service | Port | Description |
| :--- | :--- | :--- |
| `discovery-service` | 8761 | Serveur Eureka (Service Registry) |
| `gateway-service` | 9999 | Passerelle API (Spring Cloud Gateway) |
| `customer-service` | 8056 | Microservice de gestion des clients (MCP Server) |
| `ebank-service` | 8059 | Microservice de gestion des comptes (MCP Server) |
| `ebank-bot` | 8058 | Agent IA Spring Boot (MCP Client + Chatbot) |
| `angular-front` | 4200 | Application Frontend Angular |

---

## 🚀 Guide de Démarrage

### Prérequis

*   **Java 21** (JDK)
*   **Maven**
*   **Node.js** (v18+) et **npm** pour le frontend
*   **Ollama** (pour l'IA locale) ou une clé API (Groq/OpenAI)

### 1. Lancer le Backend

Ouvrez un terminal dans le dossier racine du projet et compilez :

```bash
mvn clean install
```
Ensuite, démarrez les services dans cet ordre (dans des terminaux séparés ou via IntelliJ IDEA) :

1. `DiscoveryServiceApplication` (Port 8761)
2. `CustomerServiceApplication` (Port 8056)
3. `EbankServiceApplication` (Port 8059)
4. `GatewayServiceApplication` (Port 9999)
5. `EbankBotApplication` (Port 8058)

### 2. Configurer l'IA (ebank-bot)

Le bot peut fonctionner avec **Ollama** (local) ou **Groq** (cloud). Modifiez `ebank-bot/src/main/resources/application.properties` selon votre choix.

**Option A : Ollama (Local)**
```properties
spring.ai.model.chat=ollama
spring.ai.ollama.base-url=http://localhost:11434
spring.ai.ollama.chat.options.model=qwen2.5
```
**Option B : Groq (Cloud - Recommandé pour le Streaming)**
```properties
spring.ai.model.chat=openai
spring.ai.openai.base-url=https://api.groq.com/openai/v1
spring.ai.openai.api-key=${GROQ_API_KEY}
spring.ai.openai.chat.options.model=llama-3.3-70b-versatile
```
### 3. Lancer le Frontend Angular
```bash
cd angular-front
npm install
ng serve
```
L'application sera accessible sur http://localhost:4200

## 🧪 Tester l'Agent IA

### Via l'interface Angular
Rendez-vous sur `http://localhost:4200/bot` et posez des questions :


*   *"Liste des clients"*
*   *"Quels sont les comptes du client 1 ?"*

### Via la Gateway (API)
*   **Chat simple** : `http://localhost:9999/EBANK-BOT/chat?query=Bonjour`
*   **Streaming** : `http://localhost:9999/EBANK-BOT/chatStream?query=Liste des clients`

### Via le Bot Direct (sans Gateway)
*   `http://localhost:8058/chat?query=Liste des clients`

---

## 📸 Aperçu de l'Application

Voici quelques captures d'écran de l'interface Angular et des différents Bots en action.

### 1. Interface du Chatbot avec affichage Markdown et Streaming
*Exemple de réponse générée par l'IA sous forme de tableau avec bordures.*

![Interface Chatbot](img/liste_compte_bancaires_tableau_avec_bordure.jpg)

### 2. Liste des clients
*Récupération des clients depuis le microservice `customer-service` via l'Agent IA.*

![Liste des clients](img/liste_clients.jpg)

### 3. Liste des comptes bancaires
*Affichage des comptes récupérés depuis le microservice `ebank-service`.*

![Liste des comptes](img/list-accounts.jpg)

### 4. Création d'un compte bancaire
*Exemple d'action réalisée avec succès via l'Agent IA.*

![Création de compte](img/compte_bancaire_cree_avec_Succes.jpg)

### 5. Intégration Discord & Telegram
*L'agent IA est également accessible directement depuis vos messageries préférées.*

**Discord :**
![Réponse Discord](img/reponse_via_discord_bot.jpg)

**Telegram :**
![Réponse Telegram](img/reponse_via_telegram_bot.jpg)

---
## 🛠️ Stack Technique

*   **Backend** : Java 21, Spring Boot 4.1.1, Spring Cloud (Gateway, Eureka, OpenFeign), Spring AI 2.0.1, MCP.
*   **Frontend** : Angular 21, TypeScript, Bootstrap, ngx-markdown.
*   **Base de données** : H2 (en mémoire pour les tests).
*   **IA** : Ollama (local) / Groq (cloud).

---

# Extension : Projet E-Bank - Suite (credit, notifications, Kafka, Keycloak, MCP)

Ce projet etend l'application bancaire EBank existante (Spring Boot, Spring Cloud, Spring AI, Angular) avec le sujet **"Projet E-Bank - Suite"** de Pr. Mohamed YOUSSFI :

- microservice de **demande de credit** (canal Angular + canal Telegram via **MCP**) ;
- **notifications** client apres decision du conseiller ;
- **tableau de bord conseiller** (en attente, accepte, refuse, delai moyen, filtre par periode de depot) ;
- **evenements Kafka** publies apres sauvegarde en base ;
- **securite Keycloak** (OIDC Angular + OAuth2 resource server, droits par role) ;
- **extension** : journal d'audit consultable par reference (consommateur Kafka independant).

## Architecture

![Architecture](docs/architecture.svg)

```mermaid
flowchart LR
  A[Angular 4200<br/>Keycloak OIDC] --> G[Gateway 9999]
  T[Telegram Bot 8058] -->|MCP streamable HTTP| C[credit-service 8060]
  G --> C
  G --> N[notification-service 8061]
  G --> U[audit-service 8062]
  G --> E[ebank-service 8059]
  G --> K[customer-service 8056]
  C -->|1. sauvegarde H2<br/>2. publie evenement| KF[(Kafka 9092<br/>credit-request-events)]
  KF -->|groupe notification-service| N
  KF -->|groupe audit-service| U
  A -->|login OIDC PKCE| KC[Keycloak 8081]
  C -.valide JWT.-> KC
  N -.valide JWT.-> KC
  U -.valide JWT.-> KC
```

### Microservices

| Service | Port | Role |
|---|---|---|
| discovery-service | 8761 | Eureka |
| customer-service | 8056 | Clients + MCP existant |
| ebank-service | 8059 | Comptes + MCP existant |
| ebank-bot | 8058 | Bot Telegram/Discord + agent IA ; le flux credit Telegram est deterministe |
| **credit-service** | 8060 | `/credits/**` (REST) et `/mcp` (outils `linkTelegramAccount`, `submitCreditRequest`) |
| **notification-service** | 8061 | Consomme les decisions, stocke les notifications, `/notifications/my` |
| **audit-service** | 8062 | Journal d'audit, `/audit` et `/audit/{reference}` (ADVISOR) |
| gateway-service | 9999 | Point d'entree unique + CORS |
| angular-front | 4200 | Interface Angular 21 |

Bases H2 fichier par service : `data/credit-db`, `data/notification-db`, `data/audit-db` (creees au premier demarrage).

## Kafka

- Image : `apache/kafka:3.9.1` (KRaft, conteneur `ebank-kafka`, port `9092`).
- Topic : `credit-request-events`.
- Cle du message : **reference** de la demande (ex. `CR-F3C3F6LU`).
- Chaque evenement contient un `eventId` UUID unique, `eventType` (`CREDIT_REQUEST_CREATED` ou `CREDIT_REQUEST_DECIDED`), `reference`, `customerId`, `username`, `channel`, `amount`, `durationMonths`, `status`, `reason`, `decidedBy`, `occurredAt`.
- Publication **apres** `repository.save(...)` dans `CreditService` (creation et decision).
- Producteur : `credit-service` (`acks=all`). Consommateurs : `notification-service` (groupe `notification-service`) et `audit-service` (groupe `audit-service`, independant).
- Idempotence : `notification-service` et `audit-service` ignorent un `eventId` deja traite.
- Verifier : `docker exec ebank-kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --list` (sous Git Bash : prefixer par `MSYS2_ARG_CONV_EXCL='*'`).

## Demarrage

Prerequis : Docker Desktop, Java 17/21, Maven, Node 22 + npm. Copier `.env.example` vers `.env` et renseigner les cles (le token Telegram est optionnel pour tester sans bot).

```bash
# 1. Kafka + Keycloak (le realm ebank est importe automatiquement)
docker compose up -d

# 2. Compiler les services
mvn -q -DskipTests -f discovery-service/pom.xml package
mvn -q -DskipTests -f customer-service/pom.xml package
mvn -q -DskipTests -f ebank-service/pom.xml package
mvn -q -DskipTests -f gateway-service/pom.xml package
mvn -q -DskipTests -f credit-service/pom.xml package
mvn -q -DskipTests -f notification-service/pom.xml package
mvn -q -DskipTests -f audit-service/pom.xml package
mvn -q -DskipTests -f ebank-bot/pom.xml package

# 3. Lancer tous les services (ordre gere : discovery, services metier, gateway, bot)
bash scripts/start-all.sh

# 4. Frontend Angular (autre terminal)
cd angular-front
npm install
npm start            # http://localhost:4200
```

Le bot Telegram ne demarre que si `TELEGRAM_BOT_TOKEN` est defini. Il doit demarrer **apres** `customer-service`, `ebank-service` et `credit-service` car les clients MCP se connectent au demarrage. Pour tout arreter : `bash scripts/stop-all.sh` puis `docker compose stop`.

## Comptes de demonstration (Keycloak)

Console d'administration : http://localhost:8081 (realm `ebank`, admin `admin` / `admin`, configuration de developpement).

| Utilisateur | Mot de passe | Role | customerId | Usage |
|---|---|---|---|---|
| `houda` | `ebank123` | `CLIENT` | 1 | Depot credit Angular + Telegram, notifications |
| `ikhlass` | `ebank123` | `CLIENT` | 2 | Isolation : ne voit que ses propres demandes |
| `conseiller` | `ebank123` | `ADVISOR` | - | Tableau de bord, decisions, audit |

Client public OIDC : `ebank-angular` (PKCE S256, redirection `http://localhost:4200/*`). Les jetons contiennent `realm_access.roles` et le claim `customerId`.

## Flux Telegram via MCP

1. Dans Angular, le client connecte clique sur **Generer un code de liaison** (`POST /credits/telegram/link-code`). Code a 6 caracteres, valable 10 minutes.
2. Dans Telegram : `/link CODE`. Le bot appelle l'outil MCP `linkTelegramAccount(chatId, linkCode)` sur `credit-service`. Le chat est lie au `customerId` et au `username` verifies du client.
3. `/credit` : le bot demande le montant (>= 100 MAD), puis la duree (1 a 360 mois), puis affiche un recapitulatif.
4. Le client repond **OUI**. Seulement alors le bot appelle l'outil MCP `submitCreditRequest(chatId, amount, durationMonths)` ; la demande est creee avec le canal `TELEGRAM` et le meme microservice que le canal Angular.
5. `NON`, `/annuler`, ou toute autre reponse n'envoie rien. Une conversation interrompue avant `OUI` ne cree aucune demande.
6. Le LLM (agent IA) n'a pas acces aux outils credit : ils sont filtres dans `EbankAIAgent`. Le flux credit est une machine a etats deterministe dans `TelegramBot`.

## Scenarios de test

| # | Scenario | Resultat attendu |
|---|---|---|
| 1 | Client `houda` depose une demande dans Angular | 201, reference `CR-...`, canal `ANGULAR`, statut `PENDING` |
| 2 | `houda` genere un code, l'envoie au bot avec `/link`, puis `/credit` et confirme `OUI` | Demande creee avec canal `TELEGRAM`, visible dans Angular |
| 3 | Le client envoie `/credit`, montant, duree, puis `NON` (ou s'arrete avant `OUI`) | Aucune demande creee |
| 4 | Le bot repond a un chat non lie | Message invitant a utiliser `/link CODE` |
| 5 | `ikhlass` appelle `/credits/my` | Ne voit pas les demandes de `houda` |
| 6 | `ikhlass` appelle `/credits/{ref}` de `houda` | 403 |
| 7 | Client appelle `/credits/dashboard`, `GET /credits`, `/audit/**` | 403 (droits cote serveur) |
| 8 | Conseiller accepte ou refuse avec motif | Statut mis a jour, `decidedBy=conseiller`, notification creee pour le client |
| 9 | Client consulte `/notifications/my` | Voit la notification de decision |
| 10 | Conseiller filtre le tableau de bord par dates | Compteurs et delai moyen recalcules sur la periode |
| 11 | Conseiller consulte `/audit/{reference}` | Voit `CREDIT_REQUEST_CREATED` puis `CREDIT_REQUEST_DECIDED` |
| 12 | Rejouer un evenement Kafka avec le meme `eventId` | Aucune notification ni entree d'audit en double |

Pour verifier les refus d'acces (scenarios 5, 6, 7) : `bash scripts/verify-proofs.sh` (le script obtient un jeton `ikhlass` et affiche les codes HTTP 403). Le scenario 4 (service de notification arrete puis relance) se teste avec `scripts/stop-notification.sh` et `scripts/start-notification.sh`.

## Captures d'ecran

### Connexion Keycloak

![Page de connexion Keycloak](screenshots/keycloak/login_keycloak.jpg)
*Page de connexion Keycloak (realm `ebank`, client `ebank-angular`).*

### Espace client

![Espace client de houda](screenshots/espace_client/dashboard.jpg)
*Formulaire de demande, code de liaison Telegram et liste des demandes.*

![Depot Telegram depuis Angular](screenshots/espace_client/ajout_demande_deuis_telegram.jpg)
*Depot de credit depuis le bot et creation de la demande `CR-SCS577BJ` (TELEGRAM, PENDING).*

![Code de liaison](screenshots/espace_client/generation_code_liaison.webp)
*Code de liaison genere dans Angular (valable 10 minutes).*

![Demandes Angular et Telegram](screenshots/espace_client/demandes_angular_et_telegram.webp)
*Client : les demandes Angular et Telegram, plus les notifications de decision.*

![Notifications de decision](screenshots/espace_client/notif_demande2_accepter.jpg)
*Notifications `Votre demande ... a ete acceptee` apres la decision du conseiller.*

![Client ikhlass](screenshots/espace_client/ikhlas_client2.jpg)
*Client ikhlass : isolation, ne voit que ses propres demandes.*

![Acces refuse a un autre client](screenshots/espace_client/ikhlas_client2_unauthorized.jpg)
*Refus d'acces : ikhlass ne peut pas ouvrir la demande de houda.*

### Flux Telegram

![Flux Telegram](screenshots/demo_telegram/ajout_demande.jpg)
*Conversation reelle : `/link CODE`, `/credit`, montant, duree, recapitulatif, `OUI`, puis confirmation `CR-SCS577BJ`.*

### Espace conseiller

![Tableau de bord conseiller](screenshots/espace_conseiller/dashboard_avec_telegram.webp)
*Compteurs, filtre par periode et demandes Angular + Telegram (dont `CR-SCS577BJ`).*

![Decision d'une demande](screenshots/espace_conseiller/traiter_demandes.jpg)
*Decision d'une demande avec motif, et journal d'audit.*

![Decision enregistree](screenshots/espace_conseiller/decision_demande.jpg)
*Decision enregistree, compteurs mis a jour et audit par reference.*

![Approbation et audit](screenshots/espace_conseiller/approuver_demande.jpg)
*Liste des demandes et detail du journal d'audit.*

![Decision Telegram et audit](screenshots/espace_conseiller/notification&audit_nvl_demandes.jpg)
*Decision de la demande Telegram `CR-SCS577BJ` et journal d'audit par reference.*

![Notification apres decision](screenshots/espace_conseiller/notif_demande2_approuvee.jpg)
*Demande approuvee depuis l'espace conseiller.*

### Arret du service de notification

![Service de notification arrete](screenshots/arreter_notification_service/notification_service_arret_scripts.jpg)
*Commande d'arret de `notification-service`.*

![Pas de notification pendant l'arret](screenshots/arreter_notification_service/no_notif.jpg)
*Decision pendant que le consommateur est arret : aucune notification.*

![Notification apres relance](screenshots/arreter_notification_service/retour_notif.jpg)
*Apres la relance de `notification-service`, la notification arrive.*

## Extension : journal d'audit

`audit-service` est un consommateur Kafka independant (groupe `audit-service`). Il enregistre chaque evenement `CREDIT_REQUEST_CREATED` et `CREDIT_REQUEST_DECIDED` avec `eventId`, `eventType`, `reference`, client, canal, montant, duree, statut, motif, decideur. Les endpoints `/audit` et `/audit/{reference}` sont reserves au role `ADVISOR`.
