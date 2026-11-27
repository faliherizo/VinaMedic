import { expect, test, type APIRequestContext } from "../src/session";
import { ADRESSE_API, creerPatient, jeton } from "../src/api";
import { verifierConformite } from "../src/conformite";
import { ST12A, ST13 } from "../src/donnees";

/** Démasque le premier identifiant d'un patient créé pour l'occasion, sous le jeton de développement (Arrange). */
async function demasquer(api: APIRequestContext): Promise<void> {
  const autorisation = { Authorization: `Bearer ${jeton(ST12A.tenant)}` };
  const patient = await creerPatient(api, ST12A.tenant, ST13.premierPatient);
  const fiche = (await (await api.get(`${ADRESSE_API}/api/v1/patients/${patient.id}`, { headers: autorisation })).json()) as {
    identifiants: { id: string }[] };
  const identifiant = fiche.identifiants[0]?.id ?? "";
  await api.post(`${ADRESSE_API}/api/v1/patients/${patient.id}/identifiants/${identifiant}/demasquage`, { headers: autorisation,
    data: { motif: ST12A.motif } });
}

/**
 * ST-12 a — au-delà du seuil fixé par le tenant, un événement « accès anormal » est ouvert et ses rubriques sont consultables (CA-1).
 * Convergent : la même personne et le même seuil à chaque largeur ; un seul événement ouvert par fenêtre (CA-3).
 */
test.describe("ST-12 a — événements de sécurité", () => {
  test("des démasquages au-delà du seuil ouvrent un événement aux six rubriques (CA-1)", async ({ page, request }) => {
    // Arrange
    await page.goto("/administration/securite");
    await page.getByLabel("Nombre de démasquages").fill(ST12A.seuil);
    await page.getByLabel("Fenêtre (minutes)").fill(ST12A.fenetreMinutes);
    await page.getByRole("button", { name: "Enregistrer les seuils" }).click();
    await expect(page.getByRole("status").filter({ hasText: ST12A.attendus.enregistres })).toBeVisible();
    for (let rang = 0; rang < ST12A.demasquages; rang++) await demasquer(request);

    // Act
    await page.reload();

    // Assert
    const ligne = page.getByRole("row").filter({ hasText: ST12A.acteur }).filter({ hasText: ST12A.attendus.ouvert }).first();
    await expect(ligne).toBeVisible();
    await verifierConformite(page);
    await ligne.getByRole("link").click();
    await expect(page.getByRole("heading", { level: 1, name: `Événement de sécurité : ${ST12A.attendus.nature}` })).toBeVisible();
    await expect(page.getByRole("heading", { level: 2, name: "Rubriques du signalement" })).toBeVisible();
    await verifierConformite(page);
  });
});
