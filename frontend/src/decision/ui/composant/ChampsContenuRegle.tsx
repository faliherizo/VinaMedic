import { useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import type { ContenuSaisi, Priorite, Strategie, VersionRegle } from "../../domaine/modele/Decision";
import { PREFIXE_PARAMETRE, parametresSaisis, typeDeChamp } from "../../domaine/regle/parametres";

interface Proprietes {
  readonly strategies: readonly Strategie[];
  readonly priorites: readonly Priorite[];
  readonly erreur: unknown;
  /** Version dont la saisie part (nouvelle version d'une règle) ; absente pour une nouvelle règle. */
  readonly depart: VersionRegle | undefined;
  readonly onStrategie: (strategie: Strategie | undefined) => void;
}

/** Valeurs à l'ouverture : celles de la version de départ, sinon vides (délai de 7 jours, règle active). */
interface Initiales {
  readonly strategie: string;
  readonly parametres: Readonly<Record<string, string>>;
  readonly priorite: string;
  readonly suggestionFrancais: string;
  readonly suggestionAnglais: string;
  readonly delai: string;
  readonly estActive: boolean;
}

function initiales(depart: VersionRegle | undefined): Initiales {
  if (depart === undefined) {
    return { strategie: "", parametres: {}, priorite: "", suggestionFrancais: "", suggestionAnglais: "", delai: "7", estActive: true };
  }
  return { strategie: depart.strategie, parametres: depart.parametres, priorite: depart.priorite,
    suggestionFrancais: depart.suggestion["fr-CA"] ?? "", suggestionAnglais: depart.suggestion["en-CA"] ?? "",
    delai: String(depart.delaiRearmementJours), estActive: depart.estActive };
}

/** Contenu saisi d'un brouillon, lu du formulaire soumis ; les paramètres sont ceux de la stratégie choisie. */
export function lireContenu(formulaire: FormData, strategie: Strategie | undefined): ContenuSaisi {
  return { strategie: valeurDuChamp(formulaire, "strategie"), parametres: parametresSaisis(strategie, (nom) => valeurDuChamp(formulaire, nom)),
    priorite: valeurDuChamp(formulaire, "priorite"), effetDu: valeurDuChamp(formulaire, "effetDu"),
    suggestionFrancais: valeurDuChamp(formulaire, "suggestion"), suggestionAnglais: valeurDuChamp(formulaire, "suggestionAnglais"),
    delaiRearmementJours: valeurDuChamp(formulaire, "delaiRearmementJours"), estActive: formulaire.get("estActive") !== null };
}

/** Paramètres déclarés par la stratégie choisie : un champ par paramètre, erreur du serveur au chemin `parametres.<nom>`. */
function ChampsParametres({ strategie, erreur, valeurs }: { readonly strategie: Strategie; readonly erreur: unknown;
  readonly valeurs: Readonly<Record<string, string>>; }) {
  const { t } = useTranslation();
  return (
    <fieldset>
      <legend>{t("decision.redaction.parametres")}</legend>
      {strategie.parametres.map((parametre) => {
        const libelle = t(`decision.parametre.${parametre.nom}`);
        return (
          <ChampFormulaire key={`${strategie.code}-${parametre.nom}`} nom={`${PREFIXE_PARAMETRE}${parametre.nom}`} erreur={erreur}
            libelle={parametre.estObligatoire ? t("decision.parametre.obligatoire", { libelle }) : libelle} type={typeDeChamp(parametre)}
            valeurInitiale={valeurs[parametre.nom] ?? ""} />
        );
      })}
    </fieldset>
  );
}

/** Choix de la stratégie : ses paramètres apparaissent dès qu'elle est choisie. */
function ChampStrategie({ strategies, code, erreur, onChoisir }: { readonly strategies: readonly Strategie[]; readonly code: string;
  readonly erreur: unknown; readonly onChoisir: (code: string) => void; }) {
  const { t } = useTranslation();
  const id = useId();
  const codeErreur = erreur instanceof ErreurApi ? erreur.erreurDuChamp("strategie") : undefined;
  return (
    <div className="champ">
      <label htmlFor={id}>{t("decision.redaction.strategie")}</label>
      <select id={id} name="strategie" value={code} aria-invalid={codeErreur !== undefined}
        aria-describedby={codeErreur === undefined ? undefined : `${id}-erreur`} onChange={(evenement) => onChoisir(evenement.target.value)}>
        <option value="">{t("decision.redaction.choisirStrategie")}</option>
        {strategies.map((strategie) => <option key={strategie.code} value={strategie.code}>{t(`decision.strategie.${strategie.code}`)}</option>)}
      </select>
      {codeErreur !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${codeErreur}`)}</p>}
    </div>
  );
}

/**
 * Champs d'une version de règle (EF-23) : stratégie (ses paramètres apparaissent à son choix), priorité de l'échelle du tenant,
 * date d'effet, suggestion bilingue, délai de réarmement, activité.
 */
export function ChampsContenuRegle({ strategies, priorites, erreur, depart, onStrategie }: Proprietes) {
  const { t, i18n } = useTranslation();
  const idActive = useId();
  const valeurs = initiales(depart);
  const [code, setCode] = useState(valeurs.strategie);
  const choisie = strategies.find((strategie) => strategie.code === code);
  const choisir = (nouveau: string) => {
    setCode(nouveau);
    onStrategie(strategies.find((strategie) => strategie.code === nouveau));
  };
  return (
    <>
      <ChampStrategie strategies={strategies} code={code} erreur={erreur} onChoisir={choisir} />
      {choisie !== undefined && <ChampsParametres strategie={choisie} erreur={erreur}
        valeurs={choisie.code === valeurs.strategie ? valeurs.parametres : {}} />}
      <ChampSelection libelle={t("decision.redaction.priorite")} nom="priorite" erreur={erreur} optionVide={t("decision.redaction.choisirPriorite")}
        valeurInitiale={valeurs.priorite} options={priorites.map((priorite) => ({ valeur: priorite.code,
          libelle: t("decision.alertes.rang", { rang: priorite.rang, libelle: libelleTraduit(priorite.libelles, i18n.language, priorite.code) }) }))} />
      <ChampFormulaire libelle={t("decision.redaction.effetDu")} nom="effetDu" type="date" erreur={erreur} />
      <ChampFormulaire libelle={t("decision.redaction.suggestionFrancais")} nom="suggestion" erreur={erreur}
        valeurInitiale={valeurs.suggestionFrancais} />
      <ChampFormulaire libelle={t("decision.redaction.suggestionAnglais")} nom="suggestionAnglais" erreur={erreur}
        valeurInitiale={valeurs.suggestionAnglais} />
      <ChampFormulaire libelle={t("decision.redaction.delai")} nom="delaiRearmementJours" type="number" erreur={erreur}
        valeurInitiale={valeurs.delai} />
      <div className="champ champ-case">
        <input id={idActive} type="checkbox" name="estActive" defaultChecked={valeurs.estActive} />
        <label htmlFor={idActive}>{t("decision.redaction.estActive")}</label>
      </div>
    </>
  );
}
