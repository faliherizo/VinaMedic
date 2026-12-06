import ecrans from "../donnees/ecrans.json" with { type: "json" };
import mt01 from "../donnees/mt01-locataires.json" with { type: "json" };
import mt03 from "../donnees/mt03-installations.json" with { type: "json" };
import mt04 from "../donnees/mt04-catalogues.json" with { type: "json" };
import mt07 from "../donnees/mt07-acces.json" with { type: "json" };
import st01 from "../donnees/st01-messages.json" with { type: "json" };
import st01bis from "../donnees/st01bis-resultats.json" with { type: "json" };
import st04 from "../donnees/st04-parcours.json" with { type: "json" };
import st13bis from "../donnees/st13bis-sexe.json" with { type: "json" };
import st14 from "../donnees/st14-authentification.json" with { type: "json" };
import st16 from "../donnees/st16-sejours.json" with { type: "json" };
import mt05 from "../donnees/mt05-journal.json" with { type: "json" };
import mt06 from "../donnees/mt06-tableau-de-bord.json" with { type: "json" };
import mt06b from "../donnees/mt06b-formulaires.json" with { type: "json" };
import mt08 from "../donnees/mt08-notifications.json" with { type: "json" };
import mt08b from "../donnees/mt08b-retention.json" with { type: "json" };
import mt08c from "../donnees/mt08c-archivage.json" with { type: "json" };
import mt11 from "../donnees/mt11-aide.json" with { type: "json" };
import st15 from "../donnees/st15-mllp.json" with { type: "json" };
import eft006 from "../donnees/eft006-multi-tenant.json" with { type: "json" };
import st18 from "../donnees/st18-readmissions.json" with { type: "json" };
import mt09 from "../donnees/mt09-export.json" with { type: "json" };
import mt09b from "../donnees/mt09b-destruction.json" with { type: "json" };
import mt09c from "../donnees/mt09c-preuves.json" with { type: "json" };
import mt01bis from "../donnees/mt01bis-console.json" with { type: "json" };
import st12a from "../donnees/st12a-securite.json" with { type: "json" };
import mt02ter from "../donnees/mt02ter-connexion.json" with { type: "json" };
import ef012 from "../donnees/ef012-sources.json" with { type: "json" };
import ef014 from "../donnees/ef014-droits.json" with { type: "json" };
import ef020 from "../donnees/ef020-recherche.json" with { type: "json" };
import ef027 from "../donnees/ef027-sensibilite.json" with { type: "json" };
import mt10a from "../donnees/mt10a-modules.json" with { type: "json" };
import mt10b from "../donnees/mt10b-offres.json" with { type: "json" };
import mt12a from "../donnees/mt12a-fournisseur.json" with { type: "json" };
import mt10c from "../donnees/mt10c-facturation.json" with { type: "json" };
import st10 from "../donnees/st10-migration.json" with { type: "json" };
import st13 from "../donnees/st13-patients.json" with { type: "json" };
import ef025 from "../donnees/ef025-recherche-identifiant.json" with { type: "json" };
import a410 from "../donnees/a410-sejours-duree.json" with { type: "json" };
import st20 from "../donnees/st20-sejours-profil.json" with { type: "json" };
import ef023 from "../donnees/ef023-patient-refus.json" with { type: "json" };
import ef004 from "../donnees/ef004-parcours-refus.json" with { type: "json" };
import ef012r from "../donnees/ef012-referentiels-refus.json" with { type: "json" };
import vm01 from "../donnees/vm01-antimicrobiens.json" with { type: "json" };
import vm01r from "../donnees/vm01r-reprise.json" with { type: "json" };
import ef003 from "../donnees/ef003-edition-concurrente.json" with { type: "json" };
import vm02 from "../donnees/vm02-connexion-locale.json" with { type: "json" };
import vm06 from "../donnees/vm06-ldaps-mfa.json" with { type: "json" };
import vm04 from "../donnees/vm04-administrations.json" with { type: "json" };
import vm05 from "../donnees/vm05-antibiogrammes.json" with { type: "json" };
import vm10 from "../donnees/vm10-alertes.json" with { type: "json" };
import vm12 from "../donnees/vm12-interventions.json" with { type: "json" };
import vm13 from "../donnees/vm13-notes.json" with { type: "json" };
import vm13c from "../donnees/vm13c-depots.json" with { type: "json" };
import vm13d from "../donnees/vm13d-signature.json" with { type: "json" };
import vm13e from "../donnees/vm13e-vinasign.json" with { type: "json" };
import vm15 from "../donnees/vm15-rapports.json" with { type: "json" };
import vm16 from "../donnees/vm16-correlations.json" with { type: "json" };
import vm18 from "../donnees/vm18-medecin-prescripteur.json" with { type: "json" };
import vm19 from "../donnees/vm19-motif-admission.json" with { type: "json" };
import vm20 from "../donnees/vm20-jeux-messages.json" with { type: "json" };
import vm21 from "../donnees/vm21-journal-acces.json" with { type: "json" };
import vm24 from "../donnees/vm24-programme.json" with { type: "json" };
import vm26 from "../donnees/vm26-filtres-combines.json" with { type: "json" };
import vm27 from "../donnees/vm27-usager-lieu.json" with { type: "json" };
import vm14 from "../donnees/vm14-antibiogramme-cumule.json" with { type: "json" };
import vm07 from "../donnees/vm07-consommation.json" with { type: "json" };
import vm08 from "../donnees/vm08-ligne-du-temps.json" with { type: "json" };
import vm09 from "../donnees/vm09-listes-de-travail.json" with { type: "json" };
import vm11 from "../donnees/vm11-antibioprophylaxie.json" with { type: "json" };

/** Données de test lues depuis JSON et validées au chargement : aucun littéral métier dans les tests (normes §6.2). */
/**
 * Écran contrôlé à chaque largeur ; `estAvecAide` : bouton « Aide » du bandeau (toute page sous session, MT-11) ; `aidePublique` :
 * résumé de l'aide repliée d'un écran public (VM-22), `null` sans elle.
 */
export interface Ecran {
  readonly nom: string; readonly chemin: string; readonly titre: string; readonly estAvecAide: boolean; readonly aidePublique: string | null;
}
export interface IdentifiantGabarit {
  readonly codeType: string; readonly libelle: string; readonly gabaritValeur: string; readonly visibles: number;
  readonly installationId?: string;
}
export interface PatientGabarit {
  readonly cas: string; readonly gabaritNom: string; readonly prenom: string; readonly dateNaissance: string;
  readonly identifiants: readonly IdentifiantGabarit[];
}
export interface TypeAttendu { readonly code: string; readonly libelle: string; readonly sensibilite: string; readonly etat: string }

function exiger(condition: boolean, message: string): void {
  if (!condition) throw new Error(`Données E2E invalides : ${message}`);
}

function texte(valeur: unknown, champ: string): string {
  exiger(typeof valeur === "string" && valeur.length > 0, `${champ} doit être un texte non vide`);
  return valeur as string;
}

