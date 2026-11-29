import { creerPatient, valeurUnique } from "../src/api";
import { verifierConformite } from "../src/conformite";
import { consignerIntervention, emettreAlerte, maintenant, ouvrirJusquALaLigne } from "../src/depistage";
import { VM04, VM12 } from "../src/donnees";
import { expect, test } from "../src/session";

const { attendus: ATTENDUS, libelles: LIBELLES, intervention: INTERVENTION } = VM12;

/** Texte attendu dont le gabarit porte des marqueurs `{nom}`. */
function rempli(gabarit: string, valeurs: Readonly<Record<string, string>>): string {
  return Object.entries(valeurs).reduce((texte, [nom, valeur]) => texte.replace(`{${nom}}`, valeur), gabarit);
}

/** Contexte qui nomme une intervention consignée aujourd'hui : son type et le jour en toutes lettres (fr-CA). */
function contexteDuJour(): string {
  const jour = new Intl.DateTimeFormat("fr-CA", { dateStyle: "long", timeZone: "UTC" }).format(new Date(`${maintenant().iso}T00:00:00Z`));
  return rempli(ATTENDUS.contexte, { type: INTERVENTION.libelleType, date: jour });
}

/** VM-12 — interventions (EF-13) : consignation depuis une alerte, suivi daté, historique immuable. */
test.describe(LIBELLES.suite, () => {
  test(LIBELLES.consignation, async ({ page, request }) => {
    // Arrange
    const { libelle } = await emettreAlerte(request);
    const recommandation = valeurUnique(INTERVENTION.gabaritRecommandation);
    await ouvrirJusquALaLigne(page, ATTENDUS.ecranAlertes, libelle);
    await page.getByRole("link", { name: rempli(ATTENDUS.lienIntervenir, { regle: libelle }) }).click();
    const modale = page.getByRole("dialog", { name: rempli(ATTENDUS.titreConsignation, { regle: libelle }) });
    await expect(modale).toBeVisible();
    await expect(modale).toContainText(libelle);
    await verifierConformite(page);
    await modale.getByLabel(ATTENDUS.champType).selectOption(INTERVENTION.type);
    await modale.getByLabel(ATTENDUS.champRecommandation).fill(recommandation);

    // Act
    await modale.getByRole("button", { name: ATTENDUS.confirmerConsignation }).click();

    // Assert
    await expect(modale).toBeHidden();
    await expect(page.getByRole("row").filter({ hasText: recommandation })).toContainText(ATTENDUS.enAttente);
    await verifierConformite(page);
  });

  test(LIBELLES.alerteTraitee, async ({ page, request }) => {
    // Arrange
    const { libelle } = await emettreAlerte(request);
    await ouvrirJusquALaLigne(page, ATTENDUS.ecranAlertes, libelle);
    await page.getByRole("link", { name: rempli(ATTENDUS.lienIntervenir, { regle: libelle }) }).click();
    const modale = page.getByRole("dialog", { name: rempli(ATTENDUS.titreConsignation, { regle: libelle }) });
    await modale.getByLabel(ATTENDUS.champType).selectOption(INTERVENTION.type);
    await modale.getByLabel(ATTENDUS.champRecommandation).fill(valeurUnique(INTERVENTION.gabaritRecommandation));
    await modale.getByRole("button", { name: ATTENDUS.confirmerConsignation }).click();
    await expect(modale).toBeHidden();

    // Act
    await page.goto(ATTENDUS.ecranAlertes);

    // Assert
    await expect(page.getByRole("row").filter({ hasText: libelle })).toContainText(ATTENDUS.alerteTraitee);
    await verifierConformite(page);
  });

  test(LIBELLES.suivi, async ({ page, request }) => {
    // Arrange
    const patient = await creerPatient(request, VM04.tenant, VM04.patient);
    const recommandation = valeurUnique(INTERVENTION.gabaritRecommandation);
    await consignerIntervention(request, VM12.tenant, { patientId: patient.id, type: INTERVENTION.type, recommandation });
    const contexte = contexteDuJour();
    await ouvrirJusquALaLigne(page, `${ATTENDUS.ecranInterventions}?patientId=${patient.id}`, recommandation);
    await verifierConformite(page);
    await page.getByRole("button", { name: rempli(ATTENDUS.boutonSuivi, { contexte }) }).click();
    const suivi = page.getByRole("dialog", { name: rempli(ATTENDUS.titreSuivi, { contexte }) });
    await expect(suivi).toBeVisible();
    await verifierConformite(page);
    await suivi.getByLabel(ATTENDUS.champCommentaire).fill(valeurUnique(INTERVENTION.gabaritCommentaire));
    await suivi.getByLabel(ATTENDUS.champResultatSuivi).selectOption(INTERVENTION.resultat);

    // Act
    await suivi.getByRole("button", { name: ATTENDUS.confirmerSuivi }).click();

    // Assert
    await expect(suivi).toBeHidden();
    await expect(page.getByRole("row").filter({ hasText: recommandation })).toContainText(INTERVENTION.libelleResultat);
    await verifierConformite(page);
  });

  test(LIBELLES.historique, async ({ page, request }) => {
    // Arrange
    const patient = await creerPatient(request, VM04.tenant, VM04.patient);
    const recommandation = valeurUnique(INTERVENTION.gabaritRecommandation);
    await consignerIntervention(request, VM12.tenant, { patientId: patient.id, type: INTERVENTION.type, recommandation });
    const contexte = contexteDuJour();
    await ouvrirJusquALaLigne(page, `${ATTENDUS.ecranInterventions}?patientId=${patient.id}`, recommandation);

    // Act
    await page.getByRole("button", { name: rempli(ATTENDUS.boutonHistorique, { contexte }) }).click();

    // Assert
    const historique = page.getByRole("dialog", { name: rempli(ATTENDUS.titreHistorique, { contexte }) });
    await expect(historique.getByRole("listitem")).toHaveCount(1);
    await expect(historique.getByRole("heading", { name: new RegExp(`^${ATTENDUS.enteteConsignation}`) })).toBeVisible();
    await verifierConformite(page);
  });

  test(LIBELLES.correction, async ({ page, request }) => {
    // Arrange
    const patient = await creerPatient(request, VM04.tenant, VM04.patient);
    const recommandation = valeurUnique(INTERVENTION.gabaritRecommandation);
    await consignerIntervention(request, VM12.tenant, { patientId: patient.id, type: INTERVENTION.type, recommandation });
    const contexte = contexteDuJour();
    await ouvrirJusquALaLigne(page, `${ATTENDUS.ecranInterventions}?patientId=${patient.id}`, recommandation);

    // Act
    await page.getByRole("button", { name: rempli(ATTENDUS.boutonCorrection, { contexte }) }).click();

    // Assert
    await expect(page.getByRole("dialog", { name: rempli(ATTENDUS.titreCorrection, { contexte }) })).toBeVisible();
    await verifierConformite(page);
  });
});
