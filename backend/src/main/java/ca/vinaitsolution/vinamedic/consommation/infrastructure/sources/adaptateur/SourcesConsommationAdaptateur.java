package ca.vinaitsolution.vinamedic.consommation.infrastructure.sources.adaptateur;

import ca.vinaitsolution.vinamedic.consommation.application.port.ConversionUniteLecture;
import ca.vinaitsolution.vinamedic.consommation.application.port.SourcesConsommation;
import ca.vinaitsolution.vinamedic.parcours.application.port.PresencesUnites;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AdministrationsAntimicrobiens;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.CatalogueDdd;

/** Les ports fournisseurs publiés par pharmacie et parcours, et la lecture des conversions du module, réunis pour le calcul. */
public record SourcesConsommationAdaptateur(CatalogueDdd catalogue, AdministrationsAntimicrobiens administrations,
                                            PresencesUnites presences, ConversionUniteLecture conversions)
        implements SourcesConsommation {
}
