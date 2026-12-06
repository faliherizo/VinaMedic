import { envoyerHl7, installationFixe, nomUnique, patientDuDossier, valeurUnique } from "../src/api";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { consignerIntervention, emettreAlerte, ouvrirJusquALaLigne } from "../src/depistage";
import { messageHl7, ST04, VM12, VM27 } from "../src/donnees";
import { expect, test, type APIRequestContext } from "../src/session";

const { attendus: ATTENDUS, libelles: LIBELLES } = VM27;

/** Identifiant court de l'usager : ce qu'affichent les listes, jamais un identifiant nominatif (règle 11). */
function court(patientId: string): string {
  return patientId.slice(0, VM27.longueurIdentifiantCourt);
}

/** Texte attendu dont le gabarit désigne l'usager par son identifiant court (`{usager}`). */
function nommantUsager(gabarit: string, patientId: string): string {
  return gabarit.replace("{usager}", court(patientId));
}

/** Adresse de la fiche de l'usager, par son identifiant interne. */
function ficheDe(patientId: string): string {
  return ATTENDUS.ecranFiche.replace("{patientId}", patientId);
}

/**
 * Usager fictif admis par l'ADT (A01) dans l'unité du jeu d'une installation fixe, séjour en cours (aucune sortie) ; rend son
 * identifiant interne.
 */
async function usagerAdmis(request: APIRequestContext): Promise<string> {
  await installationFixe(request, VM27.tenant, { ...VM27.installation, unites: [VM27.unite],
    connecteur: { code: VM27.connecteur.code, nom: ST04.connecteur.nom, systemeSource: ST04.connecteur.systemeSource,
      typeDossier: ST04.connecteur.typeDossier, typeProvincial: ST04.connecteur.typeProvincial } });
  const dossier = valeurUnique(VM27.patient.gabaritDossier);
  await envoyerHl7(request, VM27.tenant, VM27.connecteur.code, messageHl7(VM27.admissionAdt, { controle: valeurUnique("VM27-######"),
    admission: VM27.admission, dossier, nom: nomUnique(VM27.patient.nom), prenom: VM27.patient.prenom, naissance: VM27.patient.naissance,
    medecin: VM27.medecin, visite: valeurUnique(VM27.visite.gabaritNumero) }));
  return await patientDuDossier(request, VM27.tenant, dossier) ?? "";
}

/**
 * VM-27 — usager et lieu dans les alertes et les interventions, alertes ouvertes sur la fiche (EF-11, EF-13, EF-17). L'usager d'une
 * alerte émise n'a aucun séjour en cours (administration reçue seule) : son lieu est « non disponible » ; l'usager admis par l'ADT
 * séjourne dans l'unité du jeu : son lieu est nommé.
 */
test.describe(LIBELLES.suite, () => {
  test(LIBELLES.alertes, async ({ page, request }) => {
    // Arrange
    const { libelle, patientId } = await emettreAlerte(request);

    // Act
    await ouvrirJusquALaLigne(page, ATTENDUS.ecranAlertes, libelle);

    // Assert
    await expect(page.getByRole("columnheader", { name: ATTENDUS.colonneAlertes })).toBeVisible();
    const ligne = page.getByRole("row").filter({ hasText: libelle });
    await expect(ligne).toContainText(court(patientId));
    await expect(ligne).toContainText(ATTENDUS.lieuInconnu);
    await expect(ligne).not.toContainText(patientId);
    await verifierConformite(page);
    await verifierSansSuperposition(page);
  });

  test(LIBELLES.fiche, async ({ page, request }) => {
    // Arrange
    const { libelle, patientId } = await emettreAlerte(request);

    // Act
    await ouvrirJusquALaLigne(page, ficheDe(patientId), libelle);

    // Assert
    const section = page.getByRole("region", { name: ATTENDUS.sectionFiche });
    await expect(section.getByRole("status")).toHaveText(ATTENDUS.nombreUneAlerte);
    await expect(section.getByRole("row").filter({ hasText: libelle })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page);
  });

  test(LIBELLES.listeFiltree, async ({ page, request }) => {
    // Arrange
    const { libelle, patientId } = await emettreAlerte(request);
    await ouvrirJusquALaLigne(page, ficheDe(patientId), libelle);

    // Act
    await page.getByRole("region", { name: ATTENDUS.sectionFiche }).getByRole("link", { name: ATTENDUS.lienToutes }).click();

    // Assert
    await expect(page).toHaveURL(new RegExp(`${ATTENDUS.ecranAlertes}\\?patientId=${patientId}`));
    await expect(page.getByText(nommantUsager(ATTENDUS.bandeauUsager, patientId))).toBeVisible();
    await expect(page.getByRole("row").filter({ hasText: libelle })).toBeVisible();
    await expect(page.getByRole("button", { name: ATTENDUS.tousUsagers })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page);
  });

  test(LIBELLES.interventions, async ({ page, request }) => {
    // Arrange
    const patientId = await usagerAdmis(request);
    const recommandation = valeurUnique(VM12.intervention.gabaritRecommandation);
    await consignerIntervention(request, VM12.tenant, { patientId, type: VM12.intervention.type, recommandation });

    // Act
    await ouvrirJusquALaLigne(page, ATTENDUS.ecranInterventions, recommandation);

    // Assert
    await expect(page.getByRole("columnheader", { name: ATTENDUS.colonneInterventions })).toBeVisible();
    const ligne = page.getByRole("row").filter({ hasText: recommandation });
    await expect(ligne).toContainText(ATTENDUS.lieuConnu);
    await expect(ligne.getByRole("link", { name: nommantUsager(ATTENDUS.lienFiche, patientId) })).toHaveAttribute("href", ficheDe(patientId));
    await verifierConformite(page);
    await verifierSansSuperposition(page);
  });
});
