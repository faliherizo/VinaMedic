import { describe, expect, it } from "vitest";
import type { UsagerListeDto } from "../dto/ListesTravailDto";
import { annotationEnvoyee, versDemandeListe, versListe, versSuivi, versUsager } from "./mappeurListesTravail";

const COMPLET: UsagerListeDto = {
  patientId: "p-1", origine: "AJOUTE", entree: { version: 3, annotation: "À revoir", modifieeLe: "2026-11-28T09:00:00Z" },
  sejour: { id: "s-1", installationId: "i-1", uniteId: "u-1", dansLUniteDepuis: "2026-11-20T08:00:00", admisLe: "2026-11-18T10:00:00",
    sortiLe: "2026-11-27T10:00:00", dureeJours: 9, specialite: { code: "MED", libelles: { "fr-CA": "Médecine" } },
    medecin: { code: "M-1", nom: "Dre Lemieux" }, motif: { code: "PNEU" }, sexe: "F", age: 78 },
  alertes: { ouvertes: 2, nouvellesDuJour: 1, prioriteCode: "URGENTE", prioriteRang: 1 },
  suivi: { responsable: "Julie Roy", depuis: "2026-11-25T14:00:00Z" },
};

describe("mappeurListesTravail", () => {
  it("convertit un usager complet, libellés absents rendus vides", () => {
    // Act
    const usager = versUsager(COMPLET);

    // Assert
    expect(usager.entree).toEqual({ version: 3, annotation: "À revoir", modifieeLe: "2026-11-28T09:00:00Z" });
    expect(usager.sejour?.motif).toEqual({ code: "PNEU", libelles: {} });
    expect(usager.sejour?.specialite?.libelles).toEqual({ "fr-CA": "Médecine" });
    expect(usager.alertes).toEqual({ ouvertes: 2, nouvellesDuJour: 1, prioriteCode: "URGENTE", prioriteRang: 1 });
    expect(usager.suivi?.responsable).toBe("Julie Roy");
  });

  it("rend null chaque donnée absente d'un usager ou d'un séjour", () => {
    // Arrange
    const minimal: UsagerListeDto = { patientId: "p-2", origine: "PORTEE", entree: { version: 0, modifieeLe: "2026-11-28T09:00:00Z" },
      sejour: { id: "s-2", installationId: "i-1", admisLe: "2026-11-18T10:00:00", dureeJours: 1 }, alertes: { ouvertes: 0, nouvellesDuJour: 0 } };

    // Act
    const usager = versUsager(minimal);

    // Assert
    expect(usager.entree?.annotation).toBeNull();
    expect(usager.sejour).toEqual({ id: "s-2", installationId: "i-1", uniteId: null, dansLUniteDepuis: null, admisLe: "2026-11-18T10:00:00",
      sortiLe: null, dureeJours: 1, specialite: null, medecin: null, motif: null, sexe: null, age: null });
    expect(usager.alertes.prioriteRang).toBeNull();
    expect(usager.suivi).toBeNull();
  });

  it("convertit une liste sans référence et un suivi complet", () => {
    // Act
    const liste = versListe({ id: "l-1", nom: "Ma liste", nature: "PERSONNELLE", version: 0 });

    // Assert
    expect(liste).toEqual({ id: "l-1", nom: "Ma liste", nature: "PERSONNELLE", uniteId: null, specialiteCode: null, version: 0 });
    expect(versSuivi({ estSuivi: true, responsable: "Julie Roy", estMoi: true, depuis: "2026-11-25T14:00:00Z", version: 1 }))
      .toEqual({ estSuivi: true, responsable: "Julie Roy", estMoi: true, depuis: "2026-11-25T14:00:00Z", version: 1 });
  });

  it("n'envoie que la référence propre à la nature de la portée", () => {
    // Arrange
    const saisie = { nom: " Liste ", uniteId: "u-1", specialiteCode: " MED " };

    // Act
    const specialite = versDemandeListe({ ...saisie, nature: "SPECIALITE" });

    // Assert
    expect(specialite).toEqual({ nom: "Liste", nature: "SPECIALITE", specialiteCode: "MED" });
    expect(versDemandeListe({ ...saisie, nature: "PERSONNELLE" })).toEqual({ nom: "Liste", nature: "PERSONNELLE" });
    expect(annotationEnvoyee(" note ")).toBe("note");
  });
});
