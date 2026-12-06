/** Caractères de l'identifiant interne affichés pour désigner un usager dans une liste (maquettes 08, 09, 11 : « 5e080000 »). */
const LONGUEUR_COURTE = 8;

/**
 * Identifiant court de l'usager (VM-09, VM-27) : début de son identifiant interne, jamais un NAM ni un numéro de dossier (règle 11,
 * ADR 0006) ; la fiche de l'usager fait le reste.
 */
export function identifiantCourt(patientId: string): string {
  return patientId.slice(0, LONGUEUR_COURTE);
}
