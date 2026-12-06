import { useState } from "react";
import { useTranslation } from "react-i18next";
import { useSearchParams } from "react-router";
import { enRequete, siPageSuivante, siPresent } from "../../../commun/domaine/regle/parametresUrl";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import {
  useCataloguesIntervention, useInterventions, useUnitesFiltreInterventions,
} from "../../application/cas-utilisation/useInterventions";
import type { CataloguesIntervention, FiltresInterventions, Intervention } from "../../domaine/modele/Intervention";
import { filtresInterventionsDepuisAdresse, parametresDesFiltresInterventions } from "../../domaine/regle/interventions";
import { FiltresDesInterventions } from "../composant/FiltresDesInterventions";
import { type ActionIntervention, TableauInterventions } from "../composant/TableauInterventions";
import { ModaleConsignation } from "../modale/ModaleConsignation";
import { ModaleCorrection } from "../modale/ModaleCorrection";
import { ModaleHistorique } from "../modale/ModaleHistorique";
import { ModaleSuivi } from "../modale/ModaleSuivi";

interface Proprietes {
  /** `intervention.creer` : sans elle, aucune consignation n'est proposée (le serveur refuse de toute façon). */
  readonly peutConsigner: boolean;
  /** `intervention.modifier` : suivi et correction. */
  readonly peutModifier: boolean;
}

type Ouverte = { readonly nature: "consignation"; readonly patientId: string; readonly alerteId: string | null }
  | { readonly nature: ActionIntervention; readonly intervention: Intervention };

const SANS_CATALOGUES: CataloguesIntervention = { types: [], resultats: [] };

/** Message de la région d'état : chargement, aucune intervention, nombre sur la page ; rien sur une erreur (annoncée à part). */
function statutDeLaListe(liste: ReturnType<typeof useInterventions>, t: ReturnType<typeof useTranslation>["t"]): string {
  if (liste.isPending) return t("commun.chargement");
  if (liste.isError) return "";
  if (liste.data.elements.length === 0) return t("intervention.page.aucune");
  return t("intervention.page.nombre", { count: liste.data.total });
}

interface ProprietesListe {
  readonly liste: ReturnType<typeof useInterventions>;
  readonly onPage: (page: number) => void;
  readonly peutModifier: boolean;
  readonly onAction: (intervention: Intervention, action: ActionIntervention) => void;
}

/** Liste paginée côté serveur ; une seule région `status`, présente dans tous les états (WCAG 4.1.3). */
function ListeInterventions({ liste, onPage, peutModifier, onAction }: ProprietesListe) {
  const { t } = useTranslation();
  return (
    <>
      <p role="status">{statutDeLaListe(liste, t)}</p>
      {liste.isError && <AlerteErreur erreur={liste.error} />}
      {liste.isSuccess && liste.data.elements.length > 0 && (
        <>
          <TableauInterventions interventions={liste.data.elements} peutModifier={peutModifier} onAction={onAction} />
          <Pagination page={liste.data.page} totalPages={liste.data.totalPages} onChanger={onPage} />
        </>
      )}
    </>
  );
}

function ModaleOuverte({ ouverte, catalogues, onFermer }: { readonly ouverte: Ouverte; readonly catalogues: CataloguesIntervention;
  readonly onFermer: () => void }) {
  if (ouverte.nature === "consignation") {
    return <ModaleConsignation patientId={ouverte.patientId} alerteId={ouverte.alerteId} catalogues={catalogues} onFermer={onFermer} />;
  }
  if (ouverte.nature === "suivi") return <ModaleSuivi intervention={ouverte.intervention} resultats={catalogues.resultats} onFermer={onFermer} />;
  if (ouverte.nature === "correction") return <ModaleCorrection intervention={ouverte.intervention} catalogues={catalogues} onFermer={onFermer} />;
  return <ModaleHistorique intervention={ouverte.intervention} onFermer={onFermer} />;
}

/** Consignation demandée par l'adresse (`patientId` et `alerteId`) : ouverte dès que la permission est connue, une seule fois. */
function useConsignationDemandee(peutConsigner: boolean): { readonly demandee: Ouverte | null; readonly traiter: () => void } {
  const [adresse] = useSearchParams();
  const [estTraitee, setEstTraitee] = useState(false);
  const patientId = adresse.get("patientId");
  const alerteId = adresse.get("alerteId");
  const estDemandee = !estTraitee && peutConsigner && alerteId !== null && patientId !== null;
  return { demandee: estDemandee ? { nature: "consignation", patientId, alerteId } : null, traiter: () => { setEstTraitee(true); } };
}

