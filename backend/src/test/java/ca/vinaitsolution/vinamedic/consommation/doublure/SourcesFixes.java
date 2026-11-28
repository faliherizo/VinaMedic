package ca.vinaitsolution.vinamedic.consommation.doublure;

import ca.vinaitsolution.vinamedic.consommation.application.port.SourcesConsommation;
import ca.vinaitsolution.vinamedic.consommation.application.port.ConversionUniteLecture;
import ca.vinaitsolution.vinamedic.parcours.application.port.PresencesUnites;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AdministrationsAntimicrobiens;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.CatalogueDdd;

/** Sources du calcul composées de doublures. */
public record SourcesFixes(CatalogueDdd catalogue, AdministrationsAntimicrobiens administrations, PresencesUnites presences,
                           ConversionUniteLecture conversions) implements SourcesConsommation {
}
