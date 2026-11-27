import { expect, test } from "../src/session";
import { creerPatient } from "../src/api";
import { verifierConformite } from "../src/conformite";
import { EF020 } from "../src/donnees";

/**
 * EF-020 — recherche d'un patient par nom (préfixe) et date de naissance dans l'écran ; la recherche par valeur exacte d'identifiant
 * (EF-025) a sa spécification, ef025-recherche-identifiant.
 */
test.describe("EF-020 — recherche de patients", () => {
  test("un patient se trouve par son nom et sa date de naissance", async ({ page, request }) => {
    // Arrange
    const patient = await creerPatient(request, EF020.tenant, EF020.patient);
    await page.goto("/patients");
    await page.getByLabel("Nom (début)").fill(patient.nom);
    await page.getByLabel("Date de naissance").fill(EF020.patient.dateNaissance);

    // Act
    await page.getByRole("button", { name: "Rechercher", exact: true }).click();

    // Assert
    await expect(page.getByRole("link", { name: patient.nom })).toBeVisible();
    await verifierConformite(page);
  });

  test("une autre date de naissance exclut le patient", async ({ page, request }) => {
    // Arrange
    const patient = await creerPatient(request, EF020.tenant, EF020.patient);
    await page.goto("/patients");
    await page.getByLabel("Nom (début)").fill(patient.nom);
    await page.getByLabel("Date de naissance").fill(EF020.autreDateNaissance);

    // Act
    await page.getByRole("button", { name: "Rechercher", exact: true }).click();

    // Assert
    await expect(page.getByText(EF020.attendus.aucun)).toBeVisible();
  });
});
