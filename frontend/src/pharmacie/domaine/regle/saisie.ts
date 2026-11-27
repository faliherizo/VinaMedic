/** Codes saisis (code local, code ATC, voie) : espaces de bord retirés et majuscules, comme le serveur les attend. */
export function enMajuscules(saisie: string): string {
  return saisie.trim().toUpperCase();
}
