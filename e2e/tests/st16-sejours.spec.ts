import { expect, test, type APIRequestContext, type Locator, type Page } from "../src/session";
import { envoyerHl7, installationFixe, nomUnique, patientDuDossier, valeurUnique } from "../src/api";
import { verifierConformite } from "../src/conformite";
import { messageHl7, ST04, ST16 } from "../src/donnees";

/** Installation et connecteur CLINIBASE fixes ; une admission enrichie d'une patiente unique. */
async function admettre(request: APIRequestContext): Promise<string> {
  await installationFixe(request, ST16.tenant, { ...ST16.installation, unites: [ST04.unites.urgence],
    connecteur: { code: ST16.connecteur.code, nom: ST04.connecteur.nom, systemeSource: ST04.connecteur.systemeSource,
      typeDossier: ST04.connecteur.typeDossier, typeProvincial: ST04.connecteur.typeProvincial } });
  const dossier = valeurUnique(ST04.patient.gabaritDossier);
  await envoyerHl7(request, ST16.tenant, ST16.connecteur.code, messageHl7(ST16.admission, { dossier, nom: nomUnique(ST04.patient.nom),
    prenom: ST04.patient.prenom, naissance: ST04.patient.naissance, visite: valeurUnique(ST04.visite.gabaritNumero),
    controle: valeurUnique("ST16-######") }));
  return await patientDuDossier(request, ST16.tenant, dossier) ?? "";
}

/**
 * Parcourt la liste paginée jusqu'au séjour du patient : l'installation fixe accumule les séjours des tirs, tous admis au même
 * moment, et un tir peut repousser celui-ci au-delà de la première page.
 */
async function allerJusquAuPatient(page: Page, lien: Locator): Promise<void> {
  const tableau = page.getByRole("table", { name: "Séjours de l'installation" });
  await expect(tableau).toBeVisible();
  const suivante = page.getByRole("button", { name: "Page suivante" });
  const position = page.getByText(/^Page \d+ sur \d+$/);
  while (await lien.count() === 0 && await suivante.isEnabled()) {
    const avant = await position.textContent();
    await suivante.click();
    await expect(position).not.toHaveText(avant ?? "");
  }
}

test.describe("ST-16 a — séjour enrichi", () => {
  test("la fiche affiche le contexte clinique reçu, traduit par les correspondances (CA-1)", async ({ page, request }) => {
    // Arrange
    const patient = await admettre(request);

    // Act
    await page.goto(`/patients/${patient}`);

    // Assert
    await expect(page.getByText(ST16.attendus.medecin)).toBeVisible();
    await expect(page.getByText(ST16.attendus.specialite)).toBeVisible();
    await expect(page.getByText(ST16.attendus.raison)).toBeVisible();
    await expect(page.getByText(ST16.attendus.diagnostic)).toBeVisible();
    await verifierConformite(page);
  });

  test("la liste des séjours de l'installation se filtre par spécialité et mène à la fiche (CA-4)", async ({ page, request }) => {
    // Arrange
    const patient = await admettre(request);
    await page.goto("/parcours/sejours");
    await page.getByLabel("Installation").selectOption({ label: `${ST16.installation.code} — ${ST16.installation.nom}` });
    await page.getByLabel("Admission à partir du").fill(ST16.periode.debut);
    await page.getByLabel("Admission jusqu'au (inclus)").fill(ST16.periode.fin);
    await page.getByLabel("Code de spécialité").fill(ST16.attendus.codeSpecialite);
    await page.getByLabel("Trier par").selectOption("-duree");

    // Act
    await page.getByRole("button", { name: "Afficher les séjours" }).click();

    // Assert
    const tableau = page.getByRole("table", { name: "Séjours de l'installation" });
    await allerJusquAuPatient(page, tableau.locator(`a[href="/patients/${patient}"]`));
    await expect(tableau.locator(`a[href="/patients/${patient}"]`)).toHaveCount(1);
    await expect(tableau.getByRole("cell", { name: ST16.attendus.specialite }).first()).toBeVisible();
    await verifierConformite(page);
  });
});
