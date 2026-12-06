import type {
  CodeTraduit, EntreeListe, ListeTravail, NouvelleListe, OptionsListes, PageDe, SejourUsager, SuiviUsager, UsagerListe,
  ValeursFiltresListe,
} from "../../domaine/modele/ListesTravail";
import type {
  CodeTraduitDto, EntreeListeDto, ListeTravailDto, OptionsListesTravailDto, PageDto, SejourUsagerDto, SuiviUsagerDto, UsagerListeDto,
  ValeursFiltresListeTravailDto,
} from "../dto/ListesTravailDto";

export function versPage<D, M>(page: PageDto<D>, convertir: (dto: D) => M): PageDe<M> {
  return { elements: page.elements.map(convertir), page: page.page, totalPages: page.totalPages, total: page.total };
}

export function versListe(dto: ListeTravailDto): ListeTravail {
  return { id: dto.id, nom: dto.nom, nature: dto.nature, uniteId: dto.uniteId ?? null, specialiteCode: dto.specialiteCode ?? null,
    version: dto.version };
}

function versCode(dto: CodeTraduitDto | null | undefined): CodeTraduit | null {
  return dto == null ? null : { code: dto.code, libelles: dto.libelles ?? {} };
}

export function versValeursFiltres(dto: ValeursFiltresListeTravailDto): ValeursFiltresListe {
  return { medecins: dto.medecins.map((medecin) => ({ code: medecin.code, nom: medecin.nom })),
    motifs: dto.motifs.map((motif) => ({ code: motif.code, libelles: motif.libelles ?? {} })),
    specialites: dto.specialites.map((specialite) => ({ code: specialite.code, libelles: specialite.libelles ?? {} })) };
}

export function versOptions(dto: OptionsListesTravailDto): OptionsListes {
  return { unites: dto.unites.map((unite) => ({ ...unite })),
    specialites: dto.specialites.map((specialite) => ({ code: specialite.code, libelles: specialite.libelles ?? {} })) };
}

function versSejour(dto: SejourUsagerDto): SejourUsager {
  return { id: dto.id, installationId: dto.installationId, uniteId: dto.uniteId ?? null, dansLUniteDepuis: dto.dansLUniteDepuis ?? null,
    admisLe: dto.admisLe, sortiLe: dto.sortiLe ?? null, dureeJours: dto.dureeJours, specialite: versCode(dto.specialite),
    medecin: dto.medecin ?? null, motif: versCode(dto.motif), sexe: dto.sexe ?? null, age: dto.age ?? null };
}

export function versUsager(dto: UsagerListeDto): UsagerListe {
  const entree = dto.entree ?? null;
  return { patientId: dto.patientId, origine: dto.origine,
    entree: entree === null ? null : { version: entree.version, annotation: entree.annotation ?? null, modifieeLe: entree.modifieeLe },
    sejour: dto.sejour == null ? null : versSejour(dto.sejour),
    alertes: { ouvertes: dto.alertes.ouvertes, nouvellesDuJour: dto.alertes.nouvellesDuJour,
      prioriteCode: dto.alertes.prioriteCode ?? null, prioriteRang: dto.alertes.prioriteRang ?? null },
    suivi: dto.suivi ?? null };
}

export function versEntree(dto: EntreeListeDto): EntreeListe {
  return { patientId: dto.patientId, estRetire: dto.estRetire, annotation: dto.annotation ?? null, version: dto.version };
}

export function versSuivi(dto: SuiviUsagerDto): SuiviUsager {
  return { estSuivi: dto.estSuivi, responsable: dto.responsable ?? null, estMoi: dto.estMoi === true, depuis: dto.depuis ?? null,
    version: dto.version ?? null };
}

/** Corps de création : la référence de la portée n'est envoyée que pour la nature qui l'exige. */
export function versDemandeListe(nouvelle: NouvelleListe): Readonly<Record<string, string>> {
  const base = { nom: nouvelle.nom.trim(), nature: nouvelle.nature };
  if (nouvelle.nature === "UNITE") return { ...base, uniteId: nouvelle.uniteId };
  if (nouvelle.nature === "SPECIALITE") return { ...base, specialiteCode: nouvelle.specialiteCode.trim() };
  return base;
}

/** Annotation vide ou faite d'espaces : aucune annotation (`null`). */
export function annotationEnvoyee(annotation: string): string | null {
  const texte = annotation.trim();
  return texte === "" ? null : texte;
}
