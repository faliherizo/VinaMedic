import type { PageDe } from "../../domaine/modele/Antimicrobien";
import type { Reprise, RepriseSaisie } from "../../domaine/modele/Reprise";
import { lireQuantite } from "../../domaine/regle/quantite";
import type { PageReprisesDto, RepriseDto } from "../dto/RepriseDto";

/** Chemin de la reprise demandée, relatif à l'antimicrobien. */
export function suffixeReprise(saisie: RepriseSaisie): string {
  switch (saisie.proposee.nature) {
    case "ANNULATION_DDD":
      return "ddd/annulation";
    case "CORRECTION_DDD":
      return "ddd/correction";
    case "ANNULATION_RETRAIT":
      return "surveillance/retrait/annulation";
  }
}

/** Corps de la reprise : la DDD visée (voie, date d'effet) et, pour une correction, la quantité et l'unité saisies. */
export function versDemandeReprise(saisie: RepriseSaisie): Record<string, unknown> {
  const { proposee, motif } = saisie;
  if (proposee.nature === "ANNULATION_RETRAIT") return { motif };
  const cible = { voie: proposee.ddd.voie, effetDu: proposee.ddd.effetDu, motif };
  if (proposee.nature === "ANNULATION_DDD") return cible;
  const quantite = lireQuantite(saisie.quantite);
  return { ...cible, unite: saisie.unite, ...(quantite === null ? {} : { quantite }) };
}

export function versReprise(dto: RepriseDto): Reprise {
  return { nature: dto.nature, voie: dto.voie ?? null, date: dto.date, avant: dto.avant ?? null, apres: dto.apres ?? null,
    finAvant: dto.finAvant ?? null, motif: dto.motif, auteur: dto.auteur ?? null, le: dto.le };
}

export function versPageReprises(dto: PageReprisesDto): PageDe<Reprise> {
  return { elements: dto.elements.map(versReprise), page: dto.page, totalPages: dto.totalPages };
}
