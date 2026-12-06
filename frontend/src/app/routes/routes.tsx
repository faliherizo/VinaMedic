import { Link, Navigate, Outlet, useMatches, type RouteObject } from "react-router";
import { useEstOperateurPlateforme } from "../../commun/ui/composant/useEstOperateurPlateforme";
import { BoutonDeconnexion } from "../../identite/ui/composant/BoutonDeconnexion";
import { cleAide } from "../../configuration/domaine/regle/aide";
import { BoutonAide } from "../../configuration/ui/composant/BoutonAide";
import { PageAide } from "../../configuration/ui/page/PageAide";
import { PageAidesTenant } from "../../configuration/ui/page/PageAidesTenant";
import { GardeSession } from "../../commun/ui/composant/GardeSession";
import { PageConnexion } from "../../identite/ui/page/PageConnexion";
import { PageRetourOrganisation } from "../../identite/ui/page/PageRetourOrganisation";
import { PageMotDePasseOublie } from "../../identite/ui/page/PageMotDePasseOublie";
import { PageReinitialisationMotDePasse } from "../../identite/ui/page/PageReinitialisationMotDePasse";
import { RenouvellementSession } from "../../identite/ui/composant/RenouvellementSession";
import { useTranslation } from "react-i18next";
import { NavigationPrincipale, type GroupeNavigation } from "../../commun/ui/composant/NavigationPrincipale";
import { useMenuPrincipal } from "../../commun/ui/composant/useMenuPrincipal";
import { PageIntrouvable } from "../../commun/ui/page/PageIntrouvable";
import { PageTableauDeBord } from "../../commun/ui/page/PageTableauDeBord";
import { PageVitrine } from "../../commun/ui/page/PageVitrine";
import { IndicateurConnecteursActifs, IndicateurExceptions } from "../../integration/ui/composant/IndicateursIntegration";
import { PageJournal } from "../../audit/ui/page/PageJournal";
import { IndicateursConfigures } from "../../configuration/ui/composant/IndicateursConfigures";
import { usePermissions } from "../../configuration/ui/composant/usePermissions";
import { PageFormulaires } from "../../configuration/ui/page/PageFormulaires";
import { PageParametresTableauDeBord } from "../../configuration/ui/page/PageParametresTableauDeBord";
import { PageAcces } from "../../identite/ui/page/PageAcces";
import { PageAnnuaire } from "../../identite/ui/page/PageAnnuaire";
import { PageJournalAcces } from "../../identite/ui/page/PageJournalAcces";
import { PageSecondFacteur } from "../../identite/ui/page/PageSecondFacteur";
import { PageIntegration } from "../../integration/ui/page/PageIntegration";
import { PageMigration } from "../../integration/ui/page/PageMigration";
import { PageLaboratoire } from "../../laboratoire/ui/page/PageLaboratoire";
import { PageAntimicrobiens } from "../../pharmacie/ui/page/PageAntimicrobiens";
import { PageAlertes } from "../../decision/ui/page/PageAlertes";
import { PageReglesDepistage } from "../../decision/ui/page/PageReglesDepistage";
import { PageAntibioprophylaxie } from "../../decision/ui/page/PageAntibioprophylaxie";
import { PageChirurgiesUsager } from "../../decision/ui/page/PageChirurgiesUsager";
import { SectionAlertesUsager } from "../../decision/ui/composant/SectionAlertesUsager";
import { PageInterventions } from "../../intervention/ui/page/PageInterventions";
import { PageDepotsNotes } from "../../intervention/ui/page/PageDepotsNotes";
import { PageModelesNotes } from "../../intervention/ui/page/PageModelesNotes";
import { PageNotesIntervention } from "../../intervention/ui/page/PageNotesIntervention";
import { PageRapports } from "../../rapport/ui/page/PageRapports";
import { PageModelesRapport } from "../../rapport/ui/page/PageModelesRapport";
import { LienInterventionsUsager } from "../../intervention/ui/composant/LienInterventionsUsager";
import { SectionAdministrations } from "../../pharmacie/ui/composant/SectionAdministrations";
import { SectionAntibiogrammes } from "../../microbiologie/ui/composant/SectionAntibiogrammes";
import { DatesPrelevementUsager } from "../../microbiologie/ui/composant/DatesPrelevementUsager";
import { PageConsommation } from "../../consommation/ui/page/PageConsommation";
import { SectionAntibiotiquesInfection } from "../../consommation/ui/composant/SectionAntibiotiquesInfection";
import { PageAntibiogrammeCumule } from "../../microbiologie/ui/page/PageAntibiogrammeCumule";
import { SectionLigneTemps } from "../../suivi/ui/composant/SectionLigneTemps";
import { SectionSuiviUsager } from "../../suivi/ui/composant/SectionSuiviUsager";
import { PageListesTravail } from "../../suivi/ui/page/PageListesTravail";
import { SectionParcours } from "../../parcours/ui/composant/SectionParcours";
import { PageInstallations } from "../../organisation/ui/page/PageInstallations";
import { PageFichePatient } from "../../patient/ui/page/PageFichePatient";
import { PageReadmissions } from "../../parcours/ui/page/PageReadmissions";
import { PageSejours } from "../../parcours/ui/page/PageSejours";
import { PageParametresPatient } from "../../patient/ui/page/PageParametresPatient";
import { PageRecherchePatients } from "../../patient/ui/page/PageRecherchePatients";
import { PageEvenementSecurite } from "../../incident/ui/page/PageEvenementSecurite";
import { PageSecurite } from "../../incident/ui/page/PageSecurite";
import { PageLocataire } from "../../locataire/ui/page/PageLocataire";
import { PageLocataires } from "../../locataire/ui/page/PageLocataires";
import { PageFacturation } from "../../locataire/ui/page/PageFacturation";
import { PageOffres } from "../../locataire/ui/page/PageOffres";
import { PageErreurInattendue } from "../../commun/ui/page/PageErreurInattendue";
import { PagePreuves } from "../../audit/ui/page/PagePreuves";
import { PagePortabilite } from "../../portabilite/ui/page/PagePortabilite";
import { PageArchives } from "../../retention/ui/page/PageArchives";
import { PageRetention } from "../../retention/ui/page/PageRetention";
import { PageNotifications } from "../../notification/ui/page/PageNotifications";
import { PageCatalogues } from "../../referentiel/ui/page/PageCatalogues";
import { PageTypesIdentifiant } from "../../referentiel/ui/page/PageTypesIdentifiant";

