import { expect, test, type APIRequestContext, type Locator, type Page } from "../src/session";
import { creerConnecteur, creerCorrespondance, creerPatient, envoyerHl7, valeurUnique } from "../src/api";
import { verifierConformite } from "../src/conformite";
import { messageHl7, VM04 } from "../src/donnees";

const { attendus: ATTENDUS, gabarits: GABARITS, libelles: LIBELLES } = VM04;

/** Instant courant en heure locale, au format HL7 AAAAMMJJHHMM : l'administration est la plus récente de l'usager (tri décroissant). */
function maintenant(): { readonly moment: string; readonly jour: string } {
  const instant = new Date();
  const deux = (valeur: number) => String(valeur).padStart(2, "0");
  const jour = `${String(instant.getFullYear())}${deux(instant.getMonth() + 1)}${deux(instant.getDate())}`;
  return { jour, moment: `${jour}${deux(instant.getHours())}${deux(instant.getMinutes())}` };
}

interface Preparation { readonly connecteur: string; readonly patient: string; readonly nom: string; readonly dossier: string }

/** Connecteur GESPHARX et usager (numéro de dossier = PID-3 MR) propres au tir, préparés par l'API (Arrange). */
async function preparer(request: APIRequestContext): Promise<Preparation> {
  const { connecteur } = VM04;
  const code = valeurUnique(connecteur.gabaritCode);
  await creerConnecteur(request, VM04.tenant, { code, nom: connecteur.nom, systemeSource: connecteur.systemeSource,
    installationId: connecteur.installationId, typeDossier: connecteur.typeDossier });
  const patient = await creerPatient(request, VM04.tenant, VM04.patient);
  return { connecteur: code, patient: patient.id, nom: patient.nom, dossier: patient.valeurs[0] ?? "" };
}

/** RAS^O17 fictif d'une administration de ce code médicament, identifiants (MSH-10, ordre, ordonnance) uniques au tir. */
function ras(preparation: Preparation, medicament: string, controle = valeurUnique(GABARITS.controle)): string {
  return messageHl7(VM04.message, { ...maintenant(), controle, medicament, dossier: preparation.dossier, nom: preparation.nom,
    prenom: VM04.patient.prenom, naissance: VM04.patient.dateNaissance.replaceAll("-", ""),
    ordonnance: valeurUnique(GABARITS.ordonnance), ordre: valeurUnique(GABARITS.ordre) });
}

/** Texte attendu dont le gabarit nomme le message ({controle}). */
function nommant(gabarit: string, controle: string): string {
  return gabarit.replace("{controle}", controle);
}

/**
 * VM-04 — administrations d'antibiotiques reçues de GespharX (EF-21, EF-22, EF-25) : RAS^O17 déposés par l'API comme le ferait le
 * moteur d'interface ; codes de la source traduits par les correspondances GESPHARX du contexte `demo` (ADR 0042).
 */
test.describe(LIBELLES.suite, () => {
  test(LIBELLES.traitee, async ({ page, request }) => {
    // Arrange
    const preparation = await preparer(request);

    // Act
    const reponse = await envoyerHl7(request, VM04.tenant, preparation.connecteur, ras(preparation, VM04.medicaments.connu));

    // Assert
    expect(await reponse.json()).toMatchObject({ statut: ATTENDUS.traite, doublon: false });
    await page.goto(`/patients/${preparation.patient}`);
    const section = page.getByRole("region", { name: ATTENDUS.section });
    const ligne = section.getByRole("row").filter({ hasText: ATTENDUS.molecule });
    await expect(ligne).toContainText(ATTENDUS.quantite);
    await expect(ligne).toContainText(ATTENDUS.etat);
    await verifierConformite(page);
  });

  test(LIBELLES.toujoursRefusee, async ({ page, request }) => {
    // Arrange
    const preparation = await preparer(request);
    const controle = valeurUnique(GABARITS.controle);
    const reponse = await envoyerHl7(request, VM04.tenant, preparation.connecteur, ras(preparation, VM04.medicaments.inconnu, controle));
    expect(await reponse.json()).toMatchObject({ statut: ATTENDUS.exception, motif: ATTENDUS.motifSansCorrespondance });
    const modale = await ouvrirLeRejeu(page, preparation, controle);

    // Act
    await modale.getByRole("button", { name: ATTENDUS.boutonConfirmer }).click();

    // Assert
    await expect(page.getByRole("status").filter({ hasText: nommant(ATTENDUS.toujoursEnException, controle) })).toBeVisible();
    await expect(modale).toBeHidden();
    await verifierConformite(page);
  });

  test(LIBELLES.rejeuReussi, async ({ page, request }) => {
    // Arrange
    const preparation = await preparer(request);
    const controle = valeurUnique(GABARITS.controle);
    const medicament = valeurUnique(VM04.medicaments.gabaritCorrigeable);
    await envoyerHl7(request, VM04.tenant, preparation.connecteur, ras(preparation, medicament, controle));
    await creerCorrespondance({ api: request, tenant: VM04.tenant, catalogue: VM04.correspondance.catalogueMedicaments },
      { systemeSource: VM04.connecteur.systemeSource, codeSource: medicament }, VM04.correspondance.valeurAntimicrobien);
    const modale = await ouvrirLeRejeu(page, preparation, controle);

    // Act
    await modale.getByRole("button", { name: ATTENDUS.boutonConfirmer }).click();

    // Assert
    await expect(page.getByRole("status").filter({ hasText: nommant(ATTENDUS.rejoueTraite, controle) })).toBeVisible();
    await expect(page.getByRole("row").filter({ hasText: controle })).toHaveCount(0);
    await verifierConformite(page);
    await page.goto(`/patients/${preparation.patient}`);
    await expect(page.getByRole("region", { name: ATTENDUS.section }).getByRole("row").filter({ hasText: ATTENDUS.molecule }))
      .toContainText(ATTENDUS.quantite);
  });
});

/** Écran des exceptions, ligne du message, modale de rejeu ouverte et conforme (Arrange des essais de rejeu). */
async function ouvrirLeRejeu(page: Page, preparation: Preparation, controle: string): Promise<Locator> {
  await page.goto(ATTENDUS.ecranExceptions);
  const ligne = page.getByRole("row").filter({ hasText: controle });
  await expect(ligne.getByRole("cell", { name: preparation.connecteur, exact: true })).toBeVisible();
  await verifierConformite(page);
  await ligne.getByRole("button", { name: nommant(ATTENDUS.boutonRejouer, controle) }).click();
  const modale = page.getByRole("dialog", { name: nommant(ATTENDUS.titreModale, controle) });
  await expect(modale).toBeVisible();
  await verifierConformite(page);
  return modale;
}
