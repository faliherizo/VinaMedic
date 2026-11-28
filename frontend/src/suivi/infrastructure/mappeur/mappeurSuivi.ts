import type { Culture, LigneTemps, ValeurNommee } from "../../domaine/modele/LigneTemps";
import type { CultureLigneTempsDto, LibelleLigneTempsDto, LigneTempsDto } from "../dto/LigneTempsDto";

function versValeur(dto: LibelleLigneTempsDto): ValeurNommee {
  return { id: dto.id ?? null, code: dto.code ?? null, abreviation: dto.abreviation ?? null, libelles: dto.libelles ?? {} };
}

function versCulture(dto: CultureLigneTempsDto): Culture {
  return {
    resultatId: dto.resultatId, specimen: versValeur(dto.specimen), preleveLe: dto.preleveLe, jourPrelevement: dto.jourPrelevement,
    versions: dto.versions.map((version) => ({ numero: version.numero, statut: version.statut, recuLe: version.recuLe,
      jourReception: version.jourReception, organismes: version.organismes.map(versValeur) }))
      .sort((a, b) => a.numero - b.numero),
    isolats: dto.isolats.map((isolat) => ({ organisme: versValeur(isolat.organisme), statut: isolat.statut, version: isolat.version,
      sensibilites: isolat.sensibilites.map((ligne) => ({ antimicrobien: versValeur(ligne.antimicrobien),
        interpretation: ligne.interpretation })) })),
  };
}

/** Réponse de l'API vers le modèle : facultatifs à `null`, libellés absents vides, versions par numéro croissant. */
export function versLigneTemps(dto: LigneTempsDto): LigneTemps {
  return {
    patientId: dto.patientId, du: dto.du, au: dto.au,
    sejours: dto.sejours.map((sejour) => ({ id: sejour.id, admisLe: sejour.admisLe, jourAdmission: sejour.jourAdmission,
      sortiLe: sejour.sortiLe ?? null, jourSortie: sejour.jourSortie ?? null })),
    antibiotiques: dto.antibiotiques.map((antibiotique) => ({ ...antibiotique, antimicrobien: versValeur(antibiotique.antimicrobien),
      jours: [...antibiotique.jours] })),
    cultures: dto.cultures.map(versCulture),
    analyses: dto.analyses.map((serie) => ({ analyse: versValeur(serie.analyse), mesures: serie.mesures.map((mesure) => ({
      ...mesure, unite: mesure.unite ?? null })) })),
  };
}
