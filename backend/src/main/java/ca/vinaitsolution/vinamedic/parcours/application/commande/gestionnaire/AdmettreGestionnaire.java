package ca.vinaitsolution.vinamedic.parcours.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinamedic.parcours.application.commande.AdmettreCommande;
import ca.vinaitsolution.vinamedic.parcours.application.vue.AdmissionVue;
import ca.vinaitsolution.vinamedic.parcours.domaine.entite.Sejour;
import ca.vinaitsolution.vinamedic.parcours.domaine.evenement.MouvementEnregistre;
import ca.vinaitsolution.vinamedic.parcours.domaine.port.SejourRepository;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.CodeSource;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.ContexteSejour;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.InstallationRef;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.Mouvement;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.NumeroVisite;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.ProfilAdmission;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.SejourId;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.UniteRef;

import java.util.UUID;

/**
 * Ouvre un séjour par son admission (ST-01, A01) ; l'unicité du numéro de visite est garantie par la base. Le mouvement est publié
 * dans l'unité de travail (ST-05 : alertes porteur).
 */
public class AdmettreGestionnaire {

    private final SejourRepository sejours;
    private final GenerateurIdentifiant generateur;
    private final PublicateurEvenements publicateur;

    public AdmettreGestionnaire(SejourRepository sejours, GenerateurIdentifiant generateur, PublicateurEvenements publicateur) {
        this.sejours = sejours;
        this.generateur = generateur;
        this.publicateur = publicateur;
    }

    public SejourId traiter(AdmettreCommande commande) {
        AdmissionVue admission = commande.admission();
        Sejour sejour = Sejour.admettre(new SejourId(generateur.nouveau()), commande.locataire(),
                new ContexteSejour(new PatientRef(UUID.fromString(admission.patientId())),
                        new InstallationRef(UUID.fromString(admission.installationId())),
                        new NumeroVisite(admission.numeroVisite())),
                new Mouvement(new UniteRef(UUID.fromString(admission.uniteId())), admission.moment(), NatureMouvement.ADMISSION));
        sejour.fixerProfil(ProfilAdmission.aLAdmission(admission.profil().sexe()
                .map(code -> new CodeSource(admission.profil().systemeSource(), code)), admission.profil().naissance(), admission.moment()));
        sejours.ajouter(sejour);
        publicateur.publier(new MouvementEnregistre(commande.locataire(), new MouvementEnregistre.Sujet(
                sejour.contexte().patient().valeur(), sejour.id().valeur(), sejour.contexte().installation().valeur()),
                NatureMouvement.ADMISSION.name(), admission.moment()));
        return sejour.id();
    }
}
