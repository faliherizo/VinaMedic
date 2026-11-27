import type { Ecouteur } from "../modele/Integration";

/** Clé du libellé de chiffrement d'un écouteur (ST-15) : TLS mutuel, TLS, ou en clair (réseau privé restreint par adresses). */
export function cleChiffrement(ecouteur: Pick<Ecouteur, "estChiffre" | "estMutuel">): string {
  if (!ecouteur.estChiffre) return "integration.ecouteurs.chiffrement.clair";
  return ecouteur.estMutuel ? "integration.ecouteurs.chiffrement.mutuel" : "integration.ecouteurs.chiffrement.tls";
}
