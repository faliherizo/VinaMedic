import { expect, test, type APIRequestContext, type Locator, type Page } from "../src/session";
import {
  creerConnecteur, creerUnite, envoyerHl7, installationFixe, nomUnique, patientDuDossier, uniteDeConsommation, valeurUnique,
} from "../src/api";
import { verifierConformite } from "../src/conformite";
import { messageHl7, VM07 } from "../src/donnees";

const { attendus: ATTENDUS, libelles: LIBELLES, periode: PERIODE } = VM07;

interface Preparation {
  readonly patient: string;
  /** Identifiant de l'unité propre au tir (filtre `unite` de l'URL) et son libellé de filtre. */
  readonly unite: string;
  readonly libelleUnite: string;
}

interface Usager { readonly dossier: string; readonly nom: string }

/** Admission ADT de l'usager dans l'unité propre au tir, le 1er juillet 2026 à 8 h (séjour en cours : 10 jours-présence). */
async function admettre(request: APIRequestContext, usager: Usager, unite: string): Promise<void> {
  const reponse = await envoyerHl7(request, VM07.tenant, VM07.connecteurAdt.code, messageHl7(VM07.admission, { ...usager, unite,
    prenom: VM07.patient.prenom, naissance: VM07.patient.naissance, visite: valeurUnique(VM07.gabarits.visite),
    controle: valeurUnique(VM07.gabarits.controle) }));
  const { statut } = (await reponse.json()) as { statut: string };
  if (statut !== ATTENDUS.traite) throw new Error(`Admission non traitée : ${statut}`);
}

/** Administrations RAS^O17 du jeu, au jour près, chacune avec ses identifiants propres (MSH-10, ordre, ordonnance). */
async function administrer(request: APIRequestContext, usager: Usager, connecteur: string): Promise<void> {
  for (const administration of VM07.administrations) {
    const reponse = await envoyerHl7(request, VM07.tenant, connecteur, messageHl7(VM07.administration, { ...usager,
      prenom: VM07.patient.prenom, naissance: VM07.patient.naissance, moment: administration.moment, jour: administration.moment.slice(0, 8),
      medicament: administration.medicament, quantite: administration.quantite, unite: administration.unite, voie: administration.voie,
      controle: valeurUnique(VM07.gabarits.controle), ordonnance: valeurUnique(VM07.gabarits.ordonnance), ordre: valeurUnique(VM07.gabarits.ordre) }));
    const { statut } = (await reponse.json()) as { statut: string };
    if (statut !== ATTENDUS.traite) throw new Error(`Administration « ${administration.cas} » non traitée : ${statut}`);
  }
}

/**
 * Arrange commun : installation et connecteur ADT fixes, unité et connecteur GespharX propres au tir (aucun tir ni aucune largeur
 * n'en gêne un autre : la population filtrée par l'unité ne contient que cet usager).
 */
async function preparer(request: APIRequestContext): Promise<Preparation> {
  const installation = await installationFixe(request, VM07.tenant, { ...VM07.installation, unites: [], connecteur: VM07.connecteurAdt });
  const codeUnite = valeurUnique(VM07.unite.gabaritCode);
  const nomUnite = `${VM07.unite.nom} ${codeUnite}`;
  await creerUnite(request, VM07.tenant, installation, { code: codeUnite, nom: nomUnite });
  const connecteur = valeurUnique(VM07.connecteurPharmacie.gabaritCode);
  await creerConnecteur(request, VM07.tenant, { code: connecteur, nom: VM07.connecteurPharmacie.nom,
    systemeSource: VM07.connecteurPharmacie.systemeSource, installationId: installation, typeDossier: VM07.connecteurPharmacie.typeDossier });
  const usager = { dossier: valeurUnique(VM07.patient.gabaritDossier), nom: nomUnique(VM07.patient.nom) };
  await admettre(request, usager, codeUnite);
  await administrer(request, usager, connecteur);
  return { patient: await patientDuDossier(request, VM07.tenant, usager.dossier) ?? "",
    unite: await uniteDeConsommation(request, VM07.tenant, { installation: VM07.installation.code, unite: codeUnite }),
    libelleUnite: `${VM07.installation.code} — ${nomUnite}` };
}

