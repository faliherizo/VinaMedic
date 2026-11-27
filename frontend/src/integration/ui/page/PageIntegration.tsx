import { useState } from "react";
import { useTranslation } from "react-i18next";
import { RangeeIndicateurs } from "../../../commun/ui/composant/Indicateurs";
import { IndicateurConnecteursActifs, IndicateurExceptions } from "../composant/IndicateursIntegration";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useChangerEtatConnecteur } from "../../application/cas-utilisation/useCommandesIntegration";
import { useConnecteurs, useEcouteurs, useExceptions } from "../../application/cas-utilisation/useLecturesIntegration";
import type { Connecteur, MessageEnException, ResultatRejeu } from "../../domaine/modele/Integration";
import { TableauConnecteurs } from "../composant/TableauConnecteurs";
import { TableauEcouteurs } from "../composant/TableauEcouteurs";
import { TableauExceptions } from "../composant/TableauExceptions";
import { ModaleNouveauConnecteur } from "../modale/ModaleNouveauConnecteur";
import { ModaleRejeuMessage } from "../modale/ModaleRejeuMessage";

interface Proprietes {
  /** `integration.administrer` : sans elle, le rejeu des messages en exception n'est pas proposé (le serveur refuse de toute façon). */
  readonly peutAdministrer: boolean;
}

/** Connecteurs du tenant, avec désactivation et réactivation. */
function ListeConnecteurs() {
  const { t } = useTranslation();
  const connecteurs = useConnecteurs();
  const etat = useChangerEtatConnecteur();
  if (connecteurs.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (connecteurs.isError) return <AlerteErreur erreur={connecteurs.error} />;
  if (connecteurs.data.length === 0) return <p>{t("integration.connecteurs.aucun")}</p>;
  return (
    <>
      {etat.isError && <AlerteErreur erreur={etat.error} />}
      <TableauConnecteurs connecteurs={connecteurs.data}
        onChangerEtat={(connecteur: Connecteur) => etat.mutate({ connecteur: connecteur.id, actif: !connecteur.estActif })} />
    </>
  );
}

interface ProprietesExceptions {
  /** Absent sans `integration.administrer` : le rejeu n'est pas proposé. */
  readonly onRejouer?: (message: MessageEnException) => void;
}

/** File des messages en exception, paginée côté serveur (UI-23). */
function ListeExceptions({ onRejouer }: ProprietesExceptions) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const exceptions = useExceptions(page);
  const connecteurs = useConnecteurs().data ?? [];
  if (exceptions.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (exceptions.isError) return <AlerteErreur erreur={exceptions.error} />;
  if (exceptions.data.elements.length === 0) return <p>{t("integration.exceptions.aucune")}</p>;
  return (
    <>
      <TableauExceptions messages={exceptions.data.elements} connecteurs={connecteurs} {...(onRejouer === undefined ? {} : { onRejouer })} />
      <Pagination page={exceptions.data.page} totalPages={exceptions.data.totalPages} onChanger={setPage} />
    </>
  );
}

/** Message rejoué et issue de son traitement, annoncés dans la région d'état. */
interface Rejeu {
  readonly message: MessageEnException;
  readonly resultat: ResultatRejeu;
}

/** Issue d'un rejeu, en toutes lettres ; un message resté en exception nomme son nouveau motif (VM-04, CA-5). */
function AnnonceRejeu({ rejeu }: { readonly rejeu: Rejeu | null }) {
  const { t } = useTranslation();
  const texte = () => {
    if (rejeu === null) return "";
    const { statut, motif, estDoublon } = rejeu.resultat;
    const motifTraduit = t(`commun.erreur.${motif ?? "integration.motif-inconnu"}`);
    return t(`integration.rejeu.resultat.${estDoublon ? "doublon" : statut}`, { controle: rejeu.message.controle, motif: motifTraduit });
  };
  return <p role="status">{texte()}</p>;
}

/** Messages en exception : file paginée, rejeu confirmé en modale et issue annoncée (VM-04). */
function SectionExceptions({ peutAdministrer }: Proprietes) {
  const { t } = useTranslation();
  const [aRejouer, setARejouer] = useState<MessageEnException | null>(null);
  const [rejeu, setRejeu] = useState<Rejeu | null>(null);
  const rejoue = (message: MessageEnException) => (resultat: ResultatRejeu) => { setRejeu({ message, resultat }); setARejouer(null); };
  return (
    <section aria-labelledby="titre-exceptions">
      <h2 id="titre-exceptions">{t("integration.exceptions.titre")}</h2>
      <p>{t(peutAdministrer ? "integration.exceptions.aideRejeu" : "integration.exceptions.aide")}</p>
      <AnnonceRejeu rejeu={rejeu} />
      <ListeExceptions {...(peutAdministrer ? { onRejouer: setARejouer } : {})} />
      {aRejouer !== null && <ModaleRejeuMessage message={aRejouer} onRejoue={rejoue(aRejouer)} onFermer={() => setARejouer(null)} />}
    </section>
  );
}

/** Écouteurs MLLP (ST-15, règle 11), lecture seule. */
function ListeEcouteurs() {
  const { t } = useTranslation();
  const ecouteurs = useEcouteurs();
  if (ecouteurs.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (ecouteurs.isError) return <AlerteErreur erreur={ecouteurs.error} />;
  if (ecouteurs.data.length === 0) return <p>{t("integration.ecouteurs.aucun")}</p>;
  return <TableauEcouteurs ecouteurs={ecouteurs.data} />;
}

/** Intégration des systèmes sources (ST-01, UI-29 et UI-23 ; ST-15, UI-67) : connecteurs, écouteurs MLLP et messages en exception. */
export function PageIntegration({ peutAdministrer }: Proprietes) {
  const { t } = useTranslation();
  const [estCreation, setEstCreation] = useState(false);
  return (
    <main>
      <h1>{t("integration.titre")}</h1>
      <RangeeIndicateurs libelle={t("integration.indicateur.titre")}>
        <IndicateurConnecteursActifs />
        <IndicateurExceptions />
      </RangeeIndicateurs>
      <section aria-labelledby="titre-connecteurs">
        <h2 id="titre-connecteurs">{t("integration.connecteurs.titre")}</h2>
        <button type="button" onClick={() => setEstCreation(true)}>{t("integration.connecteurs.nouveau")}</button>
        <ListeConnecteurs />
      </section>
      <section aria-labelledby="titre-ecouteurs">
        <h2 id="titre-ecouteurs">{t("integration.ecouteurs.titre")}</h2>
        <p>{t("integration.ecouteurs.aide")}</p>
        <ListeEcouteurs />
      </section>
      <SectionExceptions peutAdministrer={peutAdministrer} />
      {estCreation && <ModaleNouveauConnecteur onFermer={() => setEstCreation(false)} />}
    </main>
  );
}
