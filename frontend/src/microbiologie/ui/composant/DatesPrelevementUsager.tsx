import type { ReactNode } from "react";
import { useParams } from "react-router";
import { useAntibiogrammes } from "../../application/cas-utilisation/useAntibiogrammes";
import { datesDePrelevement } from "../../domaine/regle/prelevements";

interface Proprietes {
  /** Rendu de la section qui propose ces dates (composée par la fiche : un module n'en importe jamais un autre). */
  readonly children: (dates: readonly string[]) => ReactNode;
}

/**
 * Dates de prélèvement des antibiogrammes de l'usager (première page, les plus récents), en types neutres ; aucune tant que la
 * lecture n'a pas abouti — la section qui les reçoit reste utilisable sans elles.
 */
export function DatesPrelevementUsager({ children }: Proprietes) {
  const antibiogrammes = useAntibiogrammes(String(useParams()["id"]), 1);
  return children(datesDePrelevement(antibiogrammes.data?.elements ?? []));
}
