import { useState } from "react";
import { useTranslation } from "react-i18next";
import { useParams } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useEcrireListesTravail } from "../../application/cas-utilisation/useEcrireListesTravail";
import { useSuiviUsager } from "../../application/cas-utilisation/useListesTravail";
import type { SuiviUsager } from "../../domaine/modele/ListesTravail";
import { DialogueAjoutListe } from "./DialogueAjoutListe";
import { DialogueTransfertSuivi } from "./DialogueTransfertSuivi";

interface Proprietes {
  /** `suivi.listes-travail.gerer` : ajout de l'usager à une liste. */
  readonly peutGerer: boolean;
  /** `suivi.suivis.transferer` : prise en charge et transfert du suivi. */
  readonly peutTransferer: boolean;
}

function Responsable({ suivi }: { readonly suivi: SuiviUsager }) {
  const { t, i18n } = useTranslation();
  if (!suivi.estSuivi || suivi.responsable === null) return <p>{t("listesTravail.suivi.personne")}</p>;
  const depuis = suivi.depuis === null ? "" : new Intl.DateTimeFormat(i18n.language, { dateStyle: "long" }).format(new Date(suivi.depuis));
  return <p>{t(suivi.estMoi ? "listesTravail.suivi.parMoi" : "listesTravail.suivi.par", { responsable: suivi.responsable, date: depuis })}</p>;
}

type Dialogue = "transfert" | "ajout" | null;

function Commandes({ patient, suivi, peutGerer, peutTransferer, onOuvrir }: Proprietes & { readonly patient: string;
  readonly suivi: SuiviUsager; readonly onOuvrir: (dialogue: Dialogue) => void }) {
  const { t } = useTranslation();
  const priseEnCharge = useEcrireListesTravail((gateway) => gateway.prendreEnCharge(patient, null));
  return (
    <>
      {priseEnCharge.isError && <AlerteErreur erreur={priseEnCharge.error} />}
      <div className="actions">
        {peutTransferer && !suivi.estSuivi && <button type="button" disabled={priseEnCharge.isPending}
          onClick={() => { priseEnCharge.mutate(undefined); }}>{t("listesTravail.suivi.prendre")}</button>}
        {peutTransferer && <button type="button" onClick={() => { onOuvrir("transfert"); }}>
          {t(suivi.estSuivi ? "listesTravail.suivi.transferer" : "listesTravail.suivi.confier")}</button>}
        {peutGerer && <button type="button" onClick={() => { onOuvrir("ajout"); }}>{t("listesTravail.ajout.ouvrir")}</button>}
      </div>
    </>
  );
}

/**
 * Suivi de l'usager sur sa fiche (VM-09, EF-17) : responsable et depuis quand, prise en charge, transfert à une personne habilitée
 * (journalisé par le serveur), ajout à une liste de travail. Le message d'ajout réussi est annoncé sans déplacer le focus.
 */
export function SectionSuiviUsager({ peutGerer, peutTransferer }: Proprietes) {
  const { t } = useTranslation();
  const { id = "" } = useParams();
  const suivi = useSuiviUsager(id);
  const [dialogue, setDialogue] = useState<Dialogue>(null);
  const [ajoute, setAjoute] = useState(false);
  return (
    <section aria-labelledby="titre-suivi-usager">
      <h3 id="titre-suivi-usager">{t("listesTravail.suivi.titre")}</h3>
      <div role="status">{suivi.isPending ? t("commun.chargement") : ""}{ajoute && <p>{t("listesTravail.ajout.reussi")}</p>}</div>
      {suivi.isError && <AlerteErreur erreur={suivi.error} />}
      {suivi.data !== undefined && (
        <>
          <Responsable suivi={suivi.data} />
          <Commandes patient={id} suivi={suivi.data} peutGerer={peutGerer} peutTransferer={peutTransferer}
            onOuvrir={(choisi) => { setAjoute(false); setDialogue(choisi); }} />
          {dialogue === "transfert" && <DialogueTransfertSuivi patient={id} suivi={suivi.data} onFermer={() => { setDialogue(null); }} />}
        </>
      )}
      {dialogue === "ajout" && <DialogueAjoutListe patient={id} onFermer={() => { setDialogue(null); }}
        onAjoute={() => { setDialogue(null); setAjoute(true); }} />}
    </section>
  );
}
