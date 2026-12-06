import type { AntibiotiquesInfection, FenetreAntibiotiques, MoleculeFenetre } from "../../domaine/modele/AntibiotiquesInfection";
import type {
  Consommation, DimensionsConsommation, IndicateursConsommation, LieuConsommation, LigneConsommation, MoleculeConsommation,
} from "../../domaine/modele/Consommation";
import type {
  AntibiotiquesInfectionDto, ConsommationDto, DecimalDto, DimensionsConsommationDto, FenetreAntibiotiquesDto,
  IndicateursConsommationDto, LieuConsommationDto, LigneConsommationDto, MoleculeConsommationDto, MoleculeFenetreDto,
} from "../dto/ConsommationDto";

/** Décimal reçu (nombre ou texte) ; absent → nul (indicateur non calculable, jamais zéro). */
function decimal(valeur: DecimalDto | null | undefined): number | null {
  return valeur === null || valeur === undefined ? null : Number(valeur);
}

export function versLieu(dto: LieuConsommationDto): LieuConsommation {
  return { id: dto.id, code: dto.code ?? null, nom: dto.nom ?? null };
}

export function versMolecule(dto: MoleculeConsommationDto): MoleculeConsommation {
  return { code: dto.code, abreviation: dto.abreviation ?? null, libelles: dto.libelles ?? {}, classeAtc: dto.classeAtc ?? null };
}

function versIndicateurs(dto: IndicateursConsommationDto): IndicateursConsommation {
  return {
    ddd: Number(dto.ddd), dot: dto.dot, lot: dto.lot, dddPour1000: decimal(dto.dddPour1000), dotPour1000: decimal(dto.dotPour1000),
    lotPour1000: decimal(dto.lotPour1000), administrations: dto.administrations, administrationsSansDdd: dto.administrationsSansDdd,
  };
}

function versLigne(dto: LigneConsommationDto): LigneConsommation {
  return {
    installation: dto.installation == null ? null : versLieu(dto.installation), unite: dto.unite == null ? null : versLieu(dto.unite),
    molecule: dto.molecule == null ? null : versMolecule(dto.molecule), classeAtc: dto.classeAtc ?? null, voie: dto.voie ?? null,
    medecin: dto.medecin == null ? null : { identifiant: dto.medecin.identifiant, nom: dto.medecin.nom ?? null },
    joursPresence: dto.joursPresence, indicateurs: versIndicateurs(dto.indicateurs),
  };
}

export function versConsommation(dto: ConsommationDto): Consommation {
  const { lignes } = dto;
  return {
    du: dto.du, au: dto.au, regrouperPar: dto.regrouperPar, joursPresence: dto.joursPresence, total: versIndicateurs(dto.total),
    lignes: { elements: lignes.elements.map(versLigne), page: lignes.page, totalPages: lignes.totalPages, total: lignes.total },
    nonCalculables: dto.nonCalculables.map((nonCalculable) => ({ ...nonCalculable, molecules: [...nonCalculable.molecules] })),
  };
}

export function versDimensions(dto: DimensionsConsommationDto): DimensionsConsommation {
  return {
    installations: dto.installations.map((installation) => ({ id: installation.id, code: installation.code, nom: installation.nom,
      unites: installation.unites.map(versLieu) })),
    molecules: dto.molecules.map(versMolecule), classesAtc: dto.classesAtc, voies: dto.voies,
  };
}

function versMoleculeFenetre(dto: MoleculeFenetreDto): MoleculeFenetre {
  return {
    molecule: versMolecule(dto.molecule), jours: dto.jours, administrations: dto.administrations, ddd: decimal(dto.ddd),
    administrationsSansDdd: dto.administrationsSansDdd, premierJour: dto.premierJour, dernierJour: dto.dernierJour, voies: dto.voies,
  };
}

function versFenetre(dto: FenetreAntibiotiquesDto): FenetreAntibiotiques {
  return { du: dto.du, au: dto.au, lot: dto.lot, molecules: dto.molecules.map(versMoleculeFenetre) };
}

export function versAntibiotiquesInfection(dto: AntibiotiquesInfectionDto): AntibiotiquesInfection {
  return {
    episodeLe: dto.episodeLe, joursAvant: dto.joursAvant, joursPendant: dto.joursPendant, avant: versFenetre(dto.avant),
    pendant: versFenetre(dto.pendant),
  };
}
