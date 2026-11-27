import { describe, expect, it } from "vitest";
import { EMETTEUR_SESSION_LOCALE, estSessionLocale } from "./sessionLocale";

const jeton = (contenu: object) => `e.${btoa(JSON.stringify(contenu)).replace(/=+$/, "")}.s`;

describe("estSessionLocale", () => {
  it.each([
    ["émise par la plateforme", jeton({ iss: EMETTEUR_SESSION_LOCALE, sub: "x" }), true],
    ["émise par un fournisseur d'identité", jeton({ iss: "https://login.exemple.test/a/v2.0" }), false],
    ["sans émetteur (démonstration)", jeton({ sub: "x" }), false],
    ["émetteur voisin", jeton({ iss: `${EMETTEUR_SESSION_LOCALE}:autre` }), false],
    ["charge illisible", "e.%%%.s", false],
    ["session fermée (jeton vide)", "", false],
  ] as const)("%s → %s", (_cas, valeur, attendue) => {
    // Act
    const estLocale = estSessionLocale(valeur);

    // Assert
    expect(estLocale).toBe(attendue);
  });
});
