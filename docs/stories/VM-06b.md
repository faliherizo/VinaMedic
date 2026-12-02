# VM-06b — Annuaire et second facteur : durcissement avant production

Exigences : **EF-30** (DV-4.3, DV-4.5), **EF-33** (DV-4.17). Modules : `identite`, `commun` (garde-fou de démarrage), `infra`.
Décision : [ADR 0058](../adr/0058-durcissement-annuaire-avant-production.md).

## 1. Critères d'acceptation

| CA | Critère | Preuve |
|---|---|---|
| CA-1 | Les ressaisies du mot de passe (enrôlement, signature) sont limitées par personne (429 `identite.reauthentification.debit-depasse`, avant tout calcul) ; chaque refus est un échec du compte (local ou d'annuaire), compté sous son verrou ; au-delà des échecs tolérés, même le bon mot de passe est refusé pendant le délai | `ReauthentificationTest` |
| CA-2 | Hors des profils `local` et `test`, sans `VINAMEDIC_MANDATAIRES_INTERNES`, le démarrage échoue avant toute migration | `ConfigurationGardeDemarrageTest`, `GardeDemarrageIntegrationTest`, `terraform test` |
| CA-3 | Sur un vrai Tomcat : l'adresse annoncée par un mandataire déclaré est crue (session directe), celle d'un poste non déclaré est ignorée (second facteur exigé) | `MandatairesDeConfianceTomcatTest`, `MandataireNonDeclareTomcatTest` |
| CA-4 | Hors `local` et `test`, un réseau d'annuaire qui recouvre la boucle locale, les métadonnées de l'hébergeur ou le réseau de la plateforme (`VINAMEDIC_RESEAU_PLATEFORME`, exigé dès qu'un réseau d'annuaire est déclaré) empêche le démarrage | `ConfigurationGardeReseauxAnnuaireTest`, `AnnuaireValeursTest`, `terraform test` |
| CA-5 | L'écart de temps entre compte inconnu et compte inscrit est nommé, avec ses bornes | ADR 0058 |

## 2. OWASP
| Risque | Parade |
|---|---|
| API4:2023 consommation de ressources | quota par personne sur la ressaisie ; Argon2id et liaisons bornés (VM-02b, VM-06) |
| A07 identification et authentification | échec de ressaisie = échec du compte (délai progressif) ; second facteur hors réseau non contournable par un en-tête |
| A05 mauvaise configuration | démarrage refusé sans mandataires ni réseau de la plateforme |
| A10 SSRF | réseaux d'annuaire hors boucle locale, métadonnées et VPC |
