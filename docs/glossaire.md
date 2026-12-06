# Glossaire

> Langage métier de VinaMedic ; le code l'emploie tel quel (normes §3.1). Besoin et indicateurs détaillés :
> [synthèse des besoins](SQCN-SRI-2026-5126-01_Dossier_Analyse/01_analyse/01_synthese_besoins_metier.md) ; acteurs et rôles :
> [périmètre, acteurs, processus](SQCN-SRI-2026-5126-01_Dossier_Analyse/01_analyse/02_perimetre_acteurs_processus.md).

## Antibiogouvernance (modules à bâtir)

| Terme | Définition | Dans le code |
|---|---|---|
| Antibiogouvernance | Ensemble des interventions qui visent l'usage optimal des antimicrobiens (molécule, dose, voie, durée) | — |
| Pharmacienne ATB | Pharmacienne en infectiologie / antibiogouvernance : revoit les alertes, intervient, rédige et signe les notes | rôle `PHARMACIEN_ATB` |
| Antimicrobien | Molécule anti-infectieuse du référentiel du tenant : code local immuable, libellés, abréviation locale, code ATC ; donnée configurable, jamais une liste du logiciel | agrégat `Antimicrobien` (module `pharmacie`, VM-01) |
| Abréviation locale | Forme courte de l'établissement affichée dans les listes et les rapports (ex. PIP-TAZO), modifiable sans redéploiement (EF-02) | `Abreviation` (`pharmacie`) |
| Code ATC, classe ATC | Code *Anatomical Therapeutic Chemical* de l'OMS au niveau 5 (substance, ex. J01CR05) ; la classe est son niveau 4 (sous-groupe chimique, ex. J01CR), déduite du code | `CodeAtc`, `CodeAtc.classe()` (`pharmacie`) |
| DDD de référence | Dose définie journalière publiée par l'OMS pour une molécule **et une voie**, datée (en vigueur de sa date d'effet jusqu'à la suivante) ; une révision s'ajoute, jamais ne réécrit. À ne pas confondre avec la DDD/1 000 jours-présence, indicateur calculé | `DddReference` (`pharmacie`) |
| Reprise (du référentiel) | Réparation motivée d'une saisie erronée du référentiel des antimicrobiens, sans rien perdre : annuler une DDD ou un retrait de surveillance qui n'ont pas encore pris effet, corriger une DDD déjà en vigueur ; inscrite avec l'avant, l'après, le motif, l'auteur et l'instant au journal des reprises, en ajout seul | `Reprise`, `RepriseLectureAdaptateur` (`pharmacie`, ADR 0057) |
| Voie d'administration | Voie par laquelle la molécule est donnée (IV, PO…) : valeur du catalogue que le tenant désigne pour les voies | `VoieAdministration` ; paramètres de la pharmacie |
| Unité de dose | Unité de la DDD de référence (g, mg, MU…) : valeur du catalogue que le tenant désigne pour les unités | `UniteDose` ; paramètres de la pharmacie |
| Administration | Dose d'un antimicrobien donnée à un usager, telle que transmise par le système de pharmacie (RAS^O17) : molécule, quantité et unité, voie, fréquence, instant et jour, ordonnance si présente ; identifiée chez la source par le connecteur et l'ordre exécuté (ORC-3.1 + RXA-2) ; un fait, jamais modifié ni effacé | `Administration` (`pharmacie`, VM-04) |
| Administration en vigueur | Administration qu'aucune correction ultérieure ne clôt ; seule comptée par la consommation et la ligne du temps | ports `AdministrationsPatient` |
| Correction (d'une administration) | Remplacement (RXA-21 `U`) ou annulation (RXA-21 `D`) reçus plus tard : nouvelle ligne qui **clôt** l'administration corrigée, sans la réécrire | `ActionAdministration` |
| Catalogue des médicaments | Catalogue du tenant désigné pour le rôle `pharmacie.medicament` : ses valeurs portent les codes des antimicrobiens, ses correspondances traduisent les codes médicament d'un système source | `TraductionAdministrationGestionnaire.ROLE_MEDICAMENT` |
| Quarantaine | État d'un message reçu lisible mais refusé (code sans correspondance, usager non rapproché, segment obligatoire absent…) : motif nommé, accusé AE, contenu conservé chiffré jusqu'au rejeu ou à la purge (un an par défaut) | `integration.quarantaine`, `QuarantaineRepository` |
| Rejeu | Nouveau traitement, depuis l'écran des exceptions, d'un message en quarantaine après correction ; journalisé | `RejouerMessageGestionnaire` |
| Période de surveillance | Intervalle daté où une molécule est « sous surveillance » (début inclus, fin exclue) ; une molécule retirée cesse d'alerter à la fin de sa période (EF-24) | `PeriodeSurveillance` (`pharmacie`) |
| DDD/1 000 jours-présence | Indicateur de consommation : Σ (quantité administrée convertie dans l'unité de la DDD ÷ DDD de référence en vigueur pour la molécule et la voie au jour de l'administration) × 1 000 ÷ jours-présence ; arrondi au centième une seule fois, à la fin ; absent si le dénominateur est nul (VM-07, ADR 0047) | `CalculConsommation`, `Taux` (`consommation`) |
| DOT | *Days of Therapy* : couples distincts (usager, jour, molécule) avec au moins une dose, toutes voies confondues (deux doses le même jour = 1 DOT ; deux molécules le même jour = 2 DOT) | `CalculConsommation` (`consommation`) |
| LOT | *Length of Therapy* : couples distincts (usager, jour) avec au moins une dose d'un antimicrobien, toutes molécules confondues | `CalculConsommation` (`consommation`) |
| Jours-présence | Dénominateur des taux : jours de présence des usagers d'une unité ou d'une installation sur la période ; jour d'admission compté, jour de sortie non ; par unité, un jour est compté à l'unité où se trouve l'usager à la fin du jour (recensement de minuit) | ports `PresenceSejours`, `PresencesUnites` (`parcours`) |
| Conversion d'unités | Donnée du tenant, en ajout seul : quantité cible = quantité source × facteur, lue dans les deux sens ; aucune conversion déduite (ni transitivité, ni facteur du logiciel) | `ConversionUnite`, `TableConversions` (`consommation`) |
| Administration non calculable | Administration exclue du numérateur DDD et signalée par motif (`DDD_ABSENTE`, `UNITE_NON_CONVERTIBLE` : comptée dans DOT et LOT ; `SEJOUR_INCONNU` : hors des trois indicateurs), jamais ignorée en silence | `MotifNonCalculable` (`consommation`, ADR 0047) |
| Attribution d'une dose | Rattachement d'une administration à l'unité et à l'installation du mouvement de l'usager en cours à l'instant de la dose (*location of administration*, CDC/NHSN) | `AttributionDoses` (`consommation`) |
| Épisode infectieux, fenêtres « avant » et « pendant » | Date choisie par l'utilisateur (EF-26) ; « avant » = [D − joursAvant ; D − 1], « pendant » = [D ; D + joursPendant − 1], de 1 à 365 jours, paramètres de la demande | `FenetreInfection` (`consommation`) |
| Culture, isolat | Prélèvement analysé (résultat du laboratoire) et organisme isolé, numéroté dans la culture par le sous-identifiant OBX-4 | `NumeroIsolat` (`microbiologie`) |
| Analyse d'événement | Analyse sans culture dont un résultat positif est un événement des corrélations (ex. toxine de *C. difficile*) : valeur du catalogue que le tenant désigne pour `laboratoire.analyses-evenement` ; positive quand la valeur observée se traduit dans le catalogue désigné pour `laboratoire.resultats-positifs` | `Classement.evenements`, `EvenementsLaboratoire` (`laboratoire`, VM-16b, ADR 0059) |
| Dépôt (d'une note) | Remise d'une version signée d'une note évolutive au dossier de l'usager, selon la stratégie du tenant (HL7 MDM au moteur d'interface, ou récupération par le système de dossier) ; original puis remplacements ; rejouable en échec | `DepotNote`, `StrategieDepotDossier` (`intervention`, VM-13c, ADR 0060) |
| Corrélation décalée | Coefficient de Pearson entre la consommation d'une période et la mesure (résistance, événements) de la période suivante, par niveau | `PointCorrelation.decales` (`rapport`, VM-16b, ADR 0059) |
| Antibiogramme | Sensibilité d'un isolat à chaque antibiotique testé : une ligne par antimicrobien du référentiel, interprétation S, I ou R, CMI ou diamètre, méthode ; un fait reçu, versionné en ajout seul (préliminaire, final, corrigé) | `Antibiogramme`, `VersionAntibiogramme`, `Sensibilite` (`microbiologie`, ADR 0043) |
| Interprétation (S, I, R) | Catégorie de sensibilité de la norme (HL7 0078, CLSI) : sensible, intermédiaire, résistant ; ensemble fermé, non une donnée du tenant | `Interpretation` (`microbiologie`) |
| CMI | Concentration minimale inhibitrice, avec son comparateur (`<=0.5`) ; ou diamètre d'inhibition en diffusion | `ValeurMesuree` (`microbiologie`) |
| Catalogue des antibiotiques (de l'antibiogramme) | Catalogue du référentiel que le tenant désigne pour le rôle `microbiologie.antibiotiques` : une valeur par antimicrobien (même code), et les correspondances datées des codes du SIL | `TraductionAntibiogrammeGestionnaire.ROLE_ANTIBIOTIQUES` |
| Antibiogramme cumulé | Pourcentage d'isolats sensibles par organisme et antibiotique, premier isolat par usager et par période (CLSI M39), calculé à la lecture sur un périmètre choisi (période, installation, unité, spécimen, organisme, antibiotique, classe ATC) | `CalculerAntibiogrammeCumuleGestionnaire`, `AntibiogrammeCumuleLecture` (`microbiologie`, VM-14, ADR 0046) |
| Premier isolat | Pour un usager et une espèce, le premier isolat de la période d'analyse dans le périmètre filtré, quel que soit son profil de sensibilité ; les suivants ne comptent pas (CLSI M39) | `ReglesCumul.premiersIsolats` |
| Interprétation retenue | Molécule testée deux fois dans un même isolat (CMI et diffusion) : l'interprétation la moins sensible (R > I > S) | `ReglesCumul.interpretationRetenue` |
| Seuil minimal d'isolats | Nombre de premiers isolats testés en dessous duquel une case de l'antibiogramme cumulé est masquée (mention « Moins de N isolats ») ; 30 par défaut (M39), paramètre versionné du tenant | `SeuilIsolats`, `ParametresCumul` |
| Spécimen de dépistage | Type de spécimen que le tenant exclut de l'antibiogramme cumulé (ex. écouvillon rectal de dépistage) | `ParametresCumul.Definition.specimensDepistage` |
| Pourcentage sensible (% S) | S / (S + I + R) × 100 sur les premiers isolats testés, arrondi au centième demi vers le haut | `PourcentageSensible` |
| Présence dans une unité | Intervalle pendant lequel un séjour occupe une unité, reconstitué des mouvements effectifs ; sert à attribuer un isolat à l'unité du prélèvement | `PresencesUnites` (`parcours`) |
| Règle de dépistage | Règle du tenant qui détecte une opportunité d'intervention : code immuable, libellés, versions successives ; chaque version choisit une stratégie et en fixe les paramètres | `RegleDepistage` (`decision`, VM-10) |
| Stratégie (de dépistage) | Critère livré par le code et sélectionnable par une règle (durée dépassée, désescalade possible, passage IV → PO, molécule sous surveillance, prescription hors paramètres) ; le code ne porte que la stratégie, le tenant ses paramètres | `TypeCritere`, `PolitiqueDepistage` (`decision`) |
| Version de règle | Contenu daté d'une règle (stratégie, paramètres, priorité, suggestion, délai de réarmement, date d'effet) : brouillon, puis approuvée ou refusée ; jamais réécrite ; s'applique de sa date d'effet à celle de la version approuvée suivante, sans rétroactivité | `VersionRegle`, `StatutVersion` |
| Approbation à quatre yeux | Une version n'entre en vigueur qu'approuvée par une autre personne que son auteur, à une date d'effet non passée (EF-23) | `RegleDepistage.approuver`, `ApprobationParLAuteur` |
| Alerte | Opportunité d'intervention détectée par une règle pour un usager : une seule alerte ouverte par usager et par règle, priorité, motif nommé, suggestion ; états nouvelle, vue, reportée, impertinente, traitée | `Alerte`, `EtatAlerte` (`decision`) |
| Avertissement | Alerte de nature « avertissement » : prescription hors des paramètres de la règle (dose, voie), nommant le paramètre franchi (EF-29) | `NatureAlerte.AVERTISSEMENT` |
| Nouvelle du jour | Alerte émise ou réarmée le jour courant (EF-11) | `Alerte.estNouvelleDuJour` |
| Report | Mise de côté d'une alerte jusqu'à une date (au plus un an). À échéance, l'usager est réévalué : l'alerte ne redevient « nouvelle » que si la règle se vérifie encore ; sinon elle reste reportée (échue) et l'usager est réévalué chaque jour | `Alerte.reporter`, `Alerte.constater` |
| Délai de réarmement | Nombre de jours (0 à 365) après la clôture d'une alerte pendant lesquels la même règle ne réémet pas d'alerte pour le même usager (doublon supprimé) | `ContenuRegle.delaiRearmementJours` |
| Échelle de priorités | Catalogue du référentiel que le tenant désigne pour le rôle `decision.priorites` ; le rang d'une priorité est son ordre dans le catalogue | `EchellePriorites.ROLE` |
| Passage quotidien | Inscription planifiée à la boîte du dépistage des usagers suivis et des usagers aux reports échus, une fois par jour à l'heure de la **plateforme** (`vinamedic.decision.cron`, fuseau `vinamedic.fuseau-horaire`, le même pour tous les tenants ; ADR 0048) | `ReevaluerGestionnaire`, `PassageQuotidienAdaptateur` |
| Boîte du dépistage | Boîte d'envoi transactionnelle des usagers à dépister : un usager y est inscrit dans la transaction qui reçoit sa donnée, puis évalué à part dans sa transaction et retiré ; un échec est compté, réessayé, puis signalé (ADR 0048) | `BoiteDepistage`, `ConsommationBoiteAdaptateur` |
| Liste de travail | Usagers présentés à la personne qui les traite, composés à la lecture : séjours en cours de sa **portée** (unité ou clinique ambulatoire, spécialité médicale) ∪ usagers ajoutés − usagers retirés ; avec localisation, parcours, alertes ouvertes et responsable du suivi (EF-09, EF-17, ADR 0053) | `ListeTravail`, `CompositionUsagersListe` (`suivi`, VM-09) |
| Motif d'admission (raison d'admission) | Code de la raison de l'admission transmis par l'ADT (PV2-3), au plus 20 caractères, conservé tel que reçu et traduit à l'affichage par les correspondances du tenant ; **synonymes** : « raison » côté parcours (paramètre `raison` des séjours, colonne `raison_code`), « motif » côté listes de travail (paramètre `motif`) — même donnée | `CriteresSejours.Filtres.raison` (`parcours`), `CriteresListeTravail.motif` (`suivi`), VM-19 |
| Nature de portée | Manière dont une liste lit l'ADT : `UNITE` (dernier mouvement effectif dans l'unité), `SPECIALITE` (code de spécialité du séjour), `PERSONNELLE` (usagers ajoutés seulement) ; type fermé du code, l'unité et la spécialité visées sont des données du tenant | `NaturePortee`, `PorteeListe` |
| Entrée de liste | Décision du pharmacien pour un usager d'une liste : ajout, retrait, annotation ; une par liste × usager, versionnée (ADR 0040) | `EntreeListe` |
| Annotation | Texte libre (≤ 1 000 caractères) d'une entrée de liste ; renseignement clinique possible, jamais journalisé | `Annotation` |
| Suivi de l'usager, responsable du suivi | Personne qui répond d'un usager et depuis quand ; un suivi par usager | `SuiviUsager` |
| Prise en charge, transfert du suivi | Désignation du premier responsable (soi-même ou une personne habilitée), puis passage à une autre personne habilitée ; chacun est inscrit au journal chaîné (`suivi.suivi.transferer`) dans la même transaction | `PrendreEnChargeSuiviGestionnaire`, `TransfererSuiviGestionnaire`, `SuiviTransfere` |
| Portée d'installation sur un usager | Un usager est dans la portée d'une personne si sa permission vaut pour tout le tenant, ou si le **dernier séjour** de l'usager est dans une installation où elle vaut ; sans séjour, seulement sans restriction. Contrairement à `parcours`, qui filtre séjour par séjour, le module `suivi` tranche sur le dernier séjour (liste, export, entrées, suivi, ligne du temps, destinataire d'un suivi ; ADR 0053) | `PorteeUsagers` (`suivi`) |
| Personne habilitée | Compte actif du tenant à qui un rôle attribué accorde une permission (ici `suivi.listes-travail.gerer`) | `PersonnesHabilitees` (`commun`, implémenté par `identite`) |
| Cas chirurgical | Chirurgie d'un usager dont l'antibioprophylaxie est surveillée : type (catalogue désigné `decision.types-chirurgie`), heures locales d'incision et de fin, auteur de la saisie ; faits immuables, annulation motivée unique (VM-11, ADR 0051) | `Chirurgie`, `ActeChirurgical` (`decision`) |
| Dose d'induction | Prise d'une molécule ciblée par une règle d'antibioprophylaxie, administrée entre 24 h avant l'incision et la fin de la chirurgie ; le choix et le moment se jugent sur elles | `DosesProphylaxie` |
| Conformité de l'antibioprophylaxie | Jugement d'une chirurgie par une règle de prophylaxie (conforme, non conforme, sans objet) ; taux d'une période = conformes ÷ jugées (EF-28) | `Jugement`, `BilanConformite` |
| Ligne du temps | Vue de l'usager sur un même axe de jours civils : séjours, antibiotiques (périodes début–fin), cultures (prélèvement, versions préliminaire, finale, corrigée, isolats) et analyses suivies ; composée à la lecture des modules propriétaires, jamais copiée ; chaque consultation est consignée (EF-12, EF-34) | `ConsulterLigneTempsGestionnaire`, `LigneTempsVue` (`suivi`, VM-08, ADR 0049) |
| Fenêtre (de la ligne du temps) | Jours civils consultés, bornes incluses, au plus 92 ; par défaut les 14 jours finissant aujourd'hui (fuseau de la plateforme) | `FenetreJours` (`suivi`) |
| Période d'antibiotique, règle de continuité | Suite des jours administrés d'une molécule par une voie, dont deux jours successifs sont séparés d'au plus l'écart toléré de jours sans administration (1 par défaut) ; au-delà, l'antibiotique est interrompu puis repris | `ContinuiteAdministrations`, `EcartTolere` (`suivi`) |
| Analyse suivie | Analyse de laboratoire que le tenant montre dans la ligne du temps (FSC, CRP, créatinine, dosages…) : valeur du catalogue désigné pour le rôle `laboratoire.analyses-suivies`, dont les correspondances datées traduisent les codes OBX-3 du SIL ; la valeur numérique est retenue dans la version du résultat | `Mesure`, `ResultatsPatient.ROLE_ANALYSES_SUIVIES` (`laboratoire`) |
| Analyse de culture | Analyse demandée (OBR-4.1) que le tenant désigne comme culture : valeur du catalogue au rôle `laboratoire.analyses-culture` ; un résultat ainsi classé, sans résultat parent, est une culture de la ligne du temps (classement positif retenu à la réception) | `Classement`, `ResultatsPatient.ROLE_ANALYSES_CULTURE` (`laboratoire`) |
| OBR enfant | Groupe OBR d'antibiogramme rattaché à la culture parente par OBR-29 ; reçu comme résultat du laboratoire, il garde l'identifiant de son parent et n'est jamais une culture à part entière | `Classement.identifiantParent` |
| Intervention | Action de la pharmacienne ATB pour un usager, le plus souvent en réponse à une alerte (qui passe alors à « traitée ») : type et résultat tirés des catalogues de l'organisme (acceptée, refusée, sans réponse…), recommandation, suivi daté ; historique en ajout seul | `Intervention` (`intervention`, VM-12) |
| Entrée d'historique | Consignation, suivi daté ou correction motivée d'une intervention : ajoutée, jamais modifiée ni supprimée ; l'état courant de l'intervention en est la projection | `EntreeHistorique`, `NatureEntree` (`intervention`) |
| Note évolutive | Note d'une intervention générée d'un **modèle de note** (texte préétabli, suggestions, variables `{{type}}`, `{{recommandation}}`, `{{resultat}}`, `{{date}}`), reprise en **versions** ajoutées sans jamais s'écraser, **signée** (version scellée) et imprimée en PDF/A-2b avec le contenu minimal d'EF-16 ; brouillon tant que sa dernière version n'est pas signée | `NoteEvolutive`, `ModeleNote` (`intervention`, VM-13) |
| Rapport préconfiguré | Rapport qu'un superutilisateur enregistre pour son organisme (code, libellés, type, filtres, regroupement) avec une période **fixe** ou **glissante** (les N derniers jours au moment de l'exécution) ; s'exécute à la demande, jamais conservé | `ModeleRapport` (`rapport`, VM-15) |
| Corrélation | Coefficient de Pearson entre la consommation (DOT / 1 000 jours-présence) et une mesure comparée — % R regroupé au premier isolat, ou incidence des **organismes événements** (ex. *C. difficile*, valeurs du catalogue du tenant) pour 10 000 jours-présence — sur les points complets niveau × période ; publié à partir de 3 points, toujours avec leur nombre ; n'établit pas une causalité | `Correlation`, `SourceCorrelationAdaptateur` (`rapport`, ADR 0056) |
| Rapport ad hoc | Rapport composé à l'écran (type, période, filtres combinés à valeurs multiples, regroupement), produit en temps réel par la **source** de son type et exportable en CSV, XLSX ou PDF/A ; ses critères sont portés par l'adresse de l'écran | `ExecuterRapportGestionnaire` (`rapport`, VM-15) |
| Source de rapport | Stratégie du code qui produit le tableau d'un type de rapport en lisant le calcul déjà livré d'un module par son port publié (consommation, alertes, interventions, résistance) ; un type nouveau s'ajoute par une source de plus | `SourceRapport`, `RegistreSources` (`rapport`, ADR 0055) |
| Scellé | Empreinte SHA-256 de la forme canonique d'une version signée (note, version, signataire, instant, contenu) et son sceau par la clé de la plateforme (Ed25519) ou par le certificat de l'établissement (RSA, ECDSA) selon la stratégie de signature du tenant, avec l'identifiant de la clé ; la vérification dit **intacte**, **altérée** ou **non signée** | `Scelle`, `ScellementNotes` (`intervention`, ADR 0054, ADR 0061) |
| Cachet de l'établissement | Certificat X.509 délivré par l'ICP de l'établissement à la plateforme, remis au coffre, qui scelle les notes du tenant et signe leur PDF en PAdES ; la validité s'apprécie à l'instant de signer | `StrategieSignature`, `ScellementCertificatAdaptateur`, `CachetPdf` (`intervention`, VM-13d, ADR 0061) |
| Cachet VinaSign | Signature de l'empreinte d'une note par le cachet de l'organisation chez VinaSign (plateforme de signature de Vina IT Solution), horodatée RFC 3161 ; seule l'empreinte quitte VinaMedic, et le cachet se vérifie hors ligne par les ancres déclarées | `StrategieSignature.VINASIGN`, `ScellementVinaSignAdaptateur`, `ClientVinaSign` (`intervention`, VM-13e, ADR 0062) |

