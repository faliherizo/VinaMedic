import { verifierConformite } from "../src/conformite";
import { VM13E } from "../src/donnees";
import { expect, test } from "../src/session";

const { attendus: ATTENDUS, libelles: LIBELLES } = VM13E;

/**
 * VM-13e — cachet VinaSign des notes signées (EF-15, DV-2.14, ADR 0062). Le tenant de démonstration n'a aucune application VinaSign :
 * le cachet VinaSign est refusé, la plateforme reste la stratégie. Le cachetage par VinaSign (jeton, empreinte, CMS horodaté, PDF
 * PAdES, panne) est prouvé contre une doublure HTTP de VinaSign par SignatureCachetsControllerTest et VinaSignTest.
 */
test.describe(LIBELLES.suite, () => {
  test(LIBELLES.sansApplication, async ({ page }) => {
    // Arrange
    await page.goto(ATTENDUS.ecran);
    await expect(page.getByRole("heading", { level: 2, name: ATTENDUS.titreSection })).toBeVisible();
    await expect(page.getByText(ATTENDUS.aucuneApplication)).toBeVisible();
    await page.getByLabel(ATTENDUS.champStrategie).selectOption(ATTENDUS.vinaSign);

    // Act
    await page.getByRole("button", { name: ATTENDUS.enregistrer }).click();

    // Assert
    await expect(page.getByRole("alert").filter({ hasText: ATTENDUS.refus })).toBeVisible();
    await verifierConformite(page);
    await page.reload();
    await expect(page.getByLabel(ATTENDUS.champStrategie)).toHaveValue(ATTENDUS.plateforme);
  });
});
