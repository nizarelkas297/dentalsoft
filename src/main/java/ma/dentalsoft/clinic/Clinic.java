package ma.dentalsoft.clinic;

import java.util.*;
import java.math.*;
import java.time.*;
import static ma.dentalsoft.clinic.Contracts.*;
import java.security.*;
import javax.crypto.*;
import javax.crypto.spec.PBEKeySpec;

public final class Clinic implements ClinicService {
    private final Database database;
    private final List<Page> pages=new ArrayList<>();
    private volatile User current;
    public Clinic(Database db){
        database=db;
        for(String name:List.of("Patients","Agenda","Soins","Caisse")){
            try{
                var type=Class.forName("ma.dentalsoft.clinic."+name);
                pages.addAll(((ModuleService)type.getDeclaredConstructor().newInstance()).pages());
            }catch(ClassNotFoundException absent){/* Branche individuelle */}
             catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
        }
        pages.add(new Page("Mon profil",ALL,(r,u,i)->r.list("SELECT id AS `ID`,login,nom,prenom,email,telephone,adresse,specialite FROM utilisateur WHERE id=?",u.id()), List.of(
          on("Modifier",ALL,"nom;prenom;email?;telephone?;adresse?;specialite?",(r,u,i)->{
              r.update("UPDATE utilisateur SET nom=?,prenom=?,email=?,telephone=?,adresse=?,specialite=? WHERE id=?",i.get("nom"),i.get("prenom"),i.opt("email"),i.opt("telephone"),i.opt("adresse"),i.opt("specialite"),u.id());return done();
          }),
          add("Changer le mot de passe",ALL,"Secret actuel;Secret nouveau;Secret confirmation",(r,u,i)->{
              check(matches(i.get("Secret actuel"),r.scalar("SELECT password_hash FROM utilisateur WHERE id=? FOR UPDATE",u.id())),"Mot de passe incorrect.");
              check(i.get("Secret nouveau").equals(i.get("Secret confirmation")),"Confirmation incorrecte.");
              r.update("UPDATE utilisateur SET password_hash=? WHERE id=?",hash(i.get("Secret nouveau")),u.id());return done();
          }))));
    }
    private static byte[] derive(String secret,byte[] salt){
        try{return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(new PBEKeySpec(secret.toCharArray(),salt,600000,256)).getEncoded();}
        catch(GeneralSecurityException e){throw new IllegalStateException(e);}
    }
    static String hash(String secret){
        check(secret.length()>=10,"Mot de passe de 10 caractères minimum.");
        byte[] salt=new byte[16]; new SecureRandom().nextBytes(salt);
        var enc=Base64.getEncoder();
        return enc.encodeToString(salt)+":"+enc.encodeToString(derive(secret,salt));
    }
    private static boolean matches(String value,String hash){
        var parts=hash.split(":");var dec=Base64.getDecoder();
        return parts.length==2 && MessageDigest.isEqual(dec.decode(parts[1]),derive(value,dec.decode(parts[0])));
    }
    private static final String AUTH=" FROM utilisateur u JOIN utilisateur_role ur ON ur.utilisateur_id=u.id WHERE u.actif=1 AND ";
    public synchronized User login(String login,String password){
        current=null;
        current=database.transaction(r->{
            var rows=r.list("SELECT u.id,u.login,u.password_hash,ur.role_code"+AUTH+"u.login=?",login.strip());
            check(!rows.isEmpty() && matches(password,rows.get(0).str("password_hash")),"Identifiants invalides ou compte désactivé.");
            var x=rows.get(0);
            return new User(Long.parseLong(x.str("id")),x.str("login"),roles(rows));
        });
        return current;
    }
    private String roles(List<Row> rows){
        return String.join(",",rows.stream().map(x->x.str("role_code")).sorted().toList());
    }
    public synchronized void logout(){current=null;}
    public List<Page> menu(){
        User u=current;check(u!=null,"Session fermée.");
        return pages.stream().filter(p->u.allowed(p.roles())).toList();
    }
    private synchronized <T> T protectedCall(String roles,Task<T> task){
        var u=current;check(u!=null&&u.allowed(roles),"Accès refusé.");
        return database.transaction(r->{
            check(roles(r.list("SELECT ur.role_code"+AUTH+"u.id=?",u.id())).equals(u.role()),"Droits modifiés. Reconnectez-vous.");
            return task.run(r);
        });
    }
    public List<Row> read(Page p,Input i){
        check(menu().contains(p),"Accès refusé.");
        return protectedCall(p.roles(),r->p.query().run(r,current,i));
    }
    public String execute(Page p,Command c,Input i){
        check(menu().contains(p)&&p.commands().contains(c),"Commande non disponible.");
        return protectedCall(c.roles(),r->c.action().run(r,current,i));
    }
    public List<Row> choices(String key){
        String sql=switch(key){
            case "medecin_id" -> "SELECT u.id,concat(u.nom,' ',u.prenom) label"+AUTH+"ur.role_code='MEDECIN'";
            case "dossier_id" -> "SELECT d.id,concat(p.nom,' ',p.prenom) label FROM dossier_medical d JOIN patient p ON p.id=d.patient_id WHERE p.archive=0";
            case "antecedent_id" -> "SELECT id,libelle label FROM antecedent WHERE actif=1";
            case "acte_id" -> "SELECT id,concat(libelle,' • ',prix_base) label FROM acte WHERE actif=1";
            case "medicament_id" -> "SELECT id,nom label FROM medicament WHERE actif=1";
            case "rdv_id" -> "SELECT id,concat('Dossier ',dossier_id,' • ',debut) label FROM rdv WHERE statut IN ('ARRIVE','EN_COURS')";
            case "consultation_id" -> "SELECT id,concat('Dossier ',dossier_id,' • ',date_consultation) label FROM consultation WHERE statut='VALIDEE'";
            default -> throw new IllegalArgumentException("Choix inconnu");
        };
        return protectedCall(Set.of("medecin_id","dossier_id","consultation_id").contains(key)?STAFF:M,r->r.list(sql));
    }
}
