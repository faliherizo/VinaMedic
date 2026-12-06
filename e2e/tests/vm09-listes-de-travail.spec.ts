import { creerListePersonnelle, destinataireDuTransfert, inscrireUsagerListe, nomUnique } from "../src/api";
import { verifierConformite } from "../src/conformite";
import { VM09 } from "../src/donnees";
import { expect, test, type Locator, type Page } from "../src/session";

const { attendus: ATTENDUS, libelles: LIBELLES } = VM09;

/** Texte attendu dont le gabarit nomme une valeur ({nom}, {court}). */
function nommant(gabarit: string, valeurs: Readonly<Record<string, string>>): string {
  return Object.entries(valeurs).reduce((texte, [cle, valeur]) => texte.replace(`{${cle}}`, valeur), gabarit);
}

/** Indicateur de chargement (`role="status"`), comme dans `src/listes.ts`. */
const CHARGEMENT = /^(Chargement…|…)$/;

/**
 * Parcourt une liste paginée (écran ou modale) jusqu'à l'élément cherché : le tenant de
 * démonstration accumule les listes des tirs précédents. Chaque clic attend le changement de page, sinon l'élément est cherché
 * dans la page précédente et un dernier clic vise un bouton désactivé.
 */
async function allerJusquA(zone: Locator, cible: Locator): Promise<void> {
  const suivante = zone.getByRole("button", { name: ATTENDUS.pageSuivante });
  const position = zone.getByText(/^Page \d+ sur \d+$/);
  await expect(cible.or(suivante).first()).toBeVisible();
  await expect(zone.getByRole("status").filter({ hasText: CHARGEMENT })).toHaveCount(0);
  while (await cible.count() === 0 && await suivante.isEnabled()) {
    const avant = await position.textContent();
    await suivante.click();
    await expect(position).not.toHaveText(avant ?? "");
  }
  await expect(cible).toBeVisible();
}

/** Ouvre l'écran puis la liste nommée, en parcourant les pages des listes. */
async function ouvrirListe(page: Page, nom: string): Promise<Locator> {
  await page.goto(ATTENDUS.ecran);
  const bouton = page.getByRole("button", { name: nommant(ATTENDUS.ouvrirListe, { nom }) });
  await allerJusquA(page.getByRole("main"), bouton);
  await bouton.click();
  return page.getByRole("table", { name: ATTENDUS.tableau });
}

/** Liste personnelle du tir où figure l'usager de démonstration, annoté. */
async function listeAvecUsager(request: Parameters<typeof creerListePersonnelle>[0]): Promise<string> {
  const nom = nomUnique(VM09.gabaritNomListe);
  const liste = await creerListePersonnelle(request, VM09.tenant, nom);
  await inscrireUsagerListe(request, VM09.tenant, liste, { patientId: VM09.usagerDemonstration, annotation: VM09.annotation });
  return nom;
}

