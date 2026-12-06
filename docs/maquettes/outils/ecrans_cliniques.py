"""Écrans cliniques et d'analyse : connexion, tableau de bord, usagers, alertes, listes de travail, interventions, notes,
consommation, antibiogramme cumulé, rapports (fiches 01 à 15 de docs/maquettes/ecrans).

Libellés : catalogue frontend/src/commun/i18n/ressources/fr-CA.json. Données : fictives (usagers « Démo », identifiants
internes courts, médecins « Médecin démo »). Les éléments que l'écran livré n'a pas encore portent une annotation qui renvoie
à l'écart du README (§5).
"""
from dsl import (alerte, barres, boutons, case, cases, champ, champs, definitions, ecran, indicateurs, liens,
                 ligne_temps, modale, pagination, section, statut, tableau, texte)

ANTIBIO = ("antibiogouvernance",)


def connexion():
    return ecran(
        "01-connexion", "Connexion", ("ensemble", "tableauDeBord"), [], "Connexion",
        "Page publique de connexion : choix du type de compte (établissement par Active Directory, ou compte local), "
        "identifiant, mot de passe, lien « Mot de passe oublié ? ». Le second facteur est demandé hors du réseau.",
        [
            cases("Type de compte", [("Compte de l'établissement (Active Directory)", True), ("Compte local", False)],
                  aide=None),
            champs(champ("Code de l'organisation", "CISSS-CN", w="plein"), champ("Identifiant", "pharm.demo01", w="plein"),
                   champ("Mot de passe", "••••••••••", w="plein"), annot=1),
            boutons(("Se connecter avec le compte de l'établissement", "p")),
            liens("Mot de passe oublié ?"),
            alerte("info", "Code de vérification requis",
                   "Vous vous connectez depuis l'extérieur du réseau de l'établissement : saisissez le code de votre "
                   "application d'authentification.", annot=2),
            champs(champ("Code de vérification", "", w="plein",
                         aide="6 chiffres de votre application d'authentification, ou un code de secours."),
                   boutons=[("Vérifier", "p"), ("Recommencer", "s")]),
        ],
        public=True, telephone=True)


def tableau_de_bord():
    return ecran(
        "03-tableau-de-bord", "Tableau de bord", ("ensemble", "tableauDeBord"), ["Accueil", "Tableau de bord"],
        "Tableau de bord",
        "Indicateurs choisis par l'organisation, filtrés par les permissions : flux d'interface livrés, puis indicateurs "
        "d'antibiogouvernance proposés (nouvelles alertes du jour, interventions en attente, usagers suivis).",
        [
            indicateurs(("Messages en exception", "3", "À traiter"), ("Connecteurs actifs", "5", "Flux surveillés")),
            indicateurs(("Nouvelles alertes aujourd'hui", "7", "dont 2 de priorité 1"),
                        ("Interventions en attente de réponse", "4", "la plus ancienne : 2 jours"),
                        ("Usagers que vous suivez", "12", "3 en alerte"), annot=1),
            liens("Alertes", "Listes de travail", "Interventions"),
        ])


def recherche_usagers():
    return ecran(
        "04-recherche-usagers", "Recherche de patients", ("patients", "patients"), ["Accueil", "Patients", "Recherche patient"],
        "Recherche de patients",
        "Recherche par nom et date de naissance, ou par identifiant exact ; résultats paginés avec l'état de l'identité.",
        [
            champs(champ("Nom (début)", "Dém"), champ("Date de naissance", "1950-01-01", "date"),
                   boutons=[("Rechercher", "p")]),
            champs(champ("Type d'identifiant", "Numéro de dossier", "liste"), champ("Valeur exacte de l'identifiant", ""),
                   boutons=[("Rechercher par identifiant", "s")]),
            tableau("Résultats de la recherche", [("Nom", 3), ("Prénom", 3), ("Date de naissance", 3), ("Identité", 2)], [
                [("lien", "Démo"), "Alpha", "1950-01-01", ("b", "succes", "Confirmée")],
                [("lien", "Démo"), "Bravo", "1962-07-14", ("b", "neutre", "Provisoire")],
            ]),
            pagination("Page 1 sur 1"),
        ])


