import { describe, expect, it } from "vitest";
import { fenetreSaisie } from "./fenetre";

describe("fenetreSaisie", () => {
  it("rend la fenêtre d'une saisie complète, bornes comprises", () => {
    // Act
    const resultat = fenetreSaisie({ episodeLe: "2026-07-06", joursAvant: "1", joursPendant: " 365 " });

    // Assert
    expect(resultat).toEqual({ fenetre: { episodeLe: "2026-07-06", joursAvant: 1, joursPendant: 365 }, erreurs: [] });
  });

  it.each([
    ["date absente", { episodeLe: "", joursAvant: "30", joursPendant: "14" }, [{ champ: "episodeLe", code: "dateRequise" }]],
    ["date impossible", { episodeLe: "2026-02-30", joursAvant: "30", joursPendant: "14" }, [{ champ: "episodeLe", code: "dateInvalide" }]],
    ["durées hors bornes", { episodeLe: "2026-07-06", joursAvant: "0", joursPendant: "366" },
      [{ champ: "joursAvant", code: "joursHorsBornes" }, { champ: "joursPendant", code: "joursHorsBornes" }]],
    ["durées vides ou non entières", { episodeLe: "2026-07-06", joursAvant: "", joursPendant: "2.5" },
      [{ champ: "joursAvant", code: "joursHorsBornes" }, { champ: "joursPendant", code: "joursHorsBornes" }]],
  ])("refuse en nommant le paramètre : %s", (_cas, saisie, attendues) => {
    // Act
    const resultat = fenetreSaisie(saisie);

    // Assert
    expect(resultat).toEqual({ fenetre: null, erreurs: attendues });
  });
});
