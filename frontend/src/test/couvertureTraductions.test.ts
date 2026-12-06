import { readdirSync } from "node:fs";
import { dirname, join, relative, resolve } from "node:path";
import { fileURLToPath } from "node:url";
import ts from "typescript";
import { beforeAll, describe, expect, it } from "vitest";
import { routes } from "../app/routes/routes";
import enCA from "../commun/i18n/ressources/en-CA.json";
import frCA from "../commun/i18n/ressources/fr-CA.json";
import { LANGUES_AIDE } from "../configuration/domaine/modele/Aide";
import { cleAide } from "../configuration/domaine/regle/aide";
import { NATURES_ACCES } from "../identite/domaine/modele/JournalAcces";
import { FILTRES_MULTIPLES } from "../microbiologie/domaine/regle/filtresCumul";

/*
 * Essai de couverture i18n (VM-22, EF-01 : « aucune chaîne en dur ; catalogue fr-CA complet »). Chaque clé passée à `t(…)` ou à
 * `i18nKey` dans le code livré doit exister, non vide, en fr-CA ET en en-CA. Les clés construites (`t(\`a.${b}\`)`) sont énumérées
 * par le vérificateur de types quand la partie calculée est une union de littéraux, une constante, un objet constant ou le retour
 * d'une fonction du projet ; sinon par la table ENSEMBLES ci-dessous, dont chaque entrée dit d'où vient l'ensemble. Une clé
 * construite que ni le typage ni la table ne réduisent fait échouer l'essai : aucune n'est ignorée en silence.
 */

type Catalogue = Readonly<Record<string, unknown>>;
type Emplacements = Map<string, string[]>;

const FRONTEND = resolve(dirname(fileURLToPath(import.meta.url)), "..", "..");
const SOURCES = join(FRONTEND, "src");
const CATALOGUES: readonly (readonly [string, Catalogue])[] = [["fr-CA", frCA], ["en-CA", enCA]];

/** Repères des routes (groupe, vue, aide) : source des clés de navigation, du fil d'Ariane et des aides d'écran. */
const REPERES = routes.flatMap((route) => [route, ...(route.children ?? [])])
  .map((route) => route.handle as { groupe: string; vue: string; aide?: string } | undefined)
  .filter((handle) => handle !== undefined);
const CLES_AIDE = [...new Set(REPERES.map(cleAide))];

function cles(prefixe: string, valeurs: readonly string[], suffixe = ""): readonly string[] {
  return valeurs.map((valeur) => `${prefixe}${valeur}${suffixe}`);
}

/** Serveur : codes des motifs d'alerte (decision.domaine.politique.*#MOTIF, PRECOCE, TARDIVE, ABSENTE), rendus avec leurs arguments. */
const MOTIFS_ALERTE = ["duree-depassee", "desescalade-possible", "passage-iv-po", "molecule-surveillee", "prescription-hors-parametres",
  "ajustement-renal", "prophylaxie-choix", "prophylaxie-precoce", "prophylaxie-tardive", "prophylaxie-absente", "prophylaxie-prolongee"];

/**
 * Ensembles fermés des parties calculées typées `string` (le plus souvent des codes rendus par le serveur). Clé : le motif, `*` pour
 * chaque partie calculée ; ou, pour une clé passée toute faite, « fichier → expression ». Valeur : toutes les clés possibles.
 */
