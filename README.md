# Projet IMMON

Système de messagerie réseau maillé avec routage dynamique, compression LZ78 et contrôle d'intégrité.

## Structure du projet

- `/code/java/immon` : Code source Java (Projet Maven).
  - `pom.xml` : Configuration du build et dépendances.
  - `src/main/java/tp1/g1/immon/admin/AdminApp.java` : Point d'entrée principal (Console Admin).
- `/spec` : Documentation technique et utilisateur.
  - `spec.html` : Dossier de spécifications techniques.
  - `user_guide.html` : Guide d'installation et d'utilisation.
- `/out/spec/diagrams` : Diagrammes exportés utilisés pour le dossier de spécifications (PNG).

## Lancement rapide

1. Compiler : `cd code/java/immon && mvn clean package`
2. Lancer l'Admin : `java -jar target/immon-1.0-SNAPSHOT-jar-with-dependencies.jar`

Pour plus de détails, consultez le [Guide d'Utilisation](./spec/user_guide.html).