def fiche_usager():
    return ecran(
        "05-fiche-usager", "Fiche de l'usager — ligne du temps", ("patients", "patients"),
        ["Accueil", "Patients", "Recherche patient", "Fiche patient"], "Fiche patient",
        "Fiche d'un usager fictif : identité (NAM masqué), parcours, alertes ouvertes (proposé), antibiotiques administrés, "
        "ligne du temps sur un même axe (séjour, antibiotiques, cultures, analyses suivies), suivi, antibiogrammes, "
        "antibiotiques avant et pendant l'infection, antibioprophylaxie et interventions.",
        [
            section("Alpha Démo",
                    texte("Date de naissance : 1950-01-01"), texte("Sexe : Féminin"),
                    definitions([("NAM", ("multi", ["•••• •••• ••12", ("btn", "Afficher NAM", "s")])),
                                 ("Numéro de dossier", ("multi", ["•••••34", ("btn", "Afficher Numéro de dossier", "s")]))])),
            section("Parcours",
                    tableau("", [("Mouvement", 2), ("Unité", 3), ("Moment", 2), ("Médecin traitant", 3)], [
                        ["Admission", "Médecine 3e (HBC)", "2026-11-20 08:40", "Médecin démo 1 (M-1001)"],
                        ["Transfert", "Soins intensifs (HBC)", "2026-11-23 14:05", "Médecin démo 2 (M-1002)"],
                    ]),
                    texte("Présent : Soins intensifs (HBC) · Spécialité : Médecine interne · Raison d'admission : —",
                          annot=1)),
            section("Alertes ouvertes de l'usager",
                    tableau("", [("Priorité", 2), ("Règle", 3), ("Motif", 4), ("État", 2)], [
                        ["1 — Haute", "Désescalade possible au vu de l'antibiogramme",
                         "Méropénem en cours ; l'antibiogramme montre Ceftriaxone sensible.", ("b", "attention", "Nouvelle")],
                    ]), liens("Toutes les alertes de l'usager"), annot=2),
            section("Antibiotiques administrés",
                    tableau("Antibiotiques administrés, du plus récent au plus ancien",
                            [("Administré le", 3), ("Molécule", 3), ("Quantité", 2), ("Voie", 2), ("Fréquence", 2),
                             ("État", 2)], [
                        ["2026-11-25 08:00", "Méropénem", "1 g", "IV", "q8h", ("b", "succes", "En vigueur")],
                        ["2026-11-24 16:00", "Méropénem", "1 g", "IV", "q8h", ("b", "succes", "En vigueur")],
                        ["2026-11-22 09:00", "Ceftriaxone", "2 g", "IV", "Non transmise", ("b", "neutre", "Remplacée par une correction")],
                    ])),
            section("Ligne du temps",
                    boutons(("Période précédente", "s"), ("Période suivante", "s")),
                    statut("Du 2026-11-20 au 2026-11-26"),
                    ligne_temps("Ligne du temps du 2026-11-20 au 2026-11-26 : un jour par colonne",
                                "Ligne du temps jour par jour, du 2026-11-20 au 2026-11-26",
                                ["11-20", "11-21", "11-22", "11-23", "11-24", "11-25", "11-26"], [
                                    ("Séjour", ["A", "H", "H", "H", "H", "H", "H"]),
                                    ("Ceftriaxone", ["", "1 dose", "1 dose", "", "", "", ""]),
                                    ("Méropénem", ["", "", "", "3 doses", "3 doses", "3 doses", "2 doses"]),
                                    ("Culture — Sang", ["", "Pr", "", "P", "", "F", ""]),
                                    ("Créatinine", ["", "88", "", "142", "", "131", ""]),
                                    ("CRP", ["", "180", "", "120", "", "60", ""]),
                                ],
                                note="Lecture du graphique : chaque colonne est un jour. Séjour : A admission, H hospitalisé, "
                                     "S sortie. Culture : Pr prélèvement, P préliminaire, F final, C corrigé. "
                                     "Le tableau jour par jour équivalent suit le graphique.")),
            section("Suivi de l'usager", texte("Vous suivez cet usager depuis le 2026-11-21."),
                    boutons(("Ajouter à une liste de travail", "s"), ("Transférer le suivi", "s"))),
            section("Antibiogrammes",
                    tableau("Culture 26-SANG-0412 — Escherichia coli (final)",
                            [("Antibiotique", 4), ("Interprétation", 3), ("CMI", 2)], [
                                ["Ceftriaxone", ("b", "succes", "S — sensible"), "≤ 1"],
                                ["Pipéracilline-tazobactam", ("b", "attention", "I — intermédiaire"), "16"],
                                ["Ciprofloxacine", ("b", "erreur", "R — résistant"), "≥ 4"],
                            ])),
            section("Antibiotiques avant et pendant l'infection",
                    champs(champ("Date de l'épisode infectieux", "2026-11-21", "date"), champ("Jours avant l'épisode", "30"),
                           champ("Jours de traitement, à partir de l'épisode", "14", w=360),
                           boutons=[("Afficher les antibiotiques", "p")])),
            section("Antibioprophylaxie chirurgicale", statut("Aucun cas chirurgical."),
                    boutons(("Saisir une chirurgie", "s"))),
            section("Interventions", liens("Interventions de l'usager"),
                    boutons(("Nouvelle intervention pour cet usager", "s"))),
        ],
        telephone=True,
        modale_ouverte=modale(
            "Afficher l'identifiant NAM",
            "Modale de démasquage : motif obligatoire, consultation consignée au journal avant divulgation.",
            [alerte("attention", "Cette consultation est enregistrée au journal avec votre nom et votre motif."),
             champs(champ("Motif de la consultation", "Vérification avant transmission au prescripteur", "zone", w="plein",
                          lignes=2))],
            [("Annuler", "s"), ("Afficher la valeur", "p")]))


