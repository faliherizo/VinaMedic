import { creerPatient, valeurUnique } from "../src/api";
import { verifierConformite } from "../src/conformite";
import { consignerIntervention } from "../src/depistage";
import { VM04, VM15 } from "../src/donnees";
import { expect, test, type APIRequestContext, type Page } from "../src/session";

const { attendus: ATTENDUS, libelles: LIBELLES } = VM15;

/** Arrange par l'API : une désescalade consignée aujourd'hui pour un usager propre au tir. */
async function desescaladeDuTir(request: APIRequestContext): Promise<void> {
  const patient = await creerPatient(request, VM15.tenant, VM04.patient);
  await consignerIntervention(request, VM15.tenant, { patientId: patient.id, type: VM15.intervention.type,
    recommandation: valeurUnique(VM15.intervention.gabaritRecommandation) });
}

/** Compose depuis l'écran le rapport ad hoc des désescalades des 30 derniers jours (période proposée). */
async function composerRapportDesDesescalades(page: Page) {
  await page.goto(ATTENDUS.ecranRapports);
  await page.getByLabel(ATTENDUS.champType).selectOption({ label: ATTENDUS.typeInterventions });
  await page.getByRole("group", { name: ATTENDUS.champTypes }).getByRole("checkbox", { name: ATTENDUS.libelleType }).check();
  await page.getByRole("button", { name: ATTENDUS.produire }).click();
}

/** VM-15 — rapports (EF-04 à EF-07) : préconfiguré, ad hoc filtré avec graphique, export, administration des modèles. */
test.describe(LIBELLES.suite, () => {
  test(LIBELLES.preconfigure, async ({ page }) => {
    // Arrange
    await page.goto(ATTENDUS.ecranRapports);
    await expect(page.getByRole("heading", { level: 1, name: ATTENDUS.titreRapports })).toBeVisible();
    await page.getByLabel(ATTENDUS.champModele).selectOption({ label: ATTENDUS.libelleModele });
    await verifierConformite(page);

    // Act
    await page.getByRole("button", { name: ATTENDUS.executer }).click();

    // Assert
    await expect(page).toHaveURL(/[?&]modele=[0-9a-f-]{36}/);
    await expect(page.getByRole("status").filter({ hasText: /ligne/ })).toBeVisible();
    await verifierConformite(page);
  });

  test(LIBELLES.adHoc, async ({ page, request }) => {
    // Arrange
    await desescaladeDuTir(request);

    // Act
    await composerRapportDesDesescalades(page);

    // Assert
    await expect(page).toHaveURL(/[?&]f\.types=DESESCALADE/);
    await expect(page.getByRole("table").getByRole("cell", { name: ATTENDUS.libelleType }).first()).toBeVisible();
    await expect(page.getByRole("figure", { name: ATTENDUS.graphique })).toBeVisible();
    await verifierConformite(page);
  });

  test(LIBELLES.export, async ({ page, request }) => {
    // Arrange
    await desescaladeDuTir(request);
    await composerRapportDesDesescalades(page);
    await expect(page.getByRole("table")).toBeVisible();
    const telechargement = page.waitForEvent("download");

    // Act
    await page.getByRole("button", { name: ATTENDUS.exportCsv }).click();

    // Assert
    expect((await telechargement).suggestedFilename()).toMatch(new RegExp(ATTENDUS.fichierCsv));
    await verifierConformite(page);
  });

  test(LIBELLES.exportModele, async ({ page, request }) => {
    // Arrange
    await desescaladeDuTir(request);
    await page.goto(ATTENDUS.ecranRapports);
    await page.getByLabel(ATTENDUS.champModele).selectOption({ label: ATTENDUS.libelleModele });
    await page.getByRole("button", { name: ATTENDUS.executer }).click();
    await expect(page.getByRole("table")).toBeVisible();
    const telechargement = page.waitForEvent("download");

    // Act
    await page.getByRole("button", { name: ATTENDUS.exportCsv }).click();

    // Assert
    expect((await telechargement).suggestedFilename()).toMatch(new RegExp(ATTENDUS.fichierCsvModele));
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
    await expect(page.getByRole("dialog", { name: ATTENDUS.titreCreation })).toBeVisible();
    await verifierConformite(page);
  });
});