const ENSEMBLES: Readonly<Record<string, readonly string[]>> = {
  // Natures du journal des accès (VM-21) : liste fermée du serveur, reprise par NATURES_ACCES.
  "identite.journalAcces.nature.*": cles("identite.journalAcces.nature.", NATURES_ACCES),
  "aide.*.titre": cles("aide.", CLES_AIDE, ".titre"),
  "aide.*.objet": cles("aide.", CLES_AIDE, ".objet"),
  "configuration/ui/composant/ContenuAide.tsx → cle": [...cles("aide.", CLES_AIDE, ".etapes"), ...cles("aide.", CLES_AIDE, ".notions")],
  "aide.ui.tenant.langue.*": cles("aide.ui.tenant.langue.", LANGUES_AIDE),
  "application.groupe.*": cles("application.groupe.", REPERES.map((reperes) => reperes.groupe)),
  // Libellés de la navigation (GROUPES de routes.tsx) et du fil d'Ariane : la vue de chaque route repérée.
  "application.*": cles("application.", REPERES.map((reperes) => reperes.vue)),
  // Constantes INDICATEURS et CONFIANCE de commun/ui/page/PageVitrine.tsx, passées au composant Preuves.
  "vitrine.*.*.titre": [...cles("vitrine.indicateurs.", ["consommation", "antibiogrammes", "interventions", "correlations"], ".titre"),
    ...cles("vitrine.confiance.", ["hebergement", "loi25", "annuaire", "hl7", "francais", "terminologie"], ".titre")],
  "vitrine.*.*.texte": [...cles("vitrine.indicateurs.", ["consommation", "antibiogrammes", "interventions", "correlations"], ".texte"),
    ...cles("vitrine.confiance.", ["hebergement", "loi25", "annuaire", "hl7", "francais", "terminologie"], ".texte")],
  // Seuls les indicateurs dont VinaMedic déclare la permission (integration.lire) ; les cinq autres de l'énumération serveur
  // IndicateurTableau viennent du socle PCI (écart nommé dans la fiche VM-22).
  "configuration.indicateur.*": cles("configuration.indicateur.", ["EXCEPTIONS", "CONNECTEURS_ACTIFS"]),
  // Serveur : decision.domaine.valeur.TypeCritere.
  "decision.strategie.*": cles("decision.strategie.", ["DUREE_DEPASSEE", "DESESCALADE_POSSIBLE", "PASSAGE_IV_PO", "MOLECULE_SURVEILLEE",
    "PRESCRIPTION_HORS_PARAMETRES", "AJUSTEMENT_RENAL", "PROPHYLAXIE_CHOIX", "PROPHYLAXIE_MOMENT", "PROPHYLAXIE_PROLONGEE"]),
  // Serveur : noms des DefinitionParametre déclarés par les politiques de decision.domaine.politique, Cible et CibleChirurgicale.
  "decision.parametre.*": cles("decision.parametre.", ["molecules", "classesAtc", "typesChirurgie", "dureeMaxJours", "dureeMaxHeures",
    "fenetreJours", "joursMin", "minutesAvantMax", "doseMax", "doseMin", "seuil", "analyse", "unite", "voie", "voieParenterale",
    "alternatives", "moleculesRecommandees"]),
  "decision/ui/composant/TableauAlertes.tsx → alerte.motif.code": cles("decision.motif.", MOTIFS_ALERTE),
  "intervention/ui/modale/ModaleConsignation.tsx → alerte.motif.code": cles("decision.motif.", MOTIFS_ALERTE),
  // Serveur : incident.domaine.valeur.NatureEvenement.
  "incident.natures.*": cles("incident.natures.", ["ACCES_ANORMAL"]),
  // Client : types StrategieDepot et StatutDepot (intervention/domaine/modele/Depot.ts) ; serveur : StrategieDepotDossier, StatutDepotDossier.
  "intervention.depots.strategie.*": cles("intervention.depots.strategie.", ["AUCUN", "HL7_MDM", "RECUPERATION"]),
  "intervention.depots.strategie.explication.*": cles("intervention.depots.strategie.explication.", ["AUCUN", "HL7_MDM", "RECUPERATION"]),
  "intervention.depots.statut.*": cles("intervention.depots.statut.", ["EN_ATTENTE", "DEPOSE", "ECHEC"]),
  "intervention.depots.note.*": cles("intervention.depots.note.", ["EN_ATTENTE", "DEPOSE", "ECHEC"]),
  // Serveur : EnvoiDossierUsager (motifs de refus), DeposerNotesGestionnaire.DESTINATION_ABSENTE, MessageMdm (« accuse- » + MSA-1).
  "intervention.depots.motif.*": cles("intervention.depots.motif.", ["destination-non-permise", "connexion-impossible", "delai-depasse",
    "accuse-illisible", "document-trop-volumineux", "destination-absente", "accuse-AE", "accuse-AR", "accuse-CE", "accuse-CR"]),
  // Serveur : CatalogueModules, modules qui déclarent au moins une permission (paquet de chaque ReglesAcces).
  "plateforme.module.*": cles("plateforme.module.", ["audit", "configuration", "consommation", "decision", "identite", "incident",
    "integration", "intervention", "laboratoire", "microbiologie", "notification", "organisation", "parcours", "patient", "pharmacie",
    "portabilite", "rapport", "referentiel", "retention", "suivi"]),
  // Constante LANGUES de locataire/ui/modale/ModaleInscriptionLocataire.tsx.
  "plateforme.langues.*": cles("plateforme.langues.", ["fr-CA", "en-CA"]),
  // Champs refusés par le serveur : paramètres de l'antibiogramme cumulé (du, au et filtres multiples).
  "microbiologie.cumul.filtres.*": cles("microbiologie.cumul.filtres.", ["du", "au", ...FILTRES_MULTIPLES]),
  // Serveur : notification.domaine.valeur.TypeNotification et motifs d'échec de l'envoi.
  "notification.type.*": cles("notification.type.", ["ALERTE_PORTEUR", "MESSAGE_EN_EXCEPTION", "EVENEMENT_SECURITE", "COMPLICATION"]),
  "notification.aide.*": cles("notification.aide.", ["ALERTE_PORTEUR", "MESSAGE_EN_EXCEPTION", "EVENEMENT_SECURITE", "COMPLICATION"]),
  "notification.motif.*": cles("notification.motif.", ["canal-non-configure", "echec-passager"]),
  // Serveur : TypeRapport, puis filtres, regroupements, colonnes et synthèses déclarés par chaque Source…Adaptateur du rapport.
  "rapport.type.*": cles("rapport.type.", ["CONSOMMATION", "ALERTES", "INTERVENTIONS", "RESISTANCE", "CORRELATION"]),
  "rapport.filtre.*": cles("rapport.filtre.", ["installations", "unites", "molecules", "classesAtc", "medecins", "regles", "types",
    "organismes", "antimicrobiens", "evenements"]),
  "rapport.regroupement.*": cles("rapport.regroupement.", ["MOLECULE", "CLASSE_ATC", "UNITE", "INSTALLATION", "MEDECIN", "REGLE",
    "TYPE_RESULTAT", "ORGANISME_ANTIMICROBIEN", "INSTALLATION_TRIMESTRE", "INSTALLATION_MOIS", "UNITE_TRIMESTRE", "UNITE_MOIS"]),
  "rapport.colonne.*": cles("rapport.colonne.", ["molecule", "classe_atc", "unite", "installation", "medecin", "ddd", "dot", "lot",
    "dddPour1000", "dotPour1000", "lotPour1000", "joursPresence", "regle", "etat.NOUVELLE", "etat.VUE", "etat.REPORTEE", "etat.TRAITEE",
    "etat.IMPERTINENTE", "total", "type", "resultat", "nombre", "organisme", "antimicrobien", "sensibles", "intermediaires",
    "resistants", "pourcentageSensible", "niveau", "periode", "pourcentageResistant", "incidencePour10000"]),
  "rapport.synthese.*": cles("rapport.synthese.", ["consommation-resistance", "consommation-evenements", "consommation-resistance-decalee",
    "consommation-evenements-decalee"]),
  // Serveur : retention.domaine.valeur.CategorieRetention, FamilleConservation, OperationConservation.
  "retention.categorie.*": cles("retention.categorie.", ["TRACES_MESSAGES", "QUARANTAINE_MESSAGES", "NOTIFICATIONS",
    "CONSULTATIONS_SENSIBLES", "JOURNAL_ACCES", "SEJOURS_CLOS", "INTERVENTIONS"]),
  "retention.famille.*": cles("retention.famille.", ["CLINIQUE", "SURVEILLANCE", "ADMINISTRATIVE", "AUDIT"]),
  "retention.operation.*": cles("retention.operation.", ["ARCHIVAGE", "DESTRUCTION", "DISPOSITION"]),
  // Serveur : audit.domaine.valeur.NatureConsultation.
  "audit.consultations.natures.*": cles("audit.consultations.natures.", ["DEMASQUAGE_IDENTIFIANT", "EXPORT_NOMINATIF",
    "TRANSMISSION_EXTERNE", "LIGNE_TEMPS", "INTERVENTION_CONSIGNEE", "INTERVENTION_SUIVIE", "INTERVENTION_CORRIGEE", "NOTE_GENEREE",
    "NOTE_MODIFIEE", "NOTE_SIGNEE", "NOTE_IMPRIMEE", "NOTE_DEPOSEE"]),
  // Valeurs passées par TableauFenetre et TableauConsommation au composant ValeurAbsente.
  "consommation/ui/composant/ValeurAbsente.tsx → explication": ["consommation.infection.dddAbsente", "consommation.indicateurAbsent"],
};

