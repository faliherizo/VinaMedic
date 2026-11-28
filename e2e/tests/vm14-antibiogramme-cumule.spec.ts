import { expect, test, type Page } from "../src/session";
import { designerLaboratoire, lireParametresLaboratoire } from "../src/api";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VM14 } from "../src/donnees";

const { chemin: CHEMIN, periode: PERIODE, attendus: ATTENDUS } = VM14;

/** Adresse de l'écran portant la période de démonstration et, au besoin, d'autres filtres (mêmes noms que l'API). */
function adresse(...autres: readonly (readonly [string, string])[]): string {
  return `${CHEMIN}?${new URLSearchParams([["du", PERIODE.du], ["au", PERIODE.au], ...autres].map(([nom, valeur]) => [nom, valeur])).toString()}`;
}

function tableau(page: Page) {
  return page.getByRole("table", { name: new RegExp(ATTENDUS.legende) });
}

/**
 * VM-14 — antibiogramme cumulé (EF-18, EF-04, EF-06, DV-2.17) sur les cultures de démonstration du premier semestre 2026. Le seuil
 * du tenant peut être 30 (cases masquées « Moins de 30 isolats ») ou un seuil de démonstration plus bas (pourcentages rendus) :
 * chaque essai vérifie une case lisible de l'un ou l'autre type. Contrôles axe-core, débordement et superposition à chaque largeur.
 */
test.describe("VM-14 — antibiogramme cumulé", () => {
  // L'écran déplie une case par installation et par unité du tenant, nombreuses dans une base qui a reçu des tirs : audits axe-core
  // et contrôles de superposition y sont lents. Délai triplé plutôt qu'un audit retranché (dette VM-14b : filtre de recherche).
  test.slow();

  // Les paramètres du laboratoire sont un état partagé du tenant : VM-05 y désigne ses propres catalogues. Chaque essai rétablit
  // ceux des cultures de démonstration (referentiel demo-009) en gardant les codes d'observation déjà désignés.
  test.beforeEach(async ({ request }) => {
    const courants = await lireParametresLaboratoire(request, VM14.tenant);
    await designerLaboratoire(request, VM14.tenant, { codesObservationOrganisme: courants["codesObservationOrganisme"] ?? [],
      catalogueSpecimensId: VM14.laboratoire.catalogueSpecimensId, catalogueOrganismesId: VM14.laboratoire.catalogueOrganismesId });
  });

  test("sans période, l'écran propose les douze derniers mois et les inscrit dans l'URL", async ({ page }) => {
    // Arrange
    await page.goto(CHEMIN);

    // Act
    const titre = page.getByRole("heading", { level: 1, name: ATTENDUS.titre });

    // Assert
    await expect(titre).toBeVisible();
    await expect(page).toHaveURL(/[?&]du=\d{4}-\d{2}-\d{2}&au=\d{4}-\d{2}-\d{2}/);
    await verifierConformite(page);
  });

  test("le tableau organisme × antibiotique a sa légende, ses rappels et des cases écrites en texte (CA-1, R-8)", async ({ page }) => {
    // Arrange
    await page.goto(adresse());

    // Act
    const resultat = tableau(page);

    // Assert
    await expect(resultat).toBeVisible();
    await expect(resultat.locator("caption")).toHaveText(new RegExp(ATTENDUS.legende));
    await expect(resultat.getByRole("cell").filter({ hasText: new RegExp(ATTENDUS.caseLisible) }).first())
      .toContainText(new RegExp(ATTENDUS.testes));
    await expect(page.getByText(new RegExp(ATTENDUS.rappelSeuil))).toBeVisible();
    await expect(page.getByText(ATTENDUS.rappelPremierIsolat)).toBeVisible();
    await expect(page.getByRole("region", { name: new RegExp(ATTENDUS.legende) })).toHaveAttribute("tabindex", "0");
    await verifierConformite(page);
    await verifierSansSuperposition(page);
  });

  test("les filtres à valeurs multiples de l'URL sont rejoués au rechargement (EF-04)", async ({ page }) => {
    // Arrange
    await page.goto(adresse(...VM14.antimicrobiens.map((code) => ["antimicrobien", code] as const)));
    await expect(tableau(page)).toBeVisible();

    // Act
    await page.reload();

    // Assert
    await expect(page.getByLabel("Du", { exact: true })).toHaveValue(PERIODE.du);
    await expect(page.getByLabel("Au", { exact: true })).toHaveValue(PERIODE.au);
    await expect(page.getByRole("checkbox", { name: new RegExp(`\\(${VM14.antimicrobiens[0] ?? ""}\\)$`) })).toBeChecked();
    await expect(page.getByRole("checkbox", { name: new RegExp(`\\(${VM14.antimicrobiens[1] ?? ""}\\)$`) })).toBeChecked();
    await expect(tableau(page)).toBeVisible();
    await verifierConformite(page);
  });

  test("un filtre coché s'inscrit dans l'URL et recalcule (EF-04)", async ({ page }) => {
    // Arrange
    await page.goto(adresse());
    await expect(tableau(page)).toBeVisible();
    await page.getByText(new RegExp(ATTENDUS.precisions)).click();
    await page.getByRole("checkbox", { name: VM14.organisme, exact: true }).check();
    await verifierConformite(page);
    await verifierSansSuperposition(page);

    // Act
    await page.getByRole("button", { name: ATTENDUS.calculer }).click();

    // Assert
    await expect(page).toHaveURL(/[?&]organisme=[0-9a-f-]{36}/);
    await expect(tableau(page).getByRole("rowheader")).toHaveCount(1);
    await expect(tableau(page).getByRole("rowheader")).toContainText(VM14.organisme);
    await verifierConformite(page);
  });

  test("l'export CSV télécharge le calcul affiché, nommé par le serveur (EF-06)", async ({ page }) => {
    // Arrange
    await page.goto(adresse());
    await expect(tableau(page)).toBeVisible();
    const telechargement = page.waitForEvent("download");

    // Act
    await page.getByRole("button", { name: ATTENDUS.exportCsv }).click();

    // Assert
    expect((await telechargement).suggestedFilename()).toMatch(new RegExp(ATTENDUS.fichierCsv));
    await verifierConformite(page);
  });

  test("la modale des paramètres s'ouvre sur le seuil en vigueur", async ({ page }) => {
    // Arrange
    await page.goto(adresse());
    await expect(tableau(page)).toBeVisible();

    // Act
    await page.getByRole("button", { name: "Paramètres", exact: true }).click();

    // Assert
    await expect(page.getByRole("dialog").getByLabel("Seuil minimal d'isolats testés")).toHaveValue(/^\d+$/);
    await verifierConformite(page);
  });
});
