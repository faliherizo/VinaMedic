import { expect, test, type APIRequestContext, type Page } from "../src/session";
import {
  catalogueFixe, creerAntimicrobien, designerCatalogue, designerLaboratoire, envoyerHl7, installationFixe, nomUnique, patientDuDossier,
  valeurFixe, valeurUnique,
} from "../src/api";
import { verifierConformite } from "../src/conformite";
import { messageHl7, VM05, type GabaritHl7 } from "../src/donnees";

const { tenant: TENANT, laboratoire: LABO, connecteur: CONNECTEUR, antibiotiques: ANTIBIOTIQUES, attendus: ATTENDUS } = VM05;

/** Codes source Softmic des antibiotiques préparés pour l'essai, par clé du jeu (ptz, van, mem). */
type CodesSource = Readonly<Record<string, string>>;

/** Paramètres du laboratoire (partagés avec ST-01 bis) et connecteur fixe de l'installation E2E de microbiologie. */
async function preparerLaboratoire(request: APIRequestContext): Promise<void> {
  const specimens = await catalogueFixe(request, TENANT, LABO.catalogues.specimens.code, LABO.catalogues.specimens.libelle);
  const organismes = await catalogueFixe(request, TENANT, LABO.catalogues.organismes.code, LABO.catalogues.organismes.libelle);
  await valeurFixe({ api: request, tenant: TENANT, catalogue: specimens }, LABO.specimen, CONNECTEUR.systemeSource);
  await valeurFixe({ api: request, tenant: TENANT, catalogue: organismes }, LABO.organisme, CONNECTEUR.systemeSource);
  const sexes = await catalogueFixe(request, TENANT, VM05.sexe.catalogue.code, VM05.sexe.catalogue.libelle);
  await valeurFixe({ api: request, tenant: TENANT, catalogue: sexes }, VM05.sexe.valeur, CONNECTEUR.systemeSource);
  await designerLaboratoire(request, TENANT, { catalogueSpecimensId: specimens, catalogueOrganismesId: organismes,
    codesObservationOrganisme: LABO.codesObservationOrganisme });
  await installationFixe(request, TENANT, { code: VM05.installation.code, nom: VM05.installation.nom, unites: [],
    connecteur: { code: CONNECTEUR.code, nom: CONNECTEUR.nom, systemeSource: CONNECTEUR.systemeSource, typeDossier: CONNECTEUR.typeDossier } });
}

/**
 * Antimicrobiens propres à l'essai (VM-01), une valeur par antimicrobien dans le catalogue désigné pour `microbiologie.antibiotiques`
 * (code de la valeur = code de l'antimicrobien) et sa correspondance depuis un code Softmic propre à l'essai : aucun tir n'en gêne un autre.
 */
async function preparerAntibiotiques(request: APIRequestContext): Promise<CodesSource> {
  const catalogue = await catalogueFixe(request, TENANT, ANTIBIOTIQUES.catalogue.code, ANTIBIOTIQUES.catalogue.libelle);
  await designerCatalogue(request, TENANT, ANTIBIOTIQUES.role, catalogue);
  const codes = await Promise.all(ANTIBIOTIQUES.liste.map(async (antibiotique) => {
    const code = valeurUnique(antibiotique.gabaritCode);
    const codeSource = valeurUnique(antibiotique.gabaritCodeSource);
    await creerAntimicrobien(request, TENANT, { code, libelle: antibiotique.libelle, abreviation: antibiotique.abreviation,
      codeAtc: antibiotique.codeAtc });
    await valeurFixe({ api: request, tenant: TENANT, catalogue }, { code, libelle: antibiotique.libelle, codeSource }, CONNECTEUR.systemeSource);
    return [antibiotique.cle, codeSource] as const;
  }));
  return Object.fromEntries(codes);
}

async function preparer(request: APIRequestContext): Promise<CodesSource> {
  await preparerLaboratoire(request);
  return preparerAntibiotiques(request);
}

/** Usager et culture propres à l'essai ; chaque message reçoit son propre MSH-10. */
function culture() {
  return { dossier: valeurUnique(VM05.patient.gabaritDossier), identifiant: valeurUnique(VM05.resultat.gabaritIdentifiant),
    nom: nomUnique(VM05.patient.nom) };
}

function oru(gabarit: GabaritHl7, champs: ReturnType<typeof culture>, codes: CodesSource, controle = valeurUnique(VM05.gabaritControle)) {
  return messageHl7(gabarit, { ...codes, ...champs, controle, prenom: VM05.patient.prenom, naissance: VM05.patient.naissance,
    specimen: LABO.specimen.codeSource, organisme: LABO.organisme.codeSource });
}

