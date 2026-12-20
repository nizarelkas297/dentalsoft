package ma.dentalsoft.clinic;

import java.sql.*;
import java.util.*;
import static ma.dentalsoft.clinic.Contracts.*;

final class JdbcRepository implements Repository {
    private final Connection connection;
    JdbcRepository(Connection c){connection=c;}
    private PreparedStatement bind(String sql,boolean keys,Object[] args)throws SQLException{
        var s=connection.prepareStatement(sql,keys?Statement.RETURN_GENERATED_KEYS:Statement.NO_GENERATED_KEYS);
        for(int j=0;j<args.length;j++) s.setObject(j+1,args[j]);
        return s;
    }
    private RuntimeException error(SQLException e){
        String state=Objects.toString(e.getSQLState(),"");
        String msg=state.startsWith("23")?"Doublon ou relation invalide. Vérifiez les références.":
          state.startsWith("22")?"Format ou taille de champ incorrect.":"Échec SQL ("+state+"). Opération annulée.";
        return new IllegalStateException(msg,e);
    }
    public List<Row> list(String sql,Object... args){
        try(var s=bind(sql,false,args);var r=s.executeQuery()){
            var rows=new ArrayList<Row>();
            var m=r.getMetaData();
            while(r.next()){
                var row=new Row();
                for(int j=1;j<=m.getColumnCount();j++) row.put(m.getColumnLabel(j),r.getString(j));
                rows.add(row);
            }
            return rows;
        }catch(SQLException e){throw error(e);}
    }
    public int update(String sql,Object... args){
        try(var s=bind(sql,false,args)){return s.executeUpdate();}catch(SQLException e){throw error(e);}
    }
    public long insert(String sql,Object... args){
        try(var s=bind(sql,true,args)){
            s.executeUpdate();
            try(var keys=s.getGeneratedKeys()){keys.next();return keys.getLong(1);}
        }catch(SQLException e){throw error(e);}
    }
}
