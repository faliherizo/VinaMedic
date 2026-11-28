package ca.vinaitsolution.vinamedic.laboratoire.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.CataloguesLaboratoire;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.HistoriqueResultats;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.entite.ParametresLaboratoire;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.entite.Resultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.port.ParametresLaboratoireRepository;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.port.ResultatRepository;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.CodesObservation;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.laboratoire.doublure.LaboratoireFabrique;
import ca.vinaitsolution.vinamedic.laboratoire.doublure.PortsPubliesVm05Contrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Contrat des lectures publiées pour VM-05 contre les adaptateurs du laboratoire et PostgreSQL réel (RLS forcée). */
class PortsPubliesVm05AdaptateursTest extends IntegrationPostgres implements PortsPubliesVm05Contrat {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

    @Autowired
    private HistoriqueResultats historique;

    @Autowired
    private CataloguesLaboratoire catalogues;

    @Autowired
    private ResultatRepository resultats;

    @Autowired
    private ParametresLaboratoireRepository parametres;

    @Override
    public HistoriqueResultats historique() {
        return historique;
    }

    @Override
    public CataloguesLaboratoire catalogues() {
        return catalogues;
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
        Resultat resultat = LaboratoireFabrique.resultat(locataire, new PatientRef(UUID.randomUUID()), identifiantSource);
        resultats.ajouter(resultat);
        return resultat.id().valeur();
    }

    @Override
    public void designer(List<String> codes) {
        parametres.enregistrer(new ParametresLaboratoire(locataire, new ParametresLaboratoire.Designation(Optional.empty(),
                Optional.empty(), new CodesObservation(codes))));
    }
}
