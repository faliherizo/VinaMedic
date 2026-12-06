# 01 — Connexion

| | |
|---|---|
| Exigences | EF-30, EF-32, EF-33 |
| Route | `/connexion` (et `/connexion/mot-de-passe-oublie`, `/connexion/reinitialisation`) |
| Page React | `frontend/src/identite/ui/page/PageConnexion.tsx (et PageMotDePasseOublie.tsx, PageReinitialisationMotDePasse.tsx)` |
| Permission (code) | aucune (page publique) |
| Rôle de la maquette | Pharmacien en antibiogouvernance |
| Maquettes | [portable, 1280 px](../svg/01-connexion-1280.svg) · [téléphone, 390 px](../svg/01-connexion-390.svg) |
| Écarts | aucun relevé |

![Connexion, portable](../svg/01-connexion-1280.svg)

## But

Ouvrir une session avec le compte de l'établissement (Active Directory par LDAPS) ou un compte local, avec le second facteur exigé hors du réseau de l'établissement ; réinitialiser un mot de passe local oublié.

## Exigences servies

| EF | Exigence | Critère d'acceptation du dossier | Ce que l'écran en sert |
|---|---|---|---|
| EF-30 | Authentification LDAPS / Active Directory, ou locale | Les deux modes coexistent par organisme ; LDAP en clair refusé | les deux modes de compte sont proposés sur le même écran, selon l'organisme |
| EF-32 | Politique de mot de passe (≥ 8, majuscule, minuscule, chiffre, spécial) ; réinitialisation en libre-service | Mot de passe faible refusé en le nommant ; lien de réinitialisation à usage unique, expirant | mot de passe faible refusé en le nommant à la réinitialisation ; lien à usage unique et expirant |
| EF-33 | MFA si exposé à Internet | TOTP ou fédération ; obligatoire hors du réseau de l'établissement | code TOTP ou de secours demandé hors des plages du réseau interne |

## Rôles et opérations

Matrice des opérations par rôle (colonnes : Pharm. ATB · Méd. infectio · Pharm. unité · Cons. PCI · Superutil. · Admin org. · Rapports · Superadmin) :

- Toute personne inscrite à l'organisme ; aucune permission requise avant la session.

## Zones de l'écran

Dans l'ordre de lecture (et de tabulation) :

1. Type de compte (boutons radio « Compte de l'établissement (Active Directory) » / « Compte local »).
2. Code de l'organisation, identifiant, mot de passe ; bouton principal « Se connecter avec le compte de l'établissement » ou « Se connecter avec le compte local ».
3. Lien « Mot de passe oublié ? » (compte local seulement).
4. Défi du second facteur : bandeau « Code de vérification requis », champ « Code de vérification », « Vérifier », « Recommencer ».

## États

| État | Présentation |
|---|---|
| Vide | Champs vides ; aucun message. |
| Chargement | « Chargement… » dans la région `role="status"`, zone marquée `aria-busy` ; la mise en page ne saute pas. |
| Erreur | « La connexion par le compte de l'organisation a échoué. » ; défi expiré : « Le délai de vérification est écoulé… » ; le message ne dit jamais si l'identifiant existe. |
| Refus | Une commande non permise est **absente** (jamais grisée) ; une route non permise mène au refus ; une donnée d'un autre organisme est introuvable (404). |
| Modale ouverte | Aucune modale. |

## Comportement responsive

390 px : une colonne pleine largeur, boutons pleine largeur. 768 à 1680 px : formulaire centré de 560 px, sans barre latérale. À toute largeur : aucun défilement horizontal de la page, aucune superposition hors de la modale.

## Accessibilité (WCAG 2.2 AA, SGQRI 008 3.0)

- Ordre de tabulation : type de compte → organisation → identifiant → mot de passe → bouton → lien « Mot de passe oublié ? ».
- `autocomplete` (`username`, `current-password`, `one-time-code`) ; l'erreur est reliée au champ par `aria-describedby`.
- Aucun délai qui efface la saisie.
- Cibles d'au moins 44 px, 8 px au moins entre deux commandes (12 px dans la maquette) ; focus visible ; contraste du texte ≥ 4,5:1 et des limites de composant ≥ 3:1 (README §2.2).
- Contrôle automatique : entrée de l'écran dans `e2e/donnees/ecrans.json`, axe-core à 0 dans chaque état, aux 4 largeurs.

## Annotations

Pastilles violettes numérotées de la maquette (non affichées par l'application) :

1. Les deux modes coexistent par organisme (EF-30) ; LDAP en clair refusé côté serveur.
2. Second facteur exigé hors des plages déclarées à l'écran « Annuaire et second facteur » (EF-33).