## Socle (modules livrés)

| Terme | Définition | Dans le code |
|---|---|---|
| Patient (usager) | Personne suivie par VinaMedic, unique dans un tenant | `Patient` |
| Identifiant patient | Valeur qui désigne un patient dans un système (NAM, n° de dossier, NAS…), typée par un type d'identifiant | `IdentifiantPatient` |
| Type d'identifiant | Définition, par le tenant, d'une sorte d'identifiant : portée, validation, sensibilité, masque, unicité | `TypeIdentifiant` |
| NAM | Numéro d'assurance maladie (RAMQ) | type configuré, code `NAM` |
| NAS | Numéro d'assurance sociale ; renseignement sensible, type inactif par défaut | type configuré, code `NAS` |
| Numéro de dossier | Identifiant attribué par l'ADT d'une installation (portée installation) | type configuré, portée `INSTALLATION` |
| Démasquage | Affichage en clair d'un identifiant masqué, soumis à permission et motif, consigné | `DemasquerIdentifiantRequete`, `IdentifiantDemasque` |
| Consultation sensible | Entrée du journal de consultation (preuve) | `ConsultationSensible` |
| État d'identité | Provisoire, confirmée ou fusionnée selon le rapprochement des sources | `EtatIdentite` |
| Séjour index | Séjour sorti dans la période étudiée, point de départ du calcul de réadmission | `ReadmissionVue.sejourIndex` |
| Réadmission | Première admission ultérieure du même patient, dans toute installation du tenant, dans le délai de réadmission suivant la sortie d'un séjour index | `ReadmissionVue`, `MesureReadmissions` |
| Délai de réadmission | Nombre de jours après la sortie (1 à 365, 30 par défaut) dans lequel une admission compte comme réadmission | `DelaiReadmission` |
| Taux de réadmission | Réadmissions ÷ séjours index × 100, à deux décimales ; absent sans séjour index | `TauxReadmission` |
| Installation | Établissement du tenant (hôpital, CHSLD, MDAA…), type configurable | `INSTALLATION` (MCD) |
| Connexion locale | Mode de connexion par code utilisateur et mot de passe gérés par la solution (DV-4.3), activé et réglé par tenant | `ParametresConnexionLocale` |
| Compte local | Mot de passe (empreinte Argon2id), adresse courriel, échecs et verrouillage d'un utilisateur en connexion locale | `CompteLocal` |
| Politique de mot de passe | Règles qu'un nouveau mot de passe doit respecter, chacune nommée en cas de refus (DV-4.6) | `PolitiqueMotDePasse`, `RegleMotDePasse` |
| Lien de réinitialisation | Lien envoyé par courriel pour définir le mot de passe : usage unique, expirant, conservé par l'empreinte de son jeton (DV-4.7) | `LienReinitialisation` |
| Session locale | Session ouverte par compte local : jeton RS256 signé par la plateforme, sans permission (ADR 0039) | `SessionLocaleVue`, `DecodeurSessionLocale` |
| Annuaire de l'organisme | Active Directory (ou annuaire LDAP) de l'établissement, joint par l'API en LDAPS seulement (`ldaps://`, AC de l'établissement, nom d'hôte vérifié) ; le secret de son compte de service est au coffre (ADR 0045) | `ParametresAnnuaire`, `AuthentificationAnnuaireLdapsAdaptateur` |
| Compte d'annuaire | Trace, dans la plateforme, d'une personne qui se connecte par l'annuaire : génération des sessions, échecs et délai progressif ; aucun mot de passe | `CompteAnnuaire` |
| Correspondance groupe → rôle | Un groupe de l'annuaire (nom distinctif) donne un rôle de l'organisme ; relue à chaque connexion : retirer la personne du groupe lui retire le rôle (EF-31) | `CorrespondanceGroupe`, `PolitiqueRolesParGroupe` |
| Plage réseau interne | Bloc d'adresses (CIDR) du réseau de l'établissement ; hors de ces plages — ou sans plage déclarée —, le second facteur est exigé (EF-33) | `PlageReseauInterne`, `PolitiqueSecondFacteur` |
| Second facteur | Code TOTP (RFC 6238, 6 chiffres, 30 s) d'une application d'authentification, ou code de secours à usage unique ; secret chiffré AES-GCM par tenant | `SecondFacteur`, `CodeVerification` |
| Défi du second facteur | Jeton de 256 bits remis après un mot de passe juste hors réseau ; haché, 5 min, 5 essais, usage unique ; n'ouvre aucune route | `DefiSecondFacteur` |
| Journal des accès | Connexions, refus, second facteur, enrôlement, déconnexion, rôles retirés par l'annuaire, en ajout seul (10_securite §4) | `JournalAcces`, `EvenementAcces` |
| Génération (de session) | Compteur du compte local incrémenté à chaque définition du mot de passe ; une session d'une génération antérieure est refusée | `EtatCompteLocal.generation` |
| Verrou optimiste | Détection d'une édition concurrente sans bloquer la lecture : l'écriture n'aboutit que sur la version lue (EF-03, ADR 0040) | `ETag` / `If-Match`, `UPDATE … WHERE version = :lue` |
| Version d'agrégat | Numéro d'une donnée modifiable : 0 à la création, +1 à chaque modification enregistrée ; publiée en `ETag` | `VersionAgregat` |
| Révision | Version courante d'une donnée, avec son auteur (sujet) et l'instant de son enregistrement | `Revision` |
| Modification (versionnée) | Demande de changement préparée sur une version lue, par une personne, à un instant donné par l'horloge | `Modification` |
| Modification concurrente | Écriture refusée parce qu'une autre personne a enregistré une version depuis la lecture : 409 qui nomme l'auteur et l'instant de la version courante | `ModificationConcurrente` (`commun.conflit.modification-concurrente`) |
| Annuaire des auteurs | Correspondance, dans un tenant, entre le sujet d'une personne et son nom affiché, pour nommer l'auteur d'une version ; jamais hors du tenant | port `AnnuaireAuteurs` (`identite`) |