def sejours():
    return ecran(
        "06-sejours", "Séjours", ("patients", "sejours"), ["Accueil", "Patients", "Séjours"], "Séjours",
        "Séjours d'une installation admis pendant une période, filtrés par spécialité, médecin, motif, sexe, âge et durée, "
        "triés, exportables vers Excel.",
        [
            champs(champ("Installation", "HBC — Hôpital de Baie-Comeau", "liste", w=300),
                   champ("Admission à partir du", "2026-11-01", "date"), champ("Admission jusqu'au (inclus)", "2026-11-30", "date"),
                   champ("Code de spécialité", "MED-INT"), champ("Code du médecin traitant", ""),
                   champ("Raison d'admission", "", "liste", aide="Proposé (VM-19)."),
                   champ("Durée minimale (jours)", "3"), champ("Âge minimal à l'admission (ans)", ""),
                   champ("Trier par", "Durée (plus longue d'abord)", "liste", w=300),
                   boutons=[("Afficher les séjours", "p")], annot=1),
            statut("2 séjours trouvés."),
            tableau("Séjours de l'installation", [("Admission", 2), ("Durée", 2), ("Spécialité", 2), ("Médecin traitant", 3),
                                                  ("Âge", 1), ("Sexe", 1), ("Actions", 2)], [
                ["2026-11-20", "6 jours (en cours)", "Médecine interne", "Médecin démo 1 (M-1001)", "76 ans", "F",
                 ("lien", "Fiche du patient")],
                ["2026-11-12", "4 jours", "Chirurgie", "Médecin démo 3 (M-1003)", "58 ans", "M", ("lien", "Fiche du patient")],
            ]),
            boutons(("Exporter vers Excel", "s"), annot=2),
        ])


def readmissions():
    return ecran(
        "07-readmissions", "Réadmissions", ("patients", "readmissions"), ["Accueil", "Patients", "Réadmissions"],
        "Réadmissions",
        "Taux de réadmission dans un délai, sur les séjours sortis pendant une période, et détail des réadmissions.",
        [
            champs(champ("Sortie du", "2026-10-01", "date"), champ("Sortie au", "2026-10-31", "date"),
                   champ("Délai de réadmission (jours)", "30", aide="De 1 à 365 jours ; 30 jours par défaut.", w=260),
                   boutons=[("Calculer le taux", "p")]),
            indicateurs(("Taux de réadmission", "8,3 %", "12 réadmissions dans les 30 jours, sur 144 séjours sortis")),
            tableau("Détail des réadmissions", [("Séjour index", 2), ("Sortie", 2), ("Installation de réadmission", 3),
                                               ("Réadmission", 2), ("Écart", 1)], [
                ["visite 4", "2026-10-03", "HSI — Hôpital de Sept-Îles", "2026-10-19", "16 jours"],
                ["visite 2", "2026-10-11", "HBC — Hôpital de Baie-Comeau", "2026-10-14", "3 jours"],
            ]),
        ])


LISTE_USAGERS = [
    [("multi", [("lien", "5e080000"), ("s", "Ajouté à la liste")]),
     ("multi", ["Soins intensifs (HBC)", ("s", "depuis le 2026-11-23 · 6 jours")]),
     ("multi", ["Médecine interne", ("s", "Médecin démo 2")]), "—", "F, 76 ans",
     ("multi", ["1 alerte ouverte", "Priorité de rang 1 (HAUTE)", ("b", "attention", "dont 1 nouvelle aujourd'hui")]),
     "Revoir CRP jeudi", "Vous, depuis le 2026-11-21", ("btns", [("Annoter", "s"), ("Retirer", "d")])],
    [("lien", "5e080003"), ("multi", ["Médecine 3e (HBC)", ("s", "depuis le 2026-11-18 · 8 jours")]),
     ("multi", ["Médecine interne", ("s", "Médecin démo 1")]), "—", "M, 81 ans", "Aucune", "—", "Aucun responsable",
     ("btns", [("Annoter", "s"), ("Retirer", "d")])],
]


