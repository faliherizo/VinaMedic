"""Barre latérale : groupes et liens de frontend/src/app/routes/routes.tsx (GROUPES), libellés du catalogue fr-CA (application.*).

Un rôle ne voit que les groupes de ses permissions (matrice des opérations par rôle) ; les maquettes montrent le groupe
courant déplié. Les profils ci-dessous sont ceux du gabarit d'amorçage d'un organisme, pas une liste figée dans le code.
"""

LIBELLES_GROUPES = {
    "ensemble": "Vue d'ensemble",
    "compte": "Mon compte",
    "patients": "Patients",
    "antibiogouvernance": "Antibiogouvernance",
    "interoperabilite": "Interopérabilité",
    "configuration": "Configuration VinaMedic",
    "administration": "Administration",
}

GROUPES = {
    "ensemble": [("tableauDeBord", "Tableau de bord"), ("aide", "Aide")],
    "compte": [("secondFacteur", "Second facteur")],
    "patients": [("patients", "Recherche patient"), ("sejours", "Séjours"), ("readmissions", "Réadmissions")],
    "antibiogouvernance": [("alertes", "Alertes"), ("listesTravail", "Listes de travail"),
                           ("antibioprophylaxie", "Antibioprophylaxie chirurgicale"), ("interventions", "Interventions"),
                           ("consommation", "Consommation des antimicrobiens"), ("antibiogrammeCumule", "Antibiogramme cumulé"),
                           ("rapports", "Rapports")],
    "interoperabilite": [("integration", "Flux et exceptions"), ("laboratoire", "Laboratoire"),
                         ("migration", "Migration des données"), ("depotsNotes", "Dépôt des notes au dossier")],
    "configuration": [("catalogues", "Catalogues et correspondances"), ("typesIdentifiant", "Types d'identifiant"),
                      ("modelesNotes", "Modèles de note"), ("modelesRapport", "Rapports préconfigurés"),
                      ("antimicrobiens", "Antimicrobiens"), ("reglesDepistage", "Règles de dépistage"),
                      ("parametresPatients", "Paramètres des patients"), ("formulaires", "Formulaires d'événement"),
                      ("aidesTenant", "Aides de l'organisation")],
    "administration": [("acces", "Utilisateurs et rôles"), ("annuaire", "Annuaire et second facteur"),
                       ("installations", "Installations et unités"), ("journal", "Journal de configuration"),
                       ("journalAcces", "Journal des accès"),
                       ("tableauDeBordTenant", "Tableau de bord de l'organisation"),
                       ("notifications", "Notifications courriel"), ("retention", "Rétention des traces"),
                       ("archives", "Archives"), ("portabilite", "Export complet des données"),
                       ("preuves", "Preuves de vérification"), ("securite", "Événements de sécurité")],
}

ROLES = {
    "pharmacien": ["ensemble", "compte", "patients", "antibiogouvernance"],
    "superutilisateur": ["ensemble", "compte", "patients", "antibiogouvernance", "configuration"],
    "administrateur": ["ensemble", "compte", "interoperabilite", "configuration", "administration"],
}
