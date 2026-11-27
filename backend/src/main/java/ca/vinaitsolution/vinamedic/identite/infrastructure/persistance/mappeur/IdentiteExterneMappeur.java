package ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.application.vue.IdentiteExterneRattacheeVue;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.IdentiteExterne;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.InvitationRattachement;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.IdentiteExterneId;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.ReferenceExterne;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.UtilisateurId;
import ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.jpa.IdentiteExterneJpa;
import ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.jpa.InvitationJpa;

/** Entités JPA ⇄ rattachements et invitations. */
public final class IdentiteExterneMappeur {

    private IdentiteExterneMappeur() {
    }

    public static IdentiteExterne identite(IdentiteExterneJpa ligne) {
        return new IdentiteExterne(new IdentiteExterneId(ligne.id()), new LocataireId(ligne.locataireId()),
                new UtilisateurId(ligne.utilisateurId()), new ReferenceExterne(ligne.emetteur(), ligne.sujetExterne()));
    }

    public static IdentiteExterneRattacheeVue vue(IdentiteExterneJpa ligne) {
        return new IdentiteExterneRattacheeVue(ligne.id(), ligne.emetteur(), ligne.sujetExterne());
    }

    public static InvitationRattachement invitation(InvitationJpa ligne) {
        return new InvitationRattachement(new LocataireId(ligne.locataireId()), new UtilisateurId(ligne.utilisateurId()),
                ligne.empreinte(), ligne.expireLe());
    }
}
