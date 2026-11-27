import { expect, test } from "../src/session";
import { ADRESSE_API, jeton } from "../src/api";
import { EF027 } from "../src/donnees";

/**
 * EF-027 — principe de nécessité : le type de sensibilité élevée (NAS) est inactif par défaut et son activation sans justification
 * est refusée sur le champ « justification ». Le refus ne modifie rien : le NAS reste inactif pour les autres scénarios (ST-13).
 */
test.describe("EF-027 — type d'identifiant de sensibilité élevée", () => {
  test("le NAS est inactif et ne s'active pas sans justification", async ({ request }) => {
    // Arrange
    const autorisation = { Authorization: `Bearer ${jeton(EF027.tenant)}` };
    const types = await (await request.get(`${ADRESSE_API}/api/v1/referentiels/types-identifiant`, { headers: autorisation }))
      .json() as { id: string; code: string; sensibilite: string; estActif: boolean }[];
    const sensible = types.find((type) => type.code === EF027.typeSensible.code);

    // Act
    const reponse = await request.post(`${ADRESSE_API}/api/v1/referentiels/types-identifiant/${sensible?.id ?? ""}/activation`,
      { headers: autorisation, data: {} });

    // Assert
    expect(sensible).toMatchObject({ sensibilite: EF027.typeSensible.sensibilite, estActif: false });
    expect(reponse.status()).toBe(EF027.attendus.statut);
    expect(await reponse.json()).toMatchObject({ erreurs: [{ champ: EF027.attendus.champ, code: EF027.attendus.code }] });
  });
});
