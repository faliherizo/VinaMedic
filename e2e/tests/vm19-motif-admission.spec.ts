import { verifierConformite } from "../src/conformite";
import { VM09, VM19 } from "../src/donnees";
import { expect, test, type Locator, type Page } from "../src/session";

const { attendus: ATTENDUS, libelles: LIBELLES } = VM19;

/** Ouvre la liste de l'unité de démonstration, en parcourant les pages des listes accumulées par les tirs précédents. */
async function ouvrirListeUnite(page: Page): Promise<Locator> {
  await page.goto(ATTENDUS.ecran);
  const bouton = page.getByRole("button", { name: ATTENDUS.ouvrirListe.replace("{nom}", VM19.listeUnite) });
  const suivante = page.getByRole("main").getByRole("button", { name: ATTENDUS.pageSuivante });
  await expect(bouton.or(suivante).first()).toBeVisible();
  while (await bouton.count() === 0 && await suivante.isEnabled()) await suivante.click();
  await bouton.click();
  return page.getByRole("table", { name: ATTENDUS.tableau });
}

/** Coche le motif que porte l'usager désigné (son libellé tel que la liste l'affiche) et applique les filtres (VM-26). */
async function filtrer(page: Page, tableau: Locator, usagerCourt: string): Promise<void> {
  const ligne = tableau.getByRole("row").filter({ has: page.getByRole("rowheader", { name: new RegExp(usagerCourt) }) });
  const motif = (await ligne.getByRole("cell").nth(2).textContent())?.trim() ?? "";
  const filtre = page.getByRole("form", { name: ATTENDUS.filtre });
  await filtre.getByRole("group", { name: ATTENDUS.champMotif }).getByRole("checkbox", { name: motif, exact: true }).check();
  await filtre.getByRole("button", { name: ATTENDUS.filtrer }).click();
}

/** VM-19 — filtre et tri par motif d'admission (EF-17). */
test.describe(LIBELLES.suite, () => {
  test(LIBELLES.filtre, async ({ page }) => {
    // Arrange
    const tableau = await ouvrirListeUnite(page);
    await expect(tableau.getByRole("rowheader", { name: new RegExp(VM19.courts.orthopedie) })).toBeVisible();

    // Act
    await filtrer(page, tableau, VM19.courts.pneumonie);

    // Assert
    await expect(tableau.getByRole("rowheader", { name: new RegExp(VM19.courts.orthopedie) })).toHaveCount(0);
    await expect(tableau.getByRole("rowheader", { name: new RegExp(VM19.courts.pneumonie) })).toBeVisible();
    await verifierConformite(page);
  });

  test(LIBELLES.refus, async ({ page }) => {
    // Arrange
    const adresse = `${ATTENDUS.ecran}?liste=${VM09.listeUnite.id}&motif=${VM19.motifs.tropLong}`;

    // Act
    await page.goto(adresse);

    // Assert
    await expect(page.getByRole("group", { name: ATTENDUS.champMotif })).toHaveAccessibleDescription(ATTENDUS.refusMotif);
    await expect(page.getByText(ATTENDUS.refusMotif).first()).toBeVisible();
    await verifierConformite(page);
  });

  test(LIBELLES.sejours, async ({ page }) => {
    // Arrange
    await page.goto(ATTENDUS.ecranSejours);

    // Act
    await page.getByLabel(ATTENDUS.tri).selectOption({ label: ATTENDUS.triRaison });

    // Assert
    await expect(page.getByLabel(ATTENDUS.tri)).toHaveValue("raison");
    await verifierConformite(page);
  });
});
