import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useEcrireListesTravail } from "../../application/cas-utilisation/useEcrireListesTravail";
import { useListes } from "../../application/cas-utilisation/useListesTravail";
import { ChampAnnotation } from "./ChampAnnotation";
import { ChoixPagine } from "./ChoixPagine";

interface Proprietes {
  readonly patient: string;
  readonly onAjoute: () => void;
  readonly onFermer: () => void;
}

/** Ajout de l'usager à une liste de travail (EF-09), depuis sa fiche : liste choisie parmi celles de la portée, annotation facultative. */
export function DialogueAjoutListe({ patient, onAjoute, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const listes = useListes(page);
  const ajout = useEcrireListesTravail((gateway, formulaire: FormData) => gateway.inscrireUsager(valeurDuChamp(formulaire, "liste"),
    patient, { annotation: valeurDuChamp(formulaire, "annotation"), estRetire: false }));
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    ajout.mutate(new FormData(evenement.currentTarget), { onSuccess: onAjoute });
  };
  return (
    <ModaleDialogue titre={t("listesTravail.ajout.titre")} onFermer={onFermer}>
      {ajout.isError && <AlerteErreur erreur={ajout.error} />}
      {listes.isError && <AlerteErreur erreur={listes.error} />}
      <div role="status">{listes.isPending ? t("commun.chargement") : ""}</div>
      {listes.data?.elements.length === 0 && <p>{t("listesTravail.aucuneListe")}</p>}
      {listes.data !== undefined && listes.data.elements.length > 0 && (
        <form onSubmit={soumettre}>
          <ChoixPagine legende={t("listesTravail.ajout.liste")} nom="liste" page={listes.data.page} totalPages={listes.data.totalPages}
            onPage={setPage} choix={listes.data.elements.map((liste) => ({ valeur: liste.id, libelle: liste.nom }))} />
          <ChampAnnotation erreur={ajout.error} valeurInitiale="" />
          <button type="submit" disabled={ajout.isPending}>{t("listesTravail.ajout.confirmer")}</button>
        </form>
      )}
    </ModaleDialogue>
  );
}
