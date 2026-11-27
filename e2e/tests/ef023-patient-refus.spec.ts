import { expect, test, type APIRequestContext } from "../src/session";
import { ADRESSE_API, configurerType, creerPatient, jeton } from "../src/api";
import { joursAvant } from "../src/aides";
import { verifierConformite } from "../src/conformite";
import { EF023 } from "../src/donnees";
import { envoyerDemande, preparerCibles, une, type Preparations } from "../src/refus";

const { proprietaire, voisine } = EF023.organisations;

/** Identifiant (au sens de la fiche) du premier identifiant porté par le patient. */
async function identifiantDe(api: APIRequestContext, tenant: string, patient: string): Promise<string> {
  const fiche = await api.get(`${ADRESSE_API}/api/v1/patients/${patient}`, { headers: { Authorization: `Bearer ${jeton(tenant)}` } });
  return ((await fiche.json()) as { identifiants: { id: string }[] }).identifiants[0]?.id ?? "";
}

/** Identifiant du type de sensibilité élevée (NAS) du tenant de démonstration. */
async function typeSensible(api: APIRequestContext): Promise<string> {
  const reponse = await api.get(`${ADRESSE_API}/api/v1/referentiels/types-identifiant`,
    { headers: { Authorization: `Bearer ${jeton(proprietaire)}` } });
  return ((await reponse.json()) as { id: string; code: string }[]).find((type) => type.code === EF023.codeTypeSensible)?.id ?? "";
}

/** Cibles des refus : un patient de l'organisation propriétaire, son identifiant, sa valeur, le lendemain, le type sensible. */
function preparations(api: APIRequestContext): Preparations {
  const patient = une(() => creerPatient(api, proprietaire, EF023.patient));
  return {
    patient: async () => (await patient()).id,
    identifiant: async () => identifiantDe(api, proprietaire, (await patient()).id),
    valeur: async () => (await patient()).valeurs[0] ?? "",
    demain: () => Promise.resolve(joursAvant(-1)),
    typeSensible: () => typeSensible(api),
  };
}

/** Démasquage dans l'organisation voisine, dont le type d'identifiant exige un motif. */
function demasquer(api: APIRequestContext, cible: { readonly patient: string; readonly identifiant: string }, corps: object) {
  return api.post(`${ADRESSE_API}/api/v1/patients/${cible.patient}/identifiants/${cible.identifiant}/demasquage`,
    { headers: { Authorization: `Bearer ${jeton(voisine)}` }, data: corps });
}

/** Consultations du journal de preuve qui portent sur ce patient (organisation voisine). */
async function consultationsDu(api: APIRequestContext, patient: string): Promise<{ nature: string; motif: string }[]> {
  const reponse = await api.get(`${ADRESSE_API}/api/v1/audit/consultations?taille=100`, { headers: { Authorization: `Bearer ${jeton(voisine)}` } });
  return ((await reponse.json()) as { elements: { patient: string; nature: string; motif: string }[] }).elements
    .filter((consultation) => consultation.patient === patient);
}

/** Patient de l'organisation voisine dont l'identifiant exige un motif de démasquage (type créé au premier tir). */
async function patientAMotif(api: APIRequestContext): Promise<{ readonly patient: string; readonly identifiant: string }> {
  await configurerType(api, voisine, EF023.motifObligatoire.type);
  const patient = (await creerPatient(api, voisine, EF023.motifObligatoire.patient)).id;
  return { patient, identifiant: await identifiantDe(api, voisine, patient) };
}

/**
 * EF-023 à EF-027 — refus et cas limites de la fiche patient : validation par champ (400), droit refusé (403), patient d'une autre
 * organisation introuvable (404), unicité (409) ; motif de démasquage exigé par le type ; scénarios : e2e/scenarios/refus-par-exigence.md.
 */
test.describe("EF-023 à EF-027 — fiche patient : refus et limites", () => {
  for (const refus of EF023.refus) {
    test(`${refus.exigence} — ${refus.action} → ${String(refus.statut)}`, async ({ request }) => {
      // Arrange
      const cibles = await preparerCibles(refus, preparations(request));

      // Act
      const reponse = await envoyerDemande(request, EF023.organisations, { refus, cibles });

      // Assert
      expect(reponse.status()).toBe(refus.statut);
      expect(await reponse.json()).toMatchObject(refus.attendu);
    });
  }

  test("EF-026 — sans motif, le démasquage exigé par le type est refusé sur le champ et rien n'est consigné", async ({ request }) => {
    // Arrange
    const cible = await patientAMotif(request);

    // Act
    const reponse = await demasquer(request, cible, {});

    // Assert
    expect(reponse.status()).toBe(400);
    expect(await reponse.json()).toMatchObject({ erreurs: [{ champ: EF023.motifObligatoire.attendus.champ,
      code: EF023.motifObligatoire.attendus.code }] });
    expect(await consultationsDu(request, cible.patient)).toEqual([]);
  });

  test("EF-026 — avec son motif, la valeur est rendue et la consultation consignée au journal de preuve", async ({ request }) => {
    // Arrange
    const cible = await patientAMotif(request);

    // Act
    const reponse = await demasquer(request, cible, { motif: EF023.motifObligatoire.motif });

    // Assert
    expect(reponse.status()).toBe(200);
    expect(await consultationsDu(request, cible.patient)).toEqual([expect.objectContaining({
      nature: EF023.motifObligatoire.attendus.nature, motif: EF023.motifObligatoire.motif })]);
  });

  test("EF-017 — la fiche d'un patient d'une autre organisation, ouverte par son adresse, est introuvable", async ({ page, request }) => {
    // Arrange
    const { patient } = await patientAMotif(request);

    // Act
    await page.goto(`/patients/${patient}`);

    // Assert
    await expect(page.getByText(EF023.ecran.introuvable)).toBeVisible();
    await verifierConformite(page);
  });

  /* Écart D-01 corrigé le 26 novembre 2026 : le refus est annoncé et le champ « motif » porte son message (WCAG 3.3.1). */
  test("EF-026 — un motif trop court est refusé sur son champ dans la modale, sans valeur affichée", async ({ page, request }) => {
    // Arrange
    const patient = await creerPatient(request, proprietaire, EF023.patient);
    const libelle = EF023.patient.identifiants[0]?.libelle ?? "";
    await page.goto(`/patients/${patient.id}`);
    await page.getByRole("button", { name: `Afficher ${libelle}` }).click();
    const modale = page.getByRole("dialog");
    await modale.getByLabel("Motif de la consultation").fill(EF023.ecran.motifCourt);

    // Act
    await modale.getByRole("button", { name: "Afficher la valeur" }).click();

    // Assert
    await expect(modale.getByRole("alert")).toBeVisible();
    await expect(modale.getByLabel("Motif de la consultation")).toHaveAttribute("aria-invalid", "true");
    await expect(modale.getByLabel("Motif de la consultation")).toHaveAccessibleDescription(EF023.ecran.messageMotif);
    await expect(modale.locator("output")).toHaveCount(0);
    await verifierConformite(page);
  });
});
