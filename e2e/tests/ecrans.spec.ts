import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { ECRANS } from "../src/donnees";

/** Tout écran ajouté à donnees/ecrans.json est contrôlé ici, à chaque largeur de référence. */
for (const ecran of ECRANS) {
  test(`${ecran.nom} : accessible, sans débordement, cibles ≥ 44 px`, async ({ page }) => {
    // Arrange
    await page.goto(ecran.chemin);

    // Act
    const titre = page.getByRole("heading", { level: 1, name: ecran.titre });

    // Assert
    await expect(titre).toBeVisible();
    await verifierConformite(page);
  });
}

/** MT-11, CA-2 : l'aide de chaque écran sous session a un contenu, conforme modale ouverte ; Échap la ferme et rend le focus. */
for (const ecran of ECRANS.filter((candidat) => candidat.estAvecAide)) {
  test(`${ecran.nom} : aide de l'écran conforme, modale ouverte`, async ({ page }) => {
    // Arrange
    await page.goto(ecran.chemin);

    // Act
    await page.getByRole("button", { name: /^Aide sur l'écran / }).click();

    // Assert
    const modale = page.getByRole("dialog", { name: /^Aide — / });
    await expect(modale.getByRole("heading", { name: "À quoi sert cet écran" })).toBeVisible();
    await expect(modale.getByRole("listitem").first()).toBeVisible();
    await verifierConformite(page);
  });

  test(`${ecran.nom} : Échap ferme l'aide et rend le focus au bouton`, async ({ page }) => {
    // Arrange
    await page.goto(ecran.chemin);
    const bouton = page.getByRole("button", { name: /^Aide sur l'écran / });
    await bouton.click();
    const modale = page.getByRole("dialog", { name: /^Aide — / });
    await modale.waitFor();

    // Act
    await page.keyboard.press("Escape");

    // Assert
    await expect(modale).toBeHidden();
    await expect(bouton).toBeFocused();
  });
}

/** VM-22 (EF-01) : l'aide repliée d'un écran public se déplie au clavier ; état déplié conforme, sans superposition. */
for (const ecran of ECRANS.flatMap((candidat) => (candidat.aidePublique === null ? [] : [{ ...candidat, resume: candidat.aidePublique }]))) {
  test(`${ecran.nom} : aide de l'écran public dépliée au clavier, conforme`, async ({ page }) => {
    // Arrange
    await page.goto(ecran.chemin);
    await page.getByText(ecran.resume, { exact: true }).focus();

    // Act
    await page.keyboard.press("Enter");

    // Assert
    await expect(page.getByRole("heading", { name: "Étapes principales" })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page);
  });
}