/** Groupes de la barre latérale, dans l'ordre des maquettes (UI-01 à UI-16) : seules les vues livrées y figurent. */
const GROUPES: readonly GroupeNavigation[] = [
  { cle: "ensemble", liens: [{ chemin: "/", libelle: "tableauDeBord" }, { chemin: "/aide", libelle: "aide" }] },
  { cle: "compte", liens: [{ chemin: "/compte/second-facteur", libelle: "secondFacteur" }] },
  { cle: "plateforme", liens: [{ chemin: "/plateforme/locataires", libelle: "locataires", permission: "plateforme.locataires.lire" },
    { chemin: "/plateforme/offres", libelle: "offres", permission: "plateforme.offres.lire" },
    { chemin: "/plateforme/facturation", libelle: "facturation", permission: "plateforme.facturation.lire" }] },
  { cle: "patients", liens: [{ chemin: "/patients", libelle: "patients", permission: "patient.lire" },
    { chemin: "/parcours/sejours", libelle: "sejours", permission: "parcours.lire" },
    { chemin: "/parcours/readmissions", libelle: "readmissions", permission: "parcours.lire" }] },
  { cle: "antibiogouvernance", liens: [{ chemin: "/antibiogouvernance/alertes", libelle: "alertes", permission: "decision.alertes.lire" },
    { chemin: "/listes-travail", libelle: "listesTravail", permission: "suivi.listes-travail.gerer" },
    { chemin: "/antibiogouvernance/antibioprophylaxie", libelle: "antibioprophylaxie", permission: "decision.prophylaxie.lire" },
    { chemin: "/antibiogouvernance/interventions", libelle: "interventions", permission: "intervention.lire" },
    { chemin: "/consommation", libelle: "consommation", permission: "consommation.lire" },
    { chemin: "/microbiologie/antibiogramme-cumule", libelle: "antibiogrammeCumule", permission: "microbiologie.cumul.lire" },
    { chemin: "/rapports", libelle: "rapports", permission: "rapport.executer" }] },
  { cle: "interoperabilite", liens: [{ chemin: "/administration/integration", libelle: "integration", permission: "integration.lire" },
    { chemin: "/administration/laboratoire", libelle: "laboratoire", permission: "laboratoire.lire" },
    { chemin: "/administration/migration", libelle: "migration", permission: "integration.migrer" },
    { chemin: "/administration/depots-notes", libelle: "depotsNotes", permission: "intervention.depot.administrer" }] },
  { cle: "configuration", liens: [{ chemin: "/administration/catalogues", libelle: "catalogues", permission: "referentiel.lire" },
    { chemin: "/administration/types-identifiant", libelle: "typesIdentifiant", permission: "referentiel.lire" },
    { chemin: "/administration/modeles-notes", libelle: "modelesNotes", permission: "intervention.modele.administrer" },
    { chemin: "/administration/modeles-rapport", libelle: "modelesRapport", permission: "rapport.modeles.administrer" },
    { chemin: "/administration/antimicrobiens", libelle: "antimicrobiens", permission: "pharmacie.lire" },
    { chemin: "/administration/regles-depistage", libelle: "reglesDepistage",
      permissions: ["decision.regles.administrer", "decision.regles.approuver"] },
    { chemin: "/administration/patients", libelle: "parametresPatients", permission: "patient.lire" },
    { chemin: "/administration/formulaires", libelle: "formulaires", permission: "configuration.administrer" },
    { chemin: "/administration/aides", libelle: "aidesTenant", permission: "configuration.administrer" }] },
  { cle: "administration", liens: [{ chemin: "/administration/acces", libelle: "acces", permission: "identite.lire" },
    { chemin: "/administration/annuaire", libelle: "annuaire", permission: "identite.lire" },
    { chemin: "/administration/journal-acces", libelle: "journalAcces", permission: "identite.administrer" },
    { chemin: "/administration/installations", libelle: "installations", permission: "organisation.lire" }, { chemin: "/administration/journal", libelle: "journal", permission: "audit.configuration.lire" },
    { chemin: "/administration/tableau-de-bord", libelle: "tableauDeBordTenant", permission: "configuration.administrer" },
    { chemin: "/administration/notifications", libelle: "notifications", permission: "notification.administrer" },
    { chemin: "/administration/retention", libelle: "retention", permission: "retention.administrer" },
    { chemin: "/administration/archives", libelle: "archives", permission: "retention.archives.lire" },
    { chemin: "/administration/portabilite", libelle: "portabilite", permission: "portabilite.exporter" },
    { chemin: "/administration/preuves", libelle: "preuves", permission: "audit.consultations.lire" },
    { chemin: "/administration/securite", libelle: "securite", permission: "securite.evenements.gerer" }] },
];

