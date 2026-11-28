import type { EnrolementSecondFacteur, EtatSecondFacteur, VerificationSecondFacteur } from "../../domaine/modele/SecondFacteur";

/**
 * Second facteur TOTP (VM-06, CA-7 à CA-12) : la vérification du défi est publique (aucune session n'est encore ouverte) ; l'état et
 * l'enrôlement exigent une session ouverte de la plateforme, jamais le seul mot de passe.
 */
export interface SecondFacteurGateway {
  /** Présente le code avec le défi ; rend le jeton de la session ouverte. */
  verifier(verification: VerificationSecondFacteur): Promise<string>;
  etat(): Promise<EtatSecondFacteur>;
  /** Nouveau secret en attente de confirmation ; remplace une attente antérieure, refusé (409) si le second facteur est actif. */
  demarrerEnrolement(): Promise<EnrolementSecondFacteur>;
  /** Confirme par un premier code ; rend les codes de secours, montrés une seule fois. */
  confirmerEnrolement(code: string): Promise<readonly string[]>;
}
