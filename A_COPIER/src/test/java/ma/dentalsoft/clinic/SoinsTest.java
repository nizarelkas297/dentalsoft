package ma.dentalsoft.clinic;

import java.util.*;
import java.math.*;
import java.time.*;
import static ma.dentalsoft.clinic.Contracts.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
class SoinsTest extends BaseTest {
    @Test void documents(){
        act("Ordonnances","Créer","consultation_id","1");
        String id=sql("SELECT max(id) FROM ordonnance");
        assertThrows(IllegalArgumentException.class,()->act("Ordonnances","Émettre","ID",id));
        act("Ordonnances","Prescrire","ID",id,"medicament_id","1","quantite","1","frequence","Exemple","duree_jours","1");
        act("Ordonnances","Émettre","ID",id);
        assertTrue(act("Ordonnances","Imprimer","ID",id).contains("Produit fictif A"));
        assertThrows(IllegalArgumentException.class,()->act("Certificats","Créer","consultation_id","1","date_debut","2026-01-02","date_fin","2026-01-01","motif","Test"));
        act("Certificats","Créer","consultation_id","1","date_debut","2026-01-02","date_fin","2026-01-02","motif","Essai");
        idCert();
    }
    private void idCert(){
        String id=sql("SELECT max(id) FROM certificat");
        act("Certificats","Émettre","ID",id);
        assertTrue(act("Certificats","Imprimer","ID",id).contains("Essai"));
    }
    @Test void clinicalLock(){
        act("Consultations","Ouvrir","dossier_id","1","date_consultation","2032-02-01 08:00");
        String id=sql("SELECT max(id) FROM consultation");
        act("Consultations","Ajouter un acte","ID",id,"acte_id","2","quantite","2","dent","12");
        act("Consultations","Clôturer","ID",id);
        assertThrows(IllegalArgumentException.class,()->act("Consultations","Modifier","ID",id,"observation","Test"));
    }
}