/** VM-09 — listes de travail (EF-09) et suivi de l'usager (EF-17). */
test.describe(LIBELLES.suite, () => {
  test(LIBELLES.unite, async ({ page }) => {
    // Arrange
    const tableau = await ouvrirListe(page, VM09.listeUnite.nom);
    await expect(tableau.getByRole("link", { name: nommant(ATTENDUS.ficheUsager, { court: VM09.usagerCourt }) })).toBeVisible();
    await verifierConformite(page);

    // Act
    await tableau.getByRole("button", { name: new RegExp(`^${ATTENDUS.enTeteAge}`) }).click();

    // Assert
    await expect(tableau.getByRole("columnheader", { name: new RegExp(`^${ATTENDUS.colonneSexeAge}`) })).toHaveAttribute("aria-sort", "ascending");
    await verifierConformite(page);
  });

  test(LIBELLES.creation, async ({ page }) => {
    // Arrange
    const nom = nomUnique(VM09.gabaritNomListe);
    await page.goto(ATTENDUS.ecran);
    await page.getByRole("button", { name: ATTENDUS.creer }).click();
    const modale = page.getByRole("dialog", { name: ATTENDUS.titreCreation });
    await modale.getByLabel(ATTENDUS.champNom).fill(nom);
    await modale.getByLabel(ATTENDUS.champPortee).selectOption(ATTENDUS.porteePersonnelle);
    await verifierConformite(page);

    // Act
    await modale.getByRole("button", { name: ATTENDUS.confirmerCreation }).click();

    // Assert
    await expect(modale).toBeHidden();
    await expect(page.getByRole("heading", { name: nom })).toBeVisible();
    await verifierConformite(page);
  });

  test(LIBELLES.ajout, async ({ page, request }) => {
    // Arrange
    const nom = nomUnique(VM09.gabaritNomListe);
    await creerListePersonnelle(request, VM09.tenant, nom);
    await page.goto(`/patients/${VM09.usagerDemonstration}`);
    await page.getByRole("region", { name: ATTENDUS.sectionSuivi }).getByRole("button", { name: ATTENDUS.ajouter }).click();
    const modale = page.getByRole("dialog", { name: ATTENDUS.titreAjout });
    await allerJusquA(modale, modale.getByRole("radio", { name: nom }));
    await modale.getByRole("radio", { name: nom }).check();
    await modale.getByLabel(ATTENDUS.champAnnotation).fill(VM09.annotation);
    await verifierConformite(page);

    // Act
    await modale.getByRole("button", { name: ATTENDUS.confirmerAjout }).click();

    // Assert
    await expect(page.getByText(ATTENDUS.ajoutReussi)).toBeVisible();
    await expect((await ouvrirListe(page, nom)).getByText(VM09.annotation)).toBeVisible();
  });

  test(LIBELLES.annotation, async ({ page, request }) => {
    // Arrange
    const tableau = await ouvrirListe(page, await listeAvecUsager(request));
    await tableau.getByRole("button", { name: nommant(ATTENDUS.annoter, { court: VM09.usagerCourt }) }).click();
    const annotation = page.getByRole("dialog", { name: nommant(ATTENDUS.titreAnnotation, { court: VM09.usagerCourt }) });
    await verifierConformite(page);
    await annotation.getByRole("button", { name: ATTENDUS.confirmerAnnotation }).click();
    await expect(annotation).toBeHidden();
    await tableau.getByRole("button", { name: nommant(ATTENDUS.retirer, { court: VM09.usagerCourt }) }).click();
    const retrait = page.getByRole("dialog", { name: nommant(ATTENDUS.titreRetrait, { court: VM09.usagerCourt }) });

    // Act
    await retrait.getByRole("button", { name: ATTENDUS.confirmerRetrait }).click();

    // Assert
    await expect(retrait).toBeHidden();
    await expect(tableau).toBeHidden();
    await verifierConformite(page);
  });

  test(LIBELLES.export, async ({ page, request }) => {
    // Arrange
    await ouvrirListe(page, await listeAvecUsager(request));
    const telechargement = page.waitForEvent("download");

    // Act
    await page.getByRole("button", { name: ATTENDUS.exporter }).click();

    // Assert
    expect((await telechargement).suggestedFilename()).toMatch(new RegExp(`\\${ATTENDUS.extensionExport}$`));
  });

  test(LIBELLES.transfert, async ({ page, request }) => {
    // Arrange
    const destinataire = await destinataireDuTransfert(request, VM09.tenant, VM09.usagerDemonstration);
    test.skip(destinataire === null, "aucune autre personne habilitée dans le tenant de démonstration");
    await page.goto(`/patients/${VM09.usagerDemonstration}`);
    const section = page.getByRole("region", { name: ATTENDUS.sectionSuivi });
    await section.getByRole("button", { name: ATTENDUS.transferer }).click();
    const modale = page.getByRole("dialog", { name: ATTENDUS.titreTransfert });
    await allerJusquA(modale, modale.getByRole("radio", { name: destinataire ?? "" }));
    await modale.getByRole("radio", { name: destinataire ?? "" }).check();
    await verifierConformite(page);

    // Act
    await modale.getByRole("button", { name: ATTENDUS.confirmerTransfert }).click();

    // Assert
    await expect(modale).toBeHidden();
    await expect(section).toContainText(new RegExp(`${nommant(ATTENDUS.suiviPar, { nom: destinataire ?? "" })}|${ATTENDUS.suiviParMoi}`));
    await verifierConformite(page);
  });
});
