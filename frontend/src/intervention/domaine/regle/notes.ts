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
