import type { ValeurProposee } from "../modele/Intervention";
import type { ModeleNote, Note, VersionNote } from "../modele/Note";

/** Libellé dans la langue de la personne, sinon en français (langue de référence), sinon le code. */
export function libelleEnLangue(libelles: Readonly<Record<string, string>>, langue: string, code: string): string {
  return libelles[langue] ?? libelles["fr-CA"] ?? code;
}

/** Date et heure lisibles d'un instant ISO, dans la langue de la personne et son fuseau. */
export function instantLisible(instant: string, langue: string): string {
  return new Intl.DateTimeFormat(langue, { dateStyle: "long", timeStyle: "short" }).format(new Date(instant));
}

/** Modèles dont une note peut encore se générer. */
export function modelesActifs(modeles: readonly ModeleNote[]): readonly ModeleNote[] {
  return modeles.filter((modele) => modele.estActif);
}

/** Libellés saisis, sans l'anglais laissé vide (le français est exigé par le serveur). */
export function libellesSaisis(francais: string, anglais: string): Readonly<Record<string, string>> {
  return anglais.trim() === "" ? { "fr-CA": francais } : { "fr-CA": francais, "en-CA": anglais };
}

/** Version courante d'une note : la dernière ; une note compte toujours au moins sa version 1 (EF-14). */
export function versionCourante(note: Note): VersionNote {
  const courante = note.versions.at(-1);
  if (courante === undefined) throw new Error("Note sans version");
  return courante;
}

/** Type de document proposé à la saisie d'un modèle (VM-13b) ; un type retiré n'est proposé que s'il est celui du modèle. */
export interface TypeDocumentPropose {
  readonly code: string;
  readonly libelle: string;
  readonly estRetire: boolean;
}

/** Types en vigueur, puis le type actuel du modèle s'il n'en fait plus partie (retiré ou inconnu du catalogue) : jamais perdu en silence. */
export function typesDocumentProposes(types: readonly ValeurProposee[], actuel: string, langue: string): readonly TypeDocumentPropose[] {
  const enVigueur = types.filter((type) => type.estEnVigueur)
    .map((type) => ({ code: type.code, libelle: libelleEnLangue(type.libelles, langue, type.code), estRetire: false }));
  if (actuel === "" || enVigueur.some((type) => type.code === actuel)) return enVigueur;
  const connu = types.find((type) => type.code === actuel);
  return [...enVigueur, { code: actuel, libelle: connu === undefined ? actuel : libelleEnLangue(connu.libelles, langue, actuel), estRetire: true }];
}
