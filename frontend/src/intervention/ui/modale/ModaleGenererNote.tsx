import { useTranslation } from "react-i18next";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useEcrireNote, useModelesNotes } from "../../application/cas-utilisation/useNotes";
import { libelleEnLangue, modelesActifs } from "../../domaine/regle/notes";

interface Proprietes {
  readonly intervention: string;
  readonly onFermer: () => void;
}

/** Génération d'une note d'un modèle actif du tenant (EF-14) : le serveur remplit les variables avec l'intervention. */
export function ModaleGenererNote({ intervention, onFermer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const modeles = useModelesNotes();
  const generation = useEcrireNote((gateway, formulaire: FormData) => gateway.generer(intervention, valeurDuChamp(formulaire, "modeleId")));
  const options = modelesActifs(modeles.data ?? []).map((modele) => ({ valeur: modele.id,
    libelle: libelleEnLangue(modele.libelles, i18n.language, modele.code) }));
  return (
    <ModaleDialogue titre={t("intervention.notes.generation.titre")} onFermer={onFermer}>
      <p>{t("intervention.notes.generation.explication")}</p>
      {modeles.isError && <AlerteErreur erreur={modeles.error} />}
      {generation.isError && <AlerteErreur erreur={generation.error} />}
      <form noValidate onSubmit={(evenement) => {
        evenement.preventDefault();
        generation.mutate(new FormData(evenement.currentTarget), { onSuccess: onFermer });
      }}>
        <ChampSelection libelle={t("intervention.notes.generation.modele")} nom="modeleId" options={options} erreur={generation.error}
          optionVide={t("intervention.notes.generation.choisir")} />
        <button type="submit" disabled={generation.isPending}>{t("intervention.notes.generation.confirmer")}</button>
      </form>
    </ModaleDialogue>
  );
}
