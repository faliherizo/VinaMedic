import { type SyntheticEvent, useState } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { GroupeCases, valeursCochees } from "../../../commun/ui/composant/GroupeCases";
import type { CataloguesIntervention, FiltresInterventions, UniteFiltre, ValeurProposee } from "../../domaine/modele/Intervention";
import { AUCUN_FILTRE, estPeriodeInversee, libelleValeur } from "../../domaine/regle/interventions";

interface Proprietes {
  readonly filtres: FiltresInterventions;
  readonly catalogues: CataloguesIntervention;
  readonly unites: readonly UniteFiltre[];
  /** Refus de l'API sur la liste (400 nommant les champs) : affiché sous la date qu'il désigne. */
  readonly erreur: unknown;
  readonly onAppliquer: (filtres: FiltresInterventions) => void;
}

/** Même refus que l'API (code stable, champ « au ») : le message est celui que le serveur aurait rendu. */
const PERIODE_INVERSEE = new ErreurApi(400, "commun.validation.invalide", [{ champ: "au", code: "intervention.filtre.periode-inversee" }]);

/** Options d'un filtre : toutes les valeurs, retirées comprises (une intervention passée peut en porter une). */
function options(valeurs: readonly ValeurProposee[], langue: string) {
  return valeurs.map((valeur) => ({ valeur: valeur.code, libelle: libelleValeur(valeur, langue) }));
}

function saisis(formulaire: FormData, patientId: string): FiltresInterventions {
  return { patientId, types: valeursCochees(formulaire, "type"), resultats: valeursCochees(formulaire, "resultat"),
    unites: valeursCochees(formulaire, "unite"), du: valeurDuChamp(formulaire, "du").trim(), au: valeurDuChamp(formulaire, "au").trim(),
    enAttente: formulaire.get("enAttente") !== null };
}

/**
 * Filtres combinés de la liste (EF-04, EF-13, VM-26) : types, résultats et unités à valeurs multiples, période sur la date de
 * l'intervention, en attente de réponse ; l'usager éventuel est gardé. Une période inversée est refusée sous la date de fin, sans
 * requête.
 */
export function FiltresDesInterventions({ filtres, catalogues, unites, erreur, onAppliquer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const [refus, setRefus] = useState<ErreurApi | null>(null);
  const appliquer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const nouveaux = saisis(new FormData(evenement.currentTarget), filtres.patientId);
    const estInversee = estPeriodeInversee(nouveaux);
    setRefus(estInversee ? PERIODE_INVERSEE : null);
    if (!estInversee) onAppliquer(nouveaux);
  };
  return (
    <form onSubmit={appliquer} aria-label={t("intervention.filtres.titre")} className="filtres" noValidate>
      <GroupeCases legende={t("intervention.filtres.type")} nom="type" choisies={filtres.types} options={options(catalogues.types, i18n.language)} />
      <GroupeCases legende={t("intervention.filtres.resultat")} nom="resultat" choisies={filtres.resultats}
        options={options(catalogues.resultats, i18n.language)} />
      <GroupeCases legende={t("intervention.filtres.unite")} nom="unite" choisies={filtres.unites}
        options={unites.map((unite) => ({ valeur: unite.id,
          libelle: t("commun.filtres.uniteDeLInstallation", { unite: unite.nom, installation: unite.installationNom }) }))} />
      <ChampFormulaire libelle={t("intervention.filtres.du")} nom="du" type="date" valeurInitiale={filtres.du} erreur={refus ?? erreur} />
      <ChampFormulaire libelle={t("intervention.filtres.au")} nom="au" type="date" valeurInitiale={filtres.au} erreur={refus ?? erreur} />
      <label className="case"><input type="checkbox" name="enAttente" defaultChecked={filtres.enAttente} />{t("intervention.filtres.enAttente")}</label>
      <div className="actions">
        <button type="submit">{t("intervention.filtres.appliquer")}</button>
        <button type="button" onClick={() => { setRefus(null); onAppliquer({ ...AUCUN_FILTRE, patientId: filtres.patientId }); }}>
          {t("intervention.filtres.effacer")}
        </button>
      </div>
    </form>
  );
}
