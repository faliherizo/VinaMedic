import { revendicationsJeton } from "./renouvellement";

/** Émetteur (`iss`) des jetons de session locale signés par la plateforme (VM-02, ADR 0039). */
export const EMETTEUR_SESSION_LOCALE = "urn:vinamedic:session-locale";

/**
 * Session ouverte par compte local ? Sa déconnexion et son renouvellement passent par l'API de la plateforme, et non par le
 * fournisseur d'identité de l'organisation.
 */
export function estSessionLocale(jeton: string): boolean {
  return revendicationsJeton(jeton)["iss"] === EMETTEUR_SESSION_LOCALE;
}
