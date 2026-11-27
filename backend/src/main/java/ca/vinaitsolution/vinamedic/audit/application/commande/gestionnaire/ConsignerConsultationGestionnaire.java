package ca.vinaitsolution.vinamedic.audit.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.audit.application.commande.ConsignerConsultationCommande;
import ca.vinaitsolution.vinamedic.audit.domaine.entite.ConsultationSensible;
import ca.vinaitsolution.vinamedic.audit.domaine.port.ConsultationSensibleRepository;
import ca.vinaitsolution.vinamedic.audit.domaine.valeur.Consultation;
import ca.vinaitsolution.vinamedic.audit.domaine.valeur.ConsultationSensibleId;
import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinamedic.audit.domaine.evenement.ConsultationConsignee;

/** Consigne une consultation sensible, horodatée par l'horloge de la plateforme (jamais par le demandeur), puis l'annonce (ST-12 a). */
public class ConsignerConsultationGestionnaire {

    private final ConsultationSensibleRepository journal;
    private final GenerateurIdentifiant generateur;
    private final Horloge horloge;
    private final PublicateurEvenements publicateur;

    public ConsignerConsultationGestionnaire(ConsultationSensibleRepository journal, GenerateurIdentifiant generateur,
                                             Horloge horloge, PublicateurEvenements publicateur) {
        this.journal = journal;
        this.generateur = generateur;
        this.horloge = horloge;
        this.publicateur = publicateur;
    }

    public void traiter(ConsignerConsultationCommande commande) {
        ConsignerConsultationCommande.Objet objet = commande.objet();
        journal.ajouter(new ConsultationSensible(new ConsultationSensibleId(generateur.nouveau()), commande.locataire(),
                commande.acteur(), new Consultation(objet.nature(), objet.patient(), objet.element(), commande.motif(),
                        horloge.maintenant())));
        publicateur.publier(new ConsultationConsignee(commande.locataire(), commande.acteur().sujet(), objet.nature().name(), objet.patient()));
    }
}