/** Indicateurs du code (MT-06 a, règle 3) : le tenant en choisit et en ordonne, les permissions de l'utilisateur filtrent. */
const INDICATEURS = { EXCEPTIONS: <IndicateurExceptions />, CONNECTEURS_ACTIFS: <IndicateurConnecteursActifs /> };

/** Repères d'une route pour le fil d'Ariane : groupe de navigation, libellé de la vue, clé d'aide si elle diffère de la vue (MT-11, H-1). */
interface Reperes {
  readonly groupe: string;
  readonly vue: string;
  readonly aide?: string;
}

/** Seules les routes de ce fichier portent un `handle`, toujours des repères. */
function estReperes(valeur: unknown): valeur is Reperes {
  return valeur !== undefined;
}

/** Fil d'Ariane des maquettes : Accueil / groupe / vue courante (annoncée par `aria-current`). */
function FilAriane() {
  const { t } = useTranslation();
  const reperes = useMatches().map((correspondance) => correspondance.handle).filter(estReperes).at(-1);
  if (reperes === undefined) return null;
  return (
    <nav aria-label={t("application.filAriane")} className="fil-ariane">
      <ol>
        <li><Link to="/">{t("application.accueil")}</Link></li>
        <li>{t(`application.groupe.${reperes.groupe}`)}</li>
        <li aria-current="page">{t(`application.${reperes.vue}`)}</li>
      </ol>
    </nav>
  );
}

/**
 * Gabarit des maquettes : bandeau (bouton « Menu »), barre latérale à sous-menus repliables, fil d'Ariane et contenu. Tout reste
 * dans le flux (aucun élément fixe ni collant) : sous 1024 px, la navigation repliée se déplie au-dessus du contenu.
 */
