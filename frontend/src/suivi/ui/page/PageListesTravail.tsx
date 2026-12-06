import { type SyntheticEvent, useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useEnregistrerFichier } from "../../../commun/ui/composant/useEnregistrerFichier";
import { useExporterListe } from "../../application/cas-utilisation/useEcrireListesTravail";
import { useListe, useListes, useOptionsListes, useUsagersListe } from "../../application/cas-utilisation/useListesTravail";
import type { CriteresListe, ListeTravail, UniteProposee, UsagerListe } from "../../domaine/modele/ListesTravail";
import { cibleDeLaPortee, CRITERES_PAR_DEFAUT, trierPar } from "../../domaine/regle/listesTravail";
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

/** Filtre par motif d'admission (code PV2-3, VM-19) : un refus de l'API est affiché sous le champ et dit quoi corriger. */
function FiltreMotif({ criteres, erreur, onCriteres }: { readonly criteres: CriteresListe; readonly erreur: unknown;
  readonly onCriteres: (criteres: CriteresListe) => void }) {
  const { t } = useTranslation();
  const filtrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    onCriteres({ ...criteres, motif: valeurDuChamp(new FormData(evenement.currentTarget), "motif").trim() });
  };
  return (
    <form role="search" aria-label={t("listesTravail.filtreMotif")} onSubmit={filtrer} noValidate className="filtre-motif">
      <ChampFormulaire libelle={t("listesTravail.motif")} nom="motif" erreur={erreur} aide={t("listesTravail.aideMotif")}
        valeurInitiale={criteres.motif} />
      <button type="submit">{t("listesTravail.filtrer")}</button>
    </form>
  );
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
      <label className="case">
        <input type="checkbox" checked={criteres.enAlerte}
          onChange={(evenement) => { onCriteres({ ...criteres, enAlerte: evenement.target.checked }); }} />
        {t("listesTravail.enAlerte")}
      </label>
      <FiltreMotif criteres={criteres} erreur={erreur} onCriteres={onCriteres} />
    </>
  );
}

/** Liste ouverte : portée, commandes, tableau trié et paginé côté serveur ; une seule région d'état, jamais remplacée (WCAG 4.1.3). */
function ListeOuverte({ liste }: { readonly liste: ListeTravail }) {
  const { t } = useTranslation();
  const [criteres, setCriteres] = useState<CriteresListe>(CRITERES_PAR_DEFAUT);
  const [page, setPage] = useState(1);
  const [action, setAction] = useState<{ readonly patient: string; readonly action: ActionUsager } | null>(null);
  const [renommage, setRenommage] = useState(false);
  const options = useOptionsListes();
  const usagers = useUsagersListe(liste.id, criteres, page);
  const unites = options.data?.unites ?? [];
  const changer = (nouveaux: CriteresListe) => { setCriteres(nouveaux); setPage(1); };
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
          <Pagination page={usagers.data.page} totalPages={usagers.data.totalPages} onChanger={setPage} />
        </>
      )}
      {action !== null && cible !== undefined && <ModaleEntreeListe liste={liste.id} usager={cible} action={action.action}
        onFermer={() => { setAction(null); }} />}
      {renommage && <ModaleRenommerListe liste={liste} onFermer={() => { setRenommage(false); }} />}
    </section>
  );
}

function ListeChoisie({ id }: { readonly id: string }) {
  const liste = useListe(id);
  if (liste.isError) return <AlerteErreur erreur={liste.error} />;
  return liste.data === undefined ? null : <ListeOuverte key={liste.data.id} liste={liste.data} />;
}

/**
 * Listes de travail (VM-09, EF-09, EF-17) : le pharmacien ouvre la liste de son unité, de sa spécialité ou une liste personnelle,
 * voit ses usagers localisés depuis l'ADT et ceux en alerte, les trie, les annote ou les retire, et exporte la liste vers Excel.
 */
export function PageListesTravail() {
  const { t } = useTranslation();
  const [choisie, setChoisie] = useState<string | null>(null);
  const [creation, setCreation] = useState(false);
  return (
    <main>
      <h1>{t("listesTravail.titre")}</h1>
      <p>{t("listesTravail.explication")}</p>
      <div className="actions">
        <button type="button" onClick={() => { setCreation(true); }}>{t("listesTravail.creation.ouvrir")}</button>
      </div>
      <ChoixListe choisie={choisie} onChoisir={setChoisie} />
      {choisie !== null && <ListeChoisie id={choisie} />}
      {creation && <ModaleCreationListe onFermer={() => { setCreation(false); }}
        onCree={(id) => { setCreation(false); setChoisie(id); }} />}
    </main>
  );
}