def listes_travail():
    colonnes = [("Usager", 3), ("Lieu et durée", 4), ("Service et médecin", 4), ("Motif", 2), ("Sexe, âge", 2),
                ("Alertes", 5), ("Annotation", 3), ("Suivi", 3), ("Actions", 3)]
    return ecran(
        "08-listes-travail", "Listes de travail", ANTIBIO + ("listesTravail",),
        ["Accueil", "Antibiogouvernance", "Listes de travail"], "Listes de travail",
        "Listes de l'utilisateur (unité, spécialité, personnelle), usagers de la liste choisie localisés depuis l'ADT, avec "
        "durée, service, médecin, motif, alertes ouvertes, annotation et responsable du suivi ; tri par en-têtes, filtres "
        "combinés proposés, export Excel.",
        [
            tableau("Listes de travail", [("Liste", 4), ("Portée", 5), ("Actions", 3)], [
                [("g", "Soins intensifs HBC"), "Portée : unité ou clinique Soins intensifs (HBC).",
                 ("btns", [("Ouvrir la liste", "p"), ("Renommer la liste", "s")])],
                [("g", "Mes usagers"), "Liste personnelle : usagers ajoutés un à un.",
                 ("btns", [("Ouvrir la liste", "s"), ("Renommer la liste", "s")])],
            ]),
            boutons(("Créer une liste de travail", "s")),
            texte("Soins intensifs HBC", "ti", True, 18),
            champs(case("Usagers en alerte seulement", False),
                   champ("Médecin", "Tous", "liste"), champ("Motif d'admission", "Tous", "liste"),
                   champ("Spécialité", "Toutes", "liste"), boutons=[("Appliquer les filtres", "p")], annot=1),
            statut("2 usagers dans cette liste."),
            tableau("Usagers de la liste", colonnes, LISTE_USAGERS, annot=2),
            boutons(("Exporter vers Excel", "s")),
        ],
        telephone=True,
        modale_ouverte=modale(
            "Annoter l'usager 5e080000",
            "Modale d'annotation : texte facultatif borné, visible des seules personnes qui gèrent la liste.",
            [texte("L'annotation n'est visible que des personnes qui gèrent cette liste ; elle n'entre dans aucun journal."),
             champs(champ("Annotation", "Revoir CRP jeudi", "zone", w="plein", lignes=3,
                          aide="Facultative, au plus 500 caractères."))],
            [("Annuler", "s"), ("Enregistrer l'annotation", "p")]))


def alertes():
    return ecran(
        "09-alertes", "Alertes", ANTIBIO + ("alertes",), ["Accueil", "Antibiogouvernance", "Alertes"], "Alertes",
        "Alertes du dépistage par priorité puis du constat le plus récent ; « Nouvelle » écrite et annoncée ; usager et lieu "
        "proposés ; actions : ouvrir le dossier, intervenir, marquer vue, reporter, déclarer impertinente.",
        [
            champs(champ("État", "Tous les états", "liste"), champ("Priorité", "Toutes les priorités", "liste"),
                   case("Nouvelles du jour seulement", True, w=280),
                   champ("Unité", "Toutes", "liste"), champ("Règle", "Toutes", "liste"),
                   boutons=[("Appliquer les filtres", "p")], annot=1),
            statut("2 nouvelles alertes aujourd'hui sur cette page.", "", True),
            tableau("Alertes", [("Priorité", 2), ("Usager et lieu", 3), ("Règle", 3), ("Motif", 4), ("Suggestion", 4),
                                ("État", 2), ("Actions", 4)], [
                ["1 — Haute", ("multi", [("lien", "5e080000"), ("s", "Soins intensifs (HBC)")]),
                 "Désescalade possible au vu de l'antibiogramme",
                 "Méropénem en cours ; l'antibiogramme montre Ceftriaxone sensible.",
                 "Proposer la ceftriaxone selon l'antibiogramme.", ("b", "attention", "Nouvelle"),
                 ("btns", [("Ouvrir le dossier", "s"), ("Intervenir", "p"), ("Marquer vue", "s"), ("Reporter", "s"),
                           ("Déclarer impertinente", "d")])],
                ["2 — Moyenne", ("multi", [("lien", "5e080007"), ("s", "Médecine 3e (HBC)")]),
                 ("multi", ["Prescription hors paramètres (avertissement)", ("b", "info", "Avertissement de prescription")]),
                 "Vancomycine : dose de 3 g hors du paramètre dose maximale (2 g).",
                 "Vérifier la dose avec le prescripteur.", ("b", "neutre", "Vue"),
                 ("btns", [("Ouvrir le dossier", "s"), ("Intervenir", "p"), ("Reporter", "s"),
                           ("Déclarer impertinente", "d")])],
            ], annot=2),
            pagination("Page 1 sur 4"),
        ],
        telephone=True,
        modale_ouverte=modale(
            "Reporter l'alerte — Désescalade possible au vu de l'antibiogramme",
            "Modale de report : date au clavier ; l'alerte revient « nouvelle » à la date choisie.",
            [texte("L'alerte revient « nouvelle » à la date choisie."),
             champs(champ("Reporter jusqu'au", "2026-11-28", "date"))],
            [("Annuler", "s"), ("Reporter l'alerte", "p")]))


