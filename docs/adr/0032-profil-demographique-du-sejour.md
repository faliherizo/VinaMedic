# ADR 0032 — Profil démographique du séjour figé à l'admission

- **Statut :** Accepté (24 novembre 2026)

## Contexte
Les rapports doivent trier les données selon les caractéristiques des patients, dont le **sexe** et l'**âge** (DV-2.3, filtres multiples). La liste des
séjours est une requête du module `parcours` ; le sexe et la naissance sont conservés par le module `patient`, dont les
tables ne peuvent pas être lues par un autre module (règle 5 de l'architecture). Les réponses du client sur les données démographiques
attendues sont partielles ou absentes.

## Options
1. **Profil à l'admission sur le séjour** : l'ADT A01 transmet PID-7 et PID-8 avec l'admission ; le séjour conserve le code de sexe
   reçu et l'âge en années révolues à l'admission, jamais la naissance.
2. **Port de lecture du module `patient`** : `parcours` demande les patients d'un sexe et d'une tranche d'âge, puis filtre ses séjours
   par la liste d'identifiants rendue.
3. **Attendre les réponses** : le tri par sexe et âge reste partiel.

## Décision
**Option 1.** L'âge à l'admission est la convention des indicateurs épidémiologiques et de consommation (il ne change pas pendant le séjour ni au fil des
rapports) ; conserver l'âge plutôt que la naissance applique le principe de nécessité (CT-10.15.03 a) ; le code de sexe reçu suit la
convention des autres attributs du séjour (spécialité, médecin : codes du système source). L'option 2 ne tient pas à
l'échelle régionale (liste d'identifiants non bornée) ; l'option 3 laisse une exigence obligatoire non satisfaite.

## Conséquences
- Colonnes `sexe_systeme`, `sexe_code`, `age_admission` sur `parcours.sejour` (changeset `parcours:006-profil-admission`) ; les
  séjours antérieurs ont un profil inconnu et ne répondent à aucun filtre de sexe ou d'âge.
- Une correction du sexe ou de la naissance reçue après l'admission (A08) ne modifie pas le profil : c'est une photographie de
  l'admission. À revoir si le client exige l'âge courant.
- Si le client demande un filtre par **valeur du catalogue des sexes**, la traduction se fera à la lecture par les
  correspondances du tenant, comme les spécialités, sans changer le stockage.
