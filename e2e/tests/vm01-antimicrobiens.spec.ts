import { expect, test } from "../src/session";
import { creerAntimicrobien, valeurUnique } from "../src/api";
import { verifierConformite } from "../src/conformite";
import { VM01 } from "../src/donnees";

const { antimicrobien: GABARIT, ddd: DDD, attendus: ATTENDUS } = VM01;
const CHEMIN = "/administration/antimicrobiens";

/**
 * VM-01 — référentiel des antimicrobiens (EF-02, EF-19, EF-24) sur le tenant de démonstration, dont les paramètres de la
 * pharmacie désignent déjà les catalogues des voies et des unités (pharmacie demo-027). Les codes créés commencent par « 00 »
 * pour se ranger en tête de la liste triée par code.
 */
test.describe("VM-01 — référentiel des antimicrobiens", () => {
  test("un antimicrobien ajouté dans la modale apparaît dans la liste, non surveillé (CA-1)", async ({ page }) => {
    // Arrange
    const code = valeurUnique(GABARIT.gabaritCode);
    await page.goto(CHEMIN);
    await page.getByRole("button", { name: "Nouvel antimicrobien" }).click();
    const modale = page.getByRole("dialog");
    await modale.getByLabel("Code", { exact: true }).fill(code);
    await modale.getByLabel("Libellé français").fill(GABARIT.libelle);
    await modale.getByLabel("Abréviation locale").fill(GABARIT.abreviation);
    await modale.getByLabel("Code ATC").fill(GABARIT.codeAtc);
    await verifierConformite(page);

    // Act
    await modale.getByRole("button", { name: "Enregistrer l'antimicrobien" }).click();

    // Assert
    await expect(page.getByRole("row", { name: new RegExp(`^${code} — `) })).toContainText(ATTENDUS.nonSurveille);
    await verifierConformite(page);
  });

  test("un code déjà utilisé est refusé avec un message qui dit quoi corriger (CA-5)", async ({ page, request }) => {
    // Arrange
    const code = valeurUnique(GABARIT.gabaritCode);
    await creerAntimicrobien(request, VM01.tenant, { ...GABARIT, code });
    await page.goto(CHEMIN);
    await page.getByRole("button", { name: "Nouvel antimicrobien" }).click();
    const modale = page.getByRole("dialog");
    await modale.getByLabel("Code", { exact: true }).fill(code);
    await modale.getByLabel("Libellé français").fill(GABARIT.libelle);
    await modale.getByLabel("Abréviation locale").fill(GABARIT.abreviation);
    await modale.getByLabel("Code ATC").fill(GABARIT.codeAtc);

    // Act
    await modale.getByRole("button", { name: "Enregistrer l'antimicrobien" }).click();

    // Assert
    await expect(modale.getByRole("alert")).toContainText(ATTENDUS.codeDejaUtilise);
    await verifierConformite(page);
  });

  test("une DDD datée s'ajoute à l'historique, voie et unité choisies dans les catalogues désignés (CA-3)", async ({ page, request }) => {
    // Arrange
    const code = valeurUnique(GABARIT.gabaritCode);
    await creerAntimicrobien(request, VM01.tenant, { ...GABARIT, code });
    await page.goto(CHEMIN);
    await page.getByRole("button", { name: `DDD de ${code}` }).click();
    const modale = page.getByRole("dialog");
    await modale.getByLabel("Voie d'administration").selectOption({ label: DDD.voie });
    await modale.getByLabel("Quantité").fill(DDD.quantite);
    await modale.getByLabel("Unité").selectOption({ label: DDD.unite });
    await modale.getByLabel("En vigueur à partir du").fill(DDD.effetDu);
    await verifierConformite(page);
    await modale.getByRole("button", { name: "Ajouter la DDD" }).click();

    // Act
    await page.getByRole("button", { name: `DDD de ${code}` }).click();

    // Assert
    await expect(modale.getByRole("listitem").filter({ hasText: ATTENDUS.historiqueDdd })).toContainText(ATTENDUS.dateDdd);
    await verifierConformite(page);
  });

  test("une DDD datée avant aujourd'hui est refusée sous le champ de la date (ADR 0041)", async ({ page, request }) => {
    // Arrange
    const code = valeurUnique(GABARIT.gabaritCode);
    await creerAntimicrobien(request, VM01.tenant, { ...GABARIT, code });
    await page.goto(CHEMIN);
    await page.getByRole("button", { name: `DDD de ${code}` }).click();
    const modale = page.getByRole("dialog");
    await modale.getByLabel("Quantité").fill(DDD.quantite);
    await modale.getByLabel("En vigueur à partir du").fill(DDD.effetDuPasse);

    // Act
    await modale.getByRole("button", { name: "Ajouter la DDD" }).click();

    // Assert
    await expect(modale.getByLabel("En vigueur à partir du")).toHaveAccessibleDescription(new RegExp(ATTENDUS.dateDEffetPassee));
    await verifierConformite(page);
  });

  test("une molécule placée sous surveillance propose ensuite son retrait (CA-4)", async ({ page, request }) => {
    // Arrange
    const code = valeurUnique(GABARIT.gabaritCode);
    await creerAntimicrobien(request, VM01.tenant, { ...GABARIT, code });
    await page.goto(CHEMIN);
    await page.getByRole("button", { name: `Placer ${code} sous surveillance` }).click();
    const modale = page.getByRole("dialog");
    await modale.getByLabel("Date").fill(VM01.surveillance.effetDu);
    await verifierConformite(page);

    // Act
    await modale.getByRole("button", { name: "Placer sous surveillance" }).click();

    // Assert
    await expect(page.getByRole("button", { name: `Retirer ${code} de la surveillance` })).toBeVisible();
    await verifierConformite(page);
  });

  test("les paramètres de la pharmacie se modifient dans leur modale", async ({ page }) => {
    // Arrange
    await page.goto(CHEMIN);

    // Act
    await page.getByRole("button", { name: "Modifier les paramètres" }).click();

    // Assert
    await expect(page.getByRole("dialog").getByLabel("Catalogue des voies d'administration")).toBeVisible();
    await verifierConformite(page);
  });
});
