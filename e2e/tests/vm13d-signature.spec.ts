import { verifierConformite } from "../src/conformite";
import { VM13D } from "../src/donnees";
import { expect, test } from "../src/session";

const { attendus: ATTENDUS, libelles: LIBELLES } = VM13D;

/**
 * VM-13d — qui scelle les notes signées (EF-15, DV-2.14, ADR 0061). Le tenant de démonstration n'a aucun certificat d'établissement :
 * le cachet de l'établissement est refusé, la plateforme reste la stratégie. Le scellement par un certificat réel est prouvé par
 * SignatureEtablissementControllerTest (certificat généré, jamais versionné).
 */
test.describe(LIBELLES.suite, () => {
  test(LIBELLES.sansCertificat, async ({ page }) => {
    // Arrange
    await page.goto(ATTENDUS.ecran);
    await expect(page.getByRole("heading", { level: 2, name: ATTENDUS.titreSection })).toBeVisible();
    await expect(page.getByText(ATTENDUS.aucunCertificat)).toBeVisible();
    await page.getByLabel(ATTENDUS.champStrategie).selectOption(ATTENDUS.etablissement);

    // Act
    await page.getByRole("button", { name: ATTENDUS.enregistrer }).click();

    // Assert
    await expect(page.getByRole("alert").filter({ hasText: ATTENDUS.refus })).toBeVisible();
    await verifierConformite(page);
    await page.reload();
    await expect(page.getByLabel(ATTENDUS.champStrategie)).toHaveValue(ATTENDUS.plateforme);
  });
});
