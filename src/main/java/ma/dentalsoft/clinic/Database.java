package ma.dentalsoft.clinic;

import java.nio.file.*;
import java.sql.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
import static ma.dentalsoft.clinic.Contracts.*;

public final class Database {
    private final String url,user,pass;
    public Database(Properties p) throws Exception{
        url=p.getProperty("dataSource.url","demo");
        user=p.getProperty("dataSource.user","");
        pass=p.getProperty("dataSource.pass","");
        check(demo()||url.startsWith("jdbc:mysql://"),"URL MySQL attendue.");
        if(demo()){
            try(var c=open();var st=c.createStatement();var in=getClass().getResourceAsStream("/demo.sql")){
                for(String sql:new String(in.readAllBytes(),StandardCharsets.UTF_8).split(";"))
                    if(!sql.isBlank()) st.execute(sql);
                if(Boolean.parseBoolean(p.getProperty("demo.samples","false"))){
                    try(var samples=getClass().getResourceAsStream("/journee.sql")){
                        for(String sql:new String(samples.readAllBytes(),StandardCharsets.UTF_8).split(";"))
                            if(!sql.isBlank())st.execute(sql);
                    }
                }
            }
        }
    }
    public boolean demo(){return url.equals("demo");}
    private final String memory="jdbc:h2:mem:"+UUID.randomUUID()+";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
    private Connection open()throws SQLException{
        return demo()?DriverManager.getConnection(memory):DriverManager.getConnection(url,user,pass);
    }
    <T> T transaction(Task<T> job){
        try(var c=open()){
            c.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            c.setAutoCommit(false);
            try{
                T result=job.run(new JdbcRepository(c));
                c.commit();
                return result;
            }catch(Exception ex){c.rollback();throw ex;}
        }catch(SQLException ex){throw new IllegalStateException("Connexion ou transaction impossible. Vérifiez application.properties.",ex);}
    }
}
