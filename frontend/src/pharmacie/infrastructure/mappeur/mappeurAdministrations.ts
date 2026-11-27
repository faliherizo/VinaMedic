import type { AdministrationPatient } from "../../domaine/modele/Administration";
import type { PageDe } from "../../domaine/modele/Antimicrobien";
import type { AdministrationPatientDto, PageAdministrationsDto } from "../dto/AdministrationDto";

/** Une fréquence absente (champ omis ou `null`) devient `null` ; les données de traçabilité de la source ne sont pas affichées. */
export function versAdministration(dto: AdministrationPatientDto): AdministrationPatient {
  return { id: dto.id, antimicrobienCode: dto.antimicrobienCode, abreviation: dto.abreviation, libelles: dto.libelles,
    quantite: dto.quantite, unite: dto.unite, voie: dto.voie, administreeLe: dto.administreeLe, jour: dto.jour,
    frequence: dto.frequence ?? null, etat: dto.etat };
}

export function versPageAdministrations(dto: PageAdministrationsDto): PageDe<AdministrationPatient> {
  return { elements: dto.elements.map(versAdministration), page: dto.page, totalPages: dto.totalPages };
}
