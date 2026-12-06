import { useState } from "react";
import { useTranslation } from "react-i18next";
import { useSearchParams } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useEnregistrerFichier } from "../../../commun/ui/composant/useEnregistrerFichier";
import { useExporterListe } from "../../application/cas-utilisation/useEcrireListesTravail";
import { useListe, useListes, useOptionsListes, useUsagersListe } from "../../application/cas-utilisation/useListesTravail";
import type { CriteresListe, ListeTravail, UniteProposee, UsagerListe } from "../../domaine/modele/ListesTravail";
import { adresseDeLEtat, cibleDeLaPortee, CRITERES_PAR_DEFAUT, etatDepuisAdresse, trierPar } from "../../domaine/regle/listesTravail";
import { FiltresUsagers } from "../composant/FiltresUsagers";
import { type ActionUsager, TableauUsagersListe } from "../composant/TableauUsagersListe";
import { ModaleCreationListe } from "../modale/ModaleCreationListe";
import { ModaleEntreeListe } from "../modale/ModaleEntreeListe";
import { ModaleRenommerListe } from "../modale/ModaleRenommerListe";

/** Listes de la portée, une page à la fois : chaque bouton nomme la liste qu'il ouvre (WCAG 2.4.6). */
function ChoixListe({ choisie, onChoisir }: { readonly choisie: string | null; readonly onChoisir: (id: string) => void }) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const listes = useListes(page);
  if (listes.isError) return <AlerteErreur erreur={listes.error} />;
  if (listes.data === undefined) return <p>{t("commun.chargement")}</p>;
  if (listes.data.elements.length === 0) return <p>{t("listesTravail.aucuneListe")}</p>;
  return (
    <nav aria-label={t("listesTravail.choix")}>
      <ul className="choix-listes">
        {listes.data.elements.map((liste) => (
          <li key={liste.id}>
            <button type="button" aria-pressed={liste.id === choisie} onClick={() => { onChoisir(liste.id); }}>
              {t("listesTravail.ouvrir", { nom: liste.nom })}</button>
          </li>
        ))}
      </ul>
      <Pagination page={listes.data.page} totalPages={listes.data.totalPages} onChanger={setPage} />
    </nav>
  );
}

function Portee({ liste, unites }: { readonly liste: ListeTravail; readonly unites: readonly UniteProposee[] }) {
  const { t } = useTranslation();
  const noms = new Map(unites.map((unite) => [unite.id, unite.nom]));
  return <p>{t(`listesTravail.portee.${liste.nature}`, { cible: cibleDeLaPortee(liste, noms) })}</p>;
}

function statut(usagers: ReturnType<typeof useUsagersListe>, t: ReturnType<typeof useTranslation>["t"]): string {
  if (usagers.isPending) return t("commun.chargement");
  if (usagers.isError) return "";
  if (usagers.data.total === 0) return t("listesTravail.aucunUsager");
  return t("listesTravail.nombre", { count: usagers.data.total });
}

function Commandes({ liste, criteres, erreur, onCriteres, onRenommer }: { readonly liste: ListeTravail; readonly criteres: CriteresListe;
  readonly erreur: unknown; readonly onCriteres: (criteres: CriteresListe) => void; readonly onRenommer: () => void }) {
  const { t } = useTranslation();
  const exporter = useExporterListe(liste.id);
  const enregistrer = useEnregistrerFichier();
  return (
    <>
      <div className="actions">
        <button type="button" onClick={onRenommer}>{t("listesTravail.renommer.ouvrir", { nom: liste.nom })}</button>
        <button type="button" disabled={exporter.isPending} onClick={() => { exporter.mutate(criteres, { onSuccess: enregistrer }); }}>
          {t("listesTravail.exporter")}</button>
      </div>
      {exporter.isError && <AlerteErreur erreur={exporter.error} />}
      <FiltresUsagers key={JSON.stringify(criteres)} liste={liste.id} criteres={criteres} erreur={erreur} onCriteres={onCriteres} />
    </>
  );
}

interface EtatListe {
  readonly criteres: CriteresListe;
  readonly page: number;
  readonly onEtat: (criteres: CriteresListe, page: number) => void;
}

