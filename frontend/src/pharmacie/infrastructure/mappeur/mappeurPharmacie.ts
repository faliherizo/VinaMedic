import type {
  Antimicrobien, DddSaisie, DescriptionSaisie, NouvelAntimicrobien, PageDe,
} from "../../domaine/modele/Antimicrobien";
import { lireQuantite } from "../../domaine/regle/quantite";
import type { AntimicrobienDto, PageAntimicrobiensDto } from "../dto/AntimicrobienDto";

export function versAntimicrobien(dto: AntimicrobienDto): Antimicrobien {
  return { ...dto, surveillances: dto.surveillances.map((periode) => ({ debut: periode.debut, fin: periode.fin ?? null })) };
}

export function versPage(dto: PageAntimicrobiensDto): PageDe<Antimicrobien> {
  return { elements: dto.elements.map(versAntimicrobien), page: dto.page, totalPages: dto.totalPages };
}

/** Un libellé anglais vide n'est pas envoyé : seul le français est obligatoire. */
export function versDemandeDescription(description: DescriptionSaisie): Record<string, unknown> {
  const libelles = description.libelleAnglais.trim() === "" ? { "fr-CA": description.libelleFrancais }
    : { "fr-CA": description.libelleFrancais, "en-CA": description.libelleAnglais };
  return { libelles, abreviation: description.abreviation, codeAtc: description.codeAtc };
}

export function versDemandeAntimicrobien(nouvel: NouvelAntimicrobien): Record<string, unknown> {
  return { code: nouvel.code, ...versDemandeDescription(nouvel) };
}

/** Quantité et date vides ne sont pas envoyées : le serveur nomme alors le champ manquant. */
export function versDemandeDdd(ddd: DddSaisie): Record<string, unknown> {
  const quantite = lireQuantite(ddd.quantite);
  return {
    voie: ddd.voie, unite: ddd.unite,
    ...(quantite === null ? {} : { quantite }),
    ...(ddd.effetDu === "" ? {} : { effetDu: ddd.effetDu }),
  };
}

/** Une date vide n'est pas envoyée : le serveur répond « valeur requise » sur `effetDu`. */
export function versDemandeDate(date: string): Record<string, string> {
  return date === "" ? {} : { effetDu: date };
}