interface ProprietesUsager {
  readonly peutConsigner: boolean;
  readonly onTousUsagers: () => void;
  readonly onNouvelle: () => void;
}

/** Bandeau d'une liste filtrée sur un usager : retour à tous les usagers, consignation pour cet usager. */
function BandeauUsager({ peutConsigner, onTousUsagers, onNouvelle }: ProprietesUsager) {
  const { t } = useTranslation();
  return (
    <div className="actions">
      <p>{t("intervention.page.usagerFiltre")}</p>
      <button type="button" onClick={onTousUsagers}>{t("intervention.page.tousUsagers")}</button>
      {peutConsigner && <button type="button" onClick={onNouvelle}>{t("intervention.page.nouvelle")}</button>}
    </div>
  );
}

/**
 * Filtres et page portés par l'adresse (VM-26) : un rechargement ou un lien partagé rend la même liste, page comprise ; l'alerte à
 * laquelle répondre (`alerteId`) y reste tant que les filtres ne changent pas.
 */
function useFiltresDeLAdresse() {
  const [adresse, setAdresse] = useSearchParams();
  const { filtres, page } = filtresInterventionsDepuisAdresse(adresse);
  const naviguer = (nouveaux: FiltresInterventions, nouvellePage: number, alerteId: string) => {
    setAdresse(enRequete([...parametresDesFiltresInterventions(nouveaux), ...siPresent("alerteId", alerteId),
      ...siPageSuivante(nouvellePage)]));
  };
  return { filtres, page, appliquer: (nouveaux: FiltresInterventions) => { naviguer(nouveaux, 1, ""); },
    changerDePage: (nouvelle: number) => { naviguer(filtres, nouvelle, adresse.get("alerteId") ?? ""); } };
}

/**
 * Interventions du tenant (VM-12, EF-13) : liste aux filtres combinés portés par l'adresse (EF-04, VM-26), consignation, suivi
 * daté, correction motivée et historique en modales natives. L'adresse peut désigner un usager (`patientId`, fiche de l'usager) et
 * l'alerte à laquelle répondre (`alerteId`) : la consignation s'ouvre alors d'elle-même.
 */
export function PageInterventions({ peutConsigner, peutModifier }: Proprietes) {
  const { t } = useTranslation();
  const { filtres, page, appliquer, changerDePage } = useFiltresDeLAdresse();
  const liste = useInterventions(filtres, page);
  const unites = useUnitesFiltreInterventions();
  const [ouverte, setOuverte] = useState<Ouverte | null>(null);
  const consignation = useConsignationDemandee(peutConsigner);
  const affichee = ouverte ?? consignation.demandee;
  const fermer = () => { setOuverte(null); consignation.traiter(); };
  const catalogues = useCataloguesIntervention();
  const valeurs = catalogues.data ?? SANS_CATALOGUES;
  return (
    <main>
      <h1>{t("intervention.page.titre")}</h1>
      <p>{t("intervention.page.explication")}</p>
      {catalogues.isError && <AlerteErreur erreur={catalogues.error} />}
      {unites.isError && <AlerteErreur erreur={unites.error} />}
      {filtres.patientId !== "" && <BandeauUsager peutConsigner={peutConsigner} onTousUsagers={() => { appliquer({ ...filtres, patientId: "" }); }}
        onNouvelle={() => setOuverte({ nature: "consignation", patientId: filtres.patientId, alerteId: null })} />}
      <FiltresDesInterventions key={JSON.stringify(filtres)} filtres={filtres} catalogues={valeurs} unites={unites.data ?? []}
        erreur={liste.error} onAppliquer={appliquer} />
      <ListeInterventions liste={liste} onPage={changerDePage} peutModifier={peutModifier}
        onAction={(intervention, nature) => setOuverte({ nature, intervention })} />
      {affichee !== null && <ModaleOuverte ouverte={affichee} catalogues={valeurs} onFermer={fermer} />}
    </main>
  );
}
