import { creerPatient, valeurUnique } from "../src/api";
import { verifierConformite } from "../src/conformite";
import { consignerIntervention } from "../src/depistage";
import { VM04, VM13 } from "../src/donnees";
import { expect, test, type APIRequestContext, type Page } from "../src/session";

const { attendus: ATTENDUS, libelles: LIBELLES } = VM13;

function rempli(gabarit: string, version: number): string {
  return gabarit.replace("{version}", String(version));
}

/** Arrange par l'API : usager et intervention propres au tir ; rend l'adresse de l'écran de ses notes. */
async function interventionDuTir(request: APIRequestContext): Promise<string> {
  const patient = await creerPatient(request, VM13.tenant, VM04.patient);
  const intervention = await consignerIntervention(request, VM13.tenant, { patientId: patient.id, type: VM13.intervention.type,
    recommandation: valeurUnique(VM13.intervention.gabaritRecommandation) });
  return `/antibiogouvernance/interventions/${intervention}/notes`;
}

/** Génère la note du modèle de démonstration depuis l'écran et l'ouvre. */
async function genererEtOuvrir(page: Page, ecran: string) {
  await page.goto(ecran);
  await page.getByRole("button", { name: ATTENDUS.generer }).click();
  const generation = page.getByRole("dialog", { name: ATTENDUS.titreGeneration });
  await generation.getByLabel(ATTENDUS.champModele).selectOption({ label: ATTENDUS.libelleModele });
  await generation.getByRole("button", { name: ATTENDUS.confirmerGeneration }).click();
  await expect(generation).toBeHidden();
  await page.getByRole("button", { name: rempli(ATTENDUS.ouvrir, 1) }).click();
  const note = page.getByRole("dialog", { name: ATTENDUS.titreNote });
  await expect(note).toContainText(ATTENDUS.brouillon);
  return note;
}

/** VM-13 — notes évolutives (EF-14 à EF-16) : génération, versions, signature refusée, modèles. */
test.describe(LIBELLES.suite, () => {
  test(LIBELLES.generation, async ({ page, request }) => {
    // Arrange
    const ecran = await interventionDuTir(request);
    await page.goto(ecran);
    await expect(page.getByRole("heading", { level: 1, name: ATTENDUS.titreNotes })).toBeVisible();
    await page.getByRole("button", { name: ATTENDUS.generer }).click();
    const generation = page.getByRole("dialog", { name: ATTENDUS.titreGeneration });
    await expect(generation.getByRole("option", { name: ATTENDUS.libelleModele })).toBeAttached();
    await verifierConformite(page);
    await generation.getByLabel(ATTENDUS.champModele).selectOption({ label: ATTENDUS.libelleModele });

    // Act
    await generation.getByRole("button", { name: ATTENDUS.confirmerGeneration }).click();

    // Assert
    await expect(generation).toBeHidden();
    await expect(page.getByRole("row").filter({ hasText: ATTENDUS.brouillon })).toBeVisible();
    await verifierConformite(page);
  });

  test(LIBELLES.redaction, async ({ page, request }) => {
    // Arrange
    const note = await genererEtOuvrir(page, await interventionDuTir(request));
    await verifierConformite(page);
    const texte = valeurUnique(VM13.note.gabaritTexte);
    await note.getByLabel(rempli(ATTENDUS.champTexte, 1)).fill(texte);

    // Act
    await note.getByRole("button", { name: ATTENDUS.enregistrer }).click();

    // Assert
    await expect(note.getByLabel(rempli(ATTENDUS.champTexte, 2))).toHaveValue(texte);
    await expect(note).toContainText(ATTENDUS.jamaisSignee);
    await verifierConformite(page);
  });

  test(LIBELLES.signatureRefusee, async ({ page, request }) => {
    // Arrange
    const note = await genererEtOuvrir(page, await interventionDuTir(request));
    await note.getByLabel(ATTENDUS.champMotDePasse).fill(VM13.note.motDePasseFaux);

    // Act
    await note.getByRole("button", { name: rempli(ATTENDUS.signer, 1) }).click();

    // Assert
    await expect(note.getByRole("alert")).toContainText(ATTENDUS.signatureRefusee);
    await expect(note).toContainText(ATTENDUS.brouillon);
    await verifierConformite(page);
  });

  test(LIBELLES.modeles, async ({ page }) => {
    // Arrange
    await page.goto(ATTENDUS.ecranModeles);
    await expect(page.getByRole("cell", { name: ATTENDUS.codeModele, exact: true })).toBeVisible();
    await verifierConformite(page);

    // Act
    await page.getByRole("button", { name: ATTENDUS.nouveauModele }).click();

    // Assert
    const creation = page.getByRole("dialog", { name: ATTENDUS.titreCreation });
    await expect(creation.getByLabel(ATTENDUS.champTypeDocument).getByRole("option", { name: ATTENDUS.typeDocumentPropose })).toBeAttached();
    await verifierConformite(page);
  });
});
