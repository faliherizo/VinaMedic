"""Écrans de configuration, d'interopérabilité et d'administration (fiches 16 à 29 de docs/maquettes/ecrans).

Libellés : catalogue frontend/src/commun/i18n/ressources/fr-CA.json. Données fictives. La fiche 28 (journal des accès)
décrit un écran cible encore absent de l'application (VM-21).
"""
from dsl import (alerte, boutons, case, cases, champ, champs, definitions, ecran, indicateurs, liens, modale, pagination,
                 section, statut, tableau, texte)

CONF = ["Accueil", "Configuration VinaMedic"]
ADMIN = ["Accueil", "Administration"]
INTEROP = ["Accueil", "Interopérabilité"]


def modeles_rapport():
    return ecran(
        "16-rapports-preconfigures", "Rapports préconfigurés", ("configuration", "modelesRapport"),
        CONF + ["Rapports préconfigurés"], "Rapports préconfigurés",
        "Rapports enregistrés par le superutilisateur : code, libellés bilingues, type, période glissante ou fixe, "
        "critères ; exécutés ensuite depuis l'écran Rapports.",
        [
            boutons(("Nouveau rapport préconfiguré", "p")),
            statut("2 rapports préconfigurés."),
            tableau("Rapports préconfigurés de l'organisme", [("Code", 4), ("Libellé", 5), ("Type", 4), ("Période", 3),
                                                              ("Actions", 3)], [
                ["CONSO-MENS-UNITE", "Consommation mensuelle par unité", "Consommation des antimicrobiens",
                 "Les 30 derniers jours", ("btn", "Modifier le rapport", "s")],
                ["INTERV-TRIM", "Interventions du trimestre", "Interventions et leur suivi", "Les 90 derniers jours",
                 ("btn", "Modifier le rapport", "s")],
            ]),
        ],
        intro="Enregistrez les rapports que votre équipe reproduit souvent : critères et période glissante (les N derniers "
              "jours au moment de l'exécution) ou fixe.",
        role="superutilisateur")


def antimicrobiens():
    return ecran(
        "17-antimicrobiens", "Antimicrobiens", ("configuration", "antimicrobiens"), CONF + ["Antimicrobiens"],
        "Antimicrobiens",
        "Référentiel des antimicrobiens : abréviation locale, code ATC, DDD datées par voie, sélection sous surveillance, "
        "historique en ajout seul, reprise motivée d'une saisie.",
        [
            boutons(("Nouvel antimicrobien", "p"), ("Modifier les paramètres", "s")),
            tableau("Antimicrobiens de l'organisation", [("Antimicrobien", 4), ("Code ATC", 3), ("DDD en vigueur", 3),
                                                         ("Surveillance", 3), ("Actions", 4)], [
                [("multi", [("g", "Pipéracilline-tazobactam"), ("s", "Abréviation : PIP-TAZO")]), "J01CR05 (classe J01C)",
                 "IV : 14 g", ("b", "attention", "Sous surveillance"),
                 ("btns", [("Modifier", "s"), ("DDD", "s"), ("Retirer de la surveillance", "s"),
                           ("Reprendre une saisie", "s")])],
                [("multi", [("g", "Ceftriaxone"), ("s", "Abréviation : CTRX")]), "J01DD04 (classe J01D)", "IV : 2 g",
                 ("b", "neutre", "Non surveillé"),
                 ("btns", [("Modifier", "s"), ("DDD", "s"), ("Placer sous surveillance", "s")])],
            ], annot=1),
        ],
        intro="Référentiel des antimicrobiens de votre organisation : abréviations locales, classe ATC, DDD de référence "
              "datées par voie et sélection des molécules sous surveillance. Une valeur révisée s'ajoute à l'historique "
              "sans réécrire le passé.",
        role="superutilisateur")


