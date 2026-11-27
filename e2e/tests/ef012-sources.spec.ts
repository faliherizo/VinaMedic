import { expect, test } from "../src/session";
import { envoyerHl7, installationFixe, nomUnique, patientDuDossier, valeurUnique } from "../src/api";
import { verifierConformite } from "../src/conformite";
import { EF012, messageHl7 } from "../src/donnees";

/**
 * EF-012 — les systèmes d'admission du devis (Clinibase CI, Clinibase MDAA, SICHELD) alimentent la plateforme : un connecteur par
 * système et par installation (paramétré, aucun système figé), une admission ADT^A01 reçue devient un séjour de la fiche patient.
 * SIL-P (résultats) : ST-01 bis ; eClinibase / ERDV / Radimage : flux à confirmer (Q-04).
 */
test.describe("EF-012 — réception des systèmes sources", () => {
  for (const source of EF012.systemes) {
    test(`une admission reçue de ${source.description} apparaît comme séjour dans la fiche du patient`, async ({ page, request }) => {
      // Arrange
      const tenant = EF012.tenant;
      await installationFixe(request, tenant, { ...source.installation, unites: [EF012.unite], connecteur: { code: source.connecteur,
        nom: source.description, systemeSource: source.systeme, typeDossier: "DOSSIER", typeProvincial: "NAM" } });
      const dossier = valeurUnique(EF012.patient.gabaritDossier);
      const visite = valeurUnique(EF012.gabaritVisite);
      const reponse = await envoyerHl7(request, tenant, source.connecteur, messageHl7(EF012.admission, { systeme: source.systeme, dossier,
        nam: valeurUnique(EF012.patient.gabaritNam), nom: nomUnique(EF012.patient.nom), prenom: EF012.patient.prenom,
        naissance: EF012.patient.naissance, visite, controle: valeurUnique("SRC-######"), unite: EF012.unite.code, moment: EF012.moment }));
      expect(await reponse.json()).toMatchObject({ statut: EF012.attendus.traite });
      const patient = await patientDuDossier(request, tenant, dossier);

      // Act
      await page.goto(`/patients/${patient ?? ""}`);

      // Assert
      await expect(page.getByRole("article", { name: `${source.installation.code} — ${source.installation.nom} · visite ${visite}` }))
        .toBeVisible();
      await verifierConformite(page);
    });
  }
});
