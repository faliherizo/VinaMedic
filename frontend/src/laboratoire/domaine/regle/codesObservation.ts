/** Codes d'observation saisis séparés par des virgules, des espaces ou des retours à la ligne ; vides ignorés. */
export function lireCodesObservation(saisie: string): readonly string[] {
  return saisie.split(/[\s,;]+/).filter((code) => code !== "");
}

/** Forme de saisie des codes enregistrés, un par ligne. */
export function ecrireCodesObservation(codes: readonly string[]): string {
  return codes.join("\n");
}
