import type { Consommation, MoleculeConsommation } from "../modele/Consommation";
import { libelleMolecule } from "./formatage";

/**
 * Aucune consommation à présenter : aucune administration comptée, aucune non calculable, aucune ligne. Une ligne de lieu sans
 * consommation (comparaison des unités) n'est pas « vide » : elle porte ses jours-présence.
 */
export function estSansConsommation(consommation: Consommation): boolean {
  return consommation.total.administrations === 0 && consommation.nonCalculables.length === 0 && consommation.lignes.total === 0;
}

/** Libellés des molécules en cause, d'après les molécules proposées aux filtres ; le code de celles qui n'y figurent plus. */
export function libellesMolecules(codes: readonly string[], connues: readonly MoleculeConsommation[], langue: string): string {
  return codes.map((code) => {
    const molecule = connues.find((candidate) => candidate.code === code);
    return molecule === undefined ? code : libelleMolecule(molecule, langue);
  }).join(", ");
}