/**
 * Ensembles ouverts, assumés : les codes d'erreur RFC 9457 rendus par le serveur (`commun.erreur.<code>`). Le client ne peut pas les
 * énumérer ; leur parité avec le serveur est un écart nommé dans la fiche VM-22.
 */
const OUVERTS: Readonly<Record<string, string>> = {
  "commun.erreur.*": "codes d'erreur du serveur (RFC 9457)",
};

/* ---------- Lecture du code livré ---------- */

function fichiersLivres(): readonly string[] {
  return readdirSync(SOURCES, { recursive: true, encoding: "utf8" })
    .filter((fichier) => /\.tsx?$/.test(fichier) && !/\.(test|d)\.tsx?$/.test(fichier) && !fichier.startsWith("test/"))
    .map((fichier) => join(SOURCES, fichier));
}

function programme(fichiers: readonly string[]): ts.Program {
  const lu = ts.readConfigFile(join(FRONTEND, "tsconfig.json"), (chemin) => ts.sys.readFile(chemin));
  const options = ts.parseJsonConfigFileContent(lu.config, ts.sys, FRONTEND).options;
  return ts.createProgram(fichiers, { ...options, types: [], noEmit: true });
}

function deroule(expression: ts.Expression): ts.Expression {
  if (ts.isParenthesizedExpression(expression) || ts.isAsExpression(expression) || ts.isNonNullExpression(expression)
    || ts.isSatisfiesExpression(expression)) return deroule(expression.expression);
  return expression;
}

