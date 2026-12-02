import { verifierConformite } from "../src/conformite";
import { VM16 } from "../src/donnees";
import { expect, test } from "../src/session";

const { attendus: ATTENDUS, libelles: LIBELLES } = VM16;

/**
 * VM-16, VM-16b — corrélations (EF-27) : coefficients immédiats et décalés d'une période, toujours présentés avec leur nombre de points
 * et le rappel de causalité.
 */
test.describe(LIBELLES.suite, () => {
  test(LIBELLES.correlations, async ({ page }) => {
    // Act
    await page.goto(ATTENDUS.adresse);

    // Assert
    const syntheses = page.getByRole("region", { name: ATTENDUS.titreSyntheses });
    await expect(syntheses).toContainText(ATTENDUS.syntheseResistance);
    await expect(syntheses).toContainText(ATTENDUS.syntheseEvenements);
    await expect(syntheses).toContainText(ATTENDUS.syntheseDecalee);
    await expect(syntheses).toContainText(ATTENDUS.causalite);
    await verifierConformite(page);
  });
});