/** Préliminaire puis final du même isolat, par l'API comme le moteur d'interface ; rend l'usager et la culture. */
async function recevoirDeuxVersions(request: APIRequestContext) {
  const codes = await preparer(request);
  const champs = culture();
  await envoyerHl7(request, TENANT, CONNECTEUR.code, oru(VM05.messages.preliminaire, champs, codes));
  await envoyerHl7(request, TENANT, CONNECTEUR.code, oru(VM05.messages.final, champs, codes));
  return { ...champs, patient: await patientDuDossier(request, TENANT, champs.dossier) };
}

function sectionAntibiogrammes(page: Page) {
  return page.getByRole("region", { name: ATTENDUS.section, exact: true });
}

function ligneAntibiotique(page: Page, identifiant: string, cle: string) {
  const libelle = ANTIBIOTIQUES.liste.find((antibiotique) => antibiotique.cle === cle)?.libelle ?? cle;
  return sectionAntibiogrammes(page).getByRole("table", { name: new RegExp(identifiant) }).getByRole("row").filter({ hasText: libelle });
}

/**
 * VM-05 — antibiogrammes Softmic (EF-22, CA-10) sur le tenant de démonstration : ORU^R01 déposés par l'API, fiche de l'usager
 * relue dans l'interface, file des exceptions pour un antibiotique sans correspondance. Contrôles axe-core à chaque état.
 */
test.describe("VM-05 — antibiogrammes reçus de Softmic", () => {
  test("le tableau antibiotique × isolat de la fiche montre la version finale, interprétation doublée d'un texte (CA-1, CA-3, CA-10)",
    async ({ page, request }) => {
      // Arrange
      const codes = await preparer(request);
      const champs = culture();
      const preliminaire = await envoyerHl7(request, TENANT, CONNECTEUR.code, oru(VM05.messages.preliminaire, champs, codes));

      // Act
      const finale = await envoyerHl7(request, TENANT, CONNECTEUR.code, oru(VM05.messages.final, champs, codes));

      // Assert
      expect(await preliminaire.json()).toMatchObject({ statut: ATTENDUS.traite });
      expect(await finale.json()).toMatchObject({ statut: ATTENDUS.traite, doublon: false });
      await page.goto(`/patients/${String(await patientDuDossier(request, TENANT, champs.dossier))}`);
      const tableau = sectionAntibiogrammes(page).getByRole("table", { name: new RegExp(champs.identifiant) });
      const isolat = tableau.getByRole("columnheader").filter({ hasText: ATTENDUS.isolat });
      await expect(isolat).toContainText(ATTENDUS.organisme);
      await expect(isolat).toContainText(ATTENDUS.versionCourante);
      await expect(ligneAntibiotique(page, champs.identifiant, "ptz")).toContainText(ATTENDUS.sensible);
      await expect(ligneAntibiotique(page, champs.identifiant, "ptz")).toContainText(ATTENDUS.mesureSensible);
      await expect(ligneAntibiotique(page, champs.identifiant, "van")).toContainText(ATTENDUS.intermediaire);
      await expect(ligneAntibiotique(page, champs.identifiant, "mem")).toContainText(ATTENDUS.resistant);
      await expect(ligneAntibiotique(page, champs.identifiant, "mem")).toContainText(ATTENDUS.mesureResistant);
      await verifierConformite(page);
    });

  test("la version préliminaire reste consultable, intacte, dans les versions antérieures dépliées (CA-3, CA-10)",
    async ({ page, request }) => {
      // Arrange
      const { patient } = await recevoirDeuxVersions(request);
      await page.goto(`/patients/${String(patient)}`);
      const resume = sectionAntibiogrammes(page).getByText(ATTENDUS.versionsAnterieures);

      // Act
      await resume.click();

      // Assert
      const versions = sectionAntibiogrammes(page).locator("details[open]");
      await expect(versions.getByText(ATTENDUS.versionPreliminaire)).toBeVisible();
      await expect(versions.locator("ul > li").filter({ hasText: ATTENDUS.lignePreliminaire })).toContainText(ATTENDUS.sensible);
      await verifierConformite(page);
    });

  test("un antibiotique sans correspondance met le message en exception, motif traduit dans l'écran d'intégration (CA-5)",
    async ({ page, request }) => {
      // Arrange
      const codes = await preparer(request);
      const controle = valeurUnique(VM05.gabaritControle);
      const message = oru(VM05.messages.final, culture(), { ...codes, ptz: valeurUnique(ANTIBIOTIQUES.gabaritCodeSourceInconnu) }, controle);

      // Act
      const reponse = await envoyerHl7(request, TENANT, CONNECTEUR.code, message);

      // Assert
      expect(await reponse.json()).toMatchObject({ statut: ATTENDUS.exception });
      await page.goto("/administration/integration");
      const ligne = page.getByRole("row").filter({ hasText: controle });
      await expect(ligne.getByRole("cell", { name: CONNECTEUR.code, exact: true })).toBeVisible();
      await expect(ligne.getByRole("cell", { name: ATTENDUS.motifAntibiotiqueAbsent })).toBeVisible();
      await verifierConformite(page);
    });
});
