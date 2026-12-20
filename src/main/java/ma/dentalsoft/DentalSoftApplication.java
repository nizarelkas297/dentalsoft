package ma.dentalsoft;

import ma.dentalsoft.clinic.*;
import java.nio.file.*;
import java.util.Properties;
import javax.swing.*;

public class DentalSoftApplication {
    public static void main(String[] args) throws Exception {
        var config=new Properties();
        var path=Path.of(args.length==0?"application.properties":args[0]);
        if(args.length>0 || Files.exists(path)) try(var in=Files.newBufferedReader(path)){config.load(in);}
        Database db=new Database(config);
        var service=new Clinic(db);
        SwingUtilities.invokeLater(()->new DesktopView(service,db.demo()).start());
    }
}
