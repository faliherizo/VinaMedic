# Sécurité, confidentialité et journalisation (section 4 du Devis, Loi 25)

## 1. Mesures par critère

| Critère | Mesure | Où |
|---|---|---|
| DV-4.3, 4.5 | Authentification locale ou **LDAPS / Active Directory** ; LDAP en clair refusé | `identite` |
| DV-4.4 | RBAC : permissions du code, rôles de l'organisme, attribution par portée (organisme, installation, unité) ; rôles associés à des **groupes AD** : retirer le groupe révoque l'accès | `identite` |
| DV-4.6, 4.7 | Politique de mot de passe (≥ 8, quatre classes, liste noire) ; réinitialisation en libre-service par lien à usage unique (15 min) | `identite` |
| DV-4.8, 4.9 | Journal d'audit **en ajout seul**, chaîne d'empreintes SHA-256 par organisme, vérification et export de preuve ; journal des comptes à privilèges et des changements de droits ; lecture réservée à `audit.lire` | `audit` |
| DV-4.9 | Séparation des identités : le superadmin et les administrateurs n'ont **aucune** permission clinique ; un compte, un rôle de nature | code (invariant) |
| DV-4.16, 6.3 | HTTPS, TLS 1.2/1.3, HSTS ; balayage TLS en CI | infrastructure |
| DV-4.17 | MFA (TOTP) obligatoire hors du réseau de l'établissement ; fédération OIDC possible | `identite` |
| DV-4.21 | Hébergement et traitement au Canada (Montréal), copies au Québec | infrastructure |
| DV-4.22, 4.23 | Chiffrement en transit partout (y compris JDBC `verify-full`) et au repos (volumes, sauvegardes, objets) ; identifiants de l'usager chiffrés en colonne (AES-GCM), recherche par HMAC | `patient`, infrastructure |
| DV-2.14 | Signature : identité ré-authentifiée, contenu, instant, version scellés par empreinte ; toute altération détectée | `intervention` |
| CT 10.14.01 | Antivirus sur les fichiers entrants et produits | `commun` |

## 2. Isolation des organismes

Chaque requête porte l'organisme du **jeton** (jamais d'un en-tête libre) ; PostgreSQL applique la **Row-Level Security** avec
un rôle applicatif soumis à la RLS (`vinamedic_application`) distinct du rôle propriétaire des migrations. Un essai
d'architecture et la suite d'intrusion vérifient qu'aucune lecture ne traverse un organisme.

## 3. Renseignements de santé (CT 10.14.03, Loi 25, loi R-22.1)

| Principe | Mise en œuvre |
|---|---|
| Minimisation | Seules les données utiles à l'antibiogouvernance sont reçues ; segments HL7 non utiles ignorés |
| Forme non identifiante | Rapports et exports agrégés sans identifiants ; listes nominatives sous permission, motif consigné |
| Démasquage | Le NAM s'affiche masqué ; le démasquage exige `usager.identifiant.demasquer` et est journalisé |
| Journal de consultation | Chaque ouverture de ligne du temps est journalisée (qui, quand, quel usager) |
| Conservation | Règles de conservation par catalogue ; purge avec attestation de destruction |
| EFVP | Réalisée avec l'établissement avant la production ; registre des communications |

## 4. Événements journalisés (DV-6.6)

| Famille | Événements | Conservation |
|---|---|---|
| Accès | Connexion, échec, MFA, déconnexion, verrouillage, réinitialisation | 2 ans |
| Consultation sensible | Ligne du temps, démasquage, export nominatif | 7 ans |
| Données | Intervention, note, signature, report d'alerte | Durée du dossier |
| Administration | Utilisateurs, rôles, attributions, groupes, paramètres, référentiels, règles | 7 ans |
| Intégration | Message reçu, rejeté, rejoué | 1 an |

Les journaux sont exportables (CSV, JSON) vers le SIEM de l'établissement.
