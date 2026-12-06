import { verifierConformite } from "../src/conformite";
import { VM19 } from "../src/donnees";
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

async function filtrer(page: Page, motif: string): Promise<void> {
  const filtre = page.getByRole("search", { name: ATTENDUS.filtre });
  await filtre.getByLabel(ATTENDUS.champMotif).fill(motif);
  await filtre.getByRole("button", { name: ATTENDUS.filtrer }).click();
}

/** VM-19 — filtre et tri par motif d'admission (EF-17). */
test.describe(LIBELLES.suite, () => {
  test(LIBELLES.filtre, async ({ page }) => {
    // Arrange
    const tableau = await ouvrirListeUnite(page);
    await expect(tableau.getByRole("rowheader", { name: new RegExp(VM19.courts.orthopedie) })).toBeVisible();

    // Act
    await filtrer(page, VM19.motifs.retenu);

    // Assert
    await expect(tableau.getByRole("rowheader", { name: new RegExp(VM19.courts.orthopedie) })).toHaveCount(0);
    await expect(tableau.getByRole("rowheader", { name: new RegExp(VM19.courts.pneumonie) })).toBeVisible();
    await verifierConformite(page);
  });

  test(LIBELLES.refus, async ({ page }) => {
    // Arrange
    await ouvrirListeUnite(page);

    // Act
    await filtrer(page, VM19.motifs.tropLong);

    // Assert
    await expect(page.getByLabel(ATTENDUS.champMotif)).toHaveAttribute("aria-invalid", "true");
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
