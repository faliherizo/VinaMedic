# Matrice des opérations par rôle

Les rôles sont des **données de l'organisme** (renommables, composables) ; les **permissions** sont définies par le code. Cette
matrice est le **gabarit d'amorçage** d'un nouvel organisme, modifiable ensuite par son administrateur. Légende : ✅ permis ·
👁 lecture · — refusé.

| Permission (code) | Pharm. ATB | Méd. infectio | Pharm. unité | Cons. PCI | Superutil. | Admin org. | Rapports | Superadmin |
|---|---|---|---|---|---|---|---|---|
| `usager.lire` (identité masquée) | ✅ | ✅ | ✅ | ✅ | ✅ | — | — | — |
| `usager.identifiant.demasquer` (NAM) | ✅ | ✅ | ✅ | — | — | — | — | — |
| `ligne_temps.lire` | ✅ | ✅ | ✅ | 👁 | ✅ | — | — | — |
| `alerte.lire` / `alerte.traiter` | ✅ | ✅ | ✅ (son unité) | 👁 | ✅ | — | — | — |
| `alerte.reporter` | ✅ | ✅ | ✅ | — | ✅ | — | — | — |
| `liste_travail.gerer` | ✅ | ✅ | ✅ (son unité) | — | ✅ | — | — | — |
| `suivi.transferer` | ✅ | ✅ | ✅ | — | ✅ | — | — | — |
| `intervention.creer` / `.modifier` | ✅ | ✅ | ✅ | — | — | — | — | — |
| `note.rediger` / `note.signer` | ✅ | ✅ | ✅ | — | — | — | — | — |
| `rapport.executer` / `rapport.exporter` | ✅ | ✅ | ✅ | ✅ | ✅ | — | ✅ | — |
| `rapport.modele.gerer` (préconfigurés) | — | — | — | — | ✅ | — | — | — |
| `referentiel.gerer` (terminologie, antibiotiques, DDD, organismes) | — | — | — | — | ✅ | — | — | — |
| `regle.gerer` (aide à la décision, seuils) | — | ✅ | — | — | ✅ | — | — | — |
| `modele_note.gerer` | — | — | — | — | ✅ | — | — | — |
| `intervention.depot.administrer` (stratégie de dépôt des notes au dossier, rejeu d'un dépôt en échec — VM-13c) | — | — | — | — | ✅ | ✅ | — | — |
| `intervention.depot.recuperer` (compte de service du système de dossier de l'établissement — VM-13c) | — | — | — | — | — | — | — | — |
| `utilisateur.gerer` / `role.gerer` | — | — | — | — | — | ✅ | — | — |
| `audit.lire` | — | — | — | — | — | ✅ | — | — |
| `organisme.gerer` / `module.activer` | — | — | — | — | — | — | — | ✅ |

Règles invariantes (code, non configurables) :
- un **superadmin** n'a aucune permission sur les données de santé d'un organisme (séparation des identités, DV-4.9) ;
- un compte d'administration ne porte pas de rôle clinique : une personne qui administre et soigne a deux comptes ;
- chaque démasquage du NAM et chaque consultation d'une ligne du temps sont journalisés (EF-34, EC-12).
