import type { FiltresAlertes } from "../../domaine/modele/Decision";
import type { Periode } from "../../domaine/modele/Prophylaxie";

/** Clés de cache, toujours préfixées du tenant : aucune donnée d'un tenant n'est servie à un autre. */
export const clesDecision = {
  alertes: (locataire: string) => ["decision", locataire, "alertes"] as const,
  pageAlertes: (locataire: string, filtres: FiltresAlertes, page: number) => ["decision", locataire, "alertes", filtres, page] as const,
  optionsFiltresAlertes: (locataire: string) => ["decision", locataire, "options-filtres-alertes"] as const,
  priorites: (locataire: string) => ["decision", locataire, "priorites"] as const,
  strategies: (locataire: string) => ["decision", locataire, "strategies"] as const,
  regles: (locataire: string) => ["decision", locataire, "regles"] as const,
  /** Antibioprophylaxie (VM-11) : cas chirurgicaux et conformité, relus ensemble après une saisie ou une annulation. */
  prophylaxie: (locataire: string) => ["decision", locataire, "prophylaxie"] as const,
  chirurgiesUsager: (locataire: string, patient: string, page: number) =>
    ["decision", locataire, "prophylaxie", "usager", patient, page] as const,
  chirurgiesPeriode: (locataire: string, periode: Periode, page: number) =>
    ["decision", locataire, "prophylaxie", "periode", periode.du, periode.au, page] as const,
  conformite: (locataire: string, periode: Periode) => ["decision", locataire, "prophylaxie", "conformite", periode.du, periode.au] as const,
  typesChirurgie: (locataire: string) => ["decision", locataire, "types-chirurgie"] as const,
};