def regles_depistage():
    return ecran(
        "18-regles-depistage", "Règles de dépistage", ("configuration", "reglesDepistage"), CONF + ["Règles de dépistage"],
        "Règles de dépistage",
        "Règles versionnées : stratégie, paramètres, priorité, date d'effet ; brouillon approuvé par une autre personne ; "
        "versions et motifs de refus consultables.",
        [
            boutons(("Nouvelle règle", "p")),
            tableau("Versions de la règle DUREE-ATB", [("Version", 1.5), ("Stratégie", 4), ("Paramètres", 4),
                                                       ("Priorité", 2), ("Effet du", 2), ("Statut", 2), ("Actions", 3)], [
                ["2", "Durée de traitement dépassée", "Durée maximale (jours) : 10 ; classes ATC : J01", "1 — Haute",
                 "2026-12-01", ("b", "neutre", "Brouillon"),
                 ("btns", [("Approuver la version 2", "p"), ("Refuser la version 2", "d")])],
                ["1", "Durée de traitement dépassée", "Durée maximale (jours) : 14 ; classes ATC : J01", "2 — Moyenne",
                 "2026-06-01", ("b", "succes", "En vigueur"), ("btn", "Nouvelle version", "s")],
            ]),
        ],
        intro="Chaque règle applique une stratégie avec ses paramètres. Une version rédigée en brouillon s'applique dès sa "
              "date d'effet, une fois approuvée par une autre personne que son auteur.",
        role="superutilisateur",
        modale_ouverte=modale(
            "Nouvelle version de la règle DUREE-ATB",
            "Modale de rédaction : stratégie, paramètres choisis dans les référentiels (proposé), priorité, date d'effet, "
            "suggestion bilingue, délai de réarmement.",
            [texte("Le brouillon n'alerte qu'une fois approuvé par une autre personne, à sa date d'effet."),
             champs(champ("Stratégie", "Durée de traitement dépassée", "liste", w="plein"),
                    champ("Durée maximale (jours) (obligatoire)", "10", w=280),
                    champ("Priorité", "1 — Haute", "liste", w=260)),
             cases("Classes ATC visées", [("J01 — Antibactériens à usage systémique", True),
                                          ("J02 — Antimycosiques", False)]),
             champs(champ("Date d'effet", "2026-12-01", "date"), champ("Délai de réarmement après clôture (jours)", "7",
                                                                       w=400),
                    champ("Suggestion (français)", "Réévaluer la durée du traitement avec le prescripteur.", "zone",
                          w="plein", lignes=2)),
             ],
            [("Annuler", "s"), ("Enregistrer le brouillon", "p")], largeur=720))


def catalogues():
    return ecran(
        "19-catalogues", "Catalogues et correspondances", ("configuration", "catalogues"),
        CONF + ["Catalogues et correspondances"], "Catalogues et correspondances",
        "Catalogues de l'organisation (terminologie, organismes, spécimens, types d'intervention, priorités…) : libellés "
        "bilingues renommables, valeurs datées, correspondances des codes reçus des systèmes sources.",
        [
            boutons(("Nouveau catalogue", "p")),
            tableau("Catalogues", [("Catalogue", 6), ("Actions", 6)], [
                [("multi", [("g", "Organismes"), ("s", "organisme")]),
                 ("btns", [("Valeurs", "s"), ("Correspondances", "s"), ("Modifier", "s")])],
                [("multi", [("g", "Types d'intervention"), ("s", "type-intervention")]),
                 ("btns", [("Valeurs", "s"), ("Correspondances", "s"), ("Modifier", "s")])],
                [("multi", [("g", "Priorités des alertes"), ("s", "priorite-alerte")]),
                 ("btns", [("Valeurs", "s"), ("Correspondances", "s"), ("Modifier", "s")])],
            ], annot=1),
        ],
        role="superutilisateur")