/**
 * Seuls les liens permis à l'utilisateur (MT-06 a, règle 2) ; un groupe sans lien permis disparaît. Un opérateur de la plateforme
 * ne voit que la console (MT-01 bis, règle 1).
 */
function groupesPermis(permissions: ReadonlySet<string> | null, estPlateforme: boolean): readonly GroupeNavigation[] {
  const estPermis = (permission: string | undefined) => (estPlateforme
    ? permission?.startsWith("plateforme.") === true && permissions?.has(permission) === true
    : permission === undefined || permissions?.has(permission) === true);
  const lienPermis = (lien: GroupeNavigation["liens"][number]) => (lien.permissions === undefined ? estPermis(lien.permission)
    : lien.permissions.some(estPermis));
  return GROUPES.map((groupe) => ({ ...groupe, liens: groupe.liens.filter(lienPermis) }))
    .filter((groupe) => groupe.liens.length > 0);
}

/**
 * Antimicrobiens (VM-01) : écritures proposées seulement avec `pharmacie.administrer`, reprises (VM-01-R) avec
 * `pharmacie.reprendre` (le serveur refuse de toute façon).
 */
function Antimicrobiens() {
  const permissions = usePermissions();
  return <PageAntimicrobiens peutAdministrer={permissions?.has("pharmacie.administrer") === true}
    peutReprendre={permissions?.has("pharmacie.reprendre") === true} />;
}

/** Alertes (VM-10) : actions proposées seulement avec `decision.alertes.traiter` (le serveur refuse de toute façon). */
function Alertes() {
  const permissions = usePermissions();
  return <PageAlertes peutTraiter={permissions?.has("decision.alertes.traiter") === true}
    peutIntervenir={permissions?.has("intervention.creer") === true && permissions.has("decision.alertes.traiter")} />;
}

/** Notes d'une intervention (VM-13) : rédiger, signer et imprimer selon les permissions de la personne. */
function NotesIntervention() {
  const permissions = usePermissions();
  return <PageNotesIntervention peutRediger={permissions?.has("intervention.note.rediger") === true}
    peutSigner={permissions?.has("intervention.note.signer") === true} peutImprimer={permissions?.has("intervention.note.imprimer") === true} />;
}

/** Interventions (VM-12) : consignation avec `intervention.creer`, suivi et correction avec `intervention.modifier`. */
function Interventions() {
  const permissions = usePermissions();
  return <PageInterventions peutConsigner={permissions?.has("intervention.creer") === true}
    peutModifier={permissions?.has("intervention.modifier") === true} />;
}

/** Règles de dépistage (VM-10) : rédaction avec `decision.regles.administrer`, décision avec `decision.regles.approuver`. */
function ReglesDepistage() {
  const permissions = usePermissions();
  return <PageReglesDepistage peutAdministrer={permissions?.has("decision.regles.administrer") === true}
    peutApprouver={permissions?.has("decision.regles.approuver") === true} />;
}

/** Annuaire et second facteur (VM-06) : écritures proposées seulement avec `identite.administrer` (le serveur refuse de toute façon). */
function Annuaire() {
  const permissions = usePermissions();
  return <PageAnnuaire peutAdministrer={permissions?.has("identite.administrer") === true} />;
}

/** Antibiogramme cumulé (VM-14) : export et paramètres proposés seulement avec leur permission (le serveur refuse de toute façon). */
function AntibiogrammeCumule() {
  const permissions = usePermissions();
  return <PageAntibiogrammeCumule peutExporter={permissions?.has("microbiologie.cumul.exporter") === true}
    peutParametrer={permissions?.has("microbiologie.cumul.parametrer") === true} />;
}

/**
 * Antibiotiques avant et pendant l'infection (VM-07) : avec `microbiologie.lire`, les dates de prélèvement des antibiogrammes de
 * l'usager sont proposées comme date de l'épisode ; sans elle, la date se saisit seule.
 */
function AntibiotiquesInfection({ estAvecPrelevements }: { readonly estAvecPrelevements: boolean }) {
  if (!estAvecPrelevements) return <SectionAntibiotiquesInfection datesProposees={[]} />;
  return <DatesPrelevementUsager>{(dates) => <SectionAntibiotiquesInfection datesProposees={dates} />}</DatesPrelevementUsager>;
}

