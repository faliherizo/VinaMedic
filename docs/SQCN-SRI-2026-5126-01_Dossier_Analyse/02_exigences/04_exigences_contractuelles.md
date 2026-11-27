# Exigences contractuelles — ce que le Contrat impose à la solution et à l'exploitation

| ID | Obligation | Source | Effet sur la solution |
|---|---|---|---|
| **EC-01** | Licence d'utilisation non exclusive et incessible ; services accessoires (implantation) inclus | CT 1.00, RG 0.01.23 | Licence par organisme ; aucune fonction facturée à part sans le Bordereau |
| **EC-02** | Prix ferme 3 ans ; transition de 3 mois au prix en vigueur à l'expiration | CT 2.03, 15.01, RG 2.02 | Export complet des données de l'organisme à tout moment (réversibilité) |
| **EC-03** | Mises à jour et rehaussements | CT 10.08 | Versions publiées avec notes en français ; mise à jour sans arrêt |
| **EC-04** | Soutien technique, niveaux de priorité et délais du Devis | CT 10.09, 10.10, DV-3.4 à 3.7 | Outil de billets mesurant réponse, résolution, escalade |
| **EC-05** | Formation des utilisateurs | CT 10.11, DV-3.1, 6.8 | Guides et aide en ligne générés du produit, éditables |
| **EC-06** | Garantie : défectuosité corrigée sans frais, délai raisonnable | CT 10.12 | Correctifs livrés par le pipeline ordinaire |
| **EC-07** | Logiciel exempt de ver et de virus ; antivirus sur les pièces | CT 10.14.01 | Analyse antivirale (ClamAV) des fichiers téléversés et des PDF produits |
| **EC-08** | Mesures de sécurité à chaque étape du cycle de vie de l'information (collecte → destruction) | CT 10.14.02 b) | Rétention configurable, purge et attestation de destruction |
| **EC-09** | Responsable de la sécurité nommé dans les 10 jours | CT 10.14.02 d) | — (organisation) |
| **EC-10** | Vérification par l'organisme, correction des défauts | CT 10.14.02 e), DV-6.10 | Dossier de sécurité tenu à jour ; journaux exportables |
| **EC-11** | Renseignements personnels et de santé : finalité, minimisation, forme non identifiante si possible | CT 10.14.03 a) | Rapports agrégés sans identifiants ; démasquage du NAM sous permission tracée |
| **EC-12** | Lois A-2.1 et R-22.1 (renseignements de santé), Loi 25 | CT 10.14.03 b), DV-6.1 | EFVP ; registre des communications ; journal de consultation des dossiers |
| **EC-13** | Engagement de confidentialité de chaque personne affectée | CT 10.14.03 d) ii) | Accès d'exploitation nominatif, jamais partagé |
| **EC-14** | Langue française | CT 10.02, RG 1.06.01 | Produit, documentation et soutien en français |
| **EC-15** | Sous-contrat autorisé | CT 10.03 | Hébergeur et sous-traitants déclarés |
| **EC-16** | Correctifs critiques ≤ 30 jours ; SSDLC ; documentation de journalisation | DV-6.4, 6.5, 6.6 | DevSecOps — [07](../03_architecture/07_cicd_devsecops.md) |