function valeursAuGabarit(gabarit: string): void {
  exiger(/#/.test(gabarit), `le gabarit « ${gabarit} » doit contenir des # (chiffres générés au tir)`);
}

export const ECRANS: readonly Ecran[] = ecrans.ecrans.map((ecran) => ({
  nom: texte(ecran.nom, "ecrans[].nom"), chemin: texte(ecran.chemin, "ecrans[].chemin"), titre: texte(ecran.titre, "ecrans[].titre"),
  estAvecAide: ecran.aide !== false,
  aidePublique: "aidePublique" in ecran ? texte(ecran.aidePublique, "ecrans[].aidePublique") : null,
}));

const PATIENTS_ST13 = st13.patients.map((patient): PatientGabarit => {
  exiger(patient.identifiants.length === 1, `« ${patient.cas} » : un identifiant par cas de test`);
  patient.identifiants.forEach((identifiant) => { valeursAuGabarit(identifiant.gabaritValeur); });
  exiger(/^\d{4}-\d{2}-\d{2}$/.test(patient.dateNaissance), `dateNaissance de « ${patient.cas} »`);
  return { ...patient, cas: texte(patient.cas, "patients[].cas"), gabaritNom: texte(patient.gabaritNom, "gabaritNom") };
});
const PREMIER_PATIENT = PATIENTS_ST13[0];
exiger(PREMIER_PATIENT !== undefined, "au moins un patient ST-13");

export const ST13 = {
  tenant: texte(st13.tenant, "tenant"),
  tenantVoisin: texte(st13.tenantVoisin, "tenantVoisin"),
  typeVoisin: st13.typeVoisin as Readonly<Record<string, unknown>>,
  premierPatient: PREMIER_PATIENT as PatientGabarit,
  patients: PATIENTS_ST13,
  motif: texte(st13.demasquage.motif, "demasquage.motif"),
  typesAttendus: st13.typesAttendus.map((type): TypeAttendu => ({
    code: texte(type.code, "code"), libelle: texte(type.libelle, "libelle"),
    sensibilite: texte(type.sensibilite, "sensibilite"), etat: texte(type.etat, "etat"),
  })),
};

export interface InstallationGabarit { readonly cas: string; readonly gabaritCode: string; readonly nom: string }

/** Structure fixe (code sans gabarit), réutilisée d'un tir à l'autre. */
function structureFixe(fixe: { code: string; nom: string }, champ: string): void {
  exiger(/^[A-Z0-9][A-Z0-9_-]{0,29}$/.test(fixe.code), `${champ}.code conforme au code de structure`);
  exiger(fixe.nom.trim().length >= 2, `${champ}.nom d'au moins deux caractères`);
}

function structure(gabarit: { gabaritCode: string; nom: string }, champ: string): void {
  valeursAuGabarit(gabarit.gabaritCode);
  exiger(/^[A-Z0-9][A-Z0-9_#-]{0,29}$/.test(gabarit.gabaritCode), `${champ}.gabaritCode conforme au code de structure`);
  exiger(gabarit.nom.trim().length >= 2, `${champ}.nom d'au moins deux caractères`);
}

const INSTALLATIONS_MT03 = mt03.installations.map((installation): InstallationGabarit => {
  structure(installation, "installations[]");
  return { ...installation, cas: texte(installation.cas, "installations[].cas") };
});
const [CREATION, DOUBLON, FERMETURE] = INSTALLATIONS_MT03;
exiger(FERMETURE !== undefined, "au moins trois installations MT-03 (création, doublon, fermeture)");
structure(mt03.unite, "unite");
exiger(/^\d{4}-\d{2}-\d{2}$/.test(mt03.fermeture.date), "fermeture.date au format AAAA-MM-JJ");

export const MT03 = {
  tenant: texte(mt03.tenant, "tenant"),
  tenantVoisin: texte(mt03.tenantVoisin, "tenantVoisin"),
  creation: CREATION as InstallationGabarit,
  doublon: DOUBLON as InstallationGabarit,
  fermeture: FERMETURE as InstallationGabarit,
  unite: mt03.unite,
  dateFermeture: mt03.fermeture.date,
  attendus: {
    active: texte(mt03.attendus.active, "attendus.active"),
    inactive: texte(mt03.attendus.inactive, "attendus.inactive"),
    codeDejaUtilise: texte(mt03.attendus.codeDejaUtilise, "attendus.codeDejaUtilise"),
    installationFermee: texte(mt03.attendus.installationFermee, "attendus.installationFermee"),
  },
};

export interface ValeurGabarit { readonly cas: string; readonly gabaritCode: string; readonly libelle: string }

const DATE = /^\d{4}-\d{2}-\d{2}$/;
valeursAuGabarit(mt04.catalogue.gabaritCode);
exiger(/^[a-z0-9][a-z0-9#-]{0,39}$/.test(mt04.catalogue.gabaritCode), "catalogue.gabaritCode conforme au code de catalogue");
const VALEURS_MT04 = mt04.valeurs.map((valeur): ValeurGabarit => {
  valeursAuGabarit(valeur.gabaritCode);
  exiger(/^[A-Z0-9][A-Z0-9_.#-]{0,39}$/.test(valeur.gabaritCode), `valeurs[].gabaritCode de « ${valeur.cas} »`);
  return { cas: texte(valeur.cas, "valeurs[].cas"), gabaritCode: valeur.gabaritCode, libelle: texte(valeur.libelle, "valeurs[].libelle") };
});
const [PREMIERE_VALEUR, SECONDE_VALEUR] = VALEURS_MT04;
exiger(SECONDE_VALEUR !== undefined, "au moins deux valeurs MT-04 (cible, puis cible de remplacement)");
valeursAuGabarit(mt04.correspondance.gabaritCodeSource);
valeursAuGabarit(mt04.typeInstallation.gabaritCode);
exiger(DATE.test(mt04.retrait.date) && DATE.test(mt04.remplacement.date), "dates de retrait et de remplacement au format AAAA-MM-JJ");
exiger(/^\d{1,4}$/.test(mt04.donneesReference.ordreValeur), "donneesReference.ordreValeur de 0 à 9999");

export const MT04 = {
  tenant: texte(mt04.tenant, "tenant"),
  tenantVoisin: texte(mt04.tenantVoisin, "tenantVoisin"),
  catalogue: { gabaritCode: mt04.catalogue.gabaritCode, libelle: texte(mt04.catalogue.libelle, "catalogue.libelle") },
  premiereValeur: PREMIERE_VALEUR as ValeurGabarit,
  secondeValeur: SECONDE_VALEUR as ValeurGabarit,
  systemeSource: texte(mt04.correspondance.systemeSource, "correspondance.systemeSource"),
  gabaritCodeSource: mt04.correspondance.gabaritCodeSource,
  dateRetrait: mt04.retrait.date,
  dateRemplacement: mt04.remplacement.date,
  typeInstallation: {
    gabaritCode: mt04.typeInstallation.gabaritCode,
    nom: texte(mt04.typeInstallation.nom, "typeInstallation.nom"),
    type: texte(mt04.typeInstallation.type, "typeInstallation.type"),
  },
  donneesReference: {
    libelleCatalogue: texte(mt04.donneesReference.libelleCatalogue, "donneesReference.libelleCatalogue"),
    libelleValeur: texte(mt04.donneesReference.libelleValeur, "donneesReference.libelleValeur"),
    ordreValeur: mt04.donneesReference.ordreValeur,
  },
  attendus: {
    enVigueur: texte(mt04.attendus.enVigueur, "attendus.enVigueur"),
    horsVigueur: texte(mt04.attendus.horsVigueur, "attendus.horsVigueur"),
    valeurDejaUtilisee: texte(mt04.attendus.valeurDejaUtilisee, "attendus.valeurDejaUtilisee"),
    cibleRequise: texte(mt04.attendus.cibleRequise, "attendus.cibleRequise"),
    suspendue: texte(mt04.attendus.suspendue, "attendus.suspendue"),
    dejaSuspendue: texte(mt04.attendus.dejaSuspendue, "attendus.dejaSuspendue"),
  },
};

valeursAuGabarit(mt01.locataire.gabaritCode);
exiger(/^[a-z0-9][a-z0-9#-]{1,39}$/.test(mt01.locataire.gabaritCode), "locataire.gabaritCode conforme au code de tenant");
exiger(mt01.locataire.languesActives.includes("fr-CA"), "locataire.languesActives contient fr-CA");
exiger(mt01.motifSuspension.trim().length >= 10, "motifSuspension d'au moins 10 caractères");

export const MT01 = {
  tenantDemo: texte(mt01.tenantDemo, "tenantDemo"),
  locataire: {
    gabaritCode: mt01.locataire.gabaritCode,
    nom: texte(mt01.locataire.nom, "locataire.nom"),
    languesActives: mt01.locataire.languesActives,
    fuseauHoraire: texte(mt01.locataire.fuseauHoraire, "locataire.fuseauHoraire"),
    administrateurInitial: texte(mt01.locataire.administrateurInitial, "locataire.administrateurInitial"),
  },
  motifSuspension: mt01.motifSuspension,
};

valeursAuGabarit(mt07.role.gabaritCode);
valeursAuGabarit(mt07.utilisateur.gabaritSujet);
exiger(/^[a-z0-9][a-z0-9#-]{1,39}$/.test(mt07.role.gabaritCode), "role.gabaritCode conforme au code de rôle");

export const MT07 = {
  tenant: texte(mt07.tenant, "tenant"),
  role: { gabaritCode: mt07.role.gabaritCode, nom: texte(mt07.role.nom, "role.nom"),
    permission: texte(mt07.role.permission, "role.permission") },
  utilisateur: { gabaritSujet: mt07.utilisateur.gabaritSujet, nomAffiche: texte(mt07.utilisateur.nomAffiche, "utilisateur.nomAffiche") },
  attendus: { actif: texte(mt07.attendus.actif, "attendus.actif"), toutLeTenant: texte(mt07.attendus.toutLeTenant, "attendus.toutLeTenant") },
};

export interface GabaritHl7 { readonly evenement: string; readonly segments: readonly string[] }

function gabaritHl7(gabarit: GabaritHl7, nom: string): GabaritHl7 {
  exiger(/^A\d{2}$/.test(gabarit.evenement), `messages.${nom}.evenement : événement ADT`);
  exiger(gabarit.segments[0]?.startsWith("MSH|") === true && gabarit.segments[0].includes(`ADT^${gabarit.evenement}|{controle}|`),
    `messages.${nom} : MSH en tête, ADT^${gabarit.evenement} et {controle} en MSH-10`);
  exiger(gabarit.segments.some((segment) => segment.startsWith("PV1|") && segment.split("|")[19] === "{visite}"),
    `messages.${nom} : {visite} en PV1-19`);
  return gabarit;
}

structure(st01.installation, "installation");
structure(st01.connecteur, "connecteur");
valeursAuGabarit(st01.patient.gabaritDossier);
valeursAuGabarit(st01.visite.gabaritNumero);
exiger(/^\d{8}$/.test(st01.patient.naissance), "patient.naissance au format HL7 AAAAMMJJ");

/** ST-01 — messages ADT HL7 v2 fictifs, à compléter au tir ({controle}, {dossier}, {visite}, {unite}…). */
export const ST01 = {
  tenant: texte(st01.tenant, "tenant"),
  installation: st01.installation,
  unite: { code: texte(st01.unite.code, "unite.code"), nom: texte(st01.unite.nom, "unite.nom") },
  connecteur: { ...st01.connecteur, systemeSource: texte(st01.connecteur.systemeSource, "connecteur.systemeSource"),
    typeDossier: texte(st01.connecteur.typeDossier, "connecteur.typeDossier"),
    typeProvincial: texte(st01.connecteur.typeProvincial, "connecteur.typeProvincial") },
  patient: st01.patient,
  visite: st01.visite,
  admission: gabaritHl7(st01.messages.admission, "admission"),
  sortie: gabaritHl7(st01.messages.sortie, "sortie"),
  uniteInconnue: texte(st01.uniteInconnue, "uniteInconnue"),
  attendus: { traite: texte(st01.attendus.traite, "attendus.traite"),
    motifUniteInconnue: texte(st01.attendus.motifUniteInconnue, "attendus.motifUniteInconnue"),
    actif: texte(st01.attendus.actif, "attendus.actif") },
};

structure(st01bis.installation, "installation");
structure(st01bis.connecteur, "connecteur");
valeursAuGabarit(st01bis.patient.gabaritDossier);
valeursAuGabarit(st01bis.resultat.gabaritIdentifiant);
exiger(st01bis.message.segments[0]?.includes("ORU^R01|{controle}|") === true, "message : ORU^R01 et {controle} en MSH-10");
exiger(st01bis.message.segments.some((segment) => segment.startsWith("OBR|") && segment.split("|")[3] === "{identifiant}^SIL"
  && segment.split("|")[15] === "{specimen}" && segment.split("|")[25] === "{statut}"),
"message : {identifiant} en OBR-3, {specimen} en OBR-15, {statut} en OBR-25");
exiger(st01bis.message.segments.some((segment) => segment.startsWith(`OBX|1|CWE|${st01bis.codeObservation}^`)),
  "message : OBX portant le code d'observation d'organisme");

/** ST-01 bis — catalogues fixes du tenant de démonstration (désignation commune à toutes les largeurs) et ORU^R01 fictif. */
export const ST01BIS = {
  ...st01bis,
  tenant: texte(st01bis.tenant, "tenant"),
  connecteur: { ...st01bis.connecteur, systemeSource: texte(st01bis.connecteur.systemeSource, "connecteur.systemeSource") },
  message: { evenement: "R01", segments: st01bis.message.segments } satisfies GabaritHl7,
  attendus: { ...st01bis.attendus, motifOrganismeAbsent: texte(st01bis.attendus.motifOrganismeAbsent, "attendus.motifOrganismeAbsent") },
};

structure(st04.installations.hull, "installations.hull");
structure(st04.installations.gatineau, "installations.gatineau");
structure(st04.connecteur, "connecteur");
valeursAuGabarit(st04.patient.gabaritDossier);
valeursAuGabarit(st04.patient.gabaritNam);
valeursAuGabarit(st04.visite.gabaritNumero);
exiger(Object.values(st04.moments).every((moment) => /^\d{12}$/.test(moment)), "moments au format HL7 AAAAMMJJHHMM");

/** ST-04 — parcours régional (deux installations, A12) du tenant de démonstration. */
export const ST04 = {
  ...st04,
  tenant: texte(st04.tenant, "tenant"),
  admission: gabaritHl7(st04.messages.admission, "admission"),
  transfert: gabaritHl7(st04.messages.transfert, "transfert"),
  annulationTransfert: gabaritHl7(st04.messages.annulationTransfert, "annulationTransfert"),
  sortie: gabaritHl7(st04.messages.sortie, "sortie"),
  attendus: { traite: texte(st04.attendus.traite, "attendus.traite") },
};

structureFixe(st13bis.installation, "installation");
exiger(st13bis.admission.segments.some((segment) => segment.startsWith("PID|") && segment.endsWith("|{sexe}")), "admission : PID-8 = {sexe}");
exiger(st13bis.sexes.traduit !== st13bis.sexes.sansCorrespondance, "sexes : un code traduit et un code sans correspondance distincts");

/** ST-13 bis — sexe transmis par PID-8 : traduit par la correspondance CLINIBASE du tenant, ou message en exception. */
export const ST13BIS = { ...st13bis, tenant: texte(st13bis.tenant, "tenant"), admission: gabaritHl7(st13bis.admission, "admission") };

exiger(st14.utilisatrice.identifiant !== st14.refus.identifiant, "st14 : l'utilisatrice refusée est distincte (le verrouillage d'un compte ne gêne pas l'autre)");
exiger(Object.values(st14.fournisseur).every((selecteur) => selecteur.startsWith("#")), "st14 : sélecteurs d'identifiant de la page du fournisseur");

/** ST-14 — connexion par le compte de l'organisation : Keycloak de la pile, fédéré à l'annuaire LDAP fictif (ADR 0026). */
export const ST14 = { ...st14, utilisatrice: { identifiant: texte(st14.utilisatrice.identifiant, "utilisatrice.identifiant"),
  motDePasse: texte(st14.utilisatrice.motDePasse, "utilisatrice.motDePasse") } };

structureFixe(st16.installation, "installation");
exiger(st16.admission.segments.some((segment) => segment.startsWith("PV2|")) && st16.admission.segments.some((segment) => segment.startsWith("DG1|")),
  "st16 : admission enrichie (PV2 et DG1)");

/** ST-16 a — séjour enrichi reçu par ADT (médecin, spécialité, raison, diagnostic), traduit par les correspondances de démonstration. */
export const ST16 = { ...st16, tenant: texte(st16.tenant, "tenant"), admission: gabaritHl7(st16.admission, "admission") };

valeursAuGabarit(mt05.valeur.gabaritCode);
exiger(/^[a-z][a-z-]*\.[a-z][a-z-]*$/.test(mt05.famille), "famille : « module.famille »");
exiger(mt05.attendus.domaine.startsWith(`${mt05.famille}.`), "le domaine attendu appartient à la famille filtrée");

/** MT-05 — journal de configuration : modification journalisée, versions, intégrité, export de preuve. */
export const MT05 = { ...mt05, tenant: texte(mt05.tenant, "tenant") };

exiger(new Set(mt06.composition).size === mt06.composition.length && mt06.composition.length >= 1 && mt06.composition.length <= 12,
  "composition : 1 à 12 indicateurs sans doublon");

/** MT-06 a — tableau de bord composé par le tenant, menus filtrés par les permissions. */
export const MT06 = { ...mt06, tenant: texte(mt06.tenant, "tenant") };

valeursAuGabarit(mt06b.formulaire.gabaritCode);
exiger(/^[a-z0-9-]{1,40}$/.test(mt06b.formulaire.gabaritCode.replace(/#/g, "0")), "formulaire : code de 1 à 40 minuscules, chiffres, -");

/** MT-06 b — formulaire rédigé dans l'interface, publication refusée à son auteur. */
export const MT06B = { ...mt06b, tenant: texte(mt06b.tenant, "tenant") };

exiger(Object.values(mt08.destinataires).every((adresses) => adresses.length >= 1 && adresses.length <= 20
  && adresses.every((adresse) => /^[^\s@]+@[^\s@]+\.[a-z]{2,}$/.test(adresse))), "destinataires : 1 à 20 adresses courriel valides par type");
exiger(Object.keys(mt08.destinataires).every((type) => type in mt08.libelles), "libellé de chaque type désigné");

/** MT-08 a — destinataires désignés dans l'interface, notification préparée à la mise en exception d'un message HL7 fictif. */
export const MT08 = { ...mt08, tenant: texte(mt08.tenant, "tenant"),
  premierDestinataire: texte(mt08.destinataires.MESSAGE_EN_EXCEPTION[0], "destinataires.MESSAGE_EN_EXCEPTION[0]") };

exiger(Object.values(mt08b.durees).every((jours) => /^\d+$/.test(jours) && Number(jours) >= 30 && Number(jours) <= 3650),
  "durees : nombres entiers de jours dans les bornes de la plateforme");
exiger(Object.keys({ ...mt08b.durees, ...mt08b.horsBornes }).every((categorie) => categorie in mt08b.libelles), "libellé de chaque catégorie");

/** MT-08 b — durée de conservation fixée dans l'interface ; durée hors bornes refusée sur son champ. */
export const MT08B = { ...mt08b, tenant: texte(mt08b.tenant, "tenant"),
  duree: texte(mt08b.durees.NOTIFICATIONS, "durees.NOTIFICATIONS"), horsBornesConsultations: texte(mt08b.horsBornes.CONSULTATIONS_SENSIBLES,
    "horsBornes.CONSULTATIONS_SENSIBLES") };

exiger(mt08c.categorie.trim() !== "", "mt08c-archivage : catégorie protégée");

export const MT08C = { ...mt08c, tenant: texte(mt08c.tenant, "tenant") };

exiger(/^https:\/\/[^\s/]+/.test(mt11.ajout.lienValide) && !mt11.ajout.lienInvalide.startsWith("https://")
  && !mt11.ajout.lienInvalide.startsWith("/"), "mt11-aide : un lien sûr et un lien refusé (https:// ou chemin interne)");
exiger(mt11.ecranConsigne.toLocaleLowerCase().includes(mt11.recherche), "mt11-aide : la recherche retrouve l'écran de la consigne");
exiger(mt11.cheminConsigne.startsWith("/") && mt11.cleConsigne.length > 0, "mt11-aide : écran de la consigne (clé d'aide et chemin interne)");

const ECRANS_MT11 = [...Object.values(mt11.ajout.parLargeur), mt11.ajout.refus];
exiger(new Set([...ECRANS_MT11.map((ecran) => ecran.cle), mt11.cleConsigne]).size === ECRANS_MT11.length + 1,
  "mt11-aide : un écran distinct par largeur, pour le refus et pour la consigne (les largeurs tournent en parallèle)");

/** MT-11 — aide contextuelle de l'écran (consigne de démonstration), index des aides, complément ajouté par l'organisation. */
export const MT11 = { ...mt11, tenant: texte(mt11.tenant, "tenant") };

/** Écran du complément ajouté par la largeur (projet Playwright) en cours : aucune autre largeur n'y touche. */
export function ecranAjoutMt11(projet: string): { readonly cle: string; readonly ecran: string } {
  const ecran = (mt11.ajout.parLargeur as Readonly<Record<string, { cle: string; ecran: string } | undefined>>)[projet];
  exiger(ecran !== undefined, `mt11-aide : aucun écran d'ajout pour ${projet}`);
  return ecran as { cle: string; ecran: string };
}

exiger(mt09.motifTropCourt.trim().length < 5 && mt09.gabaritMotif.length >= 5 && mt09.gabaritMotif.includes("#"),
  "motifs : un trop court, un gabarit valide et unique");

/** MT-09 a — export complet demandé dans l'interface, archive téléchargée, demande consignée au registre. */
export const MT09 = { ...mt09, tenant: texte(mt09.tenant, "tenant") };

exiger(mt09b.demandeur !== mt09b.approbateur, "demandeur et approbateur distincts (double validation)");
exiger(mt09b.motifDestruction.trim().length >= 10 && mt09b.motifSuspension.trim().length >= 10, "motifs de 10 caractères au moins");

/** MT-09 b — tenant fictif inscrit, suspendu, détruit après double validation, attesté (API ; écran avec MT-01 bis). */
export const MT09B = mt09b;

exiger(mt09c.periodeInversee.fin < mt09c.periodeInversee.debut, "période inversée : fin antérieure au début");

/** MT-09 c — isolement vérifié, journal des consultations filtré, dossier de preuves téléchargé. */
export const MT09C = { ...mt09c, tenant: texte(mt09c.tenant, "tenant") };

exiger(mt01bis.demandeur !== mt01bis.approbateur, "console : demandeur et approbateur distincts");
exiger(mt01bis.motifSuspension.length >= 10 && mt01bis.motifDestruction.length >= 10, "console : motifs de 10 caractères au moins");

/** MT-01 bis — console de la plateforme dans l'interface : inscription, suspension, destruction à deux personnes. */
export const MT01BIS = mt01bis;

exiger(st12a.demasquages > Number(st12a.seuil), "ST-12 a : plus de démasquages que le seuil, pour franchir le seuil");

/** ST-12 a — seuil fixé dans l'interface, démasquages répétés par l'API, événement ouvert au registre et sa fiche. */
export const ST12A = { ...st12a, tenant: texte(st12a.tenant, "tenant") };

exiger(mt02ter.pageProtegee.startsWith("/") && !mt02ter.pageProtegee.startsWith("/connexion"), "MT-02 ter : page protégée interne");

/** MT-02 ter — aucune page sans session : connexion par un profil de démonstration, expiration, déconnexion. */
export const MT02TER = { ...mt02ter, profil: texte(mt02ter.profil, "profil") };

/** Message HL7 du gabarit, champs remplacés ; segments séparés par CR (HL7 v2). */
export function messageHl7(gabarit: GabaritHl7, champs: Readonly<Record<string, string>>): string {
  return gabarit.segments.join("\r").replace(/\{(\w+)\}/g, (_tout, champ: string) => {
    const valeur = champs[champ];
    exiger(valeur !== undefined, `champ HL7 {${champ}} non fourni`);
    return valeur as string;
  });
}

exiger(st15.connecteur.code === "E2E-MLLP", "st15-mllp : le connecteur est celui de l'écouteur de la pile (docker-compose.yml)");

/** ST-15 — A01 envoyé en trame MLLP à l'écouteur de la pile, accusé AA, séjour créé ; écouteur visible dans l'écran Intégration. */
export const ST15 = { ...st15, tenant: texte(st15.tenant, "tenant"), admission: st15.admission as GabaritHl7 };

exiger(eft006.profils.demonstration !== eft006.profils.voisine, "eft006 : deux profils de connexion distincts (un même sujet, deux tenants)");
exiger(eft006.patient.gabaritNom.includes("Isolement") && /#/.test(eft006.patient.gabaritNam), "eft006 : gabarits du patient");

/** EFT-006 — un même utilisateur affecté à deux tenants ne voit, dans chacun, que les données de ce tenant (profils MT-02 ter). */
export const EFT006 = { ...eft006, tenant: texte(eft006.tenant, "tenant") };

exiger(st18.joursAvantReadmission > 0 && st18.joursAvantReadmission < 30, "st18 : une réadmission dans les 30 jours");

/** ST-18 — taux de réadmission : un patient fictif sorti puis réadmis, reçu par ADT ; écran Réadmissions. */
export const ST18 = { ...st18, tenant: texte(st18.tenant, "tenant"), admission: { evenement: "A01", segments: st18.messages.admission } as GabaritHl7,
  sortie: { evenement: "A03", segments: st18.messages.sortie } as GabaritHl7 };

/* ---- Exigences fonctionnelles du devis (scénarios : docs/SQO-2627-034-L_Dossier_Analyse/04_roadmap/03_scenarios_e2e_exigences.md) ---- */

/** Codes tous distincts : un même code désignerait deux valeurs du catalogue partagé. */
function codesDistincts(valeurs: readonly { readonly code: string }[], champ: string): void {
  exiger(new Set(valeurs.map((valeur) => valeur.code)).size === valeurs.length, `${champ} : codes en double`);
}

codesDistincts(ef012.systemes.map((systeme) => ({ code: systeme.systeme })), "EF-012 systèmes");
valeursAuGabarit(ef012.patient.gabaritDossier);

/** EF-012 — chaque système source ADT du devis alimente le parcours du patient. */
export const EF012 = { ...ef012, tenant: texte(ef012.tenant, "tenant"), admission: gabaritHl7(ef012.admission, "admission") };

exiger(ef014.acces.every((acces) => ["GET", "POST"].includes(acces.methode) && acces.chemin.startsWith("/api/v1/")),
  "EF-014 : accès GET ou POST vers l'API");

/** EF-014 — créer, modifier et valider selon les droits accordés : refus côté serveur hors du rôle. */
export const EF014 = { ...ef014, tenant: texte(ef014.tenant, "tenant") };

exiger(ef020.autreDateNaissance !== ef020.patient.dateNaissance, "EF-020 : une autre date de naissance");

/** EF-020 / EF-025 — recherche par nom et date de naissance (écran), par valeur exacte d'identifiant (API). */
export const EF020 = { ...ef020, tenant: texte(ef020.tenant, "tenant"), patient: ef020.patient as PatientGabarit };

/** EF-027 — un type d'identifiant de sensibilité élevée ne s'active qu'avec une justification (état du NAS de démonstration inchangé). */
export const EF027 = { ...ef027, tenant: texte(ef027.tenant, "tenant") };

valeursAuGabarit(mt10a.locataire.gabaritCode);
valeursAuGabarit(mt10a.role.gabaritCode);
exiger(mt10a.role.permissions.includes(mt10a.module.permission) && mt10a.role.permissions.includes(mt10a.moduleRequis.permission),
  "MT-10 a : le rôle porte les permissions du module et du module requis");
exiger(mt10a.operateur.permissions.every((permission) => permission.startsWith("plateforme.")), "MT-10 a : permissions de plateforme");

/** MT-10 a — modules activables par tenant depuis la console ; refus côté serveur d'un module désactivé. */
export const MT10A = mt10a;

valeursAuGabarit(mt10b.locataire.gabaritCode);
valeursAuGabarit(mt10b.role.gabaritCode);
valeursAuGabarit(mt10b.offre.gabaritCode);
valeursAuGabarit(mt10b.offrePlafonnee.gabaritCode);
valeursAuGabarit(mt10b.nouvelUtilisateur.gabaritSujet);
exiger(mt10b.operateur.permissions.every((permission) => permission.startsWith("plateforme.")), "MT-10 b : permissions de plateforme");
exiger(mt10b.role.permissions.includes(mt10b.offre.optionnel.permission), "MT-10 b : le rôle porte la permission du module optionnel");
exiger(mt10b.offrePlafonnee.plafondLicences >= mt10b.offrePlafonnee.licencesIncluses, "MT-10 b : plafond au moins égal aux licences incluses");

/** MT-10 b — offres de la plateforme, attribution à un tenant, plafond de licences nommées. */
export const MT10B = mt10b;

valeursAuGabarit(mt10c.locataire.gabaritCode);
valeursAuGabarit(mt10c.offre.gabaritCode);
valeursAuGabarit(mt10c.taxe.gabaritCode);
exiger(/^\d{4}-\d{2}$/.test(mt10c.periode), "MT-10 c : période AAAA-MM");
exiger(mt10c.operateur.permissions.includes("plateforme.facturation.administrer"), "MT-10 c : permission de facturation");

/** MT-10 c — taxes, calcul, validation et export des préfactures. */
export const MT10C = mt10c;

exiger(st10.enveloppe.debut.startsWith("FHS") && st10.enveloppe.fin.startsWith("FTS"), "ST-10 : enveloppe de lot FHS/FTS");

/** ST-10 — lot de migration HL7 rejoué dans la réception courante (messages de ST-01). */
export const ST10 = st10;

/* ---- Scénarios E2E ajoutés le 22 novembre 2026 (e2e/scenarios/*.md) ---- */

valeursAuGabarit(ef025.patient.identifiants[0]?.gabaritValeur ?? "");

/** EF-025 — recherche par valeur exacte d'identifiant dans l'écran UI-31, valeur absente de l'URL. */
export const EF025 = { ...ef025, tenant: texte(ef025.tenant, "tenant"), patient: ef025.patient as PatientGabarit };

structureFixe(a410.installation, "installation");
valeursAuGabarit(a410.medecin.gabaritCode);
exiger(Number(a410.seuilJours) > 2 && Number(a410.seuilJours) < 9, "A.4.10 : un seuil entre les deux durées");

/** A.4.10 / A.7.2 — séjours filtrés par durée d'hospitalisation et par médecin traitant. */
export const A410 = { ...a410, tenant: texte(a410.tenant, "tenant"), admission: gabaritHl7(a410.messages.admission, "admission"),
  sortie: gabaritHl7(a410.messages.sortie, "sortie") };

exiger(st20.patients.aine.sexe !== st20.patients.jeune.sexe, "ST-20 : deux sexes distincts");
exiger(/^\d{12}$/.test(st20.admission), "ST-20 : admission AAAAMMJJhhmm");

/** ST-20 (A.7.2) — séjours filtrés et triés selon le sexe et l'âge à l'admission (ADT PID-7, PID-8). */
export const ST20 = { ...st20, tenant: texte(st20.tenant, "tenant"), admission: gabaritHl7(st20.messages.admission, "admission"),
  moment: st20.admission };

valeursAuGabarit(mt12a.locataire.gabaritCode);
valeursAuGabarit(mt12a.role.gabaritCode);
exiger(mt12a.operateur.permissions.every((permission) => permission.startsWith("plateforme.")), "MT-12 a : permissions de plateforme");
exiger(mt12a.rattachee.oid !== mt12a.sansCompte.oid, "MT-12 a : la personne rattachée et celle sans compte sont distinctes");
exiger(mt12a.repertoire.etendue.startsWith(`api://${mt12a.repertoire.audience}/`), "MT-12 a : l'étendue désigne l'API dont l'audience est attendue");

/** MT-12 a — fournisseur d'identité du tenant joué par le bac à sable Entra ID ; adresses selon le lieu d'exécution. */
export const MT12A = { ...mt12a, bacASable: { navigateur: process.env["VINAMEDIC_E2E_ENTRA"] ?? "http://localhost:8106",
  api: process.env["VINAMEDIC_E2E_ENTRA_API"] ?? "http://entra-bac-a-sable:8080" } };

/* ---- Refus et cas limites par exigence fonctionnelle (26 novembre 2026, e2e/scenarios/refus-par-exigence.md) ---- */

/** Demande refusée par le serveur : qui l'envoie (organisation, sujet), quoi (méthode, chemin, corps) et la réponse RFC 9457 attendue. */
export interface Refus {
  readonly exigence: string; readonly action: string; readonly organisation: "proprietaire" | "voisine"; readonly sujet: string;
  readonly methode: "GET" | "POST"; readonly chemin: string; readonly corps?: unknown; readonly statut: number;
  readonly attendu: Readonly<Record<string, unknown>>;
}

interface RefusBrut {
  readonly exigence: string; readonly action: string; readonly organisation: string; readonly sujet: string; readonly methode: string;
  readonly chemin: string; readonly corps?: unknown; readonly statut: number; readonly attendu: { readonly code?: string;
    readonly erreurs?: readonly { readonly champ: string; readonly code: string }[] };
}

const STATUTS_REFUS = [400, 403, 404, 409, 422];

/** Un refus 400 nomme ses champs fautifs ; un 403 est le refus de droit ; un 404 dit l'élément introuvable (jamais « interdit »). */
function attenduCoherent(refus: RefusBrut): boolean {
  const code = refus.attendu.code ?? "";
  if (refus.statut === 400) return (refus.attendu.erreurs?.length ?? 0) > 0 || code === "commun.requete.illisible";
  if (refus.statut === 403) return code === "commun.securite.acces-refuse";
  if (refus.statut === 404) return code.endsWith("introuvable");
  return code.length > 0;
}

function refusValides(liste: readonly RefusBrut[], jeu: string): readonly Refus[] {
  exiger(liste.length > 0, `${jeu} : au moins un refus`);
  exiger(new Set(liste.map((refus) => refus.action)).size === liste.length, `${jeu} : actions en double`);
  return liste.map((refus): Refus => {
    const champ = `${jeu} « ${refus.action} »`;
    exiger(/^EF-0\d{2}$/.test(refus.exigence), `${champ} : exigence EF-0nn`);
    exiger(["proprietaire", "voisine"].includes(refus.organisation), `${champ} : organisation proprietaire ou voisine`);
    exiger(["GET", "POST"].includes(refus.methode) && refus.chemin.startsWith("/api/v1/"), `${champ} : GET ou POST vers l'API`);
    exiger(STATUTS_REFUS.includes(refus.statut) && attenduCoherent(refus), `${champ} : statut et réponse attendue cohérents`);
    return { ...refus, organisation: refus.organisation as Refus["organisation"], methode: refus.methode as Refus["methode"],
      sujet: texte(refus.sujet, `${champ}.sujet`) };
  });
}

/** Organisation propriétaire des données et organisation voisine (isolation) d'un jeu de refus. */
function organisations(jeu: { readonly tenant: string; readonly tenantVoisin: string }) {
  exiger(jeu.tenant !== jeu.tenantVoisin, "deux organisations distinctes");
  return { proprietaire: texte(jeu.tenant, "tenant"), voisine: texte(jeu.tenantVoisin, "tenantVoisin") };
}

valeursAuGabarit(ef023.patient.identifiants[0]?.gabaritValeur ?? "");
valeursAuGabarit(ef023.motifObligatoire.patient.identifiants[0]?.gabaritValeur ?? "");
exiger(ef023.motifObligatoire.type.exigeMotifDemasquage, "EF-026 : le type du motif obligatoire l'exige");
exiger(ef023.ecran.motifCourt.length < 5, "EF-026 : motif plus court que le minimum de cinq caractères");

/** EF-023 à EF-027 — fiche patient, identifiants typés, recherche, démasquage motivé et type sensible : refus et limites. */
export const EF023 = { ...ef023, organisations: organisations(ef023), refus: refusValides(ef023.refus, "EF-023"),
  patient: ef023.patient as PatientGabarit,
  motifObligatoire: { ...ef023.motifObligatoire, patient: ef023.motifObligatoire.patient as PatientGabarit } };

valeursAuGabarit(ef004.patient.identifiants[0]?.gabaritValeur ?? "");

/** EF-004 — séjours du patient : refus et isolement. */
export const EF004 = { ...ef004, organisations: organisations(ef004), refus: refusValides(ef004.refus, "EF-004"),
  patient: ef004.patient as PatientGabarit };

/** EF-007, EF-012, EF-016 — structure, connecteurs et catalogues : refus et isolement. */
export const EF012R = { ...ef012r, organisations: organisations(ef012r), refus: refusValides(ef012r.refus, "EF-012") };

valeursAuGabarit(ef003.catalogue.gabaritCode);
exiger(ef003.attendus.versionCourante.includes(ef003.autreSession.libelle), "EF-003 : le rappel montre le libellé de l'autre session");

/** EF-003 — édition concurrente : l'autre session enregistre pendant que la modale est ouverte (VM-03, ADR 0040). */
export const EF003 = { ...ef003, tenant: texte(ef003.tenant, "tenant") };

exiger(/^[a-z0-9-]+$/.test(vm02.organisation), "VM-02 : code d'organisation (minuscules, chiffres, -)");
exiger(/^[A-Za-z0-9_-]{43}$/.test(vm02.jetonBidon), "VM-02 : jeton bidon au format d'un vrai lien (43 caractères Base64 URL), refusé en 422 et non en 400");
exiger(vm02.identifiantInexistant !== vm02.compte.identifiant,
  "VM-02 : le refus vise un compte inexistant, jamais le compte de démonstration (un échec lui imposerait un délai progressif)");
exiger(vm02.reglesNonRespectees.erreurs.length === vm02.reglesNonRespectees.messages.length
  && vm02.reglesNonRespectees.erreurs.every((erreur) => erreur.champ === "motDePasse" && erreur.code.startsWith("identite.mot-de-passe.")),
"VM-02 : un message attendu par règle non respectée, toutes sur le champ motDePasse");

/**
 * VM-02 — connexion par compte local, mot de passe oublié et définition du mot de passe. Compte de démonstration créé par le
 * changeset `demo` (mot de passe de démonstration documenté comme tel, jamais un secret réel).
 */
export const VM02 = { ...vm02, compte: { identifiant: texte(vm02.compte.identifiant, "compte.identifiant"),
  motDePasse: texte(vm02.compte.motDePasse, "compte.motDePasse") } };
valeursAuGabarit(vm01.antimicrobien.gabaritCode);
exiger(/^[A-Z0-9][A-Z0-9_.#-]{0,39}$/.test(vm01.antimicrobien.gabaritCode), "VM-01 : gabaritCode conforme au code d'antimicrobien");
exiger(/^[A-Z][0-9]{2}[A-Z]{2}[0-9]{2}$/.test(vm01.antimicrobien.codeAtc), "VM-01 : code ATC de niveau 5");
exiger(DATE.test(vm01.ddd.effetDu) && DATE.test(vm01.ddd.effetDuPasse) && DATE.test(vm01.surveillance.effetDu),
  "VM-01 : dates au format AAAA-MM-JJ");

/** VM-01 — référentiel des antimicrobiens : ajout, DDD datée, surveillance, refus (données de démonstration désignées). */
export const VM01 = {
  tenant: texte(vm01.tenant, "tenant"),
  antimicrobien: { ...vm01.antimicrobien, libelle: texte(vm01.antimicrobien.libelle, "antimicrobien.libelle") },
  ddd: vm01.ddd,
  surveillance: vm01.surveillance,
  concurrence: { saisie: texte(vm01.concurrence.saisie, "concurrence.saisie"),
    autreSession: texte(vm01.concurrence.autreSession, "concurrence.autreSession") },
  attendus: {
    codeDejaUtilise: texte(vm01.attendus.codeDejaUtilise, "attendus.codeDejaUtilise"),
    dateDEffetPassee: texte(vm01.attendus.dateDEffetPassee, "attendus.dateDEffetPassee"),
    nonSurveille: texte(vm01.attendus.nonSurveille, "attendus.nonSurveille"),
    conflit: vm01.attendus.conflit,
  },
};

exiger(DATE.test(vm01r.ddd.effetDuFutur) && /^[A-Z0-9]+$/.test(vm01r.ddd.voie) && /^[A-Z0-9]+$/.test(vm01r.ddd.unite),
  "VM-01-R : DDD à venir datée AAAA-MM-JJ, voie et unité en codes des catalogues désignés");
exiger(vm01r.motif.trim().length >= 10 && vm01r.motifCourt.trim().length < 10, "VM-01-R : un motif admis (≥ 10) et un motif refusé (< 10)");
Object.entries(vm01r.attendus).forEach(([cle, valeur]) => { texte(valeur, `attendus.${cle}`); });

/** VM-01-R — reprise motivée d'une saisie du référentiel (annulation d'une DDD à venir, correction d'une DDD en vigueur). */
export const VM01R = { ...vm01r, tenant: texte(vm01r.tenant, "tenant") };

exiger(/^[0-9]{6}$/.test(vm06.codeFaux) && /^[0-9]{6}$/.test(vm06.codeJuste) && vm06.codeFaux !== vm06.codeJuste,
  "VM-06 : deux codes TOTP distincts de 6 chiffres (faux, juste)");
exiger(/^[A-Za-z0-9_-]{43,}$/.test(vm06.defi.defi), "VM-06 : défi simulé au format d'un vrai défi (256 bits en Base64 URL)");
exiger(vm06.enrolement.uri.startsWith("otpauth://totp/") && /^([A-Z2-7]{4} )*[A-Z2-7]{1,4}$/.test(vm06.enrolement.cle),
  "VM-06 : URL otpauth et clé Base32 groupée par 4");
exiger(vm06.enrolement.cote >= 21 && vm06.enrolement.cote <= 57 && (vm06.enrolement.cote - 17) % 4 === 0,
  "VM-06 : côté d'un code QR de version 1 à 10 (21 à 57 modules)");
exiger(vm06.codesSecours.length === 10 && new Set(vm06.codesSecours).size === 10, "VM-06 : dix codes de secours distincts");
exiger(vm06.annuaire.urlNonChiffree.startsWith("ldap://"), "VM-06 : URL non chiffrée (ldap://) refusée à la saisie");
valeursAuGabarit(vm06.annuaire.gabaritGroupe);
valeursAuGabarit(vm06.annuaire.gabaritPlage);
Object.entries(vm06.attendus).forEach(([cle, valeur]) => { texte(valeur, `attendus.${cle}`); });

/**
 * Matrice du code QR simulé : damier de `cote` modules (une chaîne de « 0 » et « 1 » par rangée, sans zone de silence), comme la
 * rend l'API à l'enrôlement.
 */
function matriceQr(cote: number): readonly string[] {
  return Array.from({ length: cote }, (_, rangee) => Array.from({ length: cote }, (_, colonne) => String((rangee + colonne) % 2)).join(""));
}

/**
 * VM-06 — annuaire LDAPS et second facteur hors réseau. Le poste d'essai est dans les plages internes du tenant de démonstration et
 * son annuaire est inactif : les réponses 202 (défi), 403 et 503 du serveur sont simulées au format du contrat (§4), la session
 * réelle étant ouverte par le compte local de VM-02.
 */
export const VM06 = { ...vm06, enrolement: { ...vm06.enrolement, qr: matriceQr(vm06.enrolement.cote) } };
structure(vm04.connecteur, "vm04.connecteur");
Object.values(vm04.gabarits).forEach(valeursAuGabarit);
vm04.patient.identifiants.forEach((identifiant) => { valeursAuGabarit(identifiant.gabaritValeur); });
exiger(vm04.patient.identifiants.every((identifiant) => identifiant.codeType === vm04.connecteur.typeDossier
  && identifiant.installationId === vm04.connecteur.installationId),
"VM-04 : l'usager porte le type de dossier du connecteur (PID-3 MR), dans l'installation du connecteur");
exiger(DATE.test(vm04.patient.dateNaissance), "VM-04 : patient.dateNaissance au format AAAA-MM-JJ");
exiger(vm04.medicaments.connu !== vm04.medicaments.inconnu, "VM-04 : un code médicament traduit et un code sans correspondance distincts");
exiger(vm04.message.segments[0]?.startsWith("MSH|") === true && vm04.message.segments[0].includes("RAS^O17^RAS_O17|{controle}|"),
  "VM-04 : MSH en tête, RAS^O17 et {controle} en MSH-10");
exiger(vm04.message.segments.some((segment) => segment.startsWith("PID|") && segment.split("|")[3] === "{dossier}^^^^MR"),
  "VM-04 : {dossier} de type MR en PID-3");
exiger(vm04.message.segments.some((segment) => segment.startsWith("RXA|") && segment.split("|")[3] === "{moment}"
  && segment.split("|")[5]?.startsWith("{medicament}^") === true), "VM-04 : {moment} en RXA-3 et {medicament} en RXA-5");
exiger(!vm04.message.segments.some((segment) => segment.startsWith("PV1|") && (segment.split("|")[19] ?? "") !== ""),
  "VM-04 : PV1-19 vide (séjour en cours, sinon aucun) : un numéro de visite inconnu mettrait le message en quarantaine");
valeursAuGabarit(vm04.medicaments.gabaritCorrigeable);
Object.values(vm04.correspondance).forEach((identifiant) => { exiger(/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/.test(identifiant), "VM-04 : correspondance en UUID"); });
Object.values(vm04.libelles).forEach((libelle) => { exiger(libelle.trim() !== "", "VM-04 : libellés de la spécification non vides"); });
exiger(vm04.message.segments.some((segment) => segment.startsWith("ORC|") && segment.split("|")[3] === "{ordre}"),
  "VM-04 : {ordre} en ORC-3 (identifiant de l'administration, ORC-2 n'en tient jamais lieu)");

/**
 * VM-04 — administrations HL7 RAS^O17 de GespharX : connecteur et usager propres au tir, codes de la source traduits par les
 * correspondances GESPHARX du contexte `demo` (catalogue désigné pour `pharmacie.medicament`, voies, unités).
 */
export const VM04 = {
  ...vm04,
  tenant: texte(vm04.tenant, "tenant"),
  patient: vm04.patient as PatientGabarit,
  message: { evenement: "O17", segments: vm04.message.segments } satisfies GabaritHl7,
  attendus: { ...vm04.attendus, motifSansCorrespondance: texte(vm04.attendus.motifSansCorrespondance, "attendus.motifSansCorrespondance") },
};

const LABO_VM05 = vm05.laboratoire;
exiger(LABO_VM05.catalogues.specimens.code === st01bis.catalogues.specimens.code
  && LABO_VM05.catalogues.organismes.code === st01bis.catalogues.organismes.code
  && JSON.stringify(LABO_VM05.codesObservationOrganisme) === JSON.stringify(st01bis.codesObservationOrganisme)
  && vm05.connecteur.systemeSource === st01bis.connecteur.systemeSource,
"VM-05 : paramètres du laboratoire identiques à ST-01 bis (désignation unique par tenant, partagée par les deux scénarios)");
valeursAuGabarit(vm05.patient.gabaritDossier);
valeursAuGabarit(vm05.resultat.gabaritIdentifiant);
valeursAuGabarit(vm05.gabaritControle);
valeursAuGabarit(vm05.antibiotiques.gabaritCodeSourceInconnu);
vm05.antibiotiques.liste.forEach((antibiotique) => {
  valeursAuGabarit(antibiotique.gabaritCode);
  valeursAuGabarit(antibiotique.gabaritCodeSource);
  exiger(/^[A-Z0-9][A-Z0-9_.#-]{0,39}$/.test(antibiotique.gabaritCode), `VM-05 : ${antibiotique.cle}, code d'antimicrobien conforme`);
});
exiger(/^\d{8}$/.test(vm05.patient.naissance), "VM-05 : patient.naissance au format HL7 AAAAMMJJ");
Object.entries(vm05.messages).forEach(([nom, segments]) => {
  exiger(segments[0]?.includes("ORU^R01|{controle}|") === true, `VM-05 : messages.${nom}, ORU^R01 et {controle} en MSH-10`);
  exiger(segments.some((segment) => segment.startsWith(`OBX|1|CWE|${LABO_VM05.codesObservationOrganisme[0] ?? ""}^`)),
    `VM-05 : messages.${nom}, OBX d'organisme portant le code d'observation du laboratoire`);
  exiger(segments.filter((segment) => segment.startsWith("OBX|") && segment.split("|")[2] === "SN")
    .every((segment) => ["S", "I", "R"].includes(segment.split("|")[8] ?? "") && (segment.split("|")[17] ?? "") !== ""),
  `VM-05 : messages.${nom}, sensibilités à interprétation S/I/R en OBX-8 et méthode en OBX-17`);
});

/** VM-05 — antibiogrammes Softmic (ORU^R01) : paramètres partagés avec ST-01 bis, antimicrobiens et correspondances propres au tir. */
export const VM05 = {
  ...vm05,
  tenant: texte(vm05.tenant, "tenant"),
  messages: { preliminaire: { evenement: "R01", segments: vm05.messages.preliminaire } satisfies GabaritHl7,
    final: { evenement: "R01", segments: vm05.messages.final } satisfies GabaritHl7 },
  attendus: Object.fromEntries(Object.entries(vm05.attendus).map(([cle, valeur]) => [cle, texte(valeur, `attendus.${cle}`)])) as
    Readonly<Record<keyof typeof vm05.attendus, string>>,
};

valeursAuGabarit(vm10.antimicrobien.gabaritCode);
valeursAuGabarit(vm10.medicament.gabaritCodeSource);
valeursAuGabarit(vm10.regle.gabaritCode);
exiger(vm10.tenant === vm04.tenant && vm10.medicament.catalogueMedicaments === vm04.correspondance.catalogueMedicaments,
  "VM-10 : tenant et catalogue des médicaments de GespharX identiques à VM-04 (réception par le même connecteur)");
exiger(/^[A-Z][0-9]{2}[A-Z]{2}[0-9]{2}$/.test(vm10.antimicrobien.codeAtc), "VM-10 : antimicrobien.codeAtc conforme (7 caractères ATC)");
exiger(Number.isInteger(vm10.report.joursPlusTard) && vm10.report.joursPlusTard >= 1, "VM-10 : report.joursPlusTard d'au moins un jour");

/**
 * VM-10 — dépistage : molécule placée sous surveillance et correspondance GespharX propres au tir, règle « molécule sous
 * surveillance » rédigée par l'administratrice et approuvée par une autre personne (quatre yeux), administration reçue par VM-04.
 */
export const VM10 = {
  ...vm10,
  tenant: texte(vm10.tenant, "tenant"),
  approbateur: texte(vm10.approbateur, "approbateur"),
  attendus: Object.fromEntries(Object.entries(vm10.attendus).map(([cle, valeur]) => [cle, texte(valeur, `attendus.${cle}`)])) as
    Readonly<Record<keyof typeof vm10.attendus, string>>,
};

exiger(DATE.test(vm14.periode.du) && DATE.test(vm14.periode.au) && vm14.periode.du <= vm14.periode.au,
  "VM-14 : période AAAA-MM-JJ, début avant la fin");
exiger(vm14.antimicrobiens.length > 1 && vm14.antimicrobiens.every((code) => /^[A-Za-z0-9._-]{1,40}$/.test(code)),
  "VM-14 : au moins deux codes d'antimicrobien conformes (valeurs multiples d'un filtre)");
exiger(ECRANS.some((ecran) => ecran.chemin === vm14.chemin && ecran.titre === vm14.attendus.titre),
  "VM-14 : l'écran figure dans ecrans.json avec le même titre");

/**
 * VM-14 — antibiogramme cumulé sur le tenant de démonstration (cultures FINAL du premier semestre 2026). Les motifs attendus
 * tolèrent un seuil de 30 (cases masquées) comme un seuil de démonstration plus bas (pourcentages rendus).
 */
exiger([vm14.laboratoire.catalogueSpecimensId, vm14.laboratoire.catalogueOrganismesId].every((id) => /^[0-9a-f-]{36}$/.test(id)),
  "VM-14 : catalogues de démonstration désignés par identifiant");

export const VM14 = {
  tenant: texte(vm14.tenant, "tenant"),
  laboratoire: { catalogueSpecimensId: vm14.laboratoire.catalogueSpecimensId, catalogueOrganismesId: vm14.laboratoire.catalogueOrganismesId },
  chemin: texte(vm14.chemin, "chemin"),
  periode: vm14.periode,
  antimicrobiens: vm14.antimicrobiens,
  organisme: texte(vm14.organisme, "organisme"),
  attendus: Object.fromEntries(Object.entries(vm14.attendus).map(([cle, valeur]) => [cle, texte(valeur, `attendus.${cle}`)])) as
    Readonly<Record<keyof typeof vm14.attendus, string>>,
};

structureFixe(vm07.installation, "vm07.installation");
structure(vm07.unite, "vm07.unite");
structure(vm07.connecteurPharmacie, "vm07.connecteurPharmacie");
exiger(vm07.connecteurAdt.code !== vm07.connecteurPharmacie.gabaritCode, "VM-07 : connecteurs ADT et pharmacie distincts");
valeursAuGabarit(vm07.patient.gabaritDossier);
Object.values(vm07.gabarits).forEach(valeursAuGabarit);
exiger(DATE.test(vm07.periode.du) && DATE.test(vm07.periode.au) && vm07.periode.du <= vm07.periode.au, "VM-07 : période AAAA-MM-JJ, dans l'ordre");
exiger(DATE.test(vm07.usager.episodeLe), "VM-07 : usager.episodeLe au format AAAA-MM-JJ");
exiger(/^\d{8}$/.test(vm07.patient.naissance), "VM-07 : patient.naissance au format HL7 AAAAMMJJ");
exiger(vm07.admission.segments.some((segment) => segment.startsWith("PV1|") && segment.split("|")[3] === "{unite}^^^E2E"),
  "VM-07 : admission dans l'unité propre au tir ({unite} en PV1-3)");
exiger(vm07.administration.segments[0]?.includes("RAS^O17^RAS_O17|{controle}|") === true, "VM-07 : RAS^O17 et {controle} en MSH-10");
exiger(vm07.administration.segments.some((segment) => segment.startsWith("RXA|") && segment.split("|")[3] === "{moment}"
  && segment.split("|")[6] === "{quantite}" && segment.split("|")[7] === "{unite}"), "VM-07 : {moment}, {quantite} et {unite} dans RXA");
exiger(vm07.administration.segments.includes("RXR|{voie}"), "VM-07 : {voie} en RXR-1");
exiger(!vm07.administration.segments.some((segment) => segment.startsWith("PV1|") && (segment.split("|")[19] ?? "") !== ""),
  "VM-07 : PV1-19 vide dans le RAS (un numéro de visite inconnu mettrait le message en quarantaine)");
vm07.administrations.forEach((administration) => {
  exiger(/^\d{12}$/.test(administration.moment), `VM-07 : « ${administration.cas} », moment AAAAMMJJHHMM`);
  const jour = `${administration.moment.slice(0, 4)}-${administration.moment.slice(4, 6)}-${administration.moment.slice(6, 8)}`;
  exiger(jour >= vm07.periode.du && jour <= vm07.periode.au, `VM-07 : « ${administration.cas} » dans la période`);
});
exiger([...vm07.attendus.lignes, ...vm07.attendus.avant.lignes, ...vm07.attendus.pendant.lignes]
  .every((ligne) => ligne.entete.trim() !== "" && ligne.cellules.length > 0), "VM-07 : lignes attendues nommées et renseignées");
exiger(vm07.attendus.lignes.every((ligne) => ligne.cellules.length === 9), "VM-07 : neuf colonnes numériques par ligne d'indicateurs");

/**
 * VM-07 — consommation des antimicrobiens : unité et usager propres au tir (admission ADT dans l'unité le 1er juillet 2026), puis
 * administrations RAS^O17 au jour près dans la période ; valeurs attendues calculées à la main (DDD PIP-TAZO IV 14 g, VANCO sans DDD IM).
 */
export const VM07 = {
  ...vm07,
  tenant: texte(vm07.tenant, "tenant"),
  admission: gabaritHl7(vm07.admission, "admission"),
  administration: { evenement: "O17", segments: vm07.administration.segments } satisfies GabaritHl7,
};

/** VM-08 — ligne du temps : usager de démonstration (contexte `demo`, `patient:demo-vm08-usager`), fenêtres refusées par l'API. */
exiger(/^[0-9a-f-]{36}$/.test(vm08.usagerDemonstration), "VM-08 : usagerDemonstration est un UUID");
exiger(vm08.fenetreInversee.au < vm08.fenetreInversee.du, "VM-08 : fenetreInversee finit avant de commencer");
exiger((Date.parse(vm08.fenetreTropLongue.au) - Date.parse(vm08.fenetreTropLongue.du)) / 86_400_000 >= 92,
  "VM-08 : fenetreTropLongue compte plus de 92 jours");
export const VM08 = {
  ...vm08,
  tenant: texte(vm08.tenant, "tenant"),
  attendus: Object.fromEntries(Object.entries(vm08.attendus).map(([cle, valeur]) => [cle, texte(valeur, `attendus.${cle}`)])) as
    Readonly<Record<keyof typeof vm08.attendus, string>>,
};

/**
 * VM-09 — listes de travail sur le tenant de démonstration : liste d'unité « Médecine 4e est » et séjour en cours de l'usager de
 * VM-08 (contexte `demo`, `suivi:demo-vm09-listes`, `parcours:demo-vm09-sejour`) ; les listes personnelles sont propres au tir.
 */
exiger([vm09.usagerDemonstration, vm09.listeUnite.id, vm09.listeUnite.uniteId].every((id) => /^[0-9a-f-]{36}$/.test(id)),
  "VM-09 : usager, liste et unité de démonstration désignés par UUID");
exiger(vm09.usagerDemonstration === vm08.usagerDemonstration, "VM-09 : même usager de démonstration que VM-08");
exiger(vm09.gabaritNomListe.trim().length > 0 && vm09.gabaritNomListe.length <= 100, "VM-09 : gabarit de nom de liste ≤ 100 caractères");
exiger(vm09.annotation.length > 0 && vm09.annotation.length <= 1000, "VM-09 : annotation de 1 à 1 000 caractères");
exiger(ECRANS.some((ecran) => ecran.chemin === vm09.attendus.ecran && ecran.titre === vm09.attendus.titre),
  "VM-09 : l'écran figure dans ecrans.json avec le même titre");
export const VM09 = {
  ...vm09,
  tenant: texte(vm09.tenant, "tenant"),
  /** Identifiant court de l'usager affiché par la liste (8 premiers caractères de l'identifiant interne). */
  usagerCourt: vm09.usagerDemonstration.slice(0, 8),
  attendus: Object.fromEntries(Object.entries(vm09.attendus).map(([cle, valeur]) => [cle, texte(valeur, `attendus.${cle}`)])) as
    Readonly<Record<keyof typeof vm09.attendus, string>>,
};

valeursAuGabarit(vm11.antimicrobien.gabaritCode);
valeursAuGabarit(vm11.regle.gabaritCode);
vm11.patient.identifiants.forEach((identifiant) => { valeursAuGabarit(identifiant.gabaritValeur); });
exiger(vm11.tenant === vm10.tenant && vm11.approbateur === vm10.approbateur,
  "VM-11 : tenant et approbateur identiques à VM-10 (règle approuvée par une autre personne que sa rédactrice)");
exiger(/^[A-Z][0-9]{2}[A-Z]{2}[0-9]{2}$/.test(vm11.antimicrobien.codeAtc), "VM-11 : antimicrobien.codeAtc conforme (7 caractères ATC)");
exiger(vm11.regle.strategie === "PROPHYLAXIE_MOMENT", "VM-11 : la règle du tir juge le moment (alerte « absente » sans dose)");
exiger(/^\d{2}:\d{2}$/.test(vm11.chirurgie.incision) && /^\d{2}:\d{2}$/.test(vm11.chirurgie.fin)
  && vm11.chirurgie.incision < vm11.chirurgie.fin, "VM-11 : heures HH:MM de la chirurgie, l'incision avant la fin, le même jour");
exiger(ECRANS.some((ecran) => ecran.chemin === vm11.attendus.ecranAntibioprophylaxie),
  "VM-11 : l'écran de l'antibioprophylaxie figure dans ecrans.json");

/**
 * VM-11 — antibioprophylaxie chirurgicale : molécule de prophylaxie placée sous surveillance et règle « moment » propres au tir,
 * approuvée par une autre personne ; usager créé par l'API ; type de chirurgie du catalogue de démonstration.
 */
export const VM11 = {
  ...vm11,
  tenant: texte(vm11.tenant, "tenant"),
  approbateur: texte(vm11.approbateur, "approbateur"),
  patient: vm11.patient as PatientGabarit,
  attendus: Object.fromEntries(Object.entries(vm11.attendus).map(([cle, valeur]) => [cle, texte(valeur, `attendus.${cle}`)])) as
    Readonly<Record<keyof typeof vm11.attendus, string>>,
};

/** VM-12 — interventions : même tenant que VM-10 (alerte émise par le même chemin), type et résultat des catalogues de démonstration. */
valeursAuGabarit(vm12.intervention.gabaritRecommandation);
valeursAuGabarit(vm12.intervention.gabaritCommentaire);
exiger(vm12.tenant === vm10.tenant, "VM-12 : tenant identique à VM-10 (l'alerte vient de son dépistage)");
exiger(/^[A-Z0-9][A-Z0-9_.-]{0,39}$/.test(vm12.intervention.type) && /^[A-Z0-9][A-Z0-9_.-]{0,39}$/.test(vm12.intervention.resultat),
  "VM-12 : codes de type et de résultat conformes au référentiel");
exiger(["lienIntervenir", "titreConsignation"].every((cle) => vm12.attendus[cle as keyof typeof vm12.attendus].includes("{regle}")),
  "VM-12 : les libellés liés à l'alerte nomment la règle ({regle})");
exiger(["boutonSuivi", "titreSuivi", "boutonHistorique", "titreHistorique", "boutonCorrection", "titreCorrection"]
  .every((cle) => vm12.attendus[cle as keyof typeof vm12.attendus].includes("{contexte}")), "VM-12 : les libellés d'une intervention la nomment ({contexte})");
exiger(ECRANS.some((ecran) => ecran.chemin === vm12.attendus.ecranInterventions && ecran.titre === vm12.attendus.titre),
  "VM-12 : l'écran figure dans ecrans.json avec le même titre");
export const VM12 = {
  ...vm12,
  tenant: texte(vm12.tenant, "tenant"),
  attendus: Object.fromEntries(Object.entries(vm12.attendus).map(([cle, valeur]) => [cle, texte(valeur, `attendus.${cle}`)])) as
    Readonly<Record<keyof typeof vm12.attendus, string>>,
};

/** VM-13 — notes évolutives : même tenant que VM-12, modèle de démonstration REVISION-ATB, type de document NOTE-ATB. */
valeursAuGabarit(vm13.intervention.gabaritRecommandation);
valeursAuGabarit(vm13.note.gabaritTexte);
exiger(vm13.tenant === vm12.tenant, "VM-13 : tenant identique à VM-12 (catalogues et modèle de démonstration)");
exiger(["ouvrir", "champTexte", "signer"].every((cle) => vm13.attendus[cle as keyof typeof vm13.attendus].includes("{version}")),
  "VM-13 : les libellés d'une version la nomment ({version})");
exiger(ECRANS.some((ecran) => ecran.chemin === vm13.attendus.ecranModeles && ecran.titre === vm13.attendus.titreModeles),
  "VM-13 : l'écran des modèles figure dans ecrans.json avec le même titre");
export const VM13 = {
  ...vm13,
  tenant: texte(vm13.tenant, "tenant"),
  attendus: Object.fromEntries(Object.entries(vm13.attendus).map(([cle, valeur]) => [cle, texte(valeur, `attendus.${cle}`)])) as
    Readonly<Record<keyof typeof vm13.attendus, string>>,
};

/** VM-13c — dépôt des notes au dossier de l'usager : stratégie du tenant de démonstration, administrée avec les interfaces. */
export const VM13C = {
  ...vm13c,
  attendus: Object.fromEntries(Object.entries(vm13c.attendus).map(([cle, valeur]) => [cle, texte(valeur, `attendus.${cle}`)])) as
    Readonly<Record<keyof typeof vm13c.attendus, string>>,
};

/** VM-13d — qui scelle les notes signées : le tenant de démonstration n'a aucun certificat d'établissement (jamais versionné). */
export const VM13D = {
  ...vm13d,
  attendus: Object.fromEntries(Object.entries(vm13d.attendus).map(([cle, valeur]) => [cle, texte(valeur, `attendus.${cle}`)])) as
    Readonly<Record<keyof typeof vm13d.attendus, string>>,
};
exiger(ECRANS.some((ecran) => ecran.chemin === vm13d.attendus.ecran), "VM-13d : l'écran des modèles de note figure dans ecrans.json");

/** VM-13e — cachet VinaSign des notes signées : écran des modèles, tenant de démonstration sans application VinaSign. */
export const VM13E = {
  ...vm13e,
  attendus: Object.fromEntries(Object.entries(vm13e.attendus).map(([cle, valeur]) => [cle, texte(valeur, `attendus.${cle}`)])) as
    Readonly<Record<keyof typeof vm13e.attendus, string>>,
};
exiger(ECRANS.some((ecran) => ecran.chemin === vm13e.attendus.ecran), "VM-13e : l'écran des modèles de note figure dans ecrans.json");

/** VM-15 — rapports : même tenant que VM-12 (catalogues d'intervention), rapports préconfigurés de démonstration. */
valeursAuGabarit(vm15.intervention.gabaritRecommandation);
exiger(vm15.tenant === vm12.tenant, "VM-15 : tenant identique à VM-12 (catalogues et rapports préconfigurés de démonstration)");
exiger(/^[A-Z0-9][A-Z0-9_.-]{0,39}$/.test(vm15.attendus.codeModele), "VM-15 : code du rapport préconfiguré conforme");
exiger(ECRANS.some((ecran) => ecran.chemin === vm15.attendus.ecranRapports && ecran.titre === vm15.attendus.titreRapports)
  && ECRANS.some((ecran) => ecran.chemin === vm15.attendus.ecranModeles && ecran.titre === vm15.attendus.titreModeles),
  "VM-15 : les deux écrans figurent dans ecrans.json avec le même titre");
export const VM15 = {
  ...vm15,
  tenant: texte(vm15.tenant, "tenant"),
  attendus: Object.fromEntries(Object.entries(vm15.attendus).map(([cle, valeur]) => [cle, texte(valeur, `attendus.${cle}`)])) as
    Readonly<Record<keyof typeof vm15.attendus, string>>,
};

/** VM-16 — corrélations : type CORRELATION de l'écran des rapports (VM-15), critères dans l'adresse. */
exiger(vm16.attendus.adresse.startsWith(`${vm15.attendus.ecranRapports}?type=CORRELATION&`), "VM-16 : l'adresse ouvre l'écran des rapports sur les corrélations");
export const VM16 = {
  ...vm16,
  attendus: Object.fromEntries(Object.entries(vm16.attendus).map(([cle, valeur]) => [cle, texte(valeur, `attendus.${cle}`)])) as
    Readonly<Record<keyof typeof vm16.attendus, string>>,
};

/** VM-18 — médecin prescripteur (EF-04, EF-07) : RAS de VM-07 dont l'ORC porte ORC-12 (identifiant ^ famille ^ prénom). */
exiger(vm18.ordre.split("|")[12] === "{medecin}^{famille}^{prenomMedecin}", "VM-18 : {medecin}^{famille}^{prenomMedecin} en ORC-12");
exiger(vm07.administration.segments.filter((segment) => segment.startsWith("ORC|")).length === 1, "VM-18 : un seul ORC à remplacer");
vm18.prescripteurs.forEach((prescripteur) => {
  exiger(/^[A-Za-z0-9][A-Za-z0-9_.-]{0,59}$/.test(prescripteur.identifiant), `VM-18 : identifiant « ${prescripteur.identifiant} » conforme`);
  exiger(prescripteur.administrations.every((rang) => vm07.administrations[rang] !== undefined),
    `VM-18 : administrations de « ${prescripteur.identifiant} » prises dans le jeu VM-07`);
  exiger(vm18.attendus.lignes.some((ligne) => ligne.entete === `${prescripteur.famille}, ${prescripteur.prenom} (${prescripteur.identifiant})`
    && ligne.administrations === String(prescripteur.administrations.length)), `VM-18 : ligne attendue de « ${prescripteur.identifiant} »`);
});
export const VM18 = {
  ...vm18,
  /** Gabarit RAS de VM-07, l'ORC remplacé par celui qui porte le prescripteur. */
  administration: { evenement: "O17", segments: vm07.administration.segments
    .map((segment) => (segment.startsWith("ORC|") ? vm18.ordre : segment)) } satisfies GabaritHl7,
};

exiger(Object.values(vm19.usagers).every((id) => /^[0-9a-f-]{36}$/.test(id)), "VM-19 : usagers de démonstration désignés par UUID");
exiger(new Set(Object.values(vm19.usagers).map((id) => id.slice(0, 8))).size === Object.keys(vm19.usagers).length,
  "VM-19 : identifiants courts (8 caractères) distincts");
exiger(vm19.motifs.retenu.length <= 20 && vm19.motifs.tropLong.length > 20, "VM-19 : motif retenu ≤ 20 caractères, motif refusé > 20");
exiger(vm19.listeUnite === vm09.listeUnite.nom, "VM-19 : même liste d'unité de démonstration que VM-09");
export const VM19 = {
  ...vm19,
  /** Identifiants courts affichés par la liste (8 premiers caractères). */
  courts: { pneumonie: vm19.usagers.pneumonie.slice(0, 8), orthopedie: vm19.usagers.orthopedie.slice(0, 8) },
  attendus: Object.fromEntries(Object.entries(vm19.attendus).map(([cle, valeur]) => [cle, texte(valeur, `attendus.${cle}`)])) as
    Readonly<Record<keyof typeof vm19.attendus, string>>,
};

exiger(Object.values(vm20.connecteurs).every((connecteur) => /^[A-Z0-9][A-Z0-9_-]{0,29}$/.test(connecteur.code)
  && /^[A-Z0-9][A-Z0-9_-]{0,29}$/.test(connecteur.systemeSource)), "VM-20 : codes de connecteur et systèmes sources au format du serveur");
exiger(vm20.connecteurs.medUrge.systemeSource !== vm20.connecteurs.eClinibase.systemeSource, "VM-20 : un système source par connecteur");
export const VM20 = {
  ...vm20,
  tenant: texte(vm20.tenant, "tenant"),
  inscription: gabaritHl7(vm20.inscription, "inscription"),
  admission: gabaritHl7(vm20.admission, "admission"),
  annulation: gabaritHl7(vm20.annulation, "annulation"),
};

exiger(/^\d{4}-\d{2}-\d{2}$/.test(vm21.periodeInvalide.debut) && /^\d{4}-\d{2}-\d{2}$/.test(vm21.periodeInvalide.fin)
  && vm21.periodeInvalide.fin < vm21.periodeInvalide.debut, "VM-21 : période invalide (fin avant début, dates ISO)");
export const VM21 = {
  ...vm21,
  attendus: Object.fromEntries(Object.entries(vm21.attendus).map(([cle, valeur]) => [cle, texte(valeur, `attendus.${cle}`)])) as
    Readonly<Record<keyof typeof vm21.attendus, string>>,
};

/** VM-24 — programme complet d'antibiogouvernance (EF-20) : P1 à P6 enchaînés sur un même usager. */
export const VM24 = {
  ...vm24,
  attendus: Object.fromEntries(Object.entries(vm24.attendus).map(([cle, valeur]) => [cle, texte(valeur, `attendus.${cle}`)])) as
    Readonly<Record<keyof typeof vm24.attendus, string>>,
};

const ETATS_ALERTE = ["NOUVELLE", "VUE", "REPORTEE", "TRAITEE", "IMPERTINENTE"];
exiger(vm26.etats.length > 1 && vm26.etats.every((etat) => ETATS_ALERTE.includes(etat)), "VM-26 : au moins deux états d'alerte connus");
exiger(/^\d{4}-\d{2}-\d{2}$/.test(vm26.periodeInversee.du) && /^\d{4}-\d{2}-\d{2}$/.test(vm26.periodeInversee.au)
  && vm26.periodeInversee.au < vm26.periodeInversee.du, "VM-26 : période inversée (fin avant début, dates ISO)");
exiger(vm26.attendus.ecranListes === vm09.attendus.ecran, "VM-26 : même écran des listes de travail que VM-09");
/** VM-26 — filtres combinés des alertes, des interventions et des listes de travail, portés par l'adresse (EF-04, EF-17). */
export const VM26 = {
  ...vm26,
  attendus: Object.fromEntries(Object.entries(vm26.attendus).map(([cle, valeur]) => [cle, texte(valeur, `attendus.${cle}`)])) as
    Readonly<Record<keyof typeof vm26.attendus, string>>,
};

exiger(vm27.longueurIdentifiantCourt === 8, "VM-27 : identifiant court de huit caractères (maquettes 09 et 11)");
exiger(["bandeauUsager", "lienFiche"].every((cle) => vm27.attendus[cle as keyof typeof vm27.attendus].includes("{usager}")),
  "VM-27 : le bandeau et le lien nomment l'usager par son identifiant court ({usager})");
exiger(vm27.attendus.ecranFiche.includes("{patientId}"), "VM-27 : la fiche s'ouvre par l'identifiant interne ({patientId})");
exiger(vm27.attendus.ecranAlertes === vm10.attendus.ecranAlertes && vm27.attendus.ecranInterventions === vm12.attendus.ecranInterventions,
  "VM-27 : mêmes écrans d'alertes et d'interventions que VM-10 et VM-12");
exiger(ECRANS.some((ecran) => ecran.chemin.startsWith(`${vm27.attendus.ecranAlertes}?patientId=`)),
  "VM-27 : la liste des alertes filtrée sur un usager figure dans ecrans.json");
structureFixe(vm27.installation, "installation");
structureFixe(vm27.unite, "unite");
valeursAuGabarit(vm27.patient.gabaritDossier);
valeursAuGabarit(vm27.visite.gabaritNumero);
exiger(vm27.tenant === vm12.tenant, "VM-27 : tenant identique à VM-12 (intervention consignée sur l'usager admis)");
exiger(/^\d{12}$/.test(vm27.admission) && /^\d{8}$/.test(vm27.patient.naissance), "VM-27 : admission AAAAMMJJHHMM, naissance AAAAMMJJ");
exiger(vm27.messages.admission.segments.some((segment) => segment.startsWith(`PV1|1|I|${vm27.unite.code}^`)),
  "VM-27 : l'admission place l'usager dans l'unité du jeu (PV1-3)");
exiger(vm27.attendus.lieuConnu === `${vm27.unite.nom} (${vm27.installation.code})`,
  "VM-27 : le lieu attendu est « Unité (CODE) » de l'unité et de l'installation du jeu");
/** VM-27 — usager et lieu dans les alertes et les interventions, alertes ouvertes sur la fiche (EF-11, EF-13, EF-17). */
export const VM27 = {
  ...vm27,
  tenant: texte(vm27.tenant, "tenant"),
  admissionAdt: gabaritHl7(vm27.messages.admission, "admission"),
  attendus: Object.fromEntries(Object.entries(vm27.attendus).map(([cle, valeur]) => [cle, texte(valeur, `attendus.${cle}`)])) as
    Readonly<Record<keyof typeof vm27.attendus, string>>,
};
