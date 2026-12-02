import type { ColonneRapport, CriteresRapport, ModeleRapport, PeriodeModele, SaisieModeleRapport, TableauRapport, TypeRapport,
  ValeurFiltre }
  from "../../domaine/modele/Rapport";
import { estGlissante } from "../../domaine/regle/modeles";
import type { ExecutionRapportDto, ModeleRapportDemandeDto, ModeleRapportDto, TableauRapportDto, TypeRapportDto, ValeurFiltreDto }
  from "../dto/RapportDto";

export function versType(dto: TypeRapportDto): TypeRapport {
  return { type: dto.type, filtres: dto.filtres, regroupements: dto.regroupements };
}

export function versTableau(dto: TableauRapportDto): TableauRapport {
  return { type: dto.type, lignes: dto.lignes, syntheses: (dto.syntheses ?? []).map((synthese) => ({ code: synthese.code,
    valeur: synthese.valeur ?? null, points: synthese.points })), colonnes: dto.colonnes.map((colonne): ColonneRapport => ({ code: colonne.code,
    nature: colonne.nature === "NOMBRE" ? "NOMBRE" : "TEXTE" })) };
}

function regroupement(valeur: string): string | null {
  return valeur === "" ? null : valeur;
}

export function depuisCriteres(criteres: CriteresRapport): ExecutionRapportDto {
  return { type: criteres.type, filtres: criteres.filtres, regroupement: regroupement(criteres.regroupement), du: criteres.du,
    au: criteres.au, joursGlissants: null };
}

function periodeDto(periode: PeriodeModele): Pick<ExecutionRapportDto, "du" | "au" | "joursGlissants"> {
  return estGlissante(periode) ? { du: null, au: null, joursGlissants: periode.joursGlissants }
    : { du: periode.du, au: periode.au, joursGlissants: null };
}

export function depuisSaisie(saisie: SaisieModeleRapport): ModeleRapportDemandeDto {
  return { code: saisie.code, libelles: saisie.libelles, type: saisie.type, filtres: saisie.filtres,
    regroupement: regroupement(saisie.regroupement), ...periodeDto(saisie.periode) };
}

function periode(dto: ModeleRapportDto): PeriodeModele {
  return dto.joursGlissants === null ? { du: dto.du ?? "", au: dto.au ?? "" } : { joursGlissants: dto.joursGlissants };
}

export function versModele(dto: ModeleRapportDto): ModeleRapport {
  return { id: dto.id, code: dto.code, libelles: dto.libelles, type: dto.type, filtres: dto.filtres, regroupement: dto.regroupement ?? "",
    periode: periode(dto), version: dto.version };
}

export function versValeurFiltre(dto: ValeurFiltreDto): ValeurFiltre {
  return { valeur: dto.valeur, libelles: dto.libelles };
}