/**
 * Sections de la fiche usager composées ici (un module n'en importe jamais un autre) : parcours, antibiotiques
 * administrés avec `pharmacie.administration.lire` (VM-04), antibiogrammes avec `microbiologie.lire` (VM-05), ligne du temps
 * avec `suivi.ligne-temps.lire` (VM-08), antibiotiques avant et pendant l'infection avec `consommation.usager.lire` (VM-07), suivi
 * de l'usager avec `suivi.listes-travail.gerer` ou `suivi.suivis.transferer` (VM-09), antibioprophylaxie chirurgicale avec
 * `decision.prophylaxie.lire` (VM-11 ; saisie avec `decision.prophylaxie.saisir`).
 */
function ComplementsFichePatient() {
  const permissions = usePermissions();
  const avecAdministrations = permissions?.has("pharmacie.administration.lire") === true;
  const avecAntibiogrammes = permissions?.has("microbiologie.lire") === true;
  const avecAntibiotiquesInfection = permissions?.has("consommation.usager.lire") === true;
  return (
    <>
      <SectionParcours />
      <AlertesDeLUsager permissions={permissions} />
      {avecAdministrations && <SectionAdministrations />}
      {permissions?.has("suivi.ligne-temps.lire") === true && <SectionLigneTemps />}
      <SuiviFichePatient />
      {avecAntibiogrammes && <SectionAntibiogrammes />}
      {avecAntibiotiquesInfection && <AntibiotiquesInfection estAvecPrelevements={avecAntibiogrammes} />}
      <ProphylaxieUsager permissions={permissions} />
      <InterventionsDeLUsager />
    </>
  );
}

/** Suivi de l'usager (VM-09) : ajout à une liste avec `suivi.listes-travail.gerer`, prise en charge et transfert avec `suivi.suivis.transferer`. */
function SuiviFichePatient() {
  const permissions = usePermissions();
  const peutGerer = permissions?.has("suivi.listes-travail.gerer") === true;
  const peutTransferer = permissions?.has("suivi.suivis.transferer") === true;
  return peutGerer || peutTransferer ? <SectionSuiviUsager peutGerer={peutGerer} peutTransferer={peutTransferer} /> : null;
}

/** Antibioprophylaxie chirurgicale de l'usager (VM-11) : lecture avec `decision.prophylaxie.lire`, saisie avec `.saisir`. */
function ProphylaxieUsager({ permissions }: { readonly permissions: ReturnType<typeof usePermissions> }) {
  if (permissions?.has("decision.prophylaxie.lire") !== true) return null;
  return <PageChirurgiesUsager peutSaisir={permissions.has("decision.prophylaxie.saisir")} />;
}

/** Alertes ouvertes de l'usager (VM-27), avec `decision.alertes.lire`. */
function AlertesDeLUsager({ permissions }: { readonly permissions: ReturnType<typeof usePermissions> }) {
  return permissions?.has("decision.alertes.lire") === true ? <SectionAlertesUsager /> : null;
}

/** Lien vers les interventions de l'usager (VM-12), avec « intervention.lire ». */
function InterventionsDeLUsager() {
  const permissions = usePermissions();
  return permissions?.has("intervention.lire") === true ? <LienInterventionsUsager /> : null;
}

/** Intégration : le rejeu d'un message en exception est proposé seulement avec `integration.administrer` (VM-04). */
function Integration() {
  const permissions = usePermissions();
  return <PageIntegration peutAdministrer={permissions?.has("integration.administrer") === true} />;
}

/** Accueil selon la portée : tableau de bord du tenant, ou console pour un opérateur de la plateforme (MT-01 bis, CA-1). */
function Accueil() {
  if (useEstOperateurPlateforme()) return <Navigate to="/plateforme/locataires" replace />;
  return <PageTableauDeBord indicateurs={<IndicateursConfigures catalogue={INDICATEURS} />} />;
}

function Gabarit() {
  const { t } = useTranslation();
  const menu = useMenuPrincipal();
  const permissions = usePermissions();
  const estPlateforme = useEstOperateurPlateforme();
  return (
    <>
      <a className="lien-evitement" href="#contenu">{t("application.allerAuContenu")}</a>
      <header className="bandeau">
        <button type="button" className="bascule-menu" aria-expanded={menu.estOuvert} aria-controls="navigation-principale"
          onClick={menu.basculer}>
          <span className="icone-menu" aria-hidden="true" />
          {t("application.menu")}
        </button>
        <p>{t("application.titre")}</p>
        <AideEcranCourant />
        <BoutonDeconnexion />
      </header>
      <RenouvellementSession />
      <div className={menu.estOuvert ? "cadre" : "cadre cadre-replie"}>
        {menu.estOuvert && <NavigationPrincipale id="navigation-principale" groupes={groupesPermis(permissions, estPlateforme)} onNaviguer={menu.apresNavigation} />}
        <div className="contenu" id="contenu" tabIndex={-1}>
          <FilAriane />
          <Outlet />
        </div>
      </div>
    </>
  );
}