def antibioprophylaxie():
    return ecran(
        "10-antibioprophylaxie", "Antibioprophylaxie chirurgicale", ANTIBIO + ("antibioprophylaxie",),
        ["Accueil", "Antibiogouvernance", "Antibioprophylaxie chirurgicale"], "Antibioprophylaxie chirurgicale",
        "Surveillance qualitative : choix, moment avant l'incision et durée jugés par règle sur une période d'incision ; "
        "taux de conformité écrit, cas chirurgicaux de la période.",
        [
            champs(champ("Du", "2026-11-01", "date"), champ("Au", "2026-11-30", "date"),
                   boutons=[("Afficher la période", "p")]),
            statut("18 chirurgies dans la période."),
            tableau("Conformité de l'antibioprophylaxie par règle", [("Règle", 3), ("Critère", 4), ("Jugées", 2),
                                                                      ("Conformes", 2), ("Non conformes", 2),
                                                                      ("Sans objet", 2), ("Taux de conformité", 2)], [
                ["PROPH-CHOIX", "Antibioprophylaxie : choix de l'antibiotique", "18", "16", "2", "0", "88,9 %"],
                ["PROPH-MOMENT", "Antibioprophylaxie : moment avant l'incision", "18", "15", "3", "0", "83,3 %"],
                ["PROPH-DUREE", "Antibioprophylaxie : durée après la chirurgie", "17", "17", "0", "1", "100 %"],
            ]),
            tableau("Cas chirurgicaux de la période", [("Type de chirurgie", 3), ("Incision", 3), ("Fin", 3), ("État", 2),
                                                       ("Saisie par", 3), ("Actions", 3)], [
                ["Arthroplastie de la hanche", "2026-11-10 08:12", "2026-11-10 10:05", ("b", "succes", "Saisi"),
                 "Pharmacienne démo", ("lien", "Ouvrir le dossier de l'usager")],
            ]),
        ])


INTERVENTIONS = [
    ["2026-11-25", ("multi", [("lien", "5e080000"), ("s", "Soins intensifs (HBC)")]), "Désescalade",
     "Remplacer le méropénem par la ceftriaxone 2 g IV q24h.", ("b", "succes", "Acceptée"), "2026-11-25 : acceptée",
     "J. Démo", ("btns", [("Historique", "s"), ("Ajouter un suivi", "s"), ("Corriger", "s"),
                                    ("Notes évolutives", "s")])],
    ["2026-11-24", ("multi", [("lien", "5e080007"), ("s", "Médecine 3e (HBC)")]), "Ajustement posologique",
     "Réduire la vancomycine à 1,5 g q12h.", ("b", "attention", "En attente de réponse"), "Aucun suivi",
     "J. Démo", ("btns", [("Historique", "s"), ("Ajouter un suivi", "s"), ("Corriger", "s"),
                                    ("Notes évolutives", "s")])],
]


def interventions():
    return ecran(
        "11-interventions", "Interventions", ANTIBIO + ("interventions",), ["Accueil", "Antibiogouvernance", "Interventions"],
        "Interventions",
        "Interventions consignées, de la plus récente à la plus ancienne : type, recommandation, résultat, dernier suivi, "
        "auteur ; usager et lieu proposés ; taux d'acceptation de la sélection proposé ; historique immuable, suivi, "
        "correction motivée, notes évolutives.",
        [
            champs(champ("Type", "Tous les types", "liste"), champ("Résultat", "Tous les résultats", "liste"),
                   case("En attente de réponse seulement", False, w=320), champ("Du", "2026-11-01", "date"),
                   champ("Au", "2026-11-30", "date"), champ("Unité", "Toutes", "liste"),
                   boutons=[("Appliquer les filtres", "p")], annot=1),
            indicateurs(("Interventions de la sélection", "42", None), ("Taux d'acceptation", "78,6 %",
                                                                         "33 acceptées sur 42 ; 4 en attente"), annot=2),
            statut("42 interventions correspondent aux filtres."),
            tableau("Interventions, de la plus récente à la plus ancienne",
                    [("Date", 2.5), ("Usager et lieu", 3), ("Type", 3), ("Recommandation", 4), ("Résultat", 3),
                     ("Dernier suivi", 3), ("Consignée par", 3), ("Actions", 4)], INTERVENTIONS, annot=3),
            pagination("Page 1 sur 5"),
        ],
        telephone=True,
        modale_ouverte=modale(
            "Intervenir sur l'alerte — Désescalade possible au vu de l'antibiogramme",
            "Modale de consignation depuis une alerte : type, recommandation, résultat ; l'alerte passe à « traitée ».",
            [texte("L'intervention est consignée à votre nom, datée d'aujourd'hui ; l'alerte passe à « traitée »."),
             champs(champ("Type d'intervention", "Désescalade", "liste", w="plein"),
                    champ("Recommandation", "Remplacer le méropénem par la ceftriaxone 2 g IV q24h.", "zone", w="plein",
                          lignes=2),
                    champ("Résultat", "En attente de réponse", "liste", w="plein"))],
            [("Annuler", "s"), ("Consigner l'intervention", "p")]))


