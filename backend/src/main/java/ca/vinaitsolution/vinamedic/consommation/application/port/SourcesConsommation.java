package ca.vinaitsolution.vinamedic.consommation.application.port;

import ca.vinaitsolution.vinamedic.consommation.domaine.port.ConversionUniteRepository;
import ca.vinaitsolution.vinamedic.parcours.application.port.PresencesUnites;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AdministrationsAntimicrobiens;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.CatalogueDdd;

/** Ports lus par le calcul de la consommation (séquence S3) : référentiel et DDD, administrations, présences, conversions. */
public interface SourcesConsommation {

    CatalogueDdd catalogue();

    AdministrationsAntimicrobiens administrations();

    PresencesUnites presences();

    ConversionUniteRepository conversions();
}