def modeles_notes():
    return ecran(
        "20-modeles-notes", "Modèles de note", ("configuration", "modelesNotes"), CONF + ["Modèles de note"],
        "Modèles de note",
        "Modèles de notes évolutives (texte préétabli, variables, type de document), type d'identifiant imprimé comme NAM, "
        "stratégie de signature des notes (plateforme, certificat de l'établissement, VinaSign).",
        [
            boutons(("Nouveau modèle", "p")),
            tableau("Modèles de note de l'organisme", [("Code", 3), ("Libellé", 4), ("Type de document", 4), ("État", 2),
                                                       ("Actions", 3)], [
                ["NOTE-ATB", "Note d'antibiogouvernance", "Note évolutive (NE-ATB)", ("b", "succes", "Actif"),
                 ("btn", "Modifier le modèle", "s")],
            ]),
            section("Numéro d'assurance maladie imprimé",
                    champs(champ("Type d'identifiant imprimé comme NAM", "NAM", "liste", w=320),
                           boutons=[("Enregistrer le paramètre", "s")])),
            section("Signature des notes",
                    cases("Qui scelle les notes signées", [("La plateforme VinaMedic", True),
                                                           ("Le certificat de l'établissement", False),
                                                           ("Le cachet VinaSign de votre organisation", False)]),
                    boutons(("Enregistrer la stratégie de signature", "p"))),
        ],
        intro="Les modèles portent le texte préétabli et les suggestions d'antibiogouvernance de votre organisme ; les "
              "variables se remplissent avec l'intervention.",
        role="superutilisateur")


def depots_notes():
    return ecran(
        "21-depots-notes", "Dépôt des notes au dossier", ("interoperabilite", "depotsNotes"),
        INTEROP + ["Dépôt des notes au dossier"], "Dépôt des notes au dossier de l'usager",
        "Stratégie de dépôt des notes signées (aucun, HL7 MDM, récupération par l'API), moteur d'interface, liste des "
        "dépôts filtrée par statut, rejeu d'un dépôt en échec.",
        [
            section("Stratégie de l'organisme",
                    cases("Stratégie de dépôt", [("Aucun dépôt automatique", False),
                                                 ("Envoi HL7 MDM au moteur d'interface", True),
                                                 ("Récupération par le système du dossier", False)]),
                    champs(champ("Hôte", "moteur.demo.local", w=300), champ("Port", "6661", w=120),
                           case("Chiffrer la connexion (TLS)", True)),
                    boutons(("Enregistrer la stratégie", "p"))),
            champs(champ("Statut", "Tous", "liste")),
            tableau("Dépôts des notes, du plus ancien au plus récent",
                    [("Version", 2), ("Nature", 2), ("Statut", 2), ("Tentatives", 1.5), ("Dernier motif", 3),
                     ("Créé le", 2), ("Actions", 3)], [
                        ["Version 2", "Original", ("b", "succes", "Déposé"), "1", "—", "2026-11-25 10:45", ""],
                        ["Version 1", "Original", ("b", "erreur", "En échec"), "5", "Connexion impossible",
                         "2026-11-24 09:10", ("btn", "Rejouer le dépôt", "s")],
                    ]),
        ],
        intro="Choisissez comment les notes évolutives signées rejoignent le dossier de l'usager, puis suivez chaque dépôt.",
        role="administrateur")