def notes_evolutives():
    return ecran(
        "12-notes-evolutives", "Notes évolutives", ANTIBIO + ("interventions",),
        ["Accueil", "Antibiogouvernance", "Interventions", "Notes évolutives"], "Notes évolutives de l'intervention",
        "Notes d'une intervention : liste des versions, texte modifiable du brouillon, signature par ressaisie du mot de "
        "passe, vérification d'intégrité nommant le signataire et l'heure, PDF/A avec codes à barres, état des dépôts au "
        "dossier.",
        [
            liens("Retour aux interventions"),
            boutons(("Générer une note", "p")),
            tableau("Notes de l'intervention", [("Type de document", 3), ("État", 3), ("Version", 1), ("Modifiée le", 3),
                                                ("Actions", 3)], [
                ["Note d'antibiogouvernance (NOTE-ATB)", ("b", "succes", "Signée"), "2", "2026-11-25 10:42",
                 ("btn", "Ouvrir la note", "s")],
            ]),
            section("Note Note d'antibiogouvernance",
                    alerte("succes", "Intègre : signée par Pharmacienne démo le 2026-11-25 10:44 (version 2), contenu "
                                     "inchangé depuis.", annot=1),
                    champs(champ("Texte de la note (version 2)",
                                 "Intervention : Désescalade. Recommandation : remplacer le méropénem par la ceftriaxone "
                                 "2 g IV q24h selon l'antibiogramme du 2026-11-23. Résultat : acceptée.",
                                 "zone", w="plein", lignes=3),
                           boutons=[("Enregistrer une nouvelle version", "s")]),
                    section("Signer",
                            texte("Votre signature lie votre identité, le texte, l'heure et la version. Toute modification "
                                  "ultérieure invalide l'empreinte."),
                            champs(champ("Votre mot de passe", "••••••••••", w=320), boutons=[("Signer la version 2", "p")])),
                    texte("Signatures de la note", gras=True),
                    texte("Signée par Pharmacienne démo le 2026-11-25 10:44 (version 2)"),
                    boutons(("Télécharger le PDF", "s"), annot=2),
                    texte("Dépôts au dossier de l'usager", gras=True),
                    statut("Version 2 : déposée au dossier le 2026-11-25 10:45.", "")),
        ],
        telephone=True,
        modale_ouverte=modale(
            "Générer une note",
            "Modale de génération : choix du modèle de l'organisme ; la note reprend le texte, les suggestions et "
            "l'intervention.",
            [texte("La note reprend le texte et les suggestions du modèle, complétés par l'intervention ; vous pourrez la "
                   "modifier avant de la signer."),
             champs(champ("Modèle de note", "Note d'antibiogouvernance (NOTE-ATB)", "liste", w="plein"))],
            [("Annuler", "s"), ("Générer", "p")]))


