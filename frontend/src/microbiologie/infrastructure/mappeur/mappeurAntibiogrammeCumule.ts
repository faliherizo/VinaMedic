import type {
  AntibiogrammeCumule, AntimicrobienCumule, DefinitionParametresCumul, OptionsCumul, ParametresCumul, ValeurOptionCumul,
} from "../../domaine/modele/AntibiogrammeCumule";
import type {
  AntibiogrammeCumuleDto, AntimicrobienCumuleDto, CaseCumuleeDto, DefinitionParametresCumulDto, OptionsCumulDto, ParametresCumulDto,
  ValeurOptionCumulDto,
} from "../dto/AntibiogrammeCumuleDto";

function versAntimicrobien(dto: AntimicrobienCumuleDto): AntimicrobienCumule {
  return { code: dto.code, abreviation: dto.abreviation ?? null, libelles: dto.libelles ?? {}, classeAtc: dto.classeAtc ?? null };
}

function versValeur(dto: ValeurOptionCumulDto): ValeurOptionCumul {
  return { id: dto.id, code: dto.code, libelles: dto.libelles ?? {} };
}

/** Une case sous le seuil ne porte jamais de % S, même si le serveur en transmettait un (R-8 : jamais rendu). */
function pourcentageDe(dto: CaseCumuleeDto): number | null {
  return dto.sousSeuil ? null : dto.pourcentageSensible ?? null;
}

export function versAntibiogrammeCumule(dto: AntibiogrammeCumuleDto): AntibiogrammeCumule {
  return {
    du: dto.du, au: dto.au, seuilMinimal: dto.seuilMinimal, versionParametres: dto.versionParametres, premiersIsolats: dto.premiersIsolats,
    organismes: dto.organismes.map((organisme) => ({ id: organisme.id, code: organisme.code ?? null, libelles: organisme.libelles ?? {},
      isolats: organisme.isolats })),
    antimicrobiens: dto.antimicrobiens.map(versAntimicrobien),
    cases: dto.cases.map((cas) => ({ organismeId: cas.organismeId, antimicrobien: cas.antimicrobien, testes: cas.testes,
      sensibles: cas.sensibles, intermediaires: cas.intermediaires, resistants: cas.resistants, sousSeuil: cas.sousSeuil,
      pourcentageSensible: pourcentageDe(cas) })),
  };
}

export function versOptionsCumul(dto: OptionsCumulDto): OptionsCumul {
  return {
    installations: dto.installations.map(({ id, nom }) => ({ id, nom })),
    unites: dto.unites.map(({ id, installationId, nom }) => ({ id, installationId, nom })),
    typesSpecimen: dto.typesSpecimen.map(versValeur), organismes: dto.organismes.map(versValeur),
    antimicrobiens: dto.antimicrobiens.map(versAntimicrobien), classesAtc: [...dto.classesAtc],
  };
}

export function versParametresCumul(dto: ParametresCumulDto): ParametresCumul {
  return { seuilMinimal: dto.seuilMinimal, specimensDepistage: [...dto.specimensDepistage], version: dto.version,
    specimens: dto.specimens.map(versValeur) };
}

export function versDemandeParametresCumul(definition: DefinitionParametresCumul): DefinitionParametresCumulDto {
  return { seuilMinimal: definition.seuilMinimal, specimensDepistage: [...definition.specimensDepistage] };
}
