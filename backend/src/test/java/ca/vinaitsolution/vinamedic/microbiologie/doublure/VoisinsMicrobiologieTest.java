package ca.vinaitsolution.vinamedic.microbiologie.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.CataloguesLaboratoire;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.HistoriqueResultats;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.ResultatHistoriqueVue;
import ca.vinaitsolution.vinamedic.laboratoire.doublure.PortsPubliesVm05Contrat;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Contrat des lectures publiées par le laboratoire pour VM-05 contre la doublure de la microbiologie. */
class VoisinsMicrobiologieTest implements PortsPubliesVm05Contrat {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final VoisinsMicrobiologie voisins = new VoisinsMicrobiologie(locataire);

    @Override
    public HistoriqueResultats historique() {
        return voisins;
    }

    @Override
    public CataloguesLaboratoire catalogues() {
        return voisins;
    }

    @Override
    public LocataireId tenant() {
        return locataire;
    }

    @Override
    public String systemeSource() {
        return "SIL-P";
    }

    @Override
    public UUID recevoir(String identifiantSource) {
        UUID resultat = UUID.randomUUID();
        voisins.resultat("SIL-P", identifiantSource, new ResultatHistoriqueVue(resultat, UUID.randomUUID(), Optional.empty(),
                UUID.randomUUID(), List.of(), LocalDateTime.parse("2026-11-02T07:00")));
        return resultat;
    }

    @Override
    public void designer(List<String> codes) {
        voisins.codesObservation(codes);
    }
}
