import { useId, useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useDepots, useEcrireNote, useParametresDepot } from "../../application/cas-utilisation/useNotes";
import { STATUTS_DEPOT, STRATEGIES_DEPOT, type Depot, type ParametresDepot, type StatutDepot } from "../../domaine/modele/Depot";
import { estRejouable } from "../../domaine/regle/depots";
import { instantLisible } from "../../domaine/regle/notes";

/** Région défilante atteignable au clavier (WCAG 2.1.1) : le tableau large y défile sur téléphone. */
const REGION_DEFILANTE_FOCALISABLE = 0;

/** Colonnes du tableau des dépôts, dans l'ordre (clés de traduction). */
const COLONNES = ["version", "remplacement", "strategie", "statut", "tentatives", "motif", "cree", "traite", "actions"] as const;

/** Moteur d'interface : hôte, port, TLS ; l'erreur de destination du serveur s'affiche sous l'hôte. */
function Destination({ parametres, erreur }: { readonly parametres: ParametresDepot; readonly erreur: unknown }) {
  const { t } = useTranslation();
  const idTls = useId();
  return (
    <fieldset>
      <legend>{t("intervention.depots.destination.titre")}</legend>
      <ChampFormulaire libelle={t("intervention.depots.destination.hote")} nom="destinationDepot" erreur={erreur}
        aide={t("intervention.depots.destination.aideHote")} valeurInitiale={parametres.destination?.hote ?? ""} />
      <ChampFormulaire libelle={t("intervention.depots.destination.port")} nom="port" type="number" erreur={erreur}
        valeurInitiale={parametres.destination === null ? "" : String(parametres.destination.port)} />
      <div className="champ case">
        <input id={idTls} name="estTls" type="checkbox" defaultChecked={parametres.destination?.estTls ?? true} />
        <label htmlFor={idTls}>{t("intervention.depots.destination.tls")}</label>
      </div>
    </fieldset>
  );
}

/** Stratégie de dépôt du tenant (ADR 0060) : aucun dépôt automatique, HL7 vers le moteur d'interface, ou récupération. */
function Strategie({ parametres }: { readonly parametres: ParametresDepot }) {
  const { t } = useTranslation();
  const [choisie, setChoisie] = useState<string>(parametres.strategie);
  const definition = useEcrireNote((gateway, formulaire: FormData) => gateway.definirDepot({ strategie: valeurDuChamp(formulaire,
    "strategieDepot"), hote: valeurDuChamp(formulaire, "destinationDepot"), port: valeurDuChamp(formulaire, "port"),
  estTls: formulaire.get("estTls") === "on" }));
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    definition.mutate(new FormData(evenement.currentTarget));
  };
  return (
    <form noValidate onSubmit={soumettre} onChange={(evenement) => {
      const cible = evenement.target as HTMLElement;
      if (cible instanceof HTMLSelectElement && cible.name === "strategieDepot") setChoisie(cible.value);
    }}>
      {definition.isError && <AlerteErreur erreur={definition.error} />}
      <p role="status">{definition.isSuccess ? t("intervention.depots.strategie.enregistree") : ""}</p>
      <ChampSelection libelle={t("intervention.depots.strategie.libelle")} nom="strategieDepot" erreur={definition.error}
        valeurInitiale={parametres.strategie} options={STRATEGIES_DEPOT.map((strategie) => ({ valeur: strategie,
          libelle: t(`intervention.depots.strategie.${strategie}`) }))} />
      <p>{t(`intervention.depots.strategie.explication.${choisie}`, { defaultValue: "" })}</p>
      {choisie === "HL7_MDM" && <Destination parametres={parametres} erreur={definition.error} />}
      <button type="submit" disabled={definition.isPending}>{t("intervention.depots.strategie.enregistrer")}</button>
    </form>
  );
}

