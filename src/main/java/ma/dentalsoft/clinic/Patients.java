package ma.dentalsoft.clinic;

import java.util.*;
import java.math.*;
import java.time.*;
import static ma.dentalsoft.clinic.Contracts.*;

public final class Patients implements ModuleService {
    private static final String FICHE="nom;prenom;date_naissance;sexe?;cin?;passeport?;telephone?;email?;adresse?;assurance?";
    private static final String ACCOUNT="login;nom;prenom;email?;role_code=ADMINISTRATEUR,MEDECIN,SECRETAIRE,ADMINISTRATEUR+MEDECIN,ADMINISTRATEUR+SECRETAIRE,MEDECIN+SECRETAIRE,ADMINISTRATEUR+MEDECIN+SECRETAIRE";
    public List<Page> pages(){
        return List.of(
          page("Comptes",A,"SELECT u.id,login,nom,prenom,email,GROUP_CONCAT(role_code ORDER BY role_code SEPARATOR '+') role_code,actif FROM utilisateur u JOIN utilisateur_role ur ON ur.utilisateur_id=u.id GROUP BY u.id,login,nom,prenom,email,actif ORDER BY u.id",
            add("Créer",A,ACCOUNT+";Secret initial",this::createAccount),
            on("Modifier",A,ACCOUNT,this::updateAccount),
            on("Activer / désactiver",A,"",(r,u,i)->{
                protectSelf(r,u,i);r.update("UPDATE utilisateur SET actif=NOT actif WHERE id=?",i.id());return done();
            })),
          page("Cabinet",A,"SELECT id,nom,adresse,telephone,email,logo_path FROM cabinet",
            on("Modifier",A,"nom;adresse?;telephone?;email?;logo_path?",(r,u,i)->{
                r.update("UPDATE cabinet SET nom=?,adresse=?,telephone=?,email=?,logo_path=? WHERE id=1",i.get("nom"),i.opt("adresse"),i.opt("telephone"),i.opt("email"),i.opt("logo_path"));return done();
            })),
          page("Patients",STAFF,"SELECT p.id,p.nom,p.prenom,d.id dossier,d.medecin_id,p.telephone,p.date_naissance,p.archive,p.cin,p.passeport,p.email,p.adresse,p.assurance,p.sexe FROM patient p JOIN dossier_medical d ON d.patient_id=p.id ORDER BY p.nom,p.prenom,p.id",
            add("Inscrire",STAFF,FICHE+";medecin_id",this::register),
            on("Modifier",STAFF,FICHE,this::update),
            on("Archiver / restaurer",STAFF,"",(r,u,i)->{r.update("UPDATE patient SET archive=NOT archive WHERE id=?",i.id());return done();}),
            on("Historique",STAFF,"",(r,u,i)->{
                StringBuilder out=new StringBuilder();
                for(Row x:r.list("SELECT r.debut,r.statut FROM rdv r JOIN dossier_medical d ON d.id=r.dossier_id WHERE d.patient_id=? ORDER BY r.debut DESC",i.id()))
                    out.append(x.str("debut")).append(" • ").append(x.str("statut")).append("\n");
                Row s=r.one("SELECT * FROM v_situation_patient WHERE patient_id=?",i.id());
                return paper(r,"Patient n° "+i.id(),out+"\nFacturé • "+s.str("total_facture")+" MAD\nPayé • "+s.str("total_paye")+" MAD\nSolde • "+s.str("reste_exigible")+" MAD");
            }),
            on("Dossier",M,"",this::history)),
          page("Antécédents",M,"SELECT id,libelle,categorie,actif FROM antecedent ORDER BY id",
            add("Créer",M,"libelle;categorie",(r,u,i)->{
                r.update("INSERT INTO antecedent(libelle,categorie) VALUES(?,?)",i.get("libelle"),i.get("categorie"));return done();
            }),
            on("Modifier",M,"libelle;categorie",(r,u,i)->{
                r.update("UPDATE antecedent SET libelle=?,categorie=? WHERE id=?",i.get("libelle"),i.get("categorie"),i.id());return done();
            }),
            on("Activer / désactiver",M,"",(r,u,i)->{r.update("UPDATE antecedent SET actif=NOT actif WHERE id=?",i.id());return done();})),
          page("Risques du dossier",M,"SELECT da.dossier_id,da.antecedent_id,a.libelle,da.niveau_risque,da.commentaire,da.actif FROM dossier_antecedent da JOIN antecedent a ON a.id=da.antecedent_id ORDER BY da.dossier_id,a.id",
            add("Associer / réviser",M,"dossier_id;antecedent_id;niveau_risque=FAIBLE,MOYEN,ELEVE;commentaire?;etat=ACTIF,INACTIF",this::risk))
        );
    }
    private void assignRoles(Repository r,long id,Input i){
        String[] roles=i.get("role_code").split("[+]");
        check(roles.length>0,"Choisissez un rôle.");
        r.update("DELETE FROM utilisateur_role WHERE utilisateur_id=?",id);
        for(String role:roles){
            check(Set.of(A,M,S).contains(role),"Rôle inconnu.");
            r.update("INSERT INTO utilisateur_role VALUES(?,?)",id,role);
        }
    }
    private void protectSelf(Repository r,User u,Input i){
        check(u.id()!=i.id(),"Un administrateur ne peut pas désactiver son propre accès.");
        r.one("SELECT id FROM utilisateur WHERE id=? FOR UPDATE",i.id());
    }
    private String createAccount(Repository r,User u,Input i){
        long id=r.insert("INSERT INTO utilisateur(login,nom,prenom,email,password_hash) VALUES(?,?,?,?,?)",
            i.get("login"),i.get("nom"),i.get("prenom"),i.opt("email"),Clinic.hash(i.get("Secret initial")));
        assignRoles(r,id,i);return done();
    }
    private String updateAccount(Repository r,User u,Input i){
        protectSelf(r,u,i);
        r.update("UPDATE utilisateur SET login=?,nom=?,prenom=?,email=? WHERE id=?",i.get("login"),i.get("nom"),i.get("prenom"),i.opt("email"),i.id());
        assignRoles(r,i.id(),i);return done();
    }
    private Object[] values(Input i){
        check(!i.date("date_naissance").isAfter(LocalDate.now()),"Naissance dans le futur.");
        check(i.opt("email")==null||i.get("email").matches("[^ @]+@[^ @]+[.][^ @]+"),"Adresse e-mail invalide.");
        return new Object[]{i.get("nom"),i.get("prenom"),i.date("date_naissance"),i.opt("sexe"),i.opt("cin"),i.opt("passeport"),i.opt("telephone"),i.opt("email"),i.opt("adresse"),i.opt("assurance")};
    }
    private String register(Repository r,User u,Input i){
        long id=r.insert("INSERT INTO patient(nom,prenom,date_naissance,sexe,cin,passeport,telephone,email,adresse,assurance) VALUES(?,?,?,?,?,?,?,?,?,?)",values(i));
        int doctor=i.positive("medecin_id");
        r.one("SELECT u.id FROM utilisateur u JOIN utilisateur_role ur ON u.id=ur.utilisateur_id WHERE u.id=? AND actif=1 AND role_code='MEDECIN' FOR UPDATE",doctor);
        long dossier=r.insert("INSERT INTO dossier_medical(patient_id,medecin_id) VALUES(?,?)",id,doctor);
        return "Patient n° "+id+" • Dossier n° "+dossier;
    }
    private String update(Repository r,User u,Input i){
        Object[] data=Arrays.copyOf(values(i),11);data[10]=i.id();
        r.update("UPDATE patient SET nom=?,prenom=?,date_naissance=?,sexe=?,cin=?,passeport=?,telephone=?,email=?,adresse=?,assurance=? WHERE id=?",data);
        return done();
    }
    private String risk(Repository r,User u,Input i){
        int d=i.positive("dossier_id"),a=i.positive("antecedent_id");
        r.one("SELECT id FROM dossier_medical WHERE id=? FOR UPDATE",d);
        boolean active=i.get("etat").equals("ACTIF");
        if(active)r.one("SELECT id FROM antecedent WHERE id=? AND actif=1",a);
        if(r.list("SELECT dossier_id FROM dossier_antecedent WHERE dossier_id=? AND antecedent_id=?",d,a).isEmpty())
            r.update("INSERT INTO dossier_antecedent(dossier_id,antecedent_id) VALUES(?,?)",d,a);
        r.update("UPDATE dossier_antecedent SET niveau_risque=?,commentaire=?,actif=? WHERE dossier_id=? AND antecedent_id=?",i.get("niveau_risque"),i.opt("commentaire"),active,d,a);
        return done();
    }
    private String history(Repository r,User u,Input i){
        var patient=r.one("SELECT d.id,p.nom,p.prenom FROM dossier_medical d JOIN patient p ON d.patient_id=p.id WHERE p.id=?",i.id());
        var d=patient.str("id");
        StringBuilder body=new StringBuilder(patient.str("nom")+" "+patient.str("prenom"));
        String[] sections={"Risques actifs","Rendez-vous","Consultations","Interventions","Ordonnances","Certificats"};
        String[] queries={
          "SELECT a.libelle,h.niveau_risque,h.commentaire FROM dossier_antecedent h JOIN antecedent a ON h.antecedent_id=a.id WHERE h.actif=1 AND h.dossier_id=?",
          "SELECT debut,statut,motif FROM rdv WHERE dossier_id=? ORDER BY debut DESC",
          "SELECT id,date_consultation,statut,observation FROM consultation WHERE dossier_id=? ORDER BY date_consultation DESC",
          "SELECT consultation_id,libelle_acte_snapshot,dent,quantite FROM intervention x JOIN consultation c ON c.id=x.consultation_id WHERE c.dossier_id=?",
          "SELECT o.id,o.statut,o.date_emission FROM ordonnance o JOIN consultation c ON c.id=o.consultation_id WHERE c.dossier_id=?",
          "SELECT o.id,o.statut,o.date_debut,o.date_fin FROM certificat o JOIN consultation c ON c.id=o.consultation_id WHERE c.dossier_id=?"};
        for(int k=0;k<sections.length;k++){
            body.append("\n\n").append(sections[k]);
            for(Row x:r.list(queries[k],d))body.append("\n").append(String.join(" • ",x.values().stream().filter(Objects::nonNull).toList()));
        }
        return paper(r,"Dossier médical n° "+d,body.toString());
    }
}