def consommation():
    return ecran(
        "13-consommation", "Consommation des antimicrobiens", ANTIBIO + ("consommation",),
        ["Accueil", "Antibiogouvernance", "Consommation des antimicrobiens"], "Consommation des antimicrobiens",
        "DDD, DOT et LOT pour 1 000 jours-présence, avec numérateurs et dénominateurs, sur une période et une population "
        "filtrées (installations, unités, molécules, classes ATC, voies, médecins), ventilées par axe ; administrations non "
        "calculables comptées à part ; export proposé.",
        [
            champs(champ("Du", "2026-10-01", "date"), champ("Au (inclus)", "2026-10-31", "date"),
                   champ("Ventiler par", "Classe ATC", "liste"), boutons=[("Afficher la consommation", "p")]),
            section("Affiner la population : installations, unités, molécules, classes ATC, voies (2 filtres actifs)",
                    cases("Installations", [("HBC — Hôpital de Baie-Comeau", True), ("HSI — Hôpital de Sept-Îles", False)]),
                    champs(champ("Classes ATC (préfixes)", "J01D J01XA", w=300,
                                 aide="Un ou plusieurs préfixes ATC séparés par des espaces ou des virgules."),
                           champ("Médecins prescripteurs (identifiants)", "M-1001 M-1002", w=320))),
            tableau("Consommation du 2026-10-01 au 2026-10-31, ventilée par Classe ATC",
                    [("Population", 3), ("Jours-présence (dénominateur)", 2), ("DDD (numérateur)", 2),
                     ("DDD pour 1 000 jours-présence", 2), ("DOT pour 1 000 jours-présence", 2),
                     ("LOT pour 1 000 jours-présence", 2)], [
                        [("g", "Total de la population"), "4 210", "1 682,5", "399,64", "512,11", "431,83"],
                        ["J01DD — Céphalosporines de 3e génération", "4 210", "812,0", "192,87", "240,38", "—"],
                        ["J01XA — Glycopeptides", "4 210", "301,5", "71,62", "95,01", "—"],
                    ], annot=1),
            alerte("attention", "Attention : administrations non calculables",
                   "Aucune DDD de référence en vigueur pour la voie au jour de l'administration : 6 administrations "
                   "(Céfazoline). Exclues du numérateur DDD, comptées dans DOT et LOT."),
            boutons(("Exporter en Excel", "s"), ("Exporter en PDF", "s"), annot=2),
        ],
        telephone=True)


def antibiogramme_cumule():
    return ecran(
        "14-antibiogramme-cumule", "Antibiogramme cumulé", ANTIBIO + ("antibiogrammeCumule",),
        ["Accueil", "Antibiogouvernance", "Antibiogramme cumulé"], "Antibiogramme cumulé",
        "Pourcentage d'isolats sensibles de chaque organisme à chaque antibiotique sur une période (premier isolat CLSI M39, "
        "seuil minimal), filtres par cases, exports CSV et Excel, PDF proposé.",
        [
            champs(champ("Du", "2026-01-01", "date", aide="Bornes incluses ; au plus 5 ans (1 827 jours)."),
                   champ("Au", "2026-11-30", "date"), boutons=[("Calculer l'antibiogramme cumulé", "p")]),
            texte("Préciser le périmètre (0 filtre actif)", "li"),
            statut("Du 2026-01-01 au 2026-11-30 : 412 premiers isolats.", "", True),
            texte("Seuil minimal : 30 isolats testés. Une case qui en compte moins est masquée.", "s"),
            tableau("Antibiogramme cumulé : pourcentage d'isolats sensibles", [("Organisme", 3), ("Ceftriaxone", 2),
                                                                             ("Pipéracilline-tazobactam", 3),
                                                                             ("Ciprofloxacine", 2), ("Vancomycine", 2)], [
                [("multi", [("g", "Escherichia coli"), ("s", "214 premiers isolats")]), "91 % sensibles", "88 % sensibles",
                 "79 % sensibles", "—"],
                [("multi", [("g", "Staphylococcus aureus"), ("s", "96 premiers isolats")]), "—", "—", "—",
                 "100 % sensibles"],
                [("multi", [("g", "Klebsiella pneumoniae"), ("s", "22 premiers isolats")]), "Moins de 30 isolats",
                 "Moins de 30 isolats", "Moins de 30 isolats", "—"],
            ]),
            boutons(("Exporter CSV", "s"), ("Exporter Excel", "s"), ("Exporter en PDF", "s"), ("Paramètres", "s"), annot=1),
        ])


def rapports():
    return ecran(
        "15-rapports", "Rapports", ANTIBIO + ("rapports",), ["Accueil", "Antibiogouvernance", "Rapports"], "Rapports",
        "Rapport préconfiguré exécuté ou rapport ad hoc composé (type, période, regroupement, filtres à valeurs multiples "
        "portés par l'URL) ; graphique doublé de ses valeurs et du tableau ; exports CSV, Excel, PDF ; synthèses de "
        "corrélation.",
        [
            section("Rapports préconfigurés",
                    champs(champ("Rapport préconfiguré", "Consommation mensuelle par unité", "liste", w=360),
                           boutons=[("Exécuter le rapport", "p")])),
            section("Rapport ad hoc",
                    champs(champ("Type de rapport", "Interventions et leur suivi", "liste", w=300),
                           champ("Du", "2026-10-01", "date"), champ("Au", "2026-10-31", "date"),
                           champ("Regroupement", "Par type et résultat", "liste", w=260)),
                    cases("Types d'intervention", [("Désescalade", True), ("Ajustement posologique", True),
                                                   ("Passage IV-PO", False), ("Arrêt", False)]),
                    cases("Unités de soins", [("Soins intensifs (HBC)", True), ("Médecine 3e (HBC)", True),
                                              ("Chirurgie (HSI)", False)]),
                    boutons(("Produire le rapport", "p"))),
            statut("4 lignes.", "", True),
            barres("Nombre — les plus grandes valeurs", [("Désescalade — Acceptée", 14, "14"),
                                                         ("Ajustement posologique — Acceptée", 9, "9"),
                                                         ("Désescalade — Refusée", 3, "3"),
                                                         ("Ajustement posologique — En attente", 2, "2")],
                   note="Mesure tracée : Nombre. Le tableau ci-dessous donne les mêmes valeurs.", etiquette=300),
            tableau("Rapport : Interventions et leur suivi", [("Type d'intervention", 3), ("Résultat", 3), ("Nombre", 1),
                                                              ("Taux d'acceptation", 2)], [
                ["Désescalade", "Acceptée", "14", "82,4 %"],
                ["Désescalade", "Refusée", "3", "—"],
                ["Ajustement posologique", "Acceptée", "9", "81,8 %"],
                ["Ajustement posologique", "En attente de réponse", "2", "—"],
            ], annot=1),
            boutons(("Exporter en CSV", "s"), ("Exporter en Excel", "s"), ("Exporter en PDF", "s")),
        ],
        telephone=True)


