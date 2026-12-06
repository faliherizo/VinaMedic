import { verifierConformite } from "../src/conformite";
import { VM21 } from "../src/donnees";
import { expect, test } from "../src/session";

const { attendus: ATTENDUS, libelles: LIBELLES } = VM21;

/** VM-21 — journal des accès chaîné par empreintes (EF-34). */
test.describe(LIBELLES.suite, () => {
  test(LIBELLES.integrite, async ({ page }) => {
    // Arrange
    await page.goto(ATTENDUS.ecran);
    await expect(page.getByRole("heading", { level: 1, name: ATTENDUS.titre })).toBeVisible();

    // Act
    await page.getByRole("button", { name: ATTENDUS.verifier }).click();

    // Assert
    await expect(page.getByText(ATTENDUS.integre)).toBeVisible();
    await verifierConformite(page);
  });

  test(LIBELLES.filtres, async ({ page }) => {
    // Arrange
    await page.goto(ATTENDUS.ecran);
    const filtres = page.getByRole("form", { name: ATTENDUS.filtres });

    // Act
    await filtres.getByRole("checkbox", { name: ATTENDUS.nature }).check();
    await filtres.getByRole("button", { name: ATTENDUS.filtrer }).click();

    // Assert
    await expect(page).toHaveURL(new RegExp(`nature=${ATTENDUS.natureCode}`));
    await page.reload();
    await expect(page.getByRole("form", { name: ATTENDUS.filtres }).getByRole("checkbox", { name: ATTENDUS.nature })).toBeChecked();
    await verifierConformite(page);
  });

  test(LIBELLES.refus, async ({ page }) => {
    // Arrange
    await page.goto(`${ATTENDUS.ecran}?debut=${VM21.periodeInvalide.debut}&fin=${VM21.periodeInvalide.fin}`);

    // Act
    const champ = page.getByRole("form", { name: ATTENDUS.filtres }).getByLabel(ATTENDUS.fin, { exact: true });

    // Assert
    await expect(champ).toHaveAttribute("aria-invalid", "true");
    await expect(page.getByText(ATTENDUS.refusPeriode).first()).toBeVisible();
    await verifierConformite(page);
  });
});
