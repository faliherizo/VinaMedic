import { expect, test, type APIRequestContext } from "../src/session";
import { creerPatient } from "../src/api";
import { EF004 } from "../src/donnees";
import { envoyerDemande, preparerCibles, une, type Preparations } from "../src/refus";

/** Cible des refus : un patient de l'organisation propriétaire, préparé une fois par tir. */
function preparations(api: APIRequestContext): Preparations {
  const patient = une(() => creerPatient(api, EF004.organisations.proprietaire, EF004.patient));
  return { patient: async () => (await patient()).id };
}

/**
 * EF-004 — séjours du patient et vues du parcours : demande incomplète (400), patient d'une autre organisation (404) ;
 * scénarios : e2e/scenarios/refus-par-exigence.md.
 */
test.describe("EF-004 — parcours du patient : refus et isolement", () => {
  for (const refus of EF004.refus) {
    test(`${refus.exigence} — ${refus.action} → ${String(refus.statut)}`, async ({ request }) => {
      // Arrange
      const cibles = await preparerCibles(refus, preparations(request));

      // Act
      const reponse = await envoyerDemande(request, EF004.organisations, { refus, cibles });

      // Assert
      expect(reponse.status()).toBe(refus.statut);
      expect(await reponse.json()).toMatchObject(refus.attendu);
    });
  }
});
