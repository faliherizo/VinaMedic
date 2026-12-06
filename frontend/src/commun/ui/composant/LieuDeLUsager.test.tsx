import { describe, expect, it } from "vitest";
import { rendreAvecTraductions } from "../../../test/rendu";
import type { LieuUsager } from "../../domaine/modele/LieuUsager";
import { LieuDeLUsager } from "./LieuDeLUsager";

const CAS: readonly (readonly [string, LieuUsager | null, string])[] = [
  ["unité et installation", { installationCode: "HBC", uniteNom: "Soins intensifs" }, "Soins intensifs (HBC)"],
  ["installation seule, unité inconnue du répertoire", { installationCode: "HSI", uniteNom: null }, "Unité non précisée (HSI)"],
  ["aucun lieu : sans séjour en cours ou hors de la portée", null, "Lieu non disponible"],
];

describe("lieu de l'usager (VM-27)", () => {
  it.each(CAS)("écrit en toutes lettres : %s", (_cas, lieu, attendu) => {
    // Act
    const { container } = rendreAvecTraductions(<LieuDeLUsager lieu={lieu} />);

    // Assert
    expect(container).toHaveTextContent(attendu);
  });
});
