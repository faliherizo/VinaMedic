package ca.vinaitsolution.vinamedic.consommation.infrastructure.sources.adaptateur;

import ca.vinaitsolution.vinamedic.consommation.application.port.SourcesConsommation;
import ca.vinaitsolution.vinamedic.consommation.domaine.port.ConversionUniteRepository;
import ca.vinaitsolution.vinamedic.parcours.application.port.PresencesUnites;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AdministrationsAntimicrobiens;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.CatalogueDdd;

/** Les ports fournisseurs publiés par pharmacie et parcours, et les conversions du module, réunis pour le calcul. */
public record SourcesConsommationAdaptateur(CatalogueDdd catalogue, AdministrationsAntimicrobiens administrations,
                                            PresencesUnites presences, ConversionUniteRepository conversions)
        implements SourcesConsommation {
}