def integration():
    return ecran(
        "22-integration", "Intégration des systèmes sources", ("interoperabilite", "integration"),
        INTEROP + ["Flux et exceptions"], "Intégration des systèmes sources",
        "Indicateurs des flux, connecteurs par système source (GespharX, Softmic, eClinibase, Med-Urge, Stat-Urgence), "
        "écouteurs MLLP, messages en exception rejouables.",
        [
            indicateurs(("Messages en exception", "3", "À traiter"), ("Flux surveillés", "5", "Connecteurs actifs")),
            boutons(("Nouveau connecteur", "p")),
            tableau("Connecteurs", [("Connecteur", 3), ("Système source", 3), ("Types d'identifiant", 3), ("État", 2),
                                    ("Actions", 2)], [
                ["PHARM-HBC", "GespharX", "Dossier (MR), NAM (JHN)", ("b", "succes", "Actif"), ("btn", "Désactiver", "s")],
                ["LABO-CN", "Softmic", "Dossier (MR)", ("b", "succes", "Actif"), ("btn", "Désactiver", "s")],
                ["ADT-CN", "eClinibase", "Dossier (MR), NAM (JHN)", ("b", "succes", "Actif"), ("btn", "Désactiver", "s")],
                ["URG-HBC", "Med-Urge", "Dossier (MR)", ("b", "attention", "Jeu de messages à prouver"),
                 ("btn", "Désactiver", "s")],
                ["URG-SITES", "Stat-Urgence", "Dossier (MR)", ("b", "attention", "Jeu de messages à prouver"),
                 ("btn", "Désactiver", "s")],
            ], annot=1),
            tableau("Messages en exception", [("Reçu le", 2), ("Connecteur", 2), ("Message", 2), ("Motif", 4),
                                              ("Actions", 3)], [
                ["2026-11-25 07:02", "PHARM-HBC", "RAS^O17", "Code sans correspondance : molécule TAZ-X",
                 ("btn", "Rejouer", "s")],
                ["2026-11-24 22:15", "ADT-CN", "ADT^A02", "Usager non rapproché", ("s", "À faire renvoyer par la source")],
            ]),
        ],
        role="administrateur")


def laboratoire():
    return ecran(
        "23-laboratoire", "Paramètres du laboratoire", ("interoperabilite", "laboratoire"), INTEROP + ["Laboratoire"],
        "Paramètres du laboratoire",
        "Catalogues désignés pour traduire les résultats reçus (spécimens, organismes), codes d'observation d'organisme, "
        "analyses suivies par la ligne du temps.",
        [
            section("Traduction des résultats reçus",
                    texte("Les codes reçus des laboratoires sont traduits par les correspondances du système source de "
                          "chaque connecteur, dans les catalogues désignés ici. Un code sans correspondance place le "
                          "message en exception.", "s"),
                    definitions([("Catalogue des types de spécimen", "Types de spécimen (specimen)"),
                                 ("Catalogue des organismes", "Organismes (organisme)"),
                                 ("Codes d'observation d'organisme (OBX-3)", "11475-1, 600-7")]),
                    boutons(("Modifier les paramètres", "s"))),
        ],
        role="administrateur")


def installations():
    return ecran(
        "24-installations", "Installations et unités", ("administration", "installations"),
        ADMIN + ["Installations et unités"], "Installations et unités",
        "Installations de l'organisation et leurs unités, période d'activité, fermeture datée ; niveaux des corrélations, "
        "listes de travail et consommation.",
        [
            boutons(("Nouvelle installation", "p"), ("Paramètres", "s")),
            tableau("Installations", [("Installation", 4), ("Type", 2), ("Période d'activité", 3), ("État", 2),
                                      ("Actions", 3)], [
                [("multi", [("g", "HBC"), "Hôpital de Baie-Comeau"]), "Centre hospitalier", "Depuis le 2026-01-01",
                 ("b", "succes", "Active"), ("btns", [("Unités", "s"), ("Fermer", "d")])],
                [("multi", [("g", "HSI"), "Hôpital de Sept-Îles"]), "Centre hospitalier", "Depuis le 2026-01-01",
                 ("b", "succes", "Active"), ("btns", [("Unités", "s"), ("Fermer", "d")])],
            ]),
        ],
        role="administrateur")


