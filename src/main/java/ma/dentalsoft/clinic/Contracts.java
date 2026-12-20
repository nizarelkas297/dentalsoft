package ma.dentalsoft.clinic;

import java.util.*;
import java.time.*;
import java.math.*;

public final class Contracts {
    private Contracts() {}
    public static final String A="ADMINISTRATEUR", M="MEDECIN", S="SECRETAIRE", STAFF=M+","+S, ALL=A+","+STAFF;
    public record User(long id,String login,String role) {
        boolean allowed(String roles){ return Arrays.stream(role.split(",")).anyMatch(Arrays.asList(roles.split(","))::contains); }
    }
    public static void check(boolean ok,String message){
        if(!ok) throw new IllegalArgumentException(message);
    }
    public static class Row extends LinkedHashMap<String,String> {
        String str(String key){return Objects.toString(get(key),"");}
        BigDecimal money(String key){return new BigDecimal(str(key));}
        boolean yes(String key){return Set.of("1","TRUE","true").contains(str(key));}
    }
    public record Input(Map<String,String> values) {
        String opt(String k){
            String s=values.get(k);
            return s==null||s.isBlank()?null:k.startsWith("Secret")?s:s.strip();
        }
        String get(String k){String s=opt(k);check(s!=null,"Champ obligatoire • "+k);return s;}
        long id(){return Long.parseLong(get("ID"));}
        int positive(String k){
            int i=Integer.parseInt(get(k));check(i>0,k+" doit être positif.");return i;
        }
        BigDecimal amount(String k){
            BigDecimal a=new BigDecimal(get(k).replace(',','.'));
            check(a.signum()>0 && a.scale()<=2 && a.precision()-a.scale()<=10,"Montant positif, deux décimales maximum.");
            return a.setScale(2);
        }
        LocalDate date(String k){return LocalDate.parse(get(k));}
        LocalDateTime time(String k){return LocalDateTime.parse(get(k).replace(' ','T'));}
    }
    public interface Repository {
        List<Row> list(String sql,Object... args);
        long insert(String sql,Object... args);
        int update(String sql,Object... args);
        default Row one(String sql,Object... args){
            var rows=list(sql,args);
            check(rows.size()==1,"Enregistrement absent ou état incompatible.");
            return rows.get(0);
        }
        default String scalar(String sql,Object... args){return one(sql,args).values().iterator().next();}
    }
    @FunctionalInterface interface Task<T>{ T run(Repository db); }
    @FunctionalInterface interface Action {String run(Repository db,User user,Input input);}
    @FunctionalInterface interface Query {List<Row> run(Repository db,User user,Input input);}
    public record Command(String name,String roles,boolean selected,String fields,Action action){}
    public record Page(String title,String roles,Query query,List<Command> commands){}
    public static Page page(String title,String roles,String sql,Command... commands){
        return new Page(title,roles,(db,u,i)->db.list(sql),List.of(commands));
    }
    public static Command add(String name,String roles,String fields,Action a){return new Command(name,roles,false,fields,a);}
    public static Command on(String name,String roles,String fields,Action a){return new Command(name,roles,true,fields,a);}
    public interface ModuleService {List<Page> pages();}
    public interface ClinicService {
        User login(String login,String password);
        void logout();
        List<Page> menu();
        List<Row> read(Page p,Input i);
        String execute(Page p,Command c,Input i);
        List<Row> choices(String field);
    }
    static String done(){return "Opération enregistrée.";}
    static String paper(Repository db,String title,String body){
        Row cab=db.one("SELECT nom,adresse,telephone FROM cabinet WHERE id=1");
        return "#PRINT#"+cab.str("nom")+"   "+cab.str("telephone")+"\n"+cab.str("adresse")+"\n\n"+title+"\n\n"+body;
    }
}
