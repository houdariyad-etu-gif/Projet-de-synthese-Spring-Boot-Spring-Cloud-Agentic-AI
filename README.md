<div align="center">

# 🏦 E-Bank MA - Architecture Microservices & Agentic AI

> Une plateforme bancaire complète combinant Spring Cloud, Spring AI, Kafka, Keycloak et Angular.

[![Java](https://img.shields.io/badge/Java-21-ED8B00?style=flat-square&logo=openjdk)](#)
[![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.1.1-6DB33F?style=flat-square&logo=spring)](#)
[![Angular](https://img.shields.io/badge/Angular-21-DD0031?style=flat-square&logo=angular)](#)
[![Spring AI](https://img.shields.io/badge/Spring_AI-2.0.1-6DB33F?style=flat-square&logo=spring)](#)
[![Kafka](https://img.shields.io/badge/Kafka-3.9.1-231F20?style=flat-square&logo=apachekafka)](#)
[![Keycloak](https://img.shields.io/badge/Keycloak-OIDC-4D4D4D?style=flat-square&logo=keycloak)](#)
[![MCP](https://img.shields.io/badge/MCP-Protocol-blue?style=flat-square)](#)

</div>

---

## 📖 Overview

Ce projet est une application bancaire distribuée construite sur une **architecture microservices**. Il intègre un **Agent Conversationnel Intelligent (Chatbot)** capable d'interagir avec les données bancaires réelles via le protocole **MCP (Model Context Protocol)** et **Spring AI**.

L'application couvre aussi le parcours de **demande de crédit** : le client dépose une demande depuis Angular ou depuis Telegram (via MCP), le conseiller la consulte et la traite dans un tableau de bord, puis le client reçoit une **notification** de décision. Les événements métier sont publiés dans **Kafka** et journalisés dans un service d'**audit**. La sécurité repose sur **Keycloak** (OIDC côté Angular, OAuth2 resource server côté services).

L'objectif est de démontrer comment connecter un LLM (Large Language Model) à des services métiers tout en gardant une architecture découplée et sécurisée.

---

## ✨ Fonctionnalités Principales

*   **Architecture Microservices** : Découpage en services métiers (Clients, Comptes, Crédits, Notifications, Audit) et services d'infrastructure (Gateway, Discovery).
*   **Service Discovery (Eureka)** : Enregistrement automatique et découverte des services.
*   **API Gateway (Spring Cloud)** : Point d'entrée unique (port 9999) avec gestion du CORS et du routage.
*   **Agent IA (Spring AI + MCP)** : Le bot utilise des outils (Tools) exposés par les microservices pour répondre aux questions (ex: "Liste des clients").
*   **Communication Inter-services** : Utilisation d'OpenFeign et Resilience4j entre les services.
*   **Bots Multi-plateformes** : Intégration de Discord et Telegram.
*   **Demande de crédit** : Dépôt depuis Angular ou depuis Telegram (flux MCP déterministe), tableau de bord conseiller (en attente, accepté, refusé, délai moyen, filtre par période).
*   **Notifications client** : Notification envoyée après la décision du conseiller.
*   **Événements Kafka** : Publication d'événements après sauvegarde en base, consommation idempotente par les services de notification et d'audit.
*   **Journal d'audit** : Consultation de l'historique d'une demande par sa référence.
*   **Sécurité Keycloak** : Connexion OIDC (PKCE) dans Angular, validation des jetons JWT et contrôle des droits par rôle (`CLIENT`, `ADVISOR`) côté serveur.
*   **Frontend Angular** : Interface moderne avec affichage Markdown, streaming des réponses, espace client crédit et espace conseiller.

---

## 🏗️ Architecture du Projet

![Architecture](docs/architecture.svg)

```mermaid
graph TD
    Angular[Angular Frontend<br/>Port: 4200] -->|OIDC PKCE| Keycloak[Keycloak<br/>Port: 8081]
    Angular --> Gateway[API Gateway<br/>Port: 9999]
    Gateway --> Customer[Customer Service<br/>Port: 8056]
    Gateway --> Ebank[Ebank Service<br/>Port: 8059]
    Gateway --> Credit[Credit Service<br/>Port: 8060]
    Gateway --> Notification[Notification Service<br/>Port: 8061]
    Gateway --> Audit[Audit Service<br/>Port: 8062]
    Gateway --> Bot[Ebank Bot<br/>Port: 8058]

    Bot -->|MCP Client| Customer
    Bot -->|MCP Client| Ebank
    Bot -->|MCP streamable HTTP| Credit
    Bot -->|Spring AI| LLM[Ollama / Groq / OpenAI]

    Customer --> Eureka[Discovery Service<br/>Port: 8761]
    Ebank --> Eureka
    Credit --> Eureka
    Notification --> Eureka
    Audit --> Eureka
    Bot --> Eureka
    Gateway --> Eureka

    Ebank -.->|Feign| Customer
    Credit -->|1. sauvegarde H2<br/>2. publie événement| Kafka[(Kafka 9092<br/>credit-request-events)]
    Kafka -->|groupe notification-service| Notification
    Kafka -->|groupe audit-service| Audit
    Credit -.valide JWT.-> Keycloak
    Notification -.valide JWT.-> Keycloak
    Audit -.valide JWT.-> Keycloak
```

### Ports des Services

| Service | Port | Description |
| :--- | :--- | :--- |
| `discovery-service` | 8761 | Serveur Eureka (Service Registry) |
| `gateway-service` | 9999 | Passerelle API (Spring Cloud Gateway) + CORS |
| `customer-service` | 8056 | Microservice de gestion des clients (MCP Server) |
| `ebank-service` | 8059 | Microservice de gestion des comptes (MCP Server) |
| `ebank-bot` | 8058 | Agent IA Spring Boot (MCP Client + Chatbot Telegram/Discord) |
| `credit-service` | 8060 | Demandes de crédit : `/credits/**` (REST) et `/mcp` (outils MCP) |
| `notification-service` | 8061 | Consomme les décisions, stocke les notifications, `/notifications/my` |
| `audit-service` | 8062 | Journal d'audit, `/audit` et `/audit/{reference}` (rôle `ADVISOR`) |
| `angular-front` | 4200 | Application Frontend Angular |
| `keycloak` | 8081 | Serveur d'identité (realm `ebank`) |
| `kafka` | 9092 | Bus d'événements (`credit-request-events`) |

Les services `credit-service`, `notification-service` et `audit-service` utilisent chacun une base H2 fichier : `data/credit-db`, `data/notification-db` et `data/audit-db` (créées au premier démarrage). Les autres services utilisent H2 en mémoire.

---

## 🛠️ Stack Technique

*   **Backend** : Java 21, Spring Boot 4.1.1, Spring Cloud (Gateway, Eureka, OpenFeign), Spring AI 2.0.1, MCP, Spring Security (OAuth2 Resource Server).
*   **Messagerie** : Apache Kafka 3.9.1 (mode KRaft, image `apache/kafka:3.9.1`).
*   **Sécurité** : Keycloak (OIDC, PKCE S256).
*   **Frontend** : Angular 21, TypeScript, Bootstrap, ngx-markdown.
*   **Base de données** : H2 (en mémoire ou fichier selon le service).
*   **IA** : Ollama (local) / Groq (cloud).

---

## 🚀 Guide de Démarrage

### Prérequis

*   **Java 21** (JDK)
*   **Maven**
*   **Docker Desktop** (pour Kafka et Keycloak)
*   **Node.js** (v18+) et **npm** pour le frontend
*   **Ollama** (pour l'IA locale) ou une clé API (Groq/OpenAI)

Copier `.env.example` vers `.env` et renseigner les clés (le token Telegram est optionnel pour tester sans bot).

### 1. Lancer Kafka et Keycloak

```bash
docker compose up -d
```

Kafka (port 9092) et Keycloak (port 8081) démarrent. Le realm `ebank` et le client public `ebank-angular` sont importés automatiquement.

### 2. Compiler les services

```bash
mvn -q -DskipTests -f discovery-service/pom.xml package
mvn -q -DskipTests -f customer-service/pom.xml package
mvn -q -DskipTests -f ebank-service/pom.xml package
mvn -q -DskipTests -f gateway-service/pom.xml package
mvn -q -DskipTests -f credit-service/pom.xml package
mvn -q -DskipTests -f notification-service/pom.xml package
mvn -q -DskipTests -f audit-service/pom.xml package
mvn -q -DskipTests -f ebank-bot/pom.xml package
```

### 3. Lancer le Backend

Le plus simple est d'utiliser le script de lancement, qui démarre les services dans le bon ordre :

```bash
bash scripts/start-all.sh
```

Sinon, démarrez les applications suivantes dans des terminaux séparés (ou via IntelliJ IDEA), dans cet ordre :

1. `DiscoveryServiceApplication` (port 8761)
2. `CustomerServiceApplication` (port 8056)
3. `EbankServiceApplication` (port 8059)
4. `CreditServiceApplication` (port 8060)
5. `NotificationServiceApplication` (port 8061)
6. `AuditServiceApplication` (port 8062)
7. `GatewayServiceApplication` (port 9999)
8. `EbankBotApplication` (port 8058)

Le bot Telegram ne démarre que si `TELEGRAM_BOT_TOKEN` est défini. Il doit démarrer **après** `customer-service`, `ebank-service` et `credit-service`, car les clients MCP se connectent au démarrage.

Pour tout arrêter : `bash scripts/stop-all.sh`, puis `docker compose stop`.

### 4. Configurer l'IA (ebank-bot)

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

### 5. Lancer le Frontend Angular

```bash
cd angular-front
npm install
npm start
```

L'application est accessible sur http://localhost:4200. Vous êtes redirigé vers la page de connexion Keycloak avant d'accéder à votre espace.

---

## 🔐 Comptes de Démonstration (Keycloak)

Console d'administration : http://localhost:8081 (realm `ebank`, admin `admin` / `admin`, configuration de développement).

| Utilisateur | Mot de passe | Rôle | customerId | Usage |
|---|---|---|---|---|
| `houda` | `ebank123` | `CLIENT` | 1 | Dépôt de crédit Angular et Telegram, notifications |
| `ikhlass` | `ebank123` | `CLIENT` | 2 | Isolation : ne voit que ses propres demandes |
| `conseiller` | `ebank123` | `ADVISOR` | - | Tableau de bord, décisions, audit |

Client public OIDC : `ebank-angular` (PKCE S256, redirection `http://localhost:4200/*`). Les jetons contiennent `realm_access.roles` et le claim `customerId`.

---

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

## 💳 Parcours de Demande de Crédit

### Côté client (Angular)

1. Le client se connecte avec Keycloak (`houda` ou `ikhlass`).
2. Il dépose une demande : montant (>= 100 MAD) et durée (1 à 360 mois).
3. La demande est créée avec une référence du type `CR-...`, le canal `ANGULAR` et le statut `PENDING`.
4. Il peut aussi générer un **code de liaison** (6 caractères, valable 10 minutes) pour utiliser le bot Telegram.

### Côté client (Telegram via MCP)

1. Dans Angular, le client connecté clique sur **Générer un code de liaison** (`POST /credits/telegram/link-code`).
2. Dans Telegram : `/link CODE`. Le bot appelle l'outil MCP `linkTelegramAccount(chatId, linkCode)` sur `credit-service`. Le chat est lié au `customerId` et au `username` vérifiés du client.
3. `/credit` : le bot demande le montant (>= 100 MAD), puis la durée (1 à 360 mois), puis affiche un récapitulatif.
4. Le client répond **OUI**. Seulement alors le bot appelle l'outil MCP `submitCreditRequest(chatId, amount, durationMonths)`. La demande est créée avec le canal `TELEGRAM` et le même microservice que le canal Angular.
5. `NON`, `/annuler`, ou toute autre réponse n'envoie rien. Une conversation interrompue avant `OUI` ne crée aucune demande.
6. Le LLM (agent IA) n'a pas accès aux outils crédit : ils sont filtrés dans `EbankAIAgent`. Le flux crédit est une machine à états déterministe dans `TelegramBot`.

### Côté conseiller (Angular)

Le conseiller (`conseiller`) consulte le tableau de bord : demandes en attente, acceptées, refusées, délai moyen, filtre par période de dépôt. Il accepte ou refuse une demande avec un motif. Le statut est mis à jour (`decidedBy=conseiller`), une notification est créée pour le client et l'action est journalisée dans l'audit.

---

## 📨 Kafka et Journal d'Audit

*   **Broker** : `apache/kafka:3.9.1` (KRaft, conteneur `ebank-kafka`, port `9092`).
*   **Topic** : `credit-request-events`.
*   **Clé du message** : la **référence** de la demande (ex. `CR-F3C3F6LU`).
*   **Contenu** : chaque événement contient un `eventId` UUID unique, `eventType` (`CREDIT_REQUEST_CREATED` ou `CREDIT_REQUEST_DECIDED`), `reference`, `customerId`, `username`, `channel`, `amount`, `durationMonths`, `status`, `reason`, `decidedBy`, `occurredAt`.
*   **Publication** : après `repository.save(...)` dans `CreditService` (création et décision). Le producteur est `credit-service` (`acks=all`).
*   **Consommateurs** : `notification-service` (groupe `notification-service`) et `audit-service` (groupe `audit-service`, indépendant).
*   **Idempotence** : `notification-service` et `audit-service` ignorent un `eventId` déjà traité.
*   **Journal d'audit** : `audit-service` enregistre chaque événement avec `eventId`, `eventType`, `reference`, client, canal, montant, durée, statut, motif et décideur. Les endpoints `/audit` et `/audit/{reference}` sont réservés au rôle `ADVISOR`.
*   **Vérifier les topics** : `docker exec ebank-kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --list` (sous Git Bash : préfixer par `MSYS2_ARG_CONV_EXCL='*'`).

---

## 🧾 Scénarios de Test

| # | Scénario | Résultat attendu |
|---|---|---|
| 1 | Client `houda` dépose une demande dans Angular | 201, référence `CR-...`, canal `ANGULAR`, statut `PENDING` |
| 2 | `houda` génère un code, l'envoie au bot avec `/link`, puis `/credit` et confirme `OUI` | Demande créée avec canal `TELEGRAM`, visible dans Angular |
| 3 | Le client envoie `/credit`, montant, durée, puis `NON` (ou s'arrête avant `OUI`) | Aucune demande créée |
| 4 | Le bot répond à un chat non lié | Message invitant à utiliser `/link CODE` |
| 5 | `ikhlass` appelle `/credits/my` | Ne voit pas les demandes de `houda` |
| 6 | `ikhlass` appelle `/credits/{ref}` de `houda` | 403 |
| 7 | Client appelle `/credits/dashboard`, `GET /credits`, `/audit/**` | 403 (droits côté serveur) |
| 8 | Conseiller accepte ou refuse avec motif | Statut mis à jour, `decidedBy=conseiller`, notification créée pour le client |
| 9 | Client consulte `/notifications/my` | Voit la notification de décision |
| 10 | Conseiller filtre le tableau de bord par dates | Compteurs et délai moyen recalculés sur la période |
| 11 | Conseiller consulte `/audit/{reference}` | Voit `CREDIT_REQUEST_CREATED` puis `CREDIT_REQUEST_DECIDED` |
| 12 | Rejouer un événement Kafka avec le même `eventId` | Aucune notification ni entrée d'audit en double |

Pour vérifier les refus d'accès (scénarios 6 et 7) : `bash scripts/verify-proofs.sh` (le script obtient un jeton `ikhlass` et affiche les codes HTTP 403).

Pour tester la résilience des notifications : arrêter `notification-service` avec `scripts/stop-notification.sh`, faire accepter une demande par le conseiller (aucune notification n'est créée pendant l'arrêt), puis relancer avec `scripts/start-notification.sh` : la notification arrive après la relance.

---

## 📸 Aperçu de l'Application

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

## 🔐 Connexion Keycloak

![Page de connexion Keycloak](screenshots/keycloak/login_keycloak.jpg)
*Page de connexion Keycloak (realm `ebank`, client `ebank-angular`).*

---

## 👤 Espace Client

![Espace client de houda](screenshots/espace_client/dashboard.jpg)
*Formulaire de demande, code de liaison Telegram et liste des demandes.*

![Code de liaison](screenshots/espace_client/generation_code_liaison.webp)
*Code de liaison généré dans Angular (valable 10 minutes).*

![Dépôt Telegram depuis Angular](screenshots/espace_client/ajout_demande_deuis_telegram.jpg)
*Dépôt de crédit depuis le bot et création de la demande `CR-SCS577BJ` (TELEGRAM, PENDING).*

![Demandes Angular et Telegram](screenshots/espace_client/demandes_angular_et_telegram.webp)
*Client : les demandes Angular et Telegram, plus les notifications de décision.*

![Notifications de décision](screenshots/espace_client/notif_demande2_accepter.jpg)
*Notifications `Votre demande ... a été acceptée` après la décision du conseiller.*

![Client ikhlass](screenshots/espace_client/ikhlas_client2.jpg)
*Client ikhlass : isolation, ne voit que ses propres demandes.*

![Accès refusé à un autre client](screenshots/espace_client/ikhlas_client2_unauthorized.jpg)
*Refus d'accès : ikhlass ne peut pas ouvrir la demande de houda.*

### Flux Telegram

![Flux Telegram](screenshots/demo_telegram/ajout_demande.jpg)
*Conversation réelle : `/link CODE`, `/credit`, montant, durée, récapitulatif, `OUI`, puis confirmation `CR-SCS577BJ`.*

---

## 🧑‍💼 Espace Conseiller

![Tableau de bord conseiller](screenshots/espace_conseiller/dashboard_avec_telegram.webp)
*Compteurs, filtre par période et demandes Angular + Telegram (dont `CR-SCS577BJ`).*

![Décision d'une demande](screenshots/espace_conseiller/traiter_demandes.jpg)
*Décision d'une demande avec motif, et journal d'audit.*

![Décision enregistrée](screenshots/espace_conseiller/decision_demande.jpg)
*Décision enregistrée, compteurs mis à jour et audit par référence.*

![Approbation et audit](screenshots/espace_conseiller/approuver_demande.jpg)
*Liste des demandes et détail du journal d'audit.*

![Décision Telegram et audit](screenshots/espace_conseiller/notification&audit_nvl_demandes.jpg)
*Décision de la demande Telegram `CR-SCS577BJ` et journal d'audit par référence.*

![Notification après décision](screenshots/espace_conseiller/notif_demande2_approuvee.jpg)
*Demande approuvée depuis l'espace conseiller.*

---

## 🔄 Arrêt du Service de Notification

![Service de notification arrêté](screenshots/arreter_notification_service/notification_service_arret_scripts.jpg)
*Commande d'arrêt de `notification-service`.*

![Pas de notification pendant l'arrêt](screenshots/arreter_notification_service/no_notif.jpg)
*Décision pendant que le consommateur est arrêté : aucune notification.*

![Notification après relance](screenshots/arreter_notification_service/retour_notif.jpg)
*Après la relance de `notification-service`, la notification arrive.*
