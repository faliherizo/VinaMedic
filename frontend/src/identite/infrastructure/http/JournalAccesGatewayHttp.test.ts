import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { JournalAccesGatewayHttp } from "./JournalAccesGatewayHttp";

const CHAINEE = { rang: 2, horodatage: "2026-12-05T13:00:00Z", nature: "CONNEXION_REFUSEE", sujet: "", methode: "locale", origine: "10.0.0.8",
  detail: "", precedente: "aa", empreinte: "bb" };
const HORS_CHAINE = { rang: null, horodatage: "2026-11-01T13:00:00Z", nature: "DECONNEXION", sujet: "jtremblay", methode: "", origine: "",
  detail: "", precedente: null, empreinte: null };

function gateway() {
  return new JournalAccesGatewayHttp(new ClientHttpFactice({
    "/api/v1/acces/journal-acces?nature=CONNEXION_REFUSEE&page=2": () => ({ elements: [CHAINEE, HORS_CHAINE], page: 2, totalPages: 2,
      total: 22 }),
    "/api/v1/acces/journal-acces/verification": () => ({ estIntegre: false, maillons: 7, premierRangAltere: 4 }),
  }));
}

describe("JournalAccesGatewayHttp", () => {
  it("lit une page filtrée et distingue les entrées hors chaîne", async () => {
    // Act
    const page = await gateway().lister({ natures: ["CONNEXION_REFUSEE"], sujet: "", debut: "", fin: "" }, 2);

    // Assert
    expect(page.elements[0]?.chainage).toEqual({ rang: 2, precedente: "aa", empreinte: "bb" });
    expect(page.elements[1]?.chainage).toBeNull();
    expect(page.total).toBe(22);
  });

  it("rend la vérification de la chaîne", async () => {
    // Act
    const verification = await gateway().verifier();

    // Assert
    expect(verification).toEqual({ estIntegre: false, maillons: 7, premierRangAltere: 4 });
  });

  it("lit sans défaut une réponse incomplète : empreintes absentes, aucun rang altéré nommé", async () => {
    // Arrange
    const incomplet = new JournalAccesGatewayHttp(new ClientHttpFactice({
      "/api/v1/acces/journal-acces?page=1": () => ({ elements: [{ ...CHAINEE, precedente: null, empreinte: null }, { ...HORS_CHAINE,
        rang: undefined }], page: 1, totalPages: 1, total: 2 }),
      "/api/v1/acces/journal-acces/verification": () => ({ estIntegre: true, maillons: 2 }),
    }));

    // Act
    const [page, verification] = await Promise.all([incomplet.lister({ natures: [], sujet: "", debut: "", fin: "" }, 1),
      incomplet.verifier()]);

    // Assert
    expect(page.elements.map((element) => element.chainage)).toEqual([{ rang: 2, precedente: "", empreinte: "" }, null]);
    expect(verification).toEqual({ estIntegre: true, maillons: 2, premierRangAltere: null });
  });
});