const reperes = (groupe: string, vue: string, aide?: string): Reperes => (aide === undefined ? { groupe, vue } : { groupe, vue, aide });

/** Aide de l'écran courant (MT-11, règle 1) : la clé vient des repères de la route affichée. */
function AideEcranCourant() {
  const courants = useMatches().map((correspondance) => correspondance.handle).filter(estReperes).at(-1);
  return courants === undefined ? null : <BoutonAide key={cleAide(courants)} cle={cleAide(courants)} />;
}

/** Clés d'aide de toutes les routes de l'application, dans l'ordre des routes (aide de la page d'aide et des compléments). */
function clesDesRoutes(): readonly string[] {
  return [...new Set(routes.flatMap((route) => [route, ...(route.children ?? [])]).map((route) => route.handle as unknown)
    .filter((handle): handle is Reperes => handle !== undefined && handle !== null).map(cleAide))];
}

/** Compléments du tenant : toutes les clés d'aide des routes (écran connu ou orphelin, règle 5), lues au rendu. */
function AidesDeLOrganisation() {
  return <PageAidesTenant cles={clesDesRoutes()} />;
}

/** Page « Aide » : seuls les écrans dont le lien de menu est permis (même filtre que la navigation, MT-11 règle 7). */
function AideDesEcransPermis() {
  const permissions = usePermissions();
  const estPlateforme = useEstOperateurPlateforme();
  const parChemin = new Map(routes.flatMap((route) => route.children ?? []).filter((route) => route.path !== undefined && route.handle !== undefined)
    .map((route) => [route.path, cleAide(route.handle as Reperes)]));
  const cles = groupesPermis(permissions, estPlateforme).flatMap((groupe) => groupe.liens)
    .map((lien) => parChemin.get(lien.chemin)).filter((cle): cle is string => cle !== undefined);
  return <PageAide cles={[...new Set(cles)]} />;
}

