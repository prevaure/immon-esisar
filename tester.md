# Outil de test protocolaire IMMON

L'application `TesterUI` est un outil de test graphique développé en Java (Swing) permettant d'interagir avec les composants du réseau IMMON (Serveurs et Clients) en manipulant directement les trames au niveau binaire. Cela est censé permettre aux étudiants du TP1 de tester leur implémentation protocolaire à bas niveau, sans effectuer de connexion au serveur d'un autre groupe d'étudiants.

## Fonctionnalités principales

### 1. Modes de connexion
L'outil peut fonctionner de deux manières :
- **Mode Client** : Se connecte à un serveur existant (IP + Port).
- **Mode Serveur** : Écoute sur un port donné et attend la connexion d'un tiers (un autre serveur ou un client).

### 2. Injection de trames
L'injecteur permet de forger n'importe quelle trame du protocole IMMON :
- **Type de message** : Sélection parmi tous les types définis dans le protocole (HELLO_DISCOVERY, SEND_MESSAGE, ASK_ALIVE, etc.).
- **Identifiants** : Saisie manuelle des IDs Source et Destination (8 bits).
- **Payload** : Saisie libre du contenu de la trame.
- **Payloads rapides** : Boutons de raccourcis pour les messages courants (`HELLO`, `PING`, `PONG`, `REQ_ID`).

### 3. Automatisation et Simulation
Pour faciliter les tests, l'outil propose des comportements automatiques :
- **Auto-Discovery/Alive** : Répond automatiquement aux trames `HELLO_DISCOVERY` et `ASK_ALIVE` sans intervention manuelle.
- **Identité Simulée** : Permet de définir un "ID Srv" (ID Serveur logique) qui sera utilisé pour l'auto-annonce au moment de la connexion.

### 4. Analyse et Logging
- **Historique détaillé** : Affiche toutes les trames envoyées et reçues avec leur représentation binaire brute, leur type, et le découpage des IDs.
- **Filtrage Keep-Alive** : Permet de masquer les trames de maintenance (`ASK_ALIVE` / `IS_ALIVE`) pour se concentrer sur le flux de données.
- **Détection d'erreurs** : Alerte visuelle en cas de réception de données non conformes au protocole.
- **Outil LZ78** : Bouton intégré pour décompresser manuellement un payload reçu sous forme compressée.

---

## Interface utilisateur

### Panel Connexion / Identité
C'est ici que l'on configure le point de contact (IP/Port) et l'identité logique du testeur (ex: S9). 
- L'option **Auto-Discovery/Alive** active la réponse automatique du testeur aux sollicitations du réseau.

### Injecteur de trames
Permet de construire une trame de A à Z. 
- Les IDs doivent être saisis sous leur forme encodée (8 bits).
- Le bouton **ENVOYER LA TRAME** calcule automatiquement la parité et formate la trame selon la spécification avant l'envoi.

### Historique des échanges
Une console en temps réel qui affiche :
- `>>>` : Trame sortante (envoyée).
- `<<<` : Trame entrante (reçue).
- Le détail `Raw` montre la trame telle qu'elle circule sur le réseau (bits 0/1).

---

## Guide d'utilisation rapide

### Tester la réponse d'un serveur au démarrage
1. Lancer le serveur à tester.
2. Lancer `TesterUI`.
3. Configurer l'IP/Port du serveur.
4. Cliquer sur **Se connecter**.
5. Observer si le serveur envoie un `HELLO_DISCOVERY` ou si l'auto-annonce du testeur provoque une réaction.

### Simuler un serveur pour tester un client
1. Lancer `TesterUI`.
2. Cliquer sur **Ecouter (Mode Srv)**.
3. Lancer le client en le pointant vers l'IP/Port du testeur.
4. Utiliser l'injecteur pour envoyer des messages au client ou tester sa résistance à des trames malformées.

### Vérifier la compression
Si vous recevez un message compressé dans le log, copiez le payload dans la zone de texte de l'injecteur et cliquez sur **Décompresser LZ78** pour lire le message en clair.

---

## Détails techniques

- **Encodage des IDs** : L'outil utilise la classe `Utils` pour convertir les IDs logiques (S, C) en IDs 8 bits (`(S << 3) | (C & 7)`).
- **Parité** : La parité impaire est gérée automatiquement par la classe `Frame` lors de l'envoi via l'outil.
- **Code Source** : `tp1.g1.immon.tester.TesterUI.java`
