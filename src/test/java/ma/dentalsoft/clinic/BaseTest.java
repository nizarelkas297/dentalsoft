package ma.dentalsoft.clinic;

import java.util.*;
import java.math.*;
import java.time.*;
import static ma.dentalsoft.clinic.Contracts.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class BaseTest {
    static Database db;
    Clinic app;
    @BeforeAll static void setup()throws Exception{db=new Database(new Properties());}
    @BeforeEach void init(){app=new Clinic(db);app.login("medecin","Demo-2026!");}
    Page page(String name){return app.menu().stream().filter(p->p.title().equals(name)).findFirst().orElseThrow();}
    Input input(String... pairs){
        var data=new HashMap<String,String>();
        for(int k=0;k<pairs.length;k+=2)data.put(pairs[k],pairs[k+1]);
        return new Input(data);
    }
    String act(String title,String name,String... pairs){
        var p=page(title);
        return app.execute(p,p.commands().stream().filter(c->c.name().equals(name)).findFirst().orElseThrow(),input(pairs));
    }
    String sql(String q){return db.transaction(r->r.scalar(q));}
    @Test void navigation(){
        for(String login:List.of("admin","medecin","accueil")){
            User user=app.login(login,"Demo-2026!");
            for(Page p:app.menu()){
                app.read(p,input("du","2020-01-01","au","2040-01-01"));
                for(Command c:p.commands())if(user.allowed(c.roles()))
                    for(String f:c.fields().replace("?","").split(";"))if(f.endsWith("_id"))app.choices(f);
            }
            app.logout();assertThrows(IllegalArgumentException.class,app::menu);
        }
        assertThrows(IllegalArgumentException.class,()->app.login("admin","erreur"));
    }
}
