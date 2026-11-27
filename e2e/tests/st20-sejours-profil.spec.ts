import { expect, test, type APIRequestContext, type Page } from "../src/session";
import { envoyerHl7, installationFixe, nomUnique, patientDuDossier, valeurUnique } from "../src/api";
import { verifierConformite } from "../src/conformite";
import { A410, messageHl7, ST04, ST20 } from "../src/donnees";

type PatientProfil = (typeof ST20.patients)[keyof typeof ST20.patients];

/** Une admission ADT portant la naissance et le sexe du patient, suivie par le médecin du tir ; rend le patient. */
async function admettre(request: APIRequestContext, patient: PatientProfil, medecin: string): Promise<string> {
  const dossier = valeurUnique(A410.patient.gabaritDossier);
  await envoyerHl7(request, ST20.tenant, A410.connecteur.code, messageHl7(ST20.admission, { dossier, nom: nomUnique(A410.patient.nom),
    prenom: A410.patient.prenom, naissance: patient.naissance, sexe: patient.sexe, visite: valeurUnique(A410.visite.gabaritNumero),
    medecin: `${medecin}^${A410.medecin.nom}^${A410.medecin.prenom}`, admission: ST20.moment, controle: valeurUnique("ST20-######") }));
  return await patientDuDossier(request, ST20.tenant, dossier) ?? "";
}

/** L'installation de A.4.10 et les deux séjours du tir ; rend le médecin du tir et les patients. */
async function preparer(request: APIRequestContext) {
  await installationFixe(request, ST20.tenant, { ...A410.installation, unites: [ST04.unites.urgence],
    connecteur: { code: A410.connecteur.code, nom: ST04.connecteur.nom, systemeSource: ST04.connecteur.systemeSource,
      typeDossier: ST04.connecteur.typeDossier, typeProvincial: ST04.connecteur.typeProvincial } });
  const medecin = valeurUnique(A410.medecin.gabaritCode);
  return { medecin, aine: await admettre(request, ST20.patients.aine, medecin), jeune: await admettre(request, ST20.patients.jeune, medecin) };
}

/** Installation, période et médecin du tir : seuls les séjours du tir sont retenus. */
async function criteres(page: Page, medecin: string): Promise<void> {
  await page.goto("/parcours/sejours");
  await page.getByLabel("Installation").selectOption({ label: `${A410.installation.code} — ${A410.installation.nom}` });
  await page.getByLabel("Admission à partir du").fill(A410.periode.debut);
  await page.getByLabel("Admission jusqu'au (inclus)").fill(A410.periode.fin);
  await page.getByLabel("Code du médecin traitant").fill(medecin);
}

function sejourDe(page: Page, patient: string) {
  return page.getByRole("table", { name: "Séjours de l'installation" }).getByRole("row")
    .filter({ has: page.locator(`a[href="/patients/${patient}"]`) });
}

/** ST-20 (A.7.2) — sexe et âge à l'admission ; scénarios : e2e/scenarios/st20-sejours-profil.md. */
test.describe("ST-20 — séjours selon le sexe et l'âge du patient", () => {
  test("un âge minimal ne retient que le séjour de la patiente âgée, avec son âge et son sexe", async ({ page, request }) => {
    // Arrange
    const tir = await preparer(request);
    await criteres(page, tir.medecin);
    await page.getByLabel("Âge minimal à l'admission (ans)").fill(ST20.filtres.ageMinimal);

    // Act
    await page.getByRole("button", { name: "Afficher les séjours" }).click();

    // Assert
    await expect(sejourDe(page, tir.aine)).toContainText(ST20.patients.aine.age);
    await expect(sejourDe(page, tir.aine).getByRole("cell", { name: ST20.patients.aine.sexe, exact: true })).toBeVisible();
    await expect(sejourDe(page, tir.jeune)).toHaveCount(0);
    await verifierConformite(page);
  });

  test("un code de sexe ne retient que les séjours de ce sexe", async ({ page, request }) => {
    // Arrange
    const tir = await preparer(request);
    await criteres(page, tir.medecin);
    await page.getByLabel("Code de sexe").fill(ST20.filtres.sexe);

    // Act
    await page.getByRole("button", { name: "Afficher les séjours" }).click();

    // Assert
    await expect(sejourDe(page, tir.jeune)).toContainText(ST20.patients.jeune.age);
    await expect(sejourDe(page, tir.aine)).toHaveCount(0);
  });

  test("le tri par âge décroissant place la patiente âgée en premier", async ({ page, request }) => {
    // Arrange
    const tir = await preparer(request);
    await criteres(page, tir.medecin);
    await page.getByLabel("Trier par").selectOption("-age");

    // Act
    await page.getByRole("button", { name: "Afficher les séjours" }).click();

    // Assert
    const lignes = page.getByRole("table", { name: "Séjours de l'installation" }).getByRole("row").filter({ has: page.getByRole("link") });
    await expect(lignes).toHaveCount(2);
    await expect(lignes.first()).toContainText(ST20.patients.aine.age);
    await expect(lignes.last()).toContainText(ST20.patients.jeune.age);
  });
});
