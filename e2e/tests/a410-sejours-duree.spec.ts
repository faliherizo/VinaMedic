import { expect, test, type APIRequestContext, type Page } from "../src/session";
import { envoyerHl7, installationFixe, nomUnique, patientDuDossier, valeurUnique } from "../src/api";
import { verifierConformite } from "../src/conformite";
import { A410, messageHl7, ST04 } from "../src/donnees";

type Sejour = (typeof A410.sejours)[keyof typeof A410.sejours];

/** Un séjour fictif admis puis clos par le système d'admission (ADT A01 puis A03), suivi par ce médecin ; rend le patient. */
async function sejourClos(request: APIRequestContext, sejour: Sejour, medecin: string): Promise<string> {
  const champs = { dossier: valeurUnique(A410.patient.gabaritDossier), nom: nomUnique(A410.patient.nom), prenom: A410.patient.prenom,
    naissance: A410.patient.naissance, visite: valeurUnique(A410.visite.gabaritNumero), medecin: `${medecin}^${A410.medecin.nom}^${A410.medecin.prenom}`,
    admission: sejour.admission, sortie: sejour.sortie };
  await envoyerHl7(request, A410.tenant, A410.connecteur.code, messageHl7(A410.admission, { ...champs, controle: valeurUnique("A410-######") }));
  await envoyerHl7(request, A410.tenant, A410.connecteur.code, messageHl7(A410.sortie, { ...champs, controle: valeurUnique("A410-######") }));
  return await patientDuDossier(request, A410.tenant, champs.dossier) ?? "";
}

interface Medecins { readonly court: string; readonly long: string }

/** Installation fixe et ses deux séjours, court et long, suivis par les médecins donnés ; rend leurs patients. */
async function preparer(request: APIRequestContext, medecins: Medecins): Promise<{ readonly court: string; readonly long: string }> {
  await installationFixe(request, A410.tenant, { ...A410.installation, unites: [ST04.unites.urgence],
    connecteur: { code: A410.connecteur.code, nom: ST04.connecteur.nom, systemeSource: ST04.connecteur.systemeSource,
      typeDossier: ST04.connecteur.typeDossier, typeProvincial: ST04.connecteur.typeProvincial } });
  return { court: await sejourClos(request, A410.sejours.court, medecins.court),
    long: await sejourClos(request, A410.sejours.long, medecins.long) };
}

/** Critères communs : installation, période d'admission et médecin du tir (seuls ses séjours sont retenus). */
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

/** A.4.10, A.7.1, A.7.2 — durée d'hospitalisation et médecin traitant ; scénarios : e2e/scenarios/a410-sejours-duree.md. */
test.describe("A.4.10 / A.7.2 — séjours filtrés par durée et par médecin", () => {
  test("une durée minimale ne retient que le séjour long, avec sa durée", async ({ page, request }) => {
    // Arrange
    const medecin = valeurUnique(A410.medecin.gabaritCode);
    const patients = await preparer(request, { court: medecin, long: medecin });
    await criteres(page, medecin);
    await page.getByLabel("Durée minimale (jours)").fill(A410.seuilJours);

    // Act
    await page.getByRole("button", { name: "Afficher les séjours" }).click();

    // Assert
    await expect(sejourDe(page, patients.long)).toContainText(A410.sejours.long.duree);
    await expect(sejourDe(page, patients.court)).toHaveCount(0);
    await verifierConformite(page);
  });

  test("une durée maximale ne retient que le séjour court", async ({ page, request }) => {
    // Arrange
    const medecin = valeurUnique(A410.medecin.gabaritCode);
    const patients = await preparer(request, { court: medecin, long: medecin });
    await criteres(page, medecin);
    await page.getByLabel("Durée maximale (jours)").fill(A410.seuilJours);
    await page.getByLabel("Trier par").selectOption("-duree");

    // Act
    await page.getByRole("button", { name: "Afficher les séjours" }).click();

    // Assert
    await expect(sejourDe(page, patients.court)).toContainText(A410.sejours.court.duree);
    await expect(sejourDe(page, patients.long)).toHaveCount(0);
  });

  test("le médecin traitant ne retient que ses séjours", async ({ page, request }) => {
    // Arrange
    const medecins = { court: valeurUnique(A410.medecin.gabaritCode), long: valeurUnique(A410.medecin.gabaritCode) };
    const patients = await preparer(request, medecins);
    await criteres(page, medecins.long);

    // Act
    await page.getByRole("button", { name: "Afficher les séjours" }).click();

    // Assert
    await expect(sejourDe(page, patients.long)).toHaveCount(1);
    await expect(sejourDe(page, patients.court)).toHaveCount(0);
  });
});
