package ca.vinaitsolution.vinamedic.rapport.infrastructure;

import ca.vinaitsolution.vinamedic.rapport.application.port.ModeleRapportLecture;
import ca.vinaitsolution.vinamedic.rapport.doublure.ModeleRapportContrat;
import ca.vinaitsolution.vinamedic.rapport.domaine.port.ModeleRapportRepository;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat des ports des modèles de rapport contre Spring Data JPA, SQL et PostgreSQL réel, rôle applicatif soumis à la RLS. */
class ModeleRapportAdaptateursTest extends IntegrationPostgres implements ModeleRapportContrat {

    @Autowired
    private ModeleRapportRepository modeles;

    @Autowired
    private ModeleRapportLecture lecture;

    @Override
    public ModeleRapportRepository modeles() {
        return modeles;
    }

    @Override
    public ModeleRapportLecture lecture() {
        return lecture;
    }
}