## Plateforme

| Terme | Définition | Dans le code |
|---|---|---|
| Tenant | Organisation cliente, frontière de sécurité et de configuration (ex. Santé Québec — CISSS de la Côte-Nord) | `Locataire`, `LocataireId` |
| Permission | Capacité élémentaire définie par le logiciel (`patient.lire`) | chaînes déclarées dans `ReglesAcces…` |
| Rôle | Ensemble de permissions défini par le tenant | `ROLE` (MCD) |
| Catalogue | Liste de valeurs administrable et versionnée par tenant | `CATALOGUE`, `VALEUR_CATALOGUE` (MCD) |
| Retrait (d'une valeur) | Fin définitive et datée de la période d'effet d'une valeur de catalogue ; la valeur reste dans l'historique | `ValeurCatalogue.retirer` |
| Suspension (d'une valeur) | Mise de côté réversible et non datée d'une valeur : elle n'est plus proposée dans les listes de choix, les données existantes restent intactes ; contraire : réactivation | `ValeurCatalogue.suspendre`, `reactiver` |
| Disponibilité | État d'une valeur pour les nouvelles saisies : proposée ou suspendue | `Disponibilite` (`PROPOSEE`, `SUSPENDUE`) |
| Politique (de validation) | Stratégie du code choisie par la configuration d'un type | `Politique…` |
| Empreinte | HMAC de la valeur normalisée, pour rechercher sans déchiffrer | `Empreinte` |
| Masque | Affichage partiel d'une valeur (`••••••286`) | `ValeurMasquee` |
| Gabarit d'amorçage | Valeurs de départ appliquées à la création d'un tenant, modifiables | contexte Liquibase `demo` en local |
| Portée du tenant | Déclaration `app.locataire_id` par transaction, comparée par la RLS | `PorteeLocataire` |