def second_facteur():
    return ecran(
        "02-second-facteur", "Second facteur du compte", ("compte", "secondFacteur"), ["Accueil", "Mon compte",
                                                                                       "Second facteur"],
        "Second facteur d'authentification",
        "Activation du second facteur TOTP depuis le réseau de l'établissement : ressaisie du mot de passe, code QR et "
        "clé, confirmation par un code, codes de secours affichés une seule fois.",
        [
            texte("Hors du réseau de l'établissement, un code de votre application d'authentification est demandé à la "
                  "connexion.", "s"),
            section("Le second facteur n'est pas activé",
                    texte("Activez-le depuis le réseau de l'établissement avec une application d'authentification."),
                    champs(champ("Mot de passe de votre compte", "••••••••••", w=320),
                           boutons=[("Activer le second facteur", "p")])),
            section("Activation du second facteur",
                    texte("Balayez ce code QR avec votre application d'authentification."),
                    texte("[Code QR à balayer avec votre application d'authentification]", "s"),
                    texte("Ou saisissez cette clé dans l'application : DEMO-ABCD-EFGH-IJKL", "s"),
                    champs(champ("Code de vérification", "", w=220), boutons=[("Confirmer l'activation", "p")])),
        ])


# Phrase d'introduction de chaque écran : clé « explication » du catalogue fr-CA de l'écran livré.
INTROS = {
    "09-alertes": "Opportunités d'intervention dépistées par les règles en vigueur, par priorité puis du constat le plus "
                  "récent.",
    "08-listes-travail": "Usagers de vos unités, cliniques et spécialités, localisés depuis l'ADT, avec leurs alertes et "
                         "leur responsable du suivi.",
    "11-interventions": "Interventions consignées auprès des prescripteurs, de la plus récente à la plus ancienne, avec "
                        "leur suivi.",
    "12-notes-evolutives": "Générez une note d'un modèle de votre organisme, reprenez-la, signez-la en ressaisissant votre "
                           "mot de passe, puis téléchargez-la en PDF pour le dossier de l'usager.",
    "13-consommation": "DDD, DOT et LOT pour 1 000 jours-présence de la population et de la période choisies, avec leurs "
                       "numérateurs et le dénominateur.",
    "15-rapports": "Exécutez un rapport préconfiguré de votre organisme, ou composez un rapport ad hoc : type, période, "
                   "regroupement et filtres à valeurs multiples. Le rapport est produit en temps réel et s'exporte en CSV, "
                   "Excel ou PDF.",
    "14-antibiogramme-cumule": "Pourcentage d'isolats sensibles de chaque organisme à chaque antibiotique sur une période, "
                               "calculé selon la norme CLSI M39.",
    "10-antibioprophylaxie": "Surveillance qualitative : choix, moment avant l'incision et durée de l'antibioprophylaxie "
                             "jugés par les règles de l'organisation.",
    "06-sejours": "Séjours d'une installation admis pendant la période, filtrés et triés ; spécialité et raison d'admission "
                  "traduites par les correspondances de votre organisation.",
    "07-readmissions": "Part des séjours suivis d'une réadmission du même patient dans le délai, dans toute installation "
                       "de l'organisation.",
}

ECRANS = [connexion(), second_facteur(), tableau_de_bord(), recherche_usagers(), fiche_usager(), sejours(), readmissions(),
          listes_travail(), alertes(), antibioprophylaxie(), interventions(), notes_evolutives(), consommation(),
          antibiogramme_cumule(), rapports()]
for _ecran in ECRANS:
    _ecran["intro"] = _ecran["intro"] or INTROS.get(_ecran["id"])
