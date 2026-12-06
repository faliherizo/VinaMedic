# 23 — Journal des accès chaîné par empreintes

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-34 ; DV-4.8, DV-4.9 (story [VM-21](../../../docs/stories/VM-21.md)) | [`connexion.json`](../resources/donnees/connexion.json) | `EtapesJournalAcces`, `EtapesConnexion`, `EtapesCommunes` |

**Ce que le client attend.** Les accès et les tentatives d'accès sont journalisés ; les journaux sont **immuables** et leur
**accès est restreint**. Critère du dossier : chaîne d'empreintes, toute altération détectée, lecture réservée.

Chaque entrée du journal des accès porte son rang dans la chaîne du tenant, l'empreinte de l'entrée précédente et la sienne. La
vérification relit la chaîne et nomme la première entrée altérée. Le rôle applicatif ne peut ni modifier ni retirer une entrée : la
retouche du scénario 3 est faite par le propriétaire du schéma, seul à le pouvoir.

```gherkin
# language: fr
Fonctionnalité: Journal des accès chaîné par empreintes

  Contexte:
    Étant donné le tenant de référence configuré par la pilote
    Et une personne au compte local, depuis le réseau de l'organisme
    Et son mot de passe défini par le lien reçu
```

## Journalisation des accès et des tentatives (EF-34 ; DV-4.8)

```gherkin
  Scénario: Une tentative refusée et une connexion réussie sont journalisées, chaînées et filtrables par nature (EF-34)
    Quand elle ouvre une session locale avec « un mauvais mot de passe »
    Et elle ouvre une session locale avec « son mot de passe »
    Et la pilote consulte le journal des accès de la nature « CONNEXION_REFUSEE »
    Alors le journal ne rend que des entrées « CONNEXION_REFUSEE », chacune avec son rang et son empreinte
```

## Immuabilité : toute altération détectée (EF-34 ; DV-4.8)

```gherkin
  Scénario: La chaîne intacte est déclarée intègre (EF-34)
    Quand elle ouvre une session locale avec « un mauvais mot de passe »
    Et la pilote vérifie l'intégrité du journal des accès
    Alors le journal des accès est déclaré intègre

  Scénario: Une entrée retouchée en base est détectée et nommée par son rang (EF-34)
    Étant donné elle ouvre une session locale avec « un mauvais mot de passe »
    Et elle ouvre une session locale avec « son mot de passe »
    Et la dernière entrée du journal des accès est retouchée directement en base
    Quand la pilote vérifie l'intégrité du journal des accès
    Alors le journal des accès est déclaré altéré à partir de l'entrée retouchée
```

## Refus (lecture réservée ; DV-4.9)

```gherkin
  Scénario: La consultation du journal des accès est refusée à qui n'administre pas les accès
    Quand « pharmacienne ATB » consulte « /api/v1/acces/journal-acces »
    Alors la réponse a le statut 403

  Scénario: La vérification du journal des accès est refusée à qui n'administre pas les accès
    Quand « pharmacienne ATB » consulte « /api/v1/acces/journal-acces/verification »
    Alors la réponse a le statut 403
```
