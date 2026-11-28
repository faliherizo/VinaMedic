import { useId, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import type { EtatAlerte, FiltresAlertes, Priorite } from "../../domaine/modele/Decision";

const ETATS: readonly EtatAlerte[] = ["NOUVELLE", "VUE", "REPORTEE", "TRAITEE", "IMPERTINENTE"];

interface Proprietes {
  readonly filtres: FiltresAlertes;
  readonly priorites: readonly Priorite[];
  readonly onAppliquer: (filtres: FiltresAlertes) => void;
}

function etatSaisi(valeur: string): EtatAlerte | "" {
  return ETATS.find((etat) => etat === valeur) ?? "";
}

/** Filtres de la liste (EF-11) : état, priorité de l'échelle du tenant, nouvelles du jour ; appliqués à la demande. */
export function FiltresDesAlertes({ filtres, priorites, onAppliquer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const idNouvelles = useId();
  const appliquer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const formulaire = new FormData(evenement.currentTarget);
    onAppliquer({ etat: etatSaisi(valeurDuChamp(formulaire, "etat")), priorite: valeurDuChamp(formulaire, "priorite"),
      nouvellesDuJour: formulaire.get("nouvellesDuJour") !== null });
  };
  return (
    <form onSubmit={appliquer} aria-label={t("decision.filtres.titre")} className="filtres">
      <ChampSelection libelle={t("decision.filtres.etat")} nom="etat" erreur={null} optionVide={t("decision.filtres.tousEtats")}
        valeurInitiale={filtres.etat} options={ETATS.map((etat) => ({ valeur: etat, libelle: t(`decision.etat.${etat}`) }))} />
      <ChampSelection libelle={t("decision.filtres.priorite")} nom="priorite" erreur={null}
        optionVide={t("decision.filtres.toutesPriorites")} valeurInitiale={filtres.priorite}
        options={priorites.map((priorite) => ({ valeur: priorite.code,
          libelle: t("decision.alertes.rang", { rang: priorite.rang, libelle: libelleTraduit(priorite.libelles, i18n.language, priorite.code) }) }))} />
      <div className="champ champ-case">
        <input id={idNouvelles} type="checkbox" name="nouvellesDuJour" defaultChecked={filtres.nouvellesDuJour} />
        <label htmlFor={idNouvelles}>{t("decision.filtres.nouvellesDuJour")}</label>
      </div>
      <button type="submit">{t("decision.filtres.appliquer")}</button>
    </form>
  );
}
