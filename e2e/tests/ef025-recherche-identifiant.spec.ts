import { expect, test, type Page } from "../src/session";
import { creerPatient } from "../src/api";
import { verifierConformite } from "../src/conformite";
import { EF025 } from "../src/donnees";

/** Même valeur dont le dernier chiffre diffère : une valeur voisine, jamais celle du patient. */
function voisine(valeur: string): string {
  const dernier = Number(valeur.at(-1) ?? "0");
  return `${valeur.slice(0, -1)}${String((dernier + 1) % 10)}`;
}

/** Saisit le type et la valeur dans la zone « Recherche par identifiant » puis lance la recherche ; rend la zone. */
async function rechercherParIdentifiant(page: Page, valeur: string) {
  const zone = page.getByRole("search", { name: "Recherche par identifiant" });
  await zone.getByLabel("Type d'identifiant").selectOption({ label: EF025.patient.identifiants[0]?.libelle ?? "" });
  await zone.getByLabel("Valeur exacte de l'identifiant").fill(valeur);
  await zone.getByRole("button", { name: "Rechercher par identifiant" }).click();
  return zone;
}

/**
 * EF-025 — recherche d'un patient par la valeur exacte d'un identifiant dans l'écran (UI-31) : la valeur voyage dans le corps de la
 * requête, jamais dans l'URL (ADR 0006) ; scénarios : e2e/scenarios/ef025-recherche-identifiant.md.
 */
test.describe("EF-025 — recherche par identifiant dans l'écran", () => {
  test("le patient se trouve par la valeur exacte de son NAM, sans que la valeur paraisse dans l'adresse", async ({ page, request }) => {
    // Arrange
    const patient = await creerPatient(request, EF025.tenant, EF025.patient);
    const valeur = patient.valeurs[0] ?? "";
    await page.goto("/patients");

    // Act
    await rechercherParIdentifiant(page, valeur);

    // Assert
    const tableau = page.getByRole("table", { name: EF025.attendus.resultats });
    await expect(tableau.getByRole("link", { name: patient.nom })).toHaveAttribute("href", `/patients/${patient.id}`);
    await expect(tableau.getByRole("link")).toHaveCount(1);
    expect(page.url()).not.toContain(valeur);
    await verifierConformite(page);
  });

  test("une valeur voisine ne trouve personne", async ({ page, request }) => {
    // Arrange
    const patient = await creerPatient(request, EF025.tenant, EF025.patient);
    await page.goto("/patients");

    // Act
    await rechercherParIdentifiant(page, voisine(patient.valeurs[0] ?? ""));

    // Assert
    await expect(page.getByRole("region", { name: "Recherche par identifiant" }).getByText(EF025.attendus.aucun)).toBeVisible();
  });

  test("une recherche sans valeur est expliquée sous le champ, sans résultat", async ({ page }) => {
    // Arrange
    await page.goto("/patients");

    // Act
    const zone = await rechercherParIdentifiant(page, "");

    // Assert
    await expect(zone.getByText(EF025.attendus.incomplet)).toBeVisible();
    await expect(zone.getByLabel("Valeur exacte de l'identifiant")).toHaveAttribute("aria-invalid", "true");
    await expect(page.getByRole("table", { name: EF025.attendus.resultats })).toHaveCount(0);
    await verifierConformite(page);
  });
});