function LigneDepot({ depot }: { readonly depot: Depot }) {
  const { t, i18n } = useTranslation();
  const rejeu = useEcrireNote((gateway, id: string) => gateway.rejouerDepot(id));
  return (
    <tr>
      <td>{t("intervention.depots.version", { version: depot.version })}</td>
      <td>{depot.versionRemplacee === null ? t("intervention.depots.original")
        : t("intervention.depots.remplace", { version: depot.versionRemplacee })}</td>
      <td>{t(`intervention.depots.strategie.${depot.strategie}`, { defaultValue: depot.strategie })}</td>
      <td>{t(`intervention.depots.statut.${depot.statut}`, { defaultValue: depot.statut })}</td>
      <td>{depot.tentatives}</td>
      <td>{depot.motif === null ? "" : t(`intervention.depots.motif.${depot.motif}`, { defaultValue: depot.motif })}</td>
      <td>{instantLisible(depot.creeLe, i18n.language)}</td>
      <td>{depot.traiteLe === null ? "" : instantLisible(depot.traiteLe, i18n.language)}</td>
      <td>
        {rejeu.isError && <AlerteErreur erreur={rejeu.error} />}
        {estRejouable(depot) && <button type="button" disabled={rejeu.isPending} onClick={() => { rejeu.mutate(depot.id); }}>
          {t("intervention.depots.rejouer", { version: depot.version })}</button>}
      </td>
    </tr>
  );
}

/** Dépôts du tenant, les plus anciens d'abord, filtrés par statut ; un dépôt en échec se rejoue. */
function Depots() {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const [statut, setStatut] = useState<StatutDepot | null>(null);
  const depots = useDepots(page, statut);
  const idFiltre = useId();
  return (
    <section aria-labelledby="depots-liste-titre">
      <h2 id="depots-liste-titre">{t("intervention.depots.liste.titre")}</h2>
      <div className="champ">
        <label htmlFor={idFiltre}>{t("intervention.depots.liste.filtre")}</label>
        <select id={idFiltre} value={statut ?? ""} onChange={(evenement) => {
          setPage(1);
          setStatut(STATUTS_DEPOT.find((candidat) => candidat === evenement.currentTarget.value) ?? null);
        }}>
          <option value="">{t("intervention.depots.liste.tous")}</option>
          {STATUTS_DEPOT.map((choix) => <option key={choix} value={choix}>{t(`intervention.depots.statut.${choix}`)}</option>)}
        </select>
      </div>
      <p role="status">{depots.isPending ? t("commun.chargement") : t("intervention.depots.liste.nombre", { count: depots.data?.total ?? 0 })}</p>
      {depots.isError && <AlerteErreur erreur={depots.error} />}
      {depots.isSuccess && depots.data.elements.length > 0 && (
        <>
          <div className="defilement-horizontal" role="region" aria-labelledby="depots-liste-titre" tabIndex={REGION_DEFILANTE_FOCALISABLE}>
            <table>
              <caption>{t("intervention.depots.liste.tableau")}</caption>
              <thead>
                <tr>
                  {COLONNES.map((colonne) => <th key={colonne} scope="col">{t(`intervention.depots.colonnes.${colonne}`)}</th>)}
                </tr>
              </thead>
              <tbody>{depots.data.elements.map((depot) => <LigneDepot key={depot.id} depot={depot} />)}</tbody>
            </table>
          </div>
          <Pagination page={depots.data.page} totalPages={depots.data.totalPages} onChanger={setPage} />
        </>
      )}
    </section>
  );
}

/**
 * Dépôt des notes au dossier de l'usager (VM-13c, EF-14, DV-2.13, ADR 0060) : la stratégie de l'organisme et le suivi des dépôts,
 * administrés avec les interfaces de l'établissement.
 */
export function PageDepotsNotes() {
  const { t } = useTranslation();
  const parametres = useParametresDepot();
  return (
    <main>
      <h1>{t("intervention.depots.titre")}</h1>
      <p>{t("intervention.depots.explication")}</p>
      <section aria-labelledby="depots-strategie-titre">
        <h2 id="depots-strategie-titre">{t("intervention.depots.strategie.titre")}</h2>
        {parametres.isPending && <p role="status">{t("commun.chargement")}</p>}
        {parametres.isError && <AlerteErreur erreur={parametres.error} />}
        {parametres.isSuccess && <Strategie parametres={parametres.data} />}
      </section>
      <Depots />
    </main>
  );
}