function union(...ensembles: (readonly string[] | null)[]): readonly string[] | null {
  return ensembles.some((ensemble) => ensemble === null) ? null : ensembles.flatMap((ensemble) => ensemble ?? []);
}

function declarationConstante(verificateur: ts.TypeChecker, identifiant: ts.Identifier): ts.Expression | undefined {
  const declaration = verificateur.getSymbolAtLocation(identifiant)?.valueDeclaration;
  if (declaration === undefined || !ts.isVariableDeclaration(declaration)) return undefined;
  return (ts.getCombinedNodeFlags(declaration) & ts.NodeFlags.Const) === 0 ? undefined : declaration.initializer;
}

/** Littéraux d'un objet ou d'un tableau constant (`TEXTES[changement].titre`, `ETATS[etat]`) : tous ses textes, en profondeur. */
function litterauxDeLaBase(verificateur: ts.TypeChecker, expression: ts.Expression): readonly string[] | null {
  const base = deroule(expression);
  if (ts.isPropertyAccessExpression(base) || ts.isElementAccessExpression(base)) return litterauxDeLaBase(verificateur, base.expression);
  if (ts.isObjectLiteralExpression(base) || ts.isArrayLiteralExpression(base)) return textesDe(base);
  if (!ts.isIdentifier(base)) return null;
  const initialisation = declarationConstante(verificateur, base);
  return initialisation === undefined ? null : litterauxDeLaBase(verificateur, initialisation);
}

function textesDe(noeud: ts.Node): readonly string[] {
  if (ts.isStringLiteralLike(noeud)) return ts.isPropertyAssignment(noeud.parent) && noeud.parent.name === noeud ? [] : [noeud.text];
  return noeud.getChildren().flatMap(textesDe);
}

/** Retours d'une fonction du projet (`cleChiffrement(ecouteur)`). */
function retoursDeLAppel(verificateur: ts.TypeChecker, appel: ts.CallExpression): readonly string[] | null {
  const declaration = verificateur.getResolvedSignature(appel)?.declaration;
  if (declaration === undefined || !ts.isFunctionLike(declaration) || !("body" in declaration)) return null;
  const corps = declaration.body as ts.Node | undefined;
  if (corps === undefined) return null;
  if (!ts.isBlock(corps)) return valeursDe(verificateur, corps as ts.Expression);
  return union(...retours(corps).map((retour) => valeursDe(verificateur, retour)));
}

function retours(noeud: ts.Node): readonly ts.Expression[] {
  if (ts.isReturnStatement(noeud)) return noeud.expression === undefined ? [] : [noeud.expression];
  return ts.isFunctionLike(noeud) ? [] : noeud.getChildren().flatMap(retours);
}

function parLeType(verificateur: ts.TypeChecker, expression: ts.Expression): readonly string[] | null {
  const type = verificateur.getTypeAtLocation(expression);
  const membres = type.isUnion() ? type.types : [type];
  return membres.every((membre) => membre.isStringLiteral()) ? membres.map((membre) => membre.value) : null;
}

