import { type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import { GroupeCases, valeursCochees } from "../../../commun/ui/composant/GroupeCases";
import type { FiltresAlertes, OptionsFiltresAlertes, Priorite } from "../../domaine/modele/Decision";
import { AUCUN_FILTRE, ETATS } from "../../domaine/regle/alertes";

interface Proprietes {
  readonly filtres: FiltresAlertes;
  readonly priorites: readonly Priorite[];
  readonly options: OptionsFiltresAlertes;
  readonly onAppliquer: (filtres: FiltresAlertes) => void;
}

/** Filtres saisis : seules les valeurs proposées sont retenues (une case ne peut rien porter d'autre) ; l'usager choisi reste. */
function saisis(formulaire: FormData, patientId: string): FiltresAlertes {
  const etats = valeursCochees(formulaire, "etat");
  return { patientId, etats: ETATS.filter((etat) => etats.includes(etat)), priorites: valeursCochees(formulaire, "priorite"),
    regles: valeursCochees(formulaire, "regle"), unites: valeursCochees(formulaire, "unite"),
    nouvellesDuJour: formulaire.get("nouvellesDuJour") !== null };
}

/**
 * Filtres combinés de la liste (EF-04, EF-11, VM-26) : états, priorités de l'échelle du tenant, règles et unités à valeurs
 * multiples, nouvelles du jour ; appliqués à la demande, effacés d'un geste.
 */
export function FiltresDesAlertes({ filtres, priorites, options, onAppliquer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const appliquer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    onAppliquer(saisis(new FormData(evenement.currentTarget), filtres.patientId));
  };
  return (
    <form onSubmit={appliquer} aria-label={t("decision.filtres.titre")} className="filtres">
      <GroupeCases legende={t("decision.filtres.etat")} nom="etat" choisies={filtres.etats}
        options={ETATS.map((etat) => ({ valeur: etat, libelle: t(`decision.etat.${etat}`) }))} />
      <GroupeCases legende={t("decision.filtres.priorite")} nom="priorite" choisies={filtres.priorites}
        options={priorites.map((priorite) => ({ valeur: priorite.code,
          libelle: t("decision.alertes.rang", { rang: priorite.rang, libelle: libelleTraduit(priorite.libelles, i18n.language, priorite.code) }) }))} />
      <GroupeCases legende={t("decision.filtres.regle")} nom="regle" choisies={filtres.regles}
        options={options.regles.map((regle) => ({ valeur: regle.code, libelle: libelleTraduit(regle.libelles, i18n.language, regle.code) }))} />
      <GroupeCases legende={t("decision.filtres.unite")} nom="unite" choisies={filtres.unites}
        options={options.unites.map((unite) => ({ valeur: unite.id,
          libelle: t("commun.filtres.uniteDeLInstallation", { unite: unite.nom, installation: unite.installationNom }) }))} />
      <label className="case"><input type="checkbox" name="nouvellesDuJour" defaultChecked={filtres.nouvellesDuJour} />{t("decision.filtres.nouvellesDuJour")}</label>
      <div className="actions">
        <button type="submit">{t("decision.filtres.appliquer")}</button>
        <button type="button" onClick={() => { onAppliquer({ ...AUCUN_FILTRE, patientId: filtres.patientId }); }}>{t("decision.filtres.effacer")}</button>
      </div>
    </form>
  );
}
