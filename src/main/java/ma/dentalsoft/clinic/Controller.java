package ma.dentalsoft.clinic;

import java.util.*;
import java.math.*;
import java.time.*;
import static ma.dentalsoft.clinic.Contracts.*;
import javax.swing.*;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

final class Controller {
    final ClinicService service;
    final JFrame owner;
    Controller(ClinicService service,JFrame owner){this.service=service;this.owner=owner;}
    <T> void submit(Callable<T> job, Consumer<T> done,Runnable failed){
        owner.setEnabled(false);
        new SwingWorker<T,Void>(){
            protected T doInBackground()throws Exception{return job.call();}
            protected void done(){
                owner.setEnabled(true);
                try{done.accept(get());}
                catch(Exception ex){
                    Throwable t=ex.getCause()==null?ex:ex.getCause();
                    String msg=t instanceof NumberFormatException?"Nombre incorrect.":t instanceof java.time.DateTimeException?"Date incorrecte. Utilisez AAAA-MM-JJ et HH:mm.":t.getMessage();
                    JOptionPane.showMessageDialog(owner,msg,"Vérification",JOptionPane.WARNING_MESSAGE);
                    failed.run();
                }
            }
        }.execute();
    }
}