function parLaDeclaration(verificateur: ts.TypeChecker, expression: ts.Expression): readonly string[] | null {
  if (ts.isCallExpression(expression)) return retoursDeLAppel(verificateur, expression);
  if (ts.isPropertyAccessExpression(expression) || ts.isElementAccessExpression(expression)) return litterauxDeLaBase(verificateur, expression);
  if (!ts.isIdentifier(expression)) return null;
  const initialisation = declarationConstante(verificateur, expression);
  return initialisation === undefined ? null : valeursDe(verificateur, initialisation);
}

function produit(verificateur: ts.TypeChecker, gabarit: ts.TemplateExpression): readonly string[] | null {
  return gabarit.templateSpans.reduce<readonly string[] | null>((prefixes, partie) => {
    const valeurs = valeursDe(verificateur, partie.expression);
    if (prefixes === null || valeurs === null) return null;
    return prefixes.flatMap((prefixe) => valeurs.map((valeur) => `${prefixe}${valeur}${partie.literal.text}`));
  }, [gabarit.head.text]);
}

/** Toutes les valeurs possibles d'une expression de clé, ou `null` si ni le typage ni la déclaration ne la réduisent. */
function valeursDe(verificateur: ts.TypeChecker, brute: ts.Expression): readonly string[] | null {
  const expression = deroule(brute);
  if (ts.isStringLiteralLike(expression)) return [expression.text];
  if (ts.isConditionalExpression(expression)) return union(valeursDe(verificateur, expression.whenTrue), valeursDe(verificateur, expression.whenFalse));
  if (ts.isBinaryExpression(expression) && expression.operatorToken.kind === ts.SyntaxKind.QuestionQuestionToken) {
    return union(valeursDe(verificateur, expression.left), valeursDe(verificateur, expression.right));
  }
  if (ts.isTemplateExpression(expression)) return produit(verificateur, expression);
  return parLeType(verificateur, expression) ?? parLaDeclaration(verificateur, expression);
}

function motifDe(expression: ts.Expression, fichier: string): string {
  const brute = deroule(expression);
  if (!ts.isTemplateExpression(brute)) return `${fichier} → ${brute.getText()}`;
  return brute.head.text + brute.templateSpans.map((partie) => `*${partie.literal.text}`).join("");
}

function ajouter(emplacements: Emplacements, cle: string, ou: string): void {
  emplacements.set(cle, [...(emplacements.get(cle) ?? []), ou]);
}

/** Argument de clé d'un nœud : premier argument de `t(…)` / `i18n.t(…)`, ou valeur de l'attribut `i18nKey`. */
function argumentDeCle(noeud: ts.Node): ts.Expression | undefined {
  if (ts.isCallExpression(noeud)) {
    const appele = noeud.expression;
    const nom = ts.isIdentifier(appele) ? appele.text : ts.isPropertyAccessExpression(appele) ? appele.name.text : "";
    return nom === "t" ? noeud.arguments[0] : undefined;
  }
  if (!ts.isJsxAttribute(noeud) || noeud.name.getText() !== "i18nKey" || noeud.initializer === undefined) return undefined;
  return ts.isJsxExpression(noeud.initializer) ? noeud.initializer.expression : noeud.initializer;
}

interface Inventaire {
  readonly cles: Emplacements;
  readonly construites: Emplacements;
}

function inventorier(): Inventaire {
  const fichiers = fichiersLivres();
  const projet = programme(fichiers);
  const verificateur = projet.getTypeChecker();
  const inventaire: Inventaire = { cles: new Map(), construites: new Map() };
  for (const source of fichiers.map((fichier) => projet.getSourceFile(fichier)).filter((source) => source !== undefined)) {
    const fichier = relative(SOURCES, source.fileName);
    const visiter = (noeud: ts.Node): void => {
      const argument = argumentDeCle(noeud);
      if (argument !== undefined) recenser(verificateur, inventaire, argument, { fichier, ligne: source.getLineAndCharacterOfPosition(argument.getStart()).line + 1 });
      ts.forEachChild(noeud, visiter);
    };
    visiter(source);
  }
  return inventaire;
}

interface Lieu {
  readonly fichier: string;
  readonly ligne: number;
}