/** Rangée d'un tableau désignée par son en-tête de ligne. */
function rangee(page: Page, tableau: Locator, entete: string): Locator {
  return tableau.getByRole("row").filter({ has: page.getByRole("rowheader", { name: entete, exact: true }) });
}

async function verifierLignes(page: Page, tableau: Locator, lignes: readonly { readonly entete: string; readonly cellules: readonly string[] }[]) {
  for (const ligne of lignes) {
    await expect(rangee(page, tableau, ligne.entete).getByRole("cell")).toHaveText([...ligne.cellules]);
  }
}

/** VM-07 — consommation des antimicrobiens (EF-08, EF-26, base d'EF-04) : écran `/consommation` et section de la fiche usager. */
test.describe(LIBELLES.suite, () => {
  test(LIBELLES.indicateurs, async ({ page, request }) => {
    // Arrange
    const preparation = await preparer(request);

    // Act
    await page.goto(`/consommation?du=${PERIODE.du}&au=${PERIODE.au}&unite=${preparation.unite}&regrouperPar=MOLECULE`);

    // Assert
    const tableau = page.getByRole("table", { name: ATTENDUS.tableau });
    await expect(tableau).toBeVisible();
    await verifierLignes(page, tableau, ATTENDUS.lignes);
    // Le tenant de démonstration est partagé : sous un filtre de lieu, des doses hors séjour d'autres tirs peuvent s'ajouter
    // (motif « hors séjour, non attribuable », compté au niveau du tenant) ; seuls les motifs propres à ce tir sont exigés.
    const motifs = page.getByRole("region", { name: ATTENDUS.nonCalculables.titre }).getByRole("listitem");
    for (const motif of ATTENDUS.nonCalculables.motifs) {
      await expect(motifs.filter({ hasText: motif })).toHaveCount(1);
    }
    await expect(page.getByLabel(preparation.libelleUnite)).toBeChecked();
    await verifierConformite(page);
  });

  test(LIBELLES.filtres, async ({ page, request }) => {
    // Arrange
    const preparation = await preparer(request);
    await page.goto(`/consommation?du=${PERIODE.du}&au=${PERIODE.au}`);
    await page.getByText(ATTENDUS.affiner).click();
    await page.getByLabel(preparation.libelleUnite).check();
    await page.getByRole("group", { name: ATTENDUS.ventilerPar }).getByLabel(ATTENDUS.ventilationMolecule, { exact: true }).check();
    await verifierConformite(page);

    // Act
    await page.getByRole("button", { name: ATTENDUS.afficher }).click();

    // Assert
    await expect(page).toHaveURL(new RegExp(`[?&]unite=${preparation.unite}&regrouperPar=MOLECULE&page=1$`));
    await verifierLignes(page, page.getByRole("table", { name: ATTENDUS.tableau }), ATTENDUS.lignes);
    await verifierConformite(page);
  });

  test(LIBELLES.usager, async ({ page, request }) => {
    // Arrange
    const preparation = await preparer(request);
    await page.goto(`/patients/${preparation.patient}`);
    const section = page.getByRole("region", { name: ATTENDUS.section, exact: true });
    await section.getByLabel(ATTENDUS.episodeLe).fill(VM07.usager.episodeLe);

    // Act
    await section.getByRole("button", { name: ATTENDUS.afficherUsager }).click();

    // Assert
    const avant = section.getByRole("table", { name: ATTENDUS.avant.legende });
    await expect(avant).toBeVisible();
    await verifierLignes(page, avant, ATTENDUS.avant.lignes);
    await verifierLignes(page, section.getByRole("table", { name: ATTENDUS.pendant.legende }), ATTENDUS.pendant.lignes);
    await verifierConformite(page);
  });
});