/**
 * Liste ouverte : portée, commandes, tableau trié et paginé côté serveur ; tri, filtres et page portés par l'adresse (VM-26) ; une
 * seule région d'état, jamais remplacée (WCAG 4.1.3).
 */
function ListeOuverte({ liste, criteres, page, onEtat }: { readonly liste: ListeTravail } & EtatListe) {
  const { t } = useTranslation();
  const [action, setAction] = useState<{ readonly patient: string; readonly action: ActionUsager } | null>(null);
  const [renommage, setRenommage] = useState(false);
  const options = useOptionsListes();
  const usagers = useUsagersListe(liste.id, criteres, page);
  const unites = options.data?.unites ?? [];
  const changer = (nouveaux: CriteresListe) => { onEtat(nouveaux, 1); };
  const cible: UsagerListe | undefined = usagers.data?.elements.find((usager) => usager.patientId === action?.patient);
  return (
    <section aria-labelledby="titre-liste-ouverte">
      <h2 id="titre-liste-ouverte">{liste.nom}</h2>
      <Portee liste={liste} unites={unites} />
      <Commandes liste={liste} criteres={criteres} erreur={usagers.error} onCriteres={changer} onRenommer={() => { setRenommage(true); }} />
      <p role="status">{statut(usagers, t)}</p>
      {usagers.isError && <AlerteErreur erreur={usagers.error} />}
      {usagers.data !== undefined && usagers.data.elements.length > 0 && (
        <>
          <TableauUsagersListe usagers={usagers.data.elements} criteres={criteres} unites={unites}
            onTrier={(champ) => { changer(trierPar(criteres, champ)); }}
            onAction={(usager, nature) => { setAction({ patient: usager.patientId, action: nature }); }} />
          <Pagination page={usagers.data.page} totalPages={usagers.data.totalPages} onChanger={(nouvelle) => { onEtat(criteres, nouvelle); }} />
        </>
      )}
      {action !== null && cible !== undefined && <ModaleEntreeListe liste={liste.id} usager={cible} action={action.action}
        onFermer={() => { setAction(null); }} />}
      {renommage && <ModaleRenommerListe liste={liste} onFermer={() => { setRenommage(false); }} />}
    </section>
  );
}

function ListeChoisie({ id, ...etat }: { readonly id: string } & EtatListe) {
  const liste = useListe(id);
  if (liste.isError) return <AlerteErreur erreur={liste.error} />;
  return liste.data === undefined ? null : <ListeOuverte key={liste.data.id} liste={liste.data} {...etat} />;
}

/** Liste ouverte, tri, filtres et page portés par l'adresse : un rechargement ou un lien partagé rend la même liste (VM-26). */
function useEtatDeLAdresse() {
  const [adresse, setAdresse] = useSearchParams();
  const { liste, criteres, page } = etatDepuisAdresse(adresse);
  return { choisie: liste, criteres, page,
    choisir: (id: string) => { setAdresse(adresseDeLEtat(id, CRITERES_PAR_DEFAUT, 1)); },
    changer: (nouveaux: CriteresListe, nouvellePage: number) => { setAdresse(adresseDeLEtat(liste, nouveaux, nouvellePage)); } };
}

/**
 * Listes de travail (VM-09, EF-09, EF-17) : le pharmacien ouvre la liste de son unité, de sa spécialité ou une liste personnelle,
 * voit ses usagers localisés depuis l'ADT et ceux en alerte, les filtre et les trie, les annote ou les retire, et exporte la liste
 * vers Excel.
 */
export function PageListesTravail() {
  const { t } = useTranslation();
  const { choisie, criteres, page, choisir, changer } = useEtatDeLAdresse();
  const [creation, setCreation] = useState(false);
  return (
    <main>
      <h1>{t("listesTravail.titre")}</h1>
      <p>{t("listesTravail.explication")}</p>
      <div className="actions">
        <button type="button" onClick={() => { setCreation(true); }}>{t("listesTravail.creation.ouvrir")}</button>
      </div>
      <ChoixListe choisie={choisie} onChoisir={choisir} />
      {choisie !== null && <ListeChoisie id={choisie} criteres={criteres} page={page} onEtat={changer} />}
      {creation && <ModaleCreationListe onFermer={() => { setCreation(false); }}
        onCree={(id) => { setCreation(false); choisir(id); }} />}
    </main>
  );
}
