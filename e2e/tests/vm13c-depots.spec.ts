import { verifierConformite } from "../src/conformite";
import { VM13C } from "../src/donnees";
import { expect, test } from "../src/session";

const { attendus: ATTENDUS, libelles: LIBELLES } = VM13C;

/** VM-13c — dépôt des notes au dossier de l'usager (EF-14, DV-2.13, ADR 0060) : stratégie de l'organisme, refus nommé. */
test.describe(LIBELLES.suite, () => {
  test.afterEach(async ({ page }) => {
    // Le tenant de démonstration revient sans dépôt automatique : les autres specs n'en dépendent pas.
    await page.goto(ATTENDUS.ecran);
    await page.getByLabel(ATTENDUS.champStrategie).selectOption(ATTENDUS.aucun);
    await page.getByRole("button", { name: ATTENDUS.enregistrer }).click();
    await expect(page.getByText(ATTENDUS.enregistree)).toBeVisible();
  });

  test(LIBELLES.strategie, async ({ page }) => {
    // Arrange
    await page.goto(ATTENDUS.ecran);
    await expect(page.getByRole("heading", { level: 1, name: ATTENDUS.titre })).toBeVisible();
    await page.getByLabel(ATTENDUS.champStrategie).selectOption(ATTENDUS.recuperation);

    // Act
    await page.getByRole("button", { name: ATTENDUS.enregistrer }).click();

    // Assert
    await expect(page.getByText(ATTENDUS.enregistree)).toBeVisible();
    await expect(page.getByText(ATTENDUS.explicationRecuperation)).toBeVisible();
    await verifierConformite(page);
  });

  test(LIBELLES.hl7, async ({ page }) => {
    // Arrange
    await page.goto(ATTENDUS.ecran);
    await page.getByLabel(ATTENDUS.champStrategie).selectOption(ATTENDUS.hl7);

    // Act
    await page.getByRole("button", { name: ATTENDUS.enregistrer }).click();

    // Assert
    await expect(page.getByLabel(ATTENDUS.champHote)).toHaveAttribute("aria-invalid", "true");
    await verifierConformite(page);
  });
});
