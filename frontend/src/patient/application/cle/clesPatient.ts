import type { CriteresRecherche } from "../../domaine/modele/Patient";

/** Clés de cache, toujours préfixées du tenant. La valeur démasquée et la valeur d'un identifiant recherché ne sont jamais mises en cache. */
export const clesPatient = {
  recherche: (locataire: string, criteres: CriteresRecherche) => ["patient", locataire, "recherche", criteres] as const,
  typesRecherchables: (locataire: string) => ["patient", locataire, "types-recherchables"] as const,
  libellesTypes: (locataire: string) => ["patient", locataire, "libelles-types"] as const,
  fiche: (locataire: string, id: string) => ["patient", locataire, "fiche", id] as const,
  parametres: (locataire: string) => ["patient", locataire, "parametres"] as const,
};
