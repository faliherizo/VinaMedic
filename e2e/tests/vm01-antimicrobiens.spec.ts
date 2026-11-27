import { expect, test, type APIRequestContext, type Page } from "../src/session";
import { creerAntimicrobien, lireAntimicrobien, modifierAntimicrobienParAutreSession } from "../src/api";
import { verifierConformite } from "../src/conformite";
import { VM01 } from "../src/donnees";

const { antimicrobien: GABARIT, ddd: DDD, attendus: ATTENDUS, concurrence: CONCURRENCE } = VM01;
const CHEMIN = "/administration/antimicrobiens";
/** Borne au-delà de tout instant du tir : plus l'antimicrobien est récent, plus son code est petit. */
const HORIZON = 99_999_999_999_999;
let sequence = 0;

/**
 * Code d'un antimicrobien créé par l'essai. La liste est triée par code et paginée (20 lignes) : un code décroissant dans le temps
 * place l'antimicrobien qu'on vient de créer en tête de la première page, quel que soit le nombre de tirs accumulés dans la base.
 */
function codeEnTete(): string {
  sequence += 1;
  return `00${String(HORIZON - Date.now()).padStart(14, "0")}-${String(process.pid % 1000)}-${String(sequence)}`;
}

/**
 * Ouvre la modale de modification d'un antimicrobien neuf, y saisit une abréviation, puis fait enregistrer une autre version par
 * une autre session (l'API) : la modale porte désormais une version dépassée (CA-5, ADR 0040).
 */
async function modaleSurVersionDepassee(page: Page, request: APIRequestContext) {
  const code = codeEnTete();
  const id = await creerAntimicrobien(request, VM01.tenant, { ...GABARIT, code });
  await page.goto(CHEMIN);
  await page.getByRole("button", { name: `Modifier ${code}` }).click();
  const modale = page.getByRole("dialog");
  await modale.getByLabel("Abréviation locale").fill(CONCURRENCE.saisie);
  await modifierAntimicrobienParAutreSession(request, VM01.tenant, id, { ...GABARIT, abreviation: CONCURRENCE.autreSession });
  return modale;
}

/**
 * VM-01 — référentiel des antimicrobiens (EF-02, EF-19, EF-24) sur le tenant de démonstration, dont les paramètres de la
 * pharmacie désignent déjà les catalogues des voies et des unités (pharmacie demo-027). Les codes créés commencent par « 00 »
 * pour se ranger en tête de la liste triée par code.
 */
test.describe("VM-01 — référentiel des antimicrobiens", () => {
  test("un antimicrobien ajouté dans la modale apparaît dans la liste, non surveillé (CA-1)", async ({ page }) => {
    // Arrange
    const code = codeEnTete();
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
    const code = codeEnTete();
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
    const code = codeEnTete();
    const id = await creerAntimicrobien(request, VM01.tenant, { ...GABARIT, code });
    await page.goto(CHEMIN);
    await page.getByRole("button", { name: `DDD de ${code}` }).click();
    const modale = page.getByRole("dialog");
    await modale.getByLabel("Voie d'administration").selectOption({ label: DDD.voie });
    await modale.getByLabel("Quantité").fill(DDD.quantite);
    await modale.getByLabel("Unité").selectOption({ label: DDD.unite });
    await modale.getByLabel("En vigueur à partir du").fill(DDD.effetDu);
    await verifierConformite(page);

    // Act
    await modale.getByRole("button", { name: "Ajouter la DDD" }).click();

    // Assert
    await expect(modale).toBeHidden();
    await expect.poll(async () => (await lireAntimicrobien(request, VM01.tenant, id)).historiqueDdd.map((ddd) => ddd.effetDu))
      .toContain(DDD.effetDu);
    await verifierConformite(page);
  });

  test("une DDD datée avant aujourd'hui est refusée sous le champ de la date (ADR 0041)", async ({ page, request }) => {
    // Arrange
    const code = codeEnTete();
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
    const code = codeEnTete();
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

  test("une modification sur une version dépassée nomme l'auteur et garde la saisie (CA-5, ADR 0040)", async ({ page, request }) => {
    // Arrange
    const modale = await modaleSurVersionDepassee(page, request);

    // Act
    await modale.getByRole("button", { name: "Enregistrer la description" }).click();

    // Assert
    const alerte = modale.getByRole("alert");
    await expect(alerte).toContainText(ATTENDUS.conflit.titre);
    await expect(alerte).toContainText(ATTENDUS.conflit.auteur);
    await expect(alerte).toContainText(ATTENDUS.conflit.saisieConservee);
    await expect(modale.getByLabel("Abréviation locale")).toHaveValue(CONCURRENCE.saisie);
    await verifierConformite(page);
  });

  test("le rechargement montre la version courante sans effacer la saisie (CA-5, ADR 0040)", async ({ page, request }) => {
    // Arrange
    const modale = await modaleSurVersionDepassee(page, request);
    await modale.getByRole("button", { name: "Enregistrer la description" }).click();
    await expect(modale.getByRole("alert")).toContainText(ATTENDUS.conflit.titre);

    // Act
    await modale.getByRole("button", { name: ATTENDUS.conflit.recharger }).click();

    // Assert
    await expect(modale.getByRole("status")).toContainText(ATTENDUS.conflit.versionCourante);
    await expect(modale.getByLabel("Abréviation locale")).toHaveValue(CONCURRENCE.saisie);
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
