package ma.dentalsoft.clinic;

import java.util.*;
import java.math.*;
import java.time.*;
import static ma.dentalsoft.clinic.Contracts.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
class PatientsTest extends BaseTest {
    @Test void registerAndProtect(){
        var p=page("Patients");
        app.login("accueil","Demo-2026!");
        assertThrows(IllegalArgumentException.class,()->act("Patients","Dossier","ID","1"));
        assertThrows(IllegalArgumentException.class,()->act("Patients","Inscrire","nom","Rollback","prenom","X","date_naissance","2001-01-01","medecin_id","1"));
        assertEquals("0",sql("SELECT count(*) FROM patient WHERE nom='Rollback'"));
        act("Patients","Inscrire","nom","Creation","prenom","X","date_naissance","2001-01-01","medecin_id","2");
        assertEquals("1",sql("SELECT count(*) FROM patient p JOIN dossier_medical d ON d.patient_id=p.id WHERE p.nom='Creation'"));
        app.login("medecin","Demo-2026!");
        act("Risques du dossier","Associer / réviser","dossier_id","1","antecedent_id","1","niveau_risque","MOYEN","etat","ACTIF");
        assertTrue(act("Patients","Dossier","ID","1").contains("MOYEN"));
    }
    @Test void accounts(){
        app.login("admin","Demo-2026!");
        assertThrows(IllegalArgumentException.class,()->act("Comptes","Activer / désactiver","ID","1"));
        act("Comptes","Créer","login","testuser","nom","Demo","prenom","User","role_code",M+"+"+S,"Secret initial","Exemple1234");
        String id=sql("SELECT id FROM utilisateur WHERE login='testuser'");
        var second=new Clinic(db);
        User user=second.login("testuser","Exemple1234");
        assertTrue(user.allowed(M)&&user.allowed(S));
        act("Comptes","Activer / désactiver","ID",id);
        assertThrows(IllegalArgumentException.class,()->second.read(second.menu().get(0),input()));
        assertThrows(IllegalArgumentException.class,()->app.login("testuser","Exemple1234"));
    }
}
