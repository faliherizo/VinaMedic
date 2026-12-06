import { valeurUnique } from "../src/api";
import { verifierConformite } from "../src/conformite";
import { emettreAlerte, maintenant, ouvrirJusquALaLigne } from "../src/depistage";
import { VM12, VM13, VM15, VM24 } from "../src/donnees";
import { expect, test } from "../src/session";

const { attendus: ATTENDUS, libelles: LIBELLES } = VM24;

/** Texte attendu dont le gabarit porte des marqueurs `{nom}`. */
function rempli(gabarit: string, valeurs: Readonly<Record<string, string>>): string {
  return Object.entries(valeurs).reduce((texte, [nom, valeur]) => texte.replace(`{${nom}}`, valeur), gabarit);
}

/** Contexte qui nomme une intervention consignée aujourd'hui : son type et le jour en toutes lettres (fr-CA). */
function contexteDuJour(): string {
  const jour = new Intl.DateTimeFormat("fr-CA", { dateStyle: "long", timeZone: "UTC" }).format(new Date(`${maintenant().iso}T00:00:00Z`));
  return rempli(VM12.attendus.contexte, { type: VM12.intervention.libelleType, date: jour });
}

/**
 * VM-24 — le programme d'antibiogouvernance de bout en bout (EF-20, DV-2.19). P6 et P1 passent par l'API, comme le feraient la
 * superutilisatrice et le moteur d'interface ; P2 à P5 se font à l'écran, par la même personne, sur le même usager.
 */
test.describe(LIBELLES.suite, () => {
  test(LIBELLES.programme, async ({ page, request }) => {
    // Arrange — P6 (règle approuvée, molécule sous surveillance) et P1 (dose HL7 de GespharX), puis P2 : l'alerte paraît
    const { libelle, patientId } = await emettreAlerte(request);
    await ouvrirJusquALaLigne(page, VM12.attendus.ecranAlertes, libelle);
    await verifierConformite(page);
    // P3 — intervention en réponse à l'alerte
    await page.getByRole("link", { name: rempli(VM12.attendus.lienIntervenir, { regle: libelle }) }).click();
    const consignation = page.getByRole("dialog", { name: rempli(VM12.attendus.titreConsignation, { regle: libelle }) });
    await consignation.getByLabel(VM12.attendus.champType).selectOption(VM12.intervention.type);
    const recommandation = valeurUnique(VM12.intervention.gabaritRecommandation);
    await consignation.getByLabel(VM12.attendus.champRecommandation).fill(recommandation);
    await consignation.getByRole("button", { name: VM12.attendus.confirmerConsignation }).click();
    await expect(consignation).toBeHidden();
    // P4 — note évolutive générée du modèle, depuis l'intervention de l'usager
    await ouvrirJusquALaLigne(page, `${VM12.attendus.ecranInterventions}?patientId=${patientId}`, recommandation);
    await page.getByRole("link", { name: rempli(ATTENDUS.lienNotes, { contexte: contexteDuJour() }) }).click();
    await expect(page.getByRole("heading", { level: 1, name: VM13.attendus.titreNotes })).toBeVisible();
    await page.getByRole("button", { name: VM13.attendus.generer }).click();
    const generation = page.getByRole("dialog", { name: VM13.attendus.titreGeneration });
    await generation.getByLabel(VM13.attendus.champModele).selectOption({ label: VM13.attendus.libelleModele });
    await generation.getByRole("button", { name: VM13.attendus.confirmerGeneration }).click();
    await expect(page.getByRole("row").filter({ hasText: VM13.attendus.brouillon })).toBeVisible();
    await verifierConformite(page);
    // P5 — rapport préconfiguré des interventions
    await page.goto(VM15.attendus.ecranRapports);
    await page.getByLabel(VM15.attendus.champModele).selectOption({ label: VM15.attendus.libelleModele });

    // Act
    await page.getByRole("button", { name: VM15.attendus.executer }).click();

    // Assert
    await expect(page.getByRole("row").filter({ hasText: ATTENDUS.ligneRapport }).first()).toBeVisible();
    await verifierConformite(page);
  });
});
