import { expect, test, type Page } from "../src/session";
import { creerAntimicrobien, definirDdd, valeurUnique } from "../src/api";
import { verifierConformite } from "../src/conformite";
import { VM01R } from "../src/donnees";

const { antimicrobien: GABARIT, ddd: DDD, attendus: ATTENDUS } = VM01R;
const CHEMIN = "/administration/antimicrobiens";
/** Borne au-delà de tout instant du tir : plus l'antimicrobien est récent, plus son code est petit (tête de la liste triée). */
const HORIZON = 99_999_999_999_999;

/** Jour civil de la plateforme (America/Toronto), celui du serveur : une DDD datée de ce jour est en vigueur. */
function aujourdhui(): string {
  return new Intl.DateTimeFormat("en-CA", { timeZone: "America/Toronto" }).format(new Date());
}

/** Antimicrobien neuf, en tête de la liste, avec une DDD à la date donnée ; rend son code. */
async function antimicrobienAvecDdd(page: Page, effetDu: string): Promise<string> {
  const code = `00${String(HORIZON - Date.now()).padStart(14, "0")}-${valeurUnique("###")}`;
  const id = await creerAntimicrobien(page.request, VM01R.tenant, { ...GABARIT, code });
  await definirDdd(page.request, VM01R.tenant, id, { voie: DDD.voie, quantite: DDD.quantite, unite: DDD.unite, effetDu });
  return code;
}

async function ouvrirLaReprise(page: Page, code: string) {
  await page.goto(CHEMIN);
  await page.getByRole("button", { name: `Reprendre une saisie de ${code}` }).click();
  return page.getByRole("dialog");
}

/**
 * VM-01-R — reprise motivée du référentiel (EF-19, EF-34 ; ADR 0057) sur le tenant de démonstration, dont le rôle d'administration
 * porte `pharmacie.reprendre` (identite demo-vm01r-reprise) : une DDD à venir s'annule, une DDD en vigueur se corrige, chaque
 * reprise exige un motif et s'inscrit au journal.
 */
test.describe("VM-01-R — reprise motivée d'une saisie du référentiel", () => {
  test("une DDD à venir s'annule avec un motif et l'annulation figure au journal (CA-1, CA-4)", async ({ page }) => {
    // Arrange
    const code = await antimicrobienAvecDdd(page, DDD.effetDuFutur);
    const modale = await ouvrirLaReprise(page, code);
    await verifierConformite(page);
    await modale.getByRole("button", { name: /Annuler la DDD à venir/ }).click();
    await modale.getByLabel("Motif").fill(VM01R.motif);
    await verifierConformite(page);

    // Act
    await modale.getByRole("button", { name: "Annuler la DDD" }).click();

    // Assert
    await expect(page.getByRole("dialog")).toBeHidden();
    const journal = await ouvrirLaReprise(page, code);
    await expect(journal.getByText(ATTENDUS.annulee)).toBeVisible();
    await verifierConformite(page);
  });

  test("un motif trop court est refusé avec un message qui dit quoi corriger (CA-5)", async ({ page }) => {
    // Arrange
    const code = await antimicrobienAvecDdd(page, DDD.effetDuFutur);
    const modale = await ouvrirLaReprise(page, code);
    await modale.getByRole("button", { name: /Annuler la DDD à venir/ }).click();
    await modale.getByLabel("Motif").fill(VM01R.motifCourt);

    // Act
    await modale.getByRole("button", { name: "Annuler la DDD" }).click();

    // Assert
    await expect(modale.getByText(ATTENDUS.motifRefuse).first()).toBeVisible();
    await verifierConformite(page);
  });

  test("une DDD en vigueur se corrige ; la liste montre la valeur corrigée (CA-2)", async ({ page }) => {
    // Arrange
    const code = await antimicrobienAvecDdd(page, aujourdhui());
    const modale = await ouvrirLaReprise(page, code);
    await modale.getByRole("button", { name: /Corriger la DDD/ }).click();
    await modale.getByLabel("Quantité").fill(DDD.quantiteCorrigee);
    await modale.getByLabel("Motif").fill(VM01R.motif);

    // Act
    await modale.getByRole("button", { name: "Corriger la DDD" }).click();

    // Assert
    await expect(page.getByRole("row", { name: new RegExp(`^${code} — `) })).toContainText(ATTENDUS.valeurCorrigee);
    await verifierConformite(page);
  });
});
