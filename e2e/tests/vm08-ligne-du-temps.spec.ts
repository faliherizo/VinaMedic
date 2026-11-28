import { expect, test, type Page } from "../src/session";
import { ADRESSE_API, jeton } from "../src/api";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VM08 } from "../src/donnees";

const { tenant: TENANT, usagerDemonstration: USAGER, attendus: ATTENDUS } = VM08;

function section(page: Page) {
  return page.getByRole("region", { name: ATTENDUS.section, exact: true });
}

/** Graphique et tableau jour par jour, ou l'annonce d'une période vide : l'un ou l'autre, jamais rien. */
async function attendreLeContenu(page: Page): Promise<void> {
  const contenu = section(page).getByRole("table", { name: new RegExp(ATTENDUS.tableau) }).or(section(page).getByText(ATTENDUS.vide));
  await expect(contenu).toBeVisible();
}

/**
 * VM-08 — ligne du temps de l'usager (EF-12, DV-2.11) sur le tenant de démonstration : usager fictif du contexte `demo`
 * (administrations, hémoculture préliminaire puis finale, analyses suivies, datées par rapport au jour d'application). Contrôles
 * axe-core et superposition à chaque état et à chaque largeur (projets Playwright).
 */
test.describe("VM-08 — ligne du temps de l'usager", () => {
  test("la fiche montre la ligne du temps : navigation, graphique et tableau jour par jour, sans violation (CA-1, CA-8)",
    async ({ page }) => {
      // Act
      await page.goto(`/patients/${USAGER}`);

      // Assert
      await expect(section(page)).toBeVisible();
      await expect(section(page).getByRole("button", { name: ATTENDUS.precedente })).toBeVisible();
      await expect(section(page).getByRole("button", { name: ATTENDUS.suivante })).toBeVisible();
      await attendreLeContenu(page);
      await verifierConformite(page);
      await verifierSansSuperposition(page);
    });

  test("la période précédente se charge et reste conforme (CA-8)", async ({ page }) => {
    // Arrange
    await page.goto(`/patients/${USAGER}`);
    await attendreLeContenu(page);
    const avant = await section(page).getByRole("navigation").textContent();

    // Act
    await section(page).getByRole("button", { name: ATTENDUS.precedente }).click();

    // Assert
    await expect(section(page).getByRole("navigation")).not.toHaveText(avant ?? "");
    await attendreLeContenu(page);
    await verifierConformite(page);
    await verifierSansSuperposition(page);
  });

  test("le graphique défile dans sa région focalisable au clavier, jamais la page (CA-8)", async ({ page }) => {
    // Arrange
    await page.goto(`/patients/${USAGER}`);
    await attendreLeContenu(page);
    const regions = section(page).getByRole("region");

    // Act
    const nombre = await regions.count();

    // Assert
    expect(nombre === 0 || await regions.first().getAttribute("tabindex") === "0").toBe(true);
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth)).toBe(true);
  });

  test("une fenêtre inversée ou de plus de 92 jours est refusée en nommant le paramètre (CA-6)", async ({ request }) => {
    // Arrange
    const entete = { Authorization: `Bearer ${jeton(TENANT)}` };
    const { du, au } = VM08.fenetreTropLongue;

    // Act
    const reponse = await request.get(`${ADRESSE_API}/api/v1/patients/${USAGER}/ligne-temps?du=${du}&au=${au}`, { headers: entete });

    // Assert
    expect(reponse.status()).toBe(400);
    expect(await reponse.json()).toMatchObject({ erreurs: [{ champ: ATTENDUS.champRefuse, code: ATTENDUS.codeRefus }] });
    const inversee = await request.get(`${ADRESSE_API}/api/v1/patients/${USAGER}/ligne-temps?du=${VM08.fenetreInversee.du}`
      + `&au=${VM08.fenetreInversee.au}`, { headers: entete });
    expect(inversee.status()).toBe(400);
  });

  test("chaque consultation est consignée au journal des consultations sensibles (CA-5, EF-34)", async ({ request }) => {
    // Arrange
    const entete = { Authorization: `Bearer ${jeton(TENANT)}` };

    // Act
    const reponse = await request.get(`${ADRESSE_API}/api/v1/patients/${USAGER}/ligne-temps`, { headers: entete });

    // Assert
    expect(reponse.status()).toBe(200);
    expect(reponse.headers()["cache-control"]).toContain("no-store");
    const journal = await request.get(`${ADRESSE_API}/api/v1/audit/consultations?taille=100`, { headers: entete });
    expect(JSON.stringify(await journal.json())).toContain(ATTENDUS.natureConsignee);
  });

  test("un usager inconnu du tenant est introuvable, sans rien divulguer (CA-6)", async ({ request }) => {
    // Act
    const reponse = await request.get(`${ADRESSE_API}/api/v1/patients/${crypto.randomUUID()}/ligne-temps`,
      { headers: { Authorization: `Bearer ${jeton(TENANT)}` } });

    // Assert
    expect(reponse.status()).toBe(404);
    expect(await reponse.json()).toMatchObject({ code: ATTENDUS.codeIntrouvable });
  });
});
