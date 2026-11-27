import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useChargerLot } from "../../application/cas-utilisation/useCommandesIntegration";
import { useConnecteurs, useLotsMigration } from "../../application/cas-utilisation/useLecturesIntegration";
import { RapportLot } from "../composant/RapportLot";
import { TableauLots } from "../composant/TableauLots";

/** Texte du fichier choisi dans le champ ; aucun fichier : texte vide (le serveur refuse alors un lot vide). */
function lireTexte(champ: Element | RadioNodeList | null): Promise<string> {
  const fichier = champ instanceof HTMLInputElement ? champ.files?.item(0) : null;
  return fichier == null ? Promise.resolve("") : fichier.text();
}

/** Chargement d'un fichier de lot : connecteur actif et fichier de messages HL7, lu dans le navigateur puis transmis. */
function ChargementLot() {
  const { t } = useTranslation();
  const connecteurs = useConnecteurs();
  const charger = useChargerLot();
  const erreurContenu = charger.error instanceof ErreurApi ? charger.error.erreurDuChamp("contenu") : undefined;
  const soumettre = async (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    const contenu = await lireTexte(evenement.currentTarget.elements.namedItem("fichier"));
    charger.mutate({ connecteur: valeurDuChamp(donnees, "connecteur"), contenu });
  };
  return (
    <>
      <form onSubmit={(evenement) => { void soumettre(evenement); }} noValidate aria-label={t("integration.migration.charger")}>
        <ChampSelection libelle={t("integration.migration.connecteur")} nom="connecteur" erreur={charger.error}
          options={(connecteurs.data ?? []).filter((connecteur) => connecteur.estActif).map((connecteur) =>
            ({ valeur: connecteur.code, libelle: `${connecteur.code} — ${connecteur.nom}` }))} />
        <div className="champ">
          <label htmlFor="fichier-lot">{t("integration.migration.fichier")}</label>
          <p id="aide-fichier-lot">{t("integration.migration.aideFichier")}</p>
          <input id="fichier-lot" name="fichier" type="file" accept=".hl7,.txt,text/plain" aria-invalid={erreurContenu !== undefined}
            aria-describedby={erreurContenu === undefined ? "aide-fichier-lot" : "aide-fichier-lot erreur-fichier-lot"} />
          {erreurContenu !== undefined && <p id="erreur-fichier-lot" className="erreur-champ">{t(`commun.erreur.${erreurContenu}`)}</p>}
        </div>
        <button type="submit" className="principal" disabled={charger.isPending}>{t("integration.migration.charger")}</button>
      </form>
      {charger.isError && <AlerteErreur erreur={charger.error} />}
      {charger.data !== undefined && <RapportLot lot={charger.data} />}
    </>
  );
}

/** Migration des données historiques (ST-10, UI-59, ADR 0023) : lot rejoué dans la réception courante, rapports conservés. */
export function PageMigration() {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const lots = useLotsMigration(page);
  return (
    <main>
      <h1>{t("integration.migration.titre")}</h1>
      <p>{t("integration.migration.explication")}</p>
      <ChargementLot />
      <section aria-labelledby="titre-historique">
        <h2 id="titre-historique">{t("integration.migration.historique")}</h2>
        {lots.isError && <AlerteErreur erreur={lots.error} />}
        {lots.data?.total === 0 && <p>{t("integration.migration.aucun")}</p>}
        {lots.data !== undefined && lots.data.total > 0 && (
          <>
            <TableauLots lots={lots.data.elements} />
            <Pagination page={lots.data.page} totalPages={lots.data.totalPages} onChanger={setPage} />
          </>
        )}
      </section>
    </main>
  );
}
