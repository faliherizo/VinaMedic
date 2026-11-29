import type { Chirurgie, ConformiteProphylaxie, Periode, SaisieChirurgie } from "../../domaine/modele/Prophylaxie";
import type { ChirurgieDto, ConformiteProphylaxieDto, SaisieChirurgieDemandeDto } from "../dto/ProphylaxieDto";

export function versChirurgie(dto: ChirurgieDto): Chirurgie {
  return { id: dto.id, patientId: dto.patientId, type: dto.typeChirurgie, incisionLe: dto.incisionLe, finLe: dto.finLe,
    saisiePar: dto.saisiePar ?? null, estAnnulee: dto.estAnnulee, motifAnnulation: dto.motifAnnulation ?? null, version: dto.version };
}

export function versConformite(dto: ConformiteProphylaxieDto): ConformiteProphylaxie {
  return { du: dto.du, au: dto.au, chirurgies: dto.chirurgies, regles: dto.regles.map((regle) => ({ regle: regle.regle,
    strategie: regle.strategie, jugees: regle.jugees, conformes: regle.conformes, nonConformes: regle.nonConformes,
    sansObjet: regle.sansObjet, tauxConformite: regle.tauxConformite ?? null })) };
}

function ouNul(valeur: string): string | null {
  return valeur.trim() === "" ? null : valeur.trim();
}

export function versDemandeSaisie(saisie: SaisieChirurgie): SaisieChirurgieDemandeDto {
  return { patientId: saisie.patientId, typeChirurgie: ouNul(saisie.typeChirurgie), incisionLe: ouNul(saisie.incisionLe),
    finLe: ouNul(saisie.finLe) };
}

/** Paramètres de requête : filtre (usager ou période), puis la page et sa taille. */
export function versRequeteChirurgies(filtre: { readonly patientId: string } | Periode, page: number, taille: number): string {
  const parametres = new URLSearchParams("patientId" in filtre ? { patientId: filtre.patientId } : { du: filtre.du, au: filtre.au });
  parametres.set("page", String(page));
  parametres.set("taille", String(taille));
  return parametres.toString();
}