def acces():
    return ecran(
        "25-acces", "Accès et rôles", ("administration", "acces"), ADMIN + ["Utilisateurs et rôles"], "Accès et rôles",
        "Rôles de l'organisation composés de permissions, utilisateurs, attributions par portée, identités de connexion, "
        "fin de session, réinitialisation du second facteur.",
        [
            section("Rôles",
                    boutons(("Nouveau rôle", "p")),
                    tableau("", [("Code", 3), ("Nom", 4), ("Permissions accordées", 6)], [
                        ["pharmacien-atb", "Pharmacien en antibiogouvernance",
                         "decision.alertes.lire, decision.alertes.traiter, intervention.creer, …"],
                        ["pharmacien-unite", "Pharmacien d'unité", "suivi.listes-travail.gerer, decision.alertes.lire, …"],
                    ])),
            section("Utilisateurs",
                    boutons(("Nouvel utilisateur", "p")),
                    tableau("", [("Utilisateur", 4), ("État", 2), ("Actions", 6)], [
                        [("multi", [("g", "Pharmacienne démo"), ("s", "pharm.demo01")]), ("b", "succes", "Actif"),
                         ("btns", [("Accès", "s"), ("Identités", "s"), ("Réinitialiser le second facteur", "s"),
                                   ("Désactiver", "d")])],
                    ])),
            section("Fin de session",
                    champs(champ("Délai d'inactivité (minutes)", "15", w=260),
                           champ("Durée absolue de session (minutes, facultative)", "600", w=340),
                           boutons=[("Enregistrer la fin de session", "s")])),
        ],
        role="administrateur")


def annuaire():
    return ecran(
        "26-annuaire", "Annuaire et second facteur", ("administration", "annuaire"), ADMIN + ["Annuaire et second facteur"],
        "Annuaire et second facteur",
        "Annuaire Active Directory en LDAPS seulement, correspondances groupe → rôle relues à chaque connexion (révocation "
        "par retrait du groupe), plages du réseau interne hors desquelles le second facteur est exigé.",
        [
            section("Annuaire de l'établissement (LDAPS)",
                    definitions([("État", ("b", "succes", "Actif")), ("Adresse de l'annuaire", "ldaps://annuaire.demo.local"),
                                 ("Secret du compte de service", "Configuré (déposé au coffre par l'exploitation)")]),
                    boutons(("Modifier les paramètres de l'annuaire", "s"))),
            section("Groupes de l'annuaire et rôles",
                    boutons(("Ajouter une correspondance", "p")),
                    tableau("", [("Groupe (DN)", 6), ("Rôle", 3), ("Actions", 3)], [
                        ["CN=VM-Pharmaciens,OU=Groupes,DC=demo", "pharmacien-atb", ("btn", "Retirer", "d")],
                    ])),
            section("Plages du réseau interne",
                    boutons(("Ajouter une plage", "p")),
                    tableau("", [("Plage (CIDR)", 4), ("Libellé", 5), ("Actions", 3)], [
                        ["10.20.0.0/16", "Réseau de l'établissement (démo)", ("btn", "Retirer", "d")],
                    ])),
        ],
        intro="Annuaire Active Directory (LDAPS) de l'établissement, rôles donnés par ses groupes et plages du réseau "
              "interne.",
        role="administrateur")


def journal():
    return ecran(
        "27-journal-configuration", "Journal de configuration", ("administration", "journal"),
        ADMIN + ["Journal de configuration"], "Journal de configuration",
        "Modifications de la configuration chaînées par empreinte SHA-256 : filtres, versions et écarts, vérification "
        "d'intégrité, export CSV ou JSON.",
        [
            section("Intégrité du journal",
                    boutons(("Vérifier l'intégrité", "s")),
                    alerte("succes", "Chaîne intègre : 1 284 entrées vérifiées.")),
            champs(champ("Famille", "pharmacie", aide="Par exemple « referentiel » ou « pharmacie »."),
                   champ("Acteur", ""), champ("Premier jour", "2026-11-01", "date"), champ("Dernier jour", "2026-11-30", "date"),
                   boutons=[("Filtrer", "p")], annot=1),
            tableau("Modifications de la configuration, de la plus récente à la plus ancienne",
                    [("Rang", 1), ("Moment", 3), ("Modification", 3), ("Objet et version", 4), ("Actions", 3)], [
                        ["1284", "2026-11-25 09:12", "pharmacie.surveillance", "PIP-TAZO — version 3",
                         ("btn", "Versions", "s")],
                        ["1283", "2026-11-24 15:40", "decision.regle", "DUREE-ATB — version 2", ("btn", "Versions", "s")],
                    ]),
            champs(champ("Format", "CSV (.csv)", "liste"), boutons=[("Exporter", "s")]),
        ],
        intro="Chaque modification de la configuration de votre organisation est consignée de façon inaltérable : qui, "
              "quand, quoi et la version de l'objet. Toute version antérieure reste consultable.",
        role="administrateur")


