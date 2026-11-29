import { useId, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import type { CataloguesIntervention, FiltresInterventions, ValeurProposee } from "../../domaine/modele/Intervention";
import { libelleValeur } from "../../domaine/regle/interventions";

interface Proprietes {
  readonly filtres: FiltresInterventions;
  readonly catalogues: CataloguesIntervention;
  readonly onAppliquer: (filtres: FiltresInterventions) => void;
}

/** Options d'un filtre : toutes les valeurs, retirées comprises (une intervention passée peut en porter une). */
function options(valeurs: readonly ValeurProposee[], langue: string) {
  return valeurs.map((valeur) => ({ valeur: valeur.code, libelle: libelleValeur(valeur, langue) }));
}

/** Filtres de la liste (EF-13) : type, résultat, en attente de réponse ; l'usager éventuel est gardé ; appliqués à la demande. */
export function FiltresDesInterventions({ filtres, catalogues, onAppliquer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const idEnAttente = useId();
  const appliquer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const formulaire = new FormData(evenement.currentTarget);
    onAppliquer({ patientId: filtres.patientId, type: valeurDuChamp(formulaire, "type"), resultat: valeurDuChamp(formulaire, "resultat"),
      enAttente: formulaire.get("enAttente") !== null });
  };
  return (
    <form onSubmit={appliquer} aria-label={t("intervention.filtres.titre")} className="filtres">
      <ChampSelection libelle={t("intervention.filtres.type")} nom="type" erreur={null} optionVide={t("intervention.filtres.tousTypes")}
        valeurInitiale={filtres.type} options={options(catalogues.types, i18n.language)} />
      <ChampSelection libelle={t("intervention.filtres.resultat")} nom="resultat" erreur={null}
        optionVide={t("intervention.filtres.tousResultats")} valeurInitiale={filtres.resultat}
        options={options(catalogues.resultats, i18n.language)} />
      <div className="champ champ-case">
        <input id={idEnAttente} type="checkbox" name="enAttente" defaultChecked={filtres.enAttente} />
        <label htmlFor={idEnAttente}>{t("intervention.filtres.enAttente")}</label>
      </div>
      <button type="submit">{t("intervention.filtres.appliquer")}</button>
    </form>
  );
}
