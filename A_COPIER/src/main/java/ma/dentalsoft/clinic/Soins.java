package ma.dentalsoft.clinic;

import java.util.*;
import java.math.*;
import java.time.*;
import static ma.dentalsoft.clinic.Contracts.*;

public final class Soins implements ModuleService {
    private static final String ACT="libelle;categorie?;prix_base", MED="nom;forme?", LINE="acte_id;dent?;quantite";
    private static final String RX="medicament_id;quantite;frequence;duree_jours",CERT="date_debut;date_fin;motif";
    public List<Page> pages(){
        return List.of(
          page("Consultations",M,"SELECT c.id,c.dossier_id,p.nom,p.prenom,c.medecin_id,c.rdv_id,c.date_consultation,c.statut,c.observation FROM consultation c JOIN dossier_medical d ON c.dossier_id=d.id JOIN patient p ON p.id=d.patient_id ORDER BY c.date_consultation DESC,c.id",
            add("Ouvrir",M,"dossier_id;rdv_id?;date_consultation;observation?",this::open),
            on("Modifier",M,"observation",(r,u,i)->{draft(r,u,i.id());r.update("UPDATE consultation SET observation=? WHERE id=?",i.get("observation"),i.id());return done();}),
            on("Ajouter un acte",M,LINE,(r,u,i)->intervention(r,u,i,false)),
            on("Clôturer",M,"",this::close)),
          page("Interventions",M,"SELECT id,consultation_id,acte_id,libelle_acte_snapshot,dent,quantite,prix_unitaire,quantite*prix_unitaire total FROM intervention ORDER BY consultation_id DESC,id",
            on("Modifier",M,LINE,(r,u,i)->intervention(r,u,i,true)),
            on("Retirer",M,"",(r,u,i)->{draft(r,u,parent(r,i));r.update("DELETE FROM intervention WHERE id=?",i.id());return done();})),
          page("Actes",M,"SELECT id,libelle,categorie,prix_base,actif FROM acte ORDER BY libelle,id",
            add("Créer",M,ACT,(r,u,i)->{r.update("INSERT INTO acte(libelle,categorie,prix_base) VALUES(?,?,?)",i.get("libelle"),i.opt("categorie"),i.amount("prix_base"));return done();}),
            on("Modifier",M,ACT,(r,u,i)->{r.update("UPDATE acte SET libelle=?,categorie=?,prix_base=? WHERE id=?",i.get("libelle"),i.opt("categorie"),i.amount("prix_base"),i.id());return done();}),
            on("Activer / désactiver",M,"",(r,u,i)->{r.update("UPDATE acte SET actif=NOT actif WHERE id=?",i.id());return done();})),
          page("Médicaments",M,"SELECT id,nom,forme,actif FROM medicament ORDER BY nom,id",
            add("Créer",M,MED,(r,u,i)->{r.update("INSERT INTO medicament(nom,forme) VALUES(?,?)",i.get("nom"),i.opt("forme"));return done();}),
            on("Modifier",M,MED,(r,u,i)->{r.update("UPDATE medicament SET nom=?,forme=? WHERE id=?",i.get("nom"),i.opt("forme"),i.id());return done();}),
            on("Activer / désactiver",M,"",(r,u,i)->{r.update("UPDATE medicament SET actif=NOT actif WHERE id=?",i.id());return done();})),
          page("Ordonnances",M,"SELECT id,consultation_id,date_emission,statut FROM ordonnance ORDER BY id DESC",
            add("Créer",M,"consultation_id",(r,u,i)->{
                int id=validated(r,u,i);return "Ordonnance n° "+r.insert("INSERT INTO ordonnance(consultation_id) VALUES(?)",id);
            }),
            on("Prescrire",M,RX,(r,u,i)->prescribe(r,u,i,false)),
            on("Émettre",M,"",this::issue),
            on("Imprimer",M,"",(r,u,i)->print(r,i,true))),
          page("Prescriptions",M,"SELECT id,ordonnance_id,medicament_id,nom_medicament_snapshot,quantite,frequence,duree_jours FROM prescription ORDER BY ordonnance_id DESC,id",
            on("Modifier",M,RX,(r,u,i)->prescribe(r,u,i,true)),
            on("Retirer",M,"",(r,u,i)->{
                editable(r,u,rxParent(r,i));r.update("DELETE FROM prescription WHERE id=?",i.id());return done();
            })),
          page("Certificats",M,"SELECT id,consultation_id,date_debut,date_fin,motif,date_emission,statut FROM certificat ORDER BY id DESC",
            add("Créer",M,"consultation_id;"+CERT,(r,u,i)->certificate(r,u,i,false)),
            on("Modifier",M,CERT,(r,u,i)->certificate(r,u,i,true)),
            on("Émettre",M,"",(r,u,i)->{
                certDraft(r,u,i);r.update("UPDATE certificat SET statut='EMIS',date_emission=CURRENT_TIMESTAMP WHERE id=?",i.id());return done();
            }),
            on("Imprimer",M,"",(r,u,i)->print(r,i,false)))
        );
    }
    private String open(Repository r,User u,Input i){
        int dossier=i.positive("dossier_id");
        r.one("SELECT p.id FROM patient p JOIN dossier_medical d ON p.id=d.patient_id WHERE d.id=? AND p.archive=0 FOR UPDATE",dossier);
        Integer rdv=i.opt("rdv_id")==null?null:i.positive("rdv_id");
        if(rdv!=null){
            r.one("SELECT id FROM rdv WHERE id=? AND dossier_id=? AND medecin_id=? AND statut IN ('ARRIVE','EN_COURS') FOR UPDATE",rdv,dossier,u.id());
            r.update("UPDATE rdv SET statut='EN_COURS' WHERE id=?",rdv);
        }
        return "Consultation n° "+r.insert("INSERT INTO consultation(dossier_id,medecin_id,rdv_id,date_consultation,observation) VALUES(?,?,?,?,?)",dossier,u.id(),rdv,i.time("date_consultation"),i.opt("observation"));
    }
    private Row draft(Repository r,User u,long id){
        return r.one("SELECT rdv_id FROM consultation WHERE id=? AND medecin_id=? AND statut='BROUILLON' FOR UPDATE",id,u.id());
    }
    private long parent(Repository r,Input i){return Long.parseLong(r.scalar("SELECT consultation_id FROM intervention WHERE id=?",i.id()));}
    private String intervention(Repository r,User u,Input i,boolean edit){
        long id=edit?parent(r,i):i.id();draft(r,u,id);
        int act=i.positive("acte_id"),qty=i.positive("quantite");
        if(edit&&!r.list("SELECT id FROM intervention WHERE id=? AND acte_id=?",i.id(),act).isEmpty()){
            r.update("UPDATE intervention SET dent=?,quantite=? WHERE id=?",i.opt("dent"),qty,i.id());return done();
        }
        Row a=r.one("SELECT libelle,prix_base FROM acte WHERE actif=1 AND id=? FOR UPDATE",act);
        if(edit)r.update("UPDATE intervention SET acte_id=?,libelle_acte_snapshot=?,dent=?,quantite=?,prix_unitaire=? WHERE id=?",act,a.str("libelle"),i.opt("dent"),qty,a.money("prix_base"),i.id());
        else r.update("INSERT INTO intervention(consultation_id,acte_id,libelle_acte_snapshot,dent,quantite,prix_unitaire) VALUES(?,?,?,?,?,?)",id,act,a.str("libelle"),i.opt("dent"),qty,a.money("prix_base"));
        return done();
    }
    private String close(Repository r,User u,Input i){
        var c=draft(r,u,i.id());
        r.update("UPDATE consultation SET statut='VALIDEE' WHERE id=?",i.id());
        if(c.get("rdv_id")!=null)r.update("UPDATE rdv SET statut='RECU' WHERE id=?",c.get("rdv_id"));
        return done();
    }
    private int validated(Repository r,User u,Input i){
        int id=i.positive("consultation_id");
        r.one("SELECT id FROM consultation WHERE id=? AND medecin_id=? AND statut='VALIDEE'",id,u.id());
        return id;
    }
    private long rxParent(Repository r,Input i){return Long.parseLong(r.scalar("SELECT ordonnance_id FROM prescription WHERE id=?",i.id()));}
    private void editable(Repository r,User u,long id){
        r.one("SELECT o.id FROM ordonnance o JOIN consultation c ON c.id=o.consultation_id WHERE o.id=? AND c.medecin_id=? AND o.statut='BROUILLON' FOR UPDATE",id,u.id());
    }
    private String prescribe(Repository r,User u,Input i,boolean edit){
        long id=edit?rxParent(r,i):i.id();editable(r,u,id);
        int med=i.positive("medicament_id"),q=i.positive("quantite"),days=i.positive("duree_jours");
        String name=r.scalar("SELECT nom FROM medicament WHERE id=? AND actif=1 FOR UPDATE",med);
        if(edit)r.update("UPDATE prescription SET medicament_id=?,nom_medicament_snapshot=?,quantite=?,frequence=?,duree_jours=? WHERE id=?",med,name,q,i.get("frequence"),days,i.id());
        else r.update("INSERT INTO prescription(ordonnance_id,medicament_id,nom_medicament_snapshot,quantite,frequence,duree_jours) VALUES(?,?,?,?,?,?)",id,med,name,q,i.get("frequence"),days);
        return done();
    }
    private String issue(Repository r,User u,Input i){
        editable(r,u,i.id());
        check(!r.list("SELECT id FROM prescription WHERE ordonnance_id=?",i.id()).isEmpty(),"Ajoutez une prescription.");
        r.update("UPDATE ordonnance SET statut='EMISE',date_emission=CURRENT_TIMESTAMP WHERE id=?",i.id());return done();
    }
    private void certDraft(Repository r,User u,Input i){
        r.one("SELECT x.id FROM certificat x JOIN consultation c ON c.id=x.consultation_id WHERE x.id=? AND c.medecin_id=? AND x.statut='BROUILLON' FOR UPDATE",i.id(),u.id());
    }
    private String certificate(Repository r,User u,Input i,boolean edit){
        LocalDate first=i.date("date_debut"),last=i.date("date_fin");
        check(!last.isBefore(first),"Période invalide.");
        if(edit){
            certDraft(r,u,i);
            r.update("UPDATE certificat SET date_debut=?,date_fin=?,motif=? WHERE id=?",first,last,i.get("motif"),i.id());
        }else r.update("INSERT INTO certificat(consultation_id,date_debut,date_fin,motif) VALUES(?,?,?,?)",validated(r,u,i),first,last,i.get("motif"));
        return done();
    }
    private String print(Repository r,Input i,boolean rx){
        String table=rx?"ordonnance":"certificat";
        var doc=r.one("SELECT x.*,p.nom,p.prenom,concat(u.prenom,' ',u.nom) praticien FROM "+table+" x JOIN consultation c ON c.id=x.consultation_id JOIN utilisateur u ON u.id=c.medecin_id JOIN dossier_medical d ON d.id=c.dossier_id JOIN patient p ON p.id=d.patient_id WHERE x.id=? AND x.statut=?",i.id(),rx?"EMISE":"EMIS");
        String body="Patient • "+doc.str("prenom")+" "+doc.str("nom")+"\nMédecin • "+doc.str("praticien")+"\nÉmission • "+doc.str("date_emission")+"\n\n";
        if(rx)for(var x:r.list("SELECT * FROM prescription WHERE ordonnance_id=? ORDER BY id",i.id()))
            body+=x.str("nom_medicament_snapshot")+" × "+x.str("quantite")+" — "+x.str("frequence")+" — "+x.str("duree_jours")+" jour(s)\n";
        else body+="Du "+doc.str("date_debut")+" au "+doc.str("date_fin")+"\n"+doc.str("motif");
        return paper(r,(rx?"Ordonnance":"Certificat médical")+" n° "+i.id(),body);
    }
}