export const routes: RouteObject[] = [
  { path: "/vitrine", element: <PageVitrine />, errorElement: <PageErreurInattendue /> },
  { path: "/connexion", element: <PageConnexion />, errorElement: <PageErreurInattendue /> },
  { path: "/connexion/organisation", element: <PageRetourOrganisation />, errorElement: <PageErreurInattendue /> },
  { path: "/connexion/mot-de-passe-oublie", element: <PageMotDePasseOublie />, errorElement: <PageErreurInattendue /> },
  { path: "/connexion/reinitialisation", element: <PageReinitialisationMotDePasse />, errorElement: <PageErreurInattendue /> },
  {
    element: <GardeSession><Gabarit /></GardeSession>,
    errorElement: <PageErreurInattendue />,
    children: [
      { path: "/", element: <Accueil />, handle: reperes("ensemble", "tableauDeBord") },
      { path: "/patients", element: <PageRecherchePatients />, handle: reperes("patients", "patients") },
      { path: "/patients/:id", element: <PageFichePatient complements={<ComplementsFichePatient />} />, handle: reperes("patients", "patients", "patientsFiche") },
      { path: "/parcours/sejours", element: <PageSejours />, handle: reperes("patients", "sejours") },
      { path: "/parcours/readmissions", element: <PageReadmissions />, handle: reperes("patients", "readmissions") },
      { path: "/consommation", element: <PageConsommation />, handle: reperes("antibiogouvernance", "consommation") },
      { path: "/microbiologie/antibiogramme-cumule", element: <AntibiogrammeCumule />, handle: reperes("antibiogouvernance", "antibiogrammeCumule") },
      { path: "/administration/patients", element: <PageParametresPatient />, handle: reperes("configuration", "parametresPatients") },
      { path: "/administration/types-identifiant", element: <PageTypesIdentifiant />, handle: reperes("configuration", "typesIdentifiant") },
      { path: "/administration/installations", element: <PageInstallations />, handle: reperes("administration", "installations") },
      { path: "/administration/catalogues", element: <PageCatalogues />, handle: reperes("configuration", "catalogues") },
      { path: "/administration/antimicrobiens", element: <Antimicrobiens />, handle: reperes("configuration", "antimicrobiens") },
      { path: "/administration/regles-depistage", element: <ReglesDepistage />, handle: reperes("configuration", "reglesDepistage") },
      { path: "/antibiogouvernance/alertes", element: <Alertes />, handle: reperes("antibiogouvernance", "alertes") },
      { path: "/listes-travail", element: <PageListesTravail />, handle: reperes("antibiogouvernance", "listesTravail") },
      { path: "/antibiogouvernance/antibioprophylaxie", element: <PageAntibioprophylaxie />,
        handle: reperes("antibiogouvernance", "antibioprophylaxie") },
      { path: "/antibiogouvernance/interventions", element: <Interventions />, handle: reperes("antibiogouvernance", "interventions") },
      { path: "/antibiogouvernance/interventions/:id/notes", element: <NotesIntervention />,
        handle: reperes("antibiogouvernance", "notesIntervention") },
      { path: "/administration/modeles-notes", element: <PageModelesNotes />, handle: reperes("configuration", "modelesNotes") },
      { path: "/administration/depots-notes", element: <PageDepotsNotes />, handle: reperes("interoperabilite", "depotsNotes") },
      { path: "/rapports", element: <PageRapports />, handle: reperes("antibiogouvernance", "rapports") },
      { path: "/administration/modeles-rapport", element: <PageModelesRapport />, handle: reperes("configuration", "modelesRapport") },
      { path: "/administration/acces", element: <PageAcces />, handle: reperes("administration", "acces") },
      { path: "/administration/annuaire", element: <Annuaire />, handle: reperes("administration", "annuaire") },
      { path: "/administration/journal-acces", element: <PageJournalAcces />, handle: reperes("administration", "journalAcces") },
      { path: "/compte/second-facteur", element: <PageSecondFacteur />, handle: reperes("compte", "secondFacteur") },
      { path: "/administration/integration", element: <Integration />, handle: reperes("interoperabilite", "integration") },
      { path: "/administration/laboratoire", element: <PageLaboratoire />, handle: reperes("interoperabilite", "laboratoire") },
      { path: "/administration/journal", element: <PageJournal />, handle: reperes("administration", "journal") },
      { path: "/administration/formulaires", element: <PageFormulaires />, handle: reperes("configuration", "formulaires") },
      { path: "/administration/tableau-de-bord", element: <PageParametresTableauDeBord />, handle: reperes("administration", "tableauDeBordTenant") },
      { path: "/administration/notifications", element: <PageNotifications />, handle: reperes("administration", "notifications") },
      { path: "/administration/retention", element: <PageRetention />, handle: reperes("administration", "retention") },
      { path: "/administration/archives", element: <PageArchives />, handle: reperes("administration", "archives") },
      { path: "/administration/migration", element: <PageMigration />, handle: reperes("interoperabilite", "migration") },
      { path: "/administration/portabilite", element: <PagePortabilite />, handle: reperes("administration", "portabilite") },
      { path: "/administration/preuves", element: <PagePreuves />, handle: reperes("administration", "preuves") },
      { path: "/administration/securite", element: <PageSecurite />, handle: reperes("administration", "securite") },
      { path: "/administration/securite/:id", element: <PageEvenementSecurite />, handle: reperes("administration", "securite", "evenementSecurite") },
      { path: "/plateforme/locataires", element: <PageLocataires />, handle: reperes("plateforme", "locataires") },
      { path: "/plateforme/locataires/:id", element: <PageLocataire />, handle: reperes("plateforme", "locataires", "locataire") },
      { path: "/plateforme/offres", element: <PageOffres />, handle: reperes("plateforme", "offres") },
      { path: "/plateforme/facturation", element: <PageFacturation />, handle: reperes("plateforme", "facturation") },
      { path: "/aide", element: <AideDesEcransPermis />, handle: reperes("ensemble", "aide") },
      { path: "/administration/aides", element: <AidesDeLOrganisation />, handle: reperes("configuration", "aidesTenant") },
      { path: "*", element: <PageIntrouvable /> },
    ],
  },
];
