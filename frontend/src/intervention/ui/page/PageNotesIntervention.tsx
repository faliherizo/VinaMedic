import { useState } from "react";
import { useTranslation } from "react-i18next";
import { Link, useParams } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useNotesIntervention } from "../../application/cas-utilisation/useNotes";
import type { NoteResume } from "../../domaine/modele/Note";
import { instantLisible } from "../../domaine/regle/notes";
import { ModaleGenererNote } from "../modale/ModaleGenererNote";
import { type DroitsNote, ModaleNote } from "../modale/ModaleNote";

function statut(notes: ReturnType<typeof useNotesIntervention>, t: ReturnType<typeof useTranslation>["t"]): string {
  if (notes.isPending) return t("commun.chargement");
  if (notes.isError) return "";
  if (notes.data.length === 0) return t("intervention.notes.aucune");
  return t("intervention.notes.nombre", { count: notes.data.length });
}

/** Notes de l'intervention (au plus 20) : type de document, état écrit, version courante et sa date. */
function TableauNotes({ notes, onOuvrir }: { readonly notes: readonly NoteResume[]; readonly onOuvrir: (id: string) => void }) {
  const { t, i18n } = useTranslation();
  return (
    <table>
      <caption>{t("intervention.notes.tableau")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("intervention.notes.colonnes.typeDocument")}</th><th scope="col">{t("intervention.notes.colonnes.etat")}</th>
          <th scope="col">{t("intervention.notes.colonnes.version")}</th><th scope="col">{t("intervention.notes.colonnes.modifieeLe")}</th>
          <th scope="col">{t("intervention.notes.colonnes.actions")}</th>
        </tr>
      </thead>
      <tbody>
        {notes.map((note) => (
          <tr key={note.id}>
            <td>{note.typeDocument}</td>
            <td>{t(`intervention.notes.etat.${note.etat}`)}</td>
            <td>{note.versionCourante}</td>
            <td>{instantLisible(note.modifieeLe, i18n.language)}</td>
            <td><button type="button" onClick={() => onOuvrir(note.id)}>{t("intervention.notes.ouvrir",
              { type: note.typeDocument, version: note.versionCourante })}</button></td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

/**
 * Notes évolutives d'une intervention (VM-13, EF-14 à EF-16) : générer d'un modèle, ouvrir une note pour la modifier, la signer, la
 * vérifier et la télécharger en PDF, en modales natives. Une seule région `status`, présente dans tous les états (WCAG 4.1.3).
 */
export function PageNotesIntervention(droits: DroitsNote) {
  const { t } = useTranslation();
  const { id = "" } = useParams();
  const notes = useNotesIntervention(id);
  const [ouverte, setOuverte] = useState<string | null>(null);
  const [enGeneration, setEnGeneration] = useState(false);
  return (
    <main>
      <h1>{t("intervention.notes.titre")}</h1>
      <p>{t("intervention.notes.explication")}</p>
      <p><Link to="/antibiogouvernance/interventions">{t("intervention.notes.retour")}</Link></p>
      {droits.peutRediger && <div className="actions">
        <button type="button" onClick={() => setEnGeneration(true)}>{t("intervention.notes.generer")}</button>
      </div>}
      <p role="status">{statut(notes, t)}</p>
      {notes.isError && <AlerteErreur erreur={notes.error} />}
      {notes.isSuccess && notes.data.length > 0 && <TableauNotes notes={notes.data} onOuvrir={setOuverte} />}
      {enGeneration && <ModaleGenererNote intervention={id} onFermer={() => setEnGeneration(false)} />}
      {ouverte !== null && <ModaleNote id={ouverte} droits={droits} onFermer={() => setOuverte(null)} />}
    </main>
  );
}
