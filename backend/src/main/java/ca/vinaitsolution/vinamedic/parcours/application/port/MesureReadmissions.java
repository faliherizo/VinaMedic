package ca.vinaitsolution.vinamedic.parcours.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.application.critere.CriteresReadmission;
import ca.vinaitsolution.vinamedic.parcours.application.vue.ReadmissionVue;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;

/** Mesure des réadmissions (ST-18, comme VentilationSejours : comptes agrégés et détail paginé) : séjours index sortis dans la période et première admission ultérieure du même patient dans le délai. */
public interface MesureReadmissions {

    /** Nombre de séjours index : séjours de l'installation dont la sortie tombe dans la période. */
    long sejoursIndex(LocataireId locataire, CriteresReadmission criteres);

    /** Nombre de séjours index suivis d'une réadmission dans le délai, n'importe où dans le tenant. */
    long readmissions(LocataireId locataire, CriteresReadmission criteres);

    /** Détail des réadmissions, de la sortie la plus récente à la plus ancienne. */
    Page<ReadmissionVue> detail(LocataireId locataire, CriteresReadmission criteres);
}
