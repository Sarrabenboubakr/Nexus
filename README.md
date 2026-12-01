# nexus_4DAS16-g4

Projet **Nexus**, classe **4DAS16**, groupe **g4**.

Plateforme de gestion de projets : organisations, projets, tâches, documents, collaboration, utilisateurs et audit.

## Structure

```
nexus_4DAS16-g4/
├── Backend/
│   ├── organisation/
│   ├── projet/
│   ├── task/
│   ├── document/
│   ├── collaboration/
│   ├── user/
│   └── audit/
├── Frontend/
├── Documentation/
│   ├── Presentation/
│   ├── Diagrams/
│   └── Dossier-technique/
└── README.md
```

## Microservices

| Service | Rôle |
| --- | --- |
| `organisation` | Organisations et leurs membres |
| `projet` | Projets rattachés à une organisation |
| `task` | Tâches d’un projet |
| `document` | Documents associés à un projet |
| `collaboration` | Invitations, partages et travail en commun |
| `user` | Comptes, authentification et profils |
| `audit` | Journal des actions sur la plateforme |

## Documentation à livrer

| Élément | Emplacement |
| --- | --- |
| Présentation de la séance 4 | `Documentation/Presentation/` |
| Diagramme d’architecture globale | `Documentation/Diagrams/` |
| Principaux diagrammes du projet | `Documentation/Diagrams/` |
| Dossier technique (Word ou LaTeX) | `Documentation/Dossier-technique/` |

L’enseignant doit être ajouté comme collaborateur du dépôt distant une fois le dépôt publié.

## Lancement local d’Eureka et des instances redondantes

Les profils `peer1` et `peer2` démarrent deux serveurs Eureka en réplication sur `localhost`, aux ports `8761` et `8762`. Lancer chaque commande dans une fenêtre PowerShell distincte :

Depuis `Backend/microservices/eureka-server`, lancer une commande dans chaque fenêtre PowerShell :

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=peer1"
```

Dans une deuxième fenêtre, lancer le second serveur avec son profil :

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=peer2"
```

Démarrer ensuite les services. MySQL doit être disponible et la base `task_service_db` créée avec le schéma attendu par le service task.

```powershell
cd Backend/microservices/eureka-server
.\mvnw.cmd -f ..\project-service\pom.xml spring-boot:run
```

Dans une autre fenêtre du même dossier, démarrer l’instance supplémentaire :

```powershell
.\mvnw.cmd -f ..\project-service\pom.xml "-Dspring-boot.run.arguments=--server.port=8090" spring-boot:run
```

```powershell
.\mvnw.cmd -f ..\task-service\pom.xml spring-boot:run
```

Dans une autre fenêtre du même dossier, démarrer l’instance supplémentaire :

```powershell
.\mvnw.cmd -f ..\task-service\pom.xml "-Dspring-boot.run.arguments=--server.port=8091" spring-boot:run
```

| Service | Instance 1 | Instance 2 |
| --- | ---: | ---: |
| Eureka | 8761 | 8762 |
| project-service | 8084 | 8090 |
| task-service | 8082 | 8091 |

L’identifiant d’instance Eureka inclut le port pour différencier les doublons. Le tableau de bord est accessible sur `http://localhost:8761` ou `http://localhost:8762`.
