import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VM09, VM26 } from "../src/donnees";
import { expect, test, type Locator, type Page } from "../src/session";

const { attendus: ATTENDUS, libelles: LIBELLES } = VM26;

/** Ouvre la liste de l'unité de démonstration par son adresse, avec les paramètres donnés (tri, filtres, page). */
async function ouvrirListe(page: Page, parametres = ""): Promise<Locator> {
  await page.goto(`${ATTENDUS.ecranListes}?liste=${VM09.listeUnite.id}${parametres}`);
  const tableau = page.getByRole("table", { name: ATTENDUS.tableau });
  await expect(tableau).toBeVisible();
  return tableau;
}

/** VM-26 — filtres combinés des alertes, des interventions et des listes de travail, portés par l'adresse (EF-04, EF-17). */
test.describe(LIBELLES.suite, () => {
  test(LIBELLES.alertes, async ({ page }) => {
    // Arrange
    await page.goto(ATTENDUS.ecranAlertes);
    const filtres = page.getByRole("form", { name: ATTENDUS.filtresAlertes });
    await filtres.getByRole("checkbox", { name: ATTENDUS.etatNouvelle }).check();
    await filtres.getByRole("checkbox", { name: ATTENDUS.etatReportee }).check();

    // Act
    await filtres.getByRole("button", { name: ATTENDUS.appliquer }).click();

    // Assert
    await expect(page).toHaveURL(new RegExp(VM26.etats.map((etat) => `etat=${etat}`).join("&")));
    await page.reload();
    await expect(filtres.getByRole("checkbox", { name: ATTENDUS.etatNouvelle })).toBeChecked();
    await expect(filtres.getByRole("checkbox", { name: ATTENDUS.etatReportee })).toBeChecked();
    await verifierConformite(page);
    await verifierSansSuperposition(page);
  });

  test(LIBELLES.interventions, async ({ page }) => {
    // Arrange
    await page.goto(ATTENDUS.ecranInterventions);
    const filtres = page.getByRole("form", { name: ATTENDUS.filtresInterventions });
    await filtres.getByLabel(ATTENDUS.du, { exact: true }).fill(VM26.periodeInversee.du);
    await filtres.getByLabel(ATTENDUS.au, { exact: true }).fill(VM26.periodeInversee.au);

    // Act
    await filtres.getByRole("button", { name: ATTENDUS.appliquer }).click();

    // Assert
    await expect(filtres.getByLabel(ATTENDUS.au, { exact: true })).toHaveAttribute("aria-invalid", "true");
    await expect(filtres.getByText(ATTENDUS.periodeInversee).first()).toBeVisible();
    await expect(page).toHaveURL(new RegExp(`${ATTENDUS.ecranInterventions}$`));
    await verifierConformite(page);
  });

  test(LIBELLES.listes, async ({ page }) => {
    // Arrange
    const tableau = await ouvrirListe(page);
    const motif = (await tableau.getByRole("row").nth(1).getByRole("cell").nth(2).textContent())?.trim() ?? "";
    const filtres = page.getByRole("form", { name: ATTENDUS.filtresListe });
    await filtres.getByRole("group", { name: ATTENDUS.groupeMotif }).getByRole("checkbox", { name: motif, exact: true }).check();
    await filtres.getByRole("checkbox", { name: ATTENDUS.enAlerte }).check();

    // Act
    await filtres.getByRole("button", { name: ATTENDUS.appliquer }).click();

    // Assert
    await expect(page).toHaveURL(/enAlerte=true&motif=/);
    const partage = page.url();
    await page.goto(partage);
    await expect(filtres.getByRole("checkbox", { name: ATTENDUS.enAlerte })).toBeChecked();
    await expect(filtres.getByRole("group", { name: ATTENDUS.groupeMotif }).getByRole("checkbox", { name: motif, exact: true }))
      .toBeChecked();
    await verifierConformite(page);
    await verifierSansSuperposition(page);
  });

  test(LIBELLES.effacer, async ({ page }) => {
    // Arrange
    await ouvrirListe(page, "&tri=DUREE&ordre=desc&enAlerte=true");
    const filtres = page.getByRole("form", { name: ATTENDUS.filtresListe });

    // Act
    await filtres.getByRole("button", { name: ATTENDUS.effacer }).click();

    // Assert
    await expect(page).toHaveURL(new RegExp(`\\?liste=${VM09.listeUnite.id}&tri=DUREE&ordre=desc$`));
    await expect(filtres.getByRole("checkbox", { name: ATTENDUS.enAlerte })).not.toBeChecked();
    await expect(page.getByRole("columnheader", { name: new RegExp(`^${ATTENDUS.colonneDuree}`) })).toHaveAttribute("aria-sort",
      "descending");
  });
});
