import { renderHook } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { useOrganisationGateway } from "../organisation/application/cas-utilisation/useOrganisationGateway";
import { usePatientGateway } from "../patient/application/cas-utilisation/usePatientGateway";
import { useIntegrationGateway } from "../integration/application/cas-utilisation/useIntegrationGateway";
import { useLaboratoireGateway } from "../laboratoire/application/cas-utilisation/useLaboratoireGateway";
import { usePharmacieGateway } from "../pharmacie/application/cas-utilisation/usePharmacieGateway";
import { useMicrobiologieGateway } from "../microbiologie/application/cas-utilisation/useMicrobiologieGateway";
import { useConsommationGateway } from "../consommation/application/cas-utilisation/useConsommationGateway";
import { useSuiviGateway } from "../suivi/application/cas-utilisation/useSuiviGateway";
import { useListesTravailGateway } from "../suivi/application/cas-utilisation/useListesTravailGateway";
import { useDecisionGateway } from "../decision/application/cas-utilisation/useDecisionGateway";
import { useInterventionGateway } from "../intervention/application/cas-utilisation/useInterventionGateway";
import { useNotesGateway } from "../intervention/application/cas-utilisation/useNotesGateway";
import { useRapportGateway } from "../rapport/application/cas-utilisation/useRapportGateway";
import { useParcoursGateway } from "../parcours/application/cas-utilisation/useParcoursGateway";
import { useConfigurationGateway } from "../configuration/application/cas-utilisation/useConfigurationGateway";
import { useAuditGateway } from "../audit/application/cas-utilisation/useAuditGateway";
import { useAccesGateway } from "../identite/application/cas-utilisation/useAccesGateway";
import { useJournalAccesGateway } from "../identite/application/cas-utilisation/useJournalAccesGateway";
import { useCataloguesGateway } from "../referentiel/application/cas-utilisation/useCataloguesGateway";
import { useTypesIdentifiantGateway } from "../referentiel/application/cas-utilisation/useTypesIdentifiantGateway";
import { useIncidentGateway } from "../incident/application/cas-utilisation/useIncidentGateway";
import { usePlateformeGateway } from "../locataire/application/cas-utilisation/usePlateformeGateway";
import { usePortabiliteGateway } from "../portabilite/application/cas-utilisation/usePortabiliteGateway";
import { useRetentionGateway } from "../retention/application/cas-utilisation/useRetentionGateway";
import { useConnexionGateway } from "../identite/application/cas-utilisation/useConnexionGateway";
import { useConnexionLocaleGateway } from "../identite/application/cas-utilisation/useConnexionLocaleGateway";
import { useFournisseurIdentite } from "../identite/application/cas-utilisation/useFournisseurIdentite";
import { useConnexionAnnuaireGateway } from "../identite/application/cas-utilisation/useConnexionAnnuaireGateway";
import { useSecondFacteurGateway } from "../identite/application/cas-utilisation/useSecondFacteurGateway";
import { useAnnuaireGateway } from "../identite/application/cas-utilisation/useAnnuaireGateway";
import { useNotificationGateway } from "../notification/application/cas-utilisation/useNotificationGateway";
import { useSession } from "../commun/application/cas-utilisation/useSession";

describe("contextes de composition", () => {
  it.each([["session", useSession], ["patients", usePatientGateway], ["types d'identifiant", useTypesIdentifiantGateway],
    ["organisation", useOrganisationGateway], ["catalogues", useCataloguesGateway], ["accès", useAccesGateway], ["journal des accès", useJournalAccesGateway],
    ["intégration", useIntegrationGateway], ["laboratoire", useLaboratoireGateway], ["pharmacie", usePharmacieGateway], ["parcours", useParcoursGateway], ["microbiologie", useMicrobiologieGateway], ["consommation", useConsommationGateway], ["suivi", useSuiviGateway], ["listes de travail", useListesTravailGateway], ["décision", useDecisionGateway], ["intervention", useInterventionGateway], ["notes", useNotesGateway], ["rapport", useRapportGateway], ["audit", useAuditGateway], ["configuration", useConfigurationGateway],
    ["notification", useNotificationGateway], ["retention", useRetentionGateway], ["portabilite", usePortabiliteGateway], ["plateforme", usePlateformeGateway], ["incident", useIncidentGateway],
    ["connexion", useConnexionGateway], ["connexion locale", useConnexionLocaleGateway], ["fournisseur d'identité", useFournisseurIdentite],
    ["connexion par l'annuaire", useConnexionAnnuaireGateway], ["second facteur", useSecondFacteurGateway], ["annuaire", useAnnuaireGateway]])(
    "signale l'absence du fournisseur %s", (_nom, crochet: () => unknown) => {
      // Act & Assert
      expect(() => renderHook(crochet)).toThrow(/absent/);
    });
});
