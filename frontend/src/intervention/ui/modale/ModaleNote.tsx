import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useEnregistrerFichier } from "../../../commun/ui/composant/useEnregistrerFichier";
import { useDepotsNote, useEcrireNote, useNote, useVerificationNote } from "../../application/cas-utilisation/useNotes";
import { useNotesGateway } from "../../application/cas-utilisation/useNotesGateway";
import type { Note, VerificationNote } from "../../domaine/modele/Note";
import { instantLisible, versionCourante } from "../../domaine/regle/notes";
import { ChampTexteLong } from "../composant/ChampTexteLong";

/** Ce que la personne peut faire d'une note, selon ses permissions (le serveur refuse de toute façon). */
export interface DroitsNote {
  readonly peutRediger: boolean;
  readonly peutSigner: boolean;
  readonly peutImprimer: boolean;
}

interface Proprietes {
  readonly id: string;
  readonly droits: DroitsNote;
  readonly onFermer: () => void;
}

/** Constat de la dernière signature, écrit en toutes lettres (jamais par la seule couleur, WCAG 1.4.1). */
function Verification({ id }: { readonly id: string }) {
  const { t, i18n } = useTranslation();
  const verification = useVerificationNote(id);
  if (verification.isError) return <AlerteErreur erreur={verification.error} />;
  const constat: VerificationNote | undefined = verification.data;
  if (constat === undefined) return <p>{t("commun.chargement")}</p>;
  if (constat.signature === null) return <p>{t("intervention.notes.verification.NON_SIGNEE")}</p>;
  return <p>{t(`intervention.notes.verification.${constat.statut}`, { signataire: constat.signature.signataire,
    le: instantLisible(constat.signature.le, i18n.language), version: constat.signature.version })}</p>;
}

/** Nouvelle version du texte, sur la version lue (If-Match) : une version dépassée est refusée (409), la saisie reste. */
function Redaction({ note }: { readonly note: Note }) {
  const { t } = useTranslation();
  const modification = useEcrireNote((gateway, formulaire: FormData) => gateway.modifier(note.id, valeurDuChamp(formulaire, "contenu"),
    note.version));
  const courante = versionCourante(note);
  return (
    <form noValidate onSubmit={(evenement) => { evenement.preventDefault(); modification.mutate(new FormData(evenement.currentTarget)); }}>
      {modification.isError && <AlerteErreur erreur={modification.error} />}
      <ChampTexteLong key={note.version} libelle={t("intervention.notes.redaction.texte", { version: courante.no })} nom="contenu"
        erreur={modification.error} valeurInitiale={courante.contenu} lignes={10} />
      <button type="submit" disabled={modification.isPending}>{t("intervention.notes.redaction.enregistrer")}</button>
    </form>
  );
}

/** Signature de la version courante : ressaisie du mot de passe (ré-authentification, ADR 0054), jamais conservé par l'écran. */
function Signature({ note }: { readonly note: Note }) {
  const { t } = useTranslation();
  const signature = useEcrireNote((gateway, formulaire: FormData) => gateway.signer(note.id, valeurDuChamp(formulaire, "motDePasse"),
    note.version));
  return (
    <form noValidate onSubmit={(evenement) => {
      evenement.preventDefault();
      const formulaire = evenement.currentTarget;
      signature.mutate(new FormData(formulaire), { onSettled: () => { formulaire.reset(); } });
    }}>
      <h3>{t("intervention.notes.signature.titre")}</h3>
      <p>{t("intervention.notes.signature.explication")}</p>
      {signature.isError && <AlerteErreur erreur={signature.error} />}
      <div className="champ">
        <label htmlFor={`mot-de-passe-${note.id}`}>{t("intervention.notes.signature.motDePasse")}</label>
        <input id={`mot-de-passe-${note.id}`} name="motDePasse" type="password" autoComplete="current-password" />
      </div>
      <button type="submit" disabled={signature.isPending}>{t("intervention.notes.signature.signer",
        { version: versionCourante(note).no })}</button>
    </form>
  );
}

/** Téléchargement du PDF : le serveur consigne la divulgation avant de le produire. */
function Impression({ id }: { readonly id: string }) {
  const { t } = useTranslation();
  const gateway = useNotesGateway();
  const enregistrer = useEnregistrerFichier();
  const [erreur, setErreur] = useState<unknown>(null);
  const telecharger = () => {
    setErreur(null);
    gateway.telechargerPdf(id).then(enregistrer, setErreur);
  };
  return (
    <>
      {erreur !== null && <AlerteErreur erreur={erreur} />}
      <button type="button" onClick={telecharger}>{t("intervention.notes.pdf")}</button>
    </>
  );
}

/** Dépôts de la note au dossier de l'usager (VM-13c), version par version, en toutes lettres ; rien si aucun dépôt. */
function DepotsDeLaNote({ id }: { readonly id: string }) {
  const { t, i18n } = useTranslation();
  const depots = useDepotsNote(id);
  if (depots.isError) return <AlerteErreur erreur={depots.error} />;
  if (!depots.isSuccess || depots.data.length === 0) return null;
  return (
    <ul aria-label={t("intervention.depots.note.titre")}>
      {depots.data.map((depot) => (
        <li key={depot.id}>{t(`intervention.depots.note.${depot.statut}`, { version: depot.version, tentatives: depot.tentatives,
          le: depot.traiteLe === null ? "" : instantLisible(depot.traiteLe, i18n.language),
          motif: depot.motif === null ? "" : t(`intervention.depots.motif.${depot.motif}`, { defaultValue: depot.motif }),
          defaultValue: depot.statut })}</li>
      ))}
    </ul>
  );
}

function Contenu({ note, droits }: { readonly note: Note; readonly droits: DroitsNote }) {
  const { t, i18n } = useTranslation();
  return (
    <>
      <p>{t(`intervention.notes.etat.${note.etat}`)}</p>
      <Verification id={note.id} />
      <DepotsDeLaNote id={note.id} />
      {note.signatures.length > 0 && (
        <ul aria-label={t("intervention.notes.signatures")}>
          {note.signatures.map((signee) => <li key={signee.version}>{t("intervention.notes.signee", { signataire: signee.signataire,
            le: instantLisible(signee.le, i18n.language), version: signee.version })}</li>)}
        </ul>
      )}
      {droits.peutRediger && <Redaction note={note} />}
      {!droits.peutRediger && <p className="texte-note">{versionCourante(note).contenu}</p>}
      {droits.peutSigner && note.etat === "BROUILLON" && <Signature note={note} />}
      {droits.peutImprimer && <div className="actions"><Impression id={note.id} /></div>}
    </>
  );
}

/** Une note évolutive (EF-14, EF-15, EF-16) : texte courant, versions signées, vérification, signature et PDF, en modale native. */
export function ModaleNote({ id, droits, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const note = useNote(id);
  return (
    <ModaleDialogue titre={t("intervention.notes.note.titre", { type: note.data?.typeDocument ?? "" })} onFermer={onFermer}>
      <p role="status">{note.isPending ? t("commun.chargement") : ""}</p>
      {note.isError && <AlerteErreur erreur={note.error} />}
      {note.isSuccess && <Contenu note={note.data} droits={droits} />}
    </ModaleDialogue>
  );
}