function recenser(verificateur: ts.TypeChecker, inventaire: Inventaire, argument: ts.Expression, lieu: Lieu): void {
  const ou = `${lieu.fichier}:${String(lieu.ligne)}`;
  const valeurs = valeursDe(verificateur, argument);
  if (valeurs === null) ajouter(inventaire.construites, motifDe(argument, lieu.fichier), ou);
  else valeurs.forEach((cle) => { ajouter(inventaire.cles, cle, ou); });
}

/* ---------- Lecture des catalogues ---------- */

/** Valeur d'une clé comme la trouve i18next : un segment de clé peut lui-même contenir des points (`commun.erreur.commun.erreur-interne`). */
function valeurDe(noeud: unknown, segments: readonly string[]): unknown {
  if (segments.length === 0) return noeud;
  if (noeud === null || typeof noeud !== "object" || Array.isArray(noeud)) return undefined;
  for (let longueur = 1; longueur <= segments.length; longueur += 1) {
    const valeur = valeurDe((noeud as Catalogue)[segments.slice(0, longueur).join(".")], segments.slice(longueur));
    if (valeur !== undefined) return valeur;
  }
  return undefined;
}

function estRenseignee(valeur: unknown): boolean {
  if (typeof valeur === "string") return valeur.trim() !== "";
  return Array.isArray(valeur) && valeur.length > 0 && valeur.every(estRenseignee);
}

/** Une clé employée avec `count` existe sous ses formes plurielles (`_one`, `_other`) : la forme `_other` est exigée. */
function estTraduite(catalogue: Catalogue, cle: string): boolean {
  return [cle, `${cle}_other`].some((forme) => estRenseignee(valeurDe(catalogue, forme.split("."))));
}

function absentes(cles: Iterable<string>, lieux: (cle: string) => readonly string[]): readonly string[] {
  return [...cles].flatMap((cle) => CATALOGUES.filter(([, catalogue]) => !estTraduite(catalogue, cle))
    .map(([langue]) => `${langue} ${cle} (${lieux(cle).join(", ")})`));
}

/* ---------- Verdicts ---------- */

let inventaire: Inventaire;

beforeAll(() => {
  inventaire = inventorier();
}, 180_000);

function clesLitteralesAbsentes(): readonly string[] {
  return absentes(inventaire.cles.keys(), (cle) => inventaire.cles.get(cle) ?? []);
}

function construitesNonReduites(): readonly string[] {
  return [...inventaire.construites].filter(([motif]) => ENSEMBLES[motif] === undefined && OUVERTS[motif] === undefined)
    .map(([motif, lieux]) => `${motif} (${lieux.join(", ")})`);
}

function clesDesEnsemblesAbsentes(): readonly string[] {
  return Object.entries(ENSEMBLES).flatMap(([motif, valeurs]) => absentes(valeurs, () => [motif]));
}

function entreesInutiles(): readonly string[] {
  return [...Object.keys(ENSEMBLES), ...Object.keys(OUVERTS)].filter((motif) => !inventaire.construites.has(motif));
}

describe("couverture des traductions (VM-22, EF-01)", () => {
  it("recense les clés du code livré", () => {
    // Arrange (inventaire dressé avant les essais)

    // Act
    const nombre = inventaire.cles.size;

    // Assert
    expect(nombre).toBeGreaterThan(1500);
  });

  it("trouve chaque clé littérale ou réduite par le typage, non vide, en fr-CA et en en-CA", () => {
    // Arrange (inventaire dressé avant les essais)

    // Act
    const fautives = clesLitteralesAbsentes();

    // Assert
    expect(fautives).toEqual([]);
  });

  it("réduit chaque clé construite à un ensemble connu, ou la déclare ouverte", () => {
    // Arrange (inventaire dressé avant les essais)

    // Act
    const fautives = construitesNonReduites();

    // Assert
    expect(fautives).toEqual([]);
  });

  it("trouve chaque clé des ensembles déclarés, non vide, en fr-CA et en en-CA", () => {
    // Arrange (table ENSEMBLES)

    // Act
    const fautives = clesDesEnsemblesAbsentes();

    // Assert
    expect(fautives).toEqual([]);
  });

  it("n'a aucune entrée d'ensemble que le code n'emploie plus", () => {
    // Arrange (tables ENSEMBLES et OUVERTS)

    // Act
    const inutiles = entreesInutiles();

    // Assert
    expect(inutiles).toEqual([]);
  });
});