def journal_acces():
    return ecran(
        "28-journal-acces", "Journal des accès (cible VM-21)", ("administration", "journalAcces"),
        ADMIN + ["Journal des accès"], "Journal des accès",
        "Écran cible, absent de l'application : connexions réussies et refusées, déconnexions, consultations de dossiers, "
        "démasquages, exports, actions administratives, chaînés par empreinte ; filtres combinés, vérification "
        "d'intégrité, export ; lecture réservée à l'administrateur de l'organisme.",
        [
            alerte("info", "Écran cible (VM-21)", "Aucun écran livré ne présente encore les accès et les tentatives ; "
                                                 "le journal de configuration et les preuves de vérification en couvrent "
                                                 "une partie.", annot=1),
            section("Intégrité du journal",
                    boutons(("Vérifier l'intégrité", "s")),
                    alerte("succes", "Chaîne intègre : 52 118 entrées vérifiées.")),
            champs(champ("Nature", "Toutes", "liste"), champ("Résultat", "Refusées", "liste"), champ("Acteur", ""),
                   champ("Premier jour", "2026-11-24", "date"), champ("Dernier jour", "2026-11-25", "date"),
                   boutons=[("Filtrer", "p")], annot=2),
            tableau("Accès, du plus récent au plus ancien",
                    [("Rang", 1.5), ("Moment", 3), ("Nature", 3), ("Acteur", 3), ("Résultat", 2), ("Origine", 3),
                     ("Objet", 3)], [
                        ["52118", "2026-11-25 10:44", "Connexion", "pharm.demo01", ("b", "succes", "Réussie"),
                         "Réseau interne", "—"],
                        ["52117", "2026-11-25 10:41", "Connexion", "pharm.demo01", ("b", "erreur", "Refusée"),
                         "Hors réseau", "Second facteur invalide"],
                        ["52110", "2026-11-25 10:30", "Consultation d'une ligne du temps", "pharm.demo01",
                         ("b", "succes", "Réussie"), "Réseau interne", "Usager 5e080000"],
                    ], annot=3),
            pagination("Page 1 sur 120"),
            boutons(("Exporter en CSV", "s")),
        ],
        role="administrateur")


def aide():
    return ecran(
        "29-aide", "Aide", ("ensemble", "aide"), ["Accueil", "Vue d'ensemble", "Aide"], "Aide",
        "Aide des écrans permis à l'utilisateur, recherche d'un écran, commandes clavier ; chaque écran ouvre aussi son "
        "aide en modale par le bouton « Aide » du bandeau, complétée des consignes de l'organisation.",
        [
            champs(champ("Chercher un écran", "alertes", w=320), boutons=[("Chercher", "p")]),
            section("Aides des écrans", liens("Lire l'aide — Alertes", "Lire l'aide — Listes de travail",
                                              "Lire l'aide — Interventions")),
            section("Commandes clavier",
                    texte("Tab : passer à l'élément suivant"), texte("Maj+Tab : revenir à l'élément précédent"),
                    texte("Entrée : activer un bouton ou un lien"), texte("Échap : fermer une fenêtre de dialogue"),
                    texte("Flèches : parcourir une liste ou un menu déroulant")),
            texte("Le guide d'utilisation détaille chaque écran ; demandez-le à votre administration.", "s"),
        ],
        intro="Aide des écrans qui vous sont permis, et commandes clavier de l'application.")


ECRANS = [modeles_rapport(), antimicrobiens(), regles_depistage(), catalogues(), modeles_notes(), depots_notes(),
          integration(), laboratoire(), installations(), acces(), annuaire(), journal(), journal_acces(), aide()]
