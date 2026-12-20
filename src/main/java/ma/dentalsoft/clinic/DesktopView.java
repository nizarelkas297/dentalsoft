package ma.dentalsoft.clinic;

import java.util.*;
import java.math.*;
import java.time.*;
import static ma.dentalsoft.clinic.Contracts.*;
import java.awt.*;
import java.util.List;
import java.util.function.*;
import java.time.format.DateTimeFormatter;
import javax.swing.*;
import javax.swing.table.*;
import javax.swing.event.*;

import static ma.dentalsoft.clinic.Design.*;

public final class DesktopView extends JFrame {
    static { Design.setup(); }
    private final Controller ctl;
    private final boolean demo;
    private User user;
    private Page page;
    private JTable table;
    private final JTextField filter=new JTextField(18);
    private final JTextField from=new JTextField(LocalDate.now().withDayOfMonth(1).toString(),9);
    private final JTextField to=new JTextField(LocalDate.now().withDayOfMonth(LocalDate.now().lengthOfMonth()).toString(),9);
    private final JTextField doctor=new JTextField(3);
    private final JLabel status=text("",13,MUTED,false);
    private final JPanel content=new JPanel(new BorderLayout(0,18));
    private final Map<String,Page> menu=new LinkedHashMap<>();
    private final Map<String,JButton> nav=new LinkedHashMap<>();
    private List<Row> rows=List.of(),visible=List.of();
    private int offset;
    private JButton prev,next;
    private JPanel grid;
    private final List<JButton> selection=new ArrayList<>();
    private LocalDate day=LocalDate.now();
    private static final String HOME="Vue d’ensemble";
    public DesktopView(ClinicService service,boolean demo){
        super("DentalSoft"+(demo?"   •   Démonstration temporaire":"   •   MySQL"));
        this.demo=demo;ctl=new Controller(service,this);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        var bounds=GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setMinimumSize(new Dimension(Math.min(bounds.width,1000),Math.min(bounds.height,640)));
        setSize(Math.min(bounds.width,1320),Math.min(bounds.height,840));setLocationRelativeTo(null);
        filter.getDocument().addDocumentListener(new DocumentListener(){
            public void insertUpdate(DocumentEvent e){refresh();}
            public void removeUpdate(DocumentEvent e){refresh();}
            public void changedUpdate(DocumentEvent e){refresh();}
            void refresh(){offset=0;if(table!=null)render();}
        });
    }
    private JLabel brand(){
        JLabel l=text("DentalSoft",23,WHITE,true);l.setIcon(glyph("tooth",new Color(0x76E5CB)));l.setIconTextGap(9);return l;
    }
    private JButton primary(String label,String icon,Runnable fn){return Design.action(label,icon,ACCENT,WHITE,fn);}
    private JButton button(String label,Runnable fn){return Design.action(label,null,WHITE,INK,fn);}
    public void start(){
        var login=new JTextField();var pass=new JPasswordField();
        var left=banner(true);left.setBorder(pad(40,35));
        var intro=stack();put(intro,brand(),40);intro.add(Box.createVerticalStrut(32));
        put(intro,text("Votre cabinet",30,WHITE,true),43);
        put(intro,text("au quotidien",30,new Color(0x91F5D9),true),43);
        left.add(intro,BorderLayout.NORTH);
        left.add(text("Patients    /    Agenda    /    Soins    /    Caisse",14,WHITE,false),BorderLayout.SOUTH);
        var form=stack();
        put(form,text("Connexion",30,INK,true),48);
        put(form,text("Accédez à votre espace de travail.",15,MUTED,false),32);
        form.add(Box.createVerticalStrut(22));
        put(form,text("Identifiant",14,INK,true),30);put(form,login,44);form.add(Box.createVerticalStrut(12));
        put(form,text("Mot de passe",14,INK,true),30);put(form,pass,44);
        var show=new JCheckBox("Afficher le mot de passe");show.setOpaque(false);show.setFont(font(13,false));show.setForeground(MUTED);
        char echo=pass.getEchoChar();show.addActionListener(e->pass.setEchoChar(show.isSelected()?(char)0:echo));put(form,show,36);
        var enter=primary("Se connecter","arrow",()->{
            String name=login.getText(),secret=new String(pass.getPassword());pass.setText("");
            ctl.submit(()->ctl.service.login(name,secret),this::home,()->pass.requestFocusInWindow());
        });
        form.add(Box.createVerticalStrut(9));put(form,enter,46);
        if(demo){
            form.add(Box.createVerticalStrut(23));
            put(form,text("DÉMO TEMPORAIRE",11,ACCENT,true),22);
            put(form,text("Choisissez un compte pour préremplir la connexion.",13,MUTED,false),24);
            var roles=block(new GridLayout(1,3,5,0));
            for(String name:List.of("medecin","accueil","admin")){
                roles.add(Design.action(name.equals("medecin")?"Médecin":name.equals("admin")?"Admin":"Accueil",null,MINT,ACCENT,()->{
                    login.setText(name);pass.setText("Demo-2026!");enter.requestFocusInWindow();
                }));
            }put(form,roles,38);
        }
        var right=card(new GridBagLayout(),WHITE,12);form.setPreferredSize(new Dimension(335,demo?490:360));right.add(form);
        var body=block(new GridLayout(1,2,16,0));body.add(left);body.add(right);
        body.setPreferredSize(new Dimension(Math.min(955,getWidth()-68),Math.min(575,getHeight()-86)));
        var wrap=new JPanel(new GridBagLayout());wrap.setBackground(BG);wrap.add(body);setContentPane(wrap);
        getRootPane().setDefaultButton(enter);setVisible(true);revalidate();repaint();login.requestFocusInWindow();
    }
    private String icon(String name){
        return switch(name){
            case HOME -> "home";
            case "Patients","Comptes","Mon profil" -> "people";
            case "Salle d’attente","Indisponibilités" -> "clock";
            case "Agenda" -> "calendar";
            case "Consultations","Actes","Interventions" -> "tooth";
            case "Factures","Paiements","Soldes patients","Charges" -> "finance";
            case "Pilotage" -> "chart";
            default -> "file";
        };
    }
    private void link(JPanel list,String name){
        var b=Design.action(name,icon(name),RAIL,LIGHT,()->{if(name.equals(HOME))dashboard();else open(menu.get(name));});
        b.setHorizontalAlignment(SwingConstants.LEFT);b.setFont(font(14,false));b.setBorder(pad(5,12));nav.put(name,b);put(list,b,35);
    }
    private void group(JPanel list,String title,String... names){
        boolean first=true;
        for(String n:names)if(menu.containsKey(n)){
            if(first){
                var header=text(title,11,new Color(0x85A9B8),true);header.setBorder(BorderFactory.createEmptyBorder(10,12,0,0));put(list,header,36);
                first=false;
            }link(list,n);
        }
    }
    private void home(User u){
        user=u;getRootPane().setDefaultButton(null);menu.clear();nav.clear();
        for(Page p:ctl.service.menu())menu.put(p.title(),p);
        var root=new JPanel(new BorderLayout());var list=stack();
        link(list,HOME);
        group(list,"CABINET","Comptes","Cabinet","Patients","Agenda","Salle d’attente","Indisponibilités");
        group(list,"DOSSIERS & SOINS","Consultations","Interventions","Actes","Antécédents","Risques du dossier","Ordonnances","Prescriptions","Médicaments","Certificats");
        group(list,"GESTION","Factures","Paiements","Soldes patients","Charges","Pilotage");
        var side=new JPanel(new BorderLayout(0,14));side.setPreferredSize(new Dimension(220,500));side.setBackground(RAIL);side.setBorder(pad(19,12));
        var logo=brand();logo.setBorder(pad(0,10));side.add(logo,BorderLayout.NORTH);
        var sc=scroll(list);sc.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);side.add(sc);
        var footer=stack();link(footer,"Mon profil");
        var logout=Design.action("Déconnexion","exit",RAIL,LIGHT,()->{
            ctl.service.logout();reset();user=null;menu.clear();nav.clear();doctor.setText("");start();
        });logout.setHorizontalAlignment(SwingConstants.LEFT);logout.setFont(font(14,false));put(footer,logout,36);side.add(footer,BorderLayout.SOUTH);
        content.setBackground(BG);content.setBorder(pad(24,28));root.add(side,BorderLayout.WEST);root.add(content);setContentPane(root);
        dashboard();
    }
    private void reset(){
        table=null;page=null;rows=visible=List.of();offset=0;selection.clear();filter.setText("");content.removeAll();
    }
    private JPanel heading(String name){
        nav.forEach((key,b)->{b.setSelected(key.equals(name));b.setForeground(b.isSelected()?WHITE:LIGHT);});
        var h=block(new BorderLayout());h.add(text(name,26,INK,true),BorderLayout.WEST);
        var profile=Design.action(user.login()+"   ·   "+user.role().replace("MEDECIN","Médecin").replace("SECRETAIRE","Secrétaire").replace("ADMINISTRATEUR","Admin"),"people",WHITE,INK,()->open(menu.get("Mon profil")));
        var controls=row();if(demo)controls.add(text("Démo   ",13,ACCENT,true));controls.add(profile);
        controls.add(Design.action("","reload",WHITE,ACCENT,()->{if(page==null)dashboard();else reload();}));
        ((JButton)controls.getComponent(controls.getComponentCount()-1)).setToolTipText("Actualiser");
        h.add(controls,BorderLayout.EAST);return h;
    }
    private void dashboard(){
        reset();content.add(heading(HOME),BorderLayout.NORTH);
        content.add(text("Chargement…",15,MUTED,false));revalidate();repaint();
        LocalDate date=day;
        ctl.submit(()->{
            var result=new LinkedHashMap<String,List<Row>>();
            for(String name:List.of("Agenda","Salle d’attente","Patients","Consultations","Factures","Comptes","Cabinet"))
                if(menu.containsKey(name))result.put(name,ctl.service.read(menu.get(name),new Input(Map.of("du",date.toString(),"au",date.toString()))));
            return result;
        },this::overview,()->{content.removeAll();content.add(heading(HOME),BorderLayout.NORTH);content.add(text("Données indisponibles. Actualisez ou reconnectez-vous.",15,MUTED,false));revalidate();repaint();});
    }
    private void switchPage(String title){
        if(title.equals("Agenda")){
            from.setText(day.toString());to.setText(day.toString());doctor.setText("");
        }
        open(menu.get(title));
    }
    private void overview(Map<String,List<Row>> data){
        content.removeAll();content.add(heading(HOME),BorderLayout.NORTH);
        var area=stack();var hero=banner(false);hero.setBorder(pad(18,26));
        var words=stack();
        put(words,text(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE d MMMM uuuu",Locale.FRANCE)).toUpperCase(Locale.FRANCE),12,new Color(0xA1EAD9),true),24);
        put(words,text("Votre journée au cabinet",26,WHITE,true),44);
        put(words,text("Retrouvez vos outils et vos activités en un coup d’œil.",14,WHITE,false),24);
        hero.add(words);put(area,hero,138);area.add(Box.createVerticalStrut(18));
        var stats=block(new GridLayout(1,0,14,0));
        for(var entry:data.entrySet()){
            if(stats.getComponentCount()==4)break;
            String key=entry.getKey();long count=entry.getValue().size();String label=key;
            if(key.equals("Agenda")){
                count=entry.getValue().stream().filter(x->!"ANNULE".equals(x.get("statut"))).count();
                label="RDV du "+day.format(DateTimeFormatter.ofPattern("dd/MM"));
            }
            if(key.equals("Consultations")){count=entry.getValue().stream().filter(x->"BROUILLON".equals(x.get("statut"))).count();label="Soins en cours";}
            var tile=card(new BorderLayout(),WHITE,15);var l=text(label,14,MUTED,true);l.setIcon(glyph(icon(key),ACCENT));l.setIconTextGap(8);tile.add(l,BorderLayout.NORTH);
            tile.add(text(Long.toString(count),28,INK,true));
            var go=Design.action("","arrow",MINT,ACCENT,()->switchPage(key));go.setBorder(pad(6,8));go.setToolTipText(key);
            tile.add(row(go),BorderLayout.EAST);stats.add(tile);
        }
        if(stats.getComponentCount()>0){put(area,stats,101);area.add(Box.createVerticalStrut(18));}
        var lower=block(new BorderLayout(18,0));
        var shortcuts=card(new BorderLayout(0,12),WHITE,18);shortcuts.add(text("Accès rapide",18,INK,true),BorderLayout.NORTH);
        var quick=stack();int n=0;
        for(var p:menu.values())for(var c:p.commands()){
            if(c.selected()||!user.allowed(c.roles())||n>=5)continue;
            String label=switch(c.name()){
                case "Inscrire"->"Nouveau patient";case "Planifier"->"Nouveau rendez-vous";case "Ouvrir"->"Nouvelle consultation";
                case "Préparer"->"Nouvelle facture";case "Saisir"->"Ajouter une charge";case "Bloquer"->"Indisponibilité";
                case "Créer"->p.title().equals("Comptes")?"Nouveau compte":null;
                case "Changer le mot de passe"->"Mot de passe";default->null;
            };
            if(label!=null){
                var b=Design.action(label,"plus",BG,INK,()->{if(p.title().equals("Agenda")){from.setText(day.toString());to.setText(day.toString());doctor.setText("");}open(p,c);});b.setHorizontalAlignment(SwingConstants.LEFT);
                put(quick,b,41);quick.add(Box.createVerticalStrut(8));n++;
            }
        }
        shortcuts.add(quick);shortcuts.setPreferredSize(new Dimension(258,300));lower.add(shortcuts,BorderLayout.EAST);
        if(data.containsKey("Agenda"))lower.add(schedule(data.get("Agenda")));
        else{
            var tools=card(new BorderLayout(0,12),WHITE,18);tools.add(text("Votre espace",18,INK,true),BorderLayout.NORTH);
            var links=stack();
            for(String key:menu.keySet()){
                var b=Design.action(key,icon(key),BG,INK,()->switchPage(key));b.setHorizontalAlignment(SwingConstants.LEFT);put(links,b,40);links.add(Box.createVerticalStrut(6));
            }tools.add(scroll(links));lower.add(tools);
        }
        put(area,lower,Math.max(330,getHeight()-435));var sc=scroll(area);sc.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);content.add(sc);
        revalidate();repaint();
    }
    private JPanel schedule(List<Row> events){
        var panel=card(new BorderLayout(0,12),WHITE,18);var head=block(new BorderLayout());
        head.add(text("Agenda",18,INK,true),BorderLayout.WEST);
        head.add(Design.action("Ouvrir","arrow",MINT,ACCENT,()->switchPage("Agenda")),BorderLayout.EAST);
        var dates=block(new GridLayout(1,7,5,0));
        for(int i=-2;i<=4;i++){
            var d=day.plusDays(i);boolean active=d.equals(day);
            var b=Design.action("<html><center>"+d.format(DateTimeFormatter.ofPattern("EEE",Locale.FRANCE))+"<br>"+d.getDayOfMonth()+"</center></html>",null,active?ACCENT:BG,active?WHITE:INK,()->{day=d;dashboard();});
            b.setBorder(pad(7,1));b.setToolTipText(d.toString());dates.add(b);
        }
        var upper=block(new BorderLayout(0,12));upper.add(head,BorderLayout.NORTH);upper.add(dates);panel.add(upper,BorderLayout.NORTH);
        var list=stack();
        for(var r:events){
            var item=block(new BorderLayout(14,0));item.setBorder(new javax.swing.border.MatteBorder(0,0,1,0,EDGE));
            item.add(text(r.str("debut").substring(11,16),15,ACCENT,true),BorderLayout.WEST);
            item.add(text(r.str("prenom")+" "+r.str("nom"),15,INK,true));item.add(text(human(r.str("statut")),13,MUTED,false),BorderLayout.EAST);put(list,item,41);
        }
        if(events.isEmpty()){
            var l=text("Aucun rendez-vous pour cette date",14,MUTED,false);l.setHorizontalAlignment(SwingConstants.CENTER);panel.add(l);
        }else panel.add(scroll(list));
        return panel;
    }
    private void open(Page p){open(p,null);}
    private void open(Page p,Command shortcut){
        reset();page=p;var top=stack();put(top,heading(p.title()),42);
        if(Set.of("Pilotage","Agenda").contains(p.title())){
            var period=row(text("Du",14,MUTED,false),from,text("au",14,MUTED,false),to);
            if(p.title().equals("Agenda")){period.add(text("Médecin n°",14,MUTED,false));period.add(doctor);doctor.setToolTipText("Vide pour tous les médecins");}
            period.add(primary("Appliquer",null,this::reload));top.add(Box.createVerticalStrut(12));put(top,period,42);
        }
        content.add(top,BorderLayout.NORTH);
        table=new JTable();table.setRowHeight(47);table.setAutoCreateRowSorter(true);table.setShowVerticalLines(false);table.setGridColor(EDGE);
        table.setFont(font(14,false));table.setForeground(INK);table.setSelectionBackground(MINT);table.setSelectionForeground(INK);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(e->selection.forEach(b->b.setEnabled(table.getSelectedRow()>=0)));
        table.setDefaultRenderer(Object.class,new DefaultTableCellRenderer(){
            public Component getTableCellRendererComponent(JTable t,Object value,boolean selected,boolean focus,int row,int column){
                super.getTableCellRendererComponent(t,value,selected,false,row,column);
                String key=t.getColumnName(column),s=Objects.toString(value,"");
                boolean badge=Set.of("Statut","État du paiement","Actif","Archivé").contains(key);
                setBorder(pad(0,10));setForeground(INK);setBackground(selected?MINT:row%2==0?WHITE:new Color(0xF9FBFC));
                setFont(font(14,column==0||badge));
                if(badge){
                    boolean bad=key.equals("Archivé")?s.equals("Oui"):Set.of("ANNULE","ABSENT","ANNULEE","IMPAYEE","Non").contains(s);
                    setForeground(bad?new Color(0xB33740):Set.of("BROUILLON","PLANIFIE","PARTIELLE").contains(s)?new Color(0x965800):ACCENT);
                    setText(human(s));
                }
                setToolTipText(s.isEmpty()?null:s);return this;
            }
        });
        JTableHeader header=table.getTableHeader();header.setPreferredSize(new Dimension(0,43));header.setFont(font(13,true));header.setForeground(MUTED);header.setBackground(BG);
        var original=header.getDefaultRenderer();
        header.setDefaultRenderer((t,v,sel,focus,r,c)->{
            var l=(JLabel)original.getTableCellRendererComponent(t,v,sel,focus,r,c);l.setHorizontalAlignment(SwingConstants.LEFT);l.setBorder(pad(0,10));l.setOpaque(true);l.setBackground(BG);return l;
        });
        grid=card(new BorderLayout(0,13),WHITE,17);
        var tools=stack();
        var first=block(new BorderLayout());var search=row(text("Rechercher",14,MUTED,false),filter);
        var clear=Design.action("Effacer",null,BG,MUTED,()->filter.setText(""));search.add(clear);first.add(search,BorderLayout.WEST);
        var create=row();var actions=row();
        for(var c:p.commands())if(user.allowed(c.roles())){
            if(!c.selected())create.add(primary(c.name(),"plus",()->run(c)));
            else{
                var b=Design.action(c.name(),null,BG,INK,()->run(c));b.setEnabled(false);selection.add(b);actions.add(b);
            }
        }
        first.add(create,BorderLayout.EAST);put(tools,first,42);
        if(!selection.isEmpty()){tools.add(Box.createVerticalStrut(7));put(tools,actions,41);}
        if(!p.title().equals("Pilotage"))grid.add(tools,BorderLayout.NORTH);
        prev=button("Précédent",()->{offset=Math.max(0,offset-25);render();});
        next=button("Suivant",()->{if(offset+25<visible.size()){offset+=25;render();}});
        status.setPreferredSize(new Dimension(180,38));var foot=block(new BorderLayout());foot.add(status,BorderLayout.WEST);foot.add(row(prev,next),BorderLayout.EAST);
        if(!p.title().equals("Pilotage"))grid.add(foot,BorderLayout.SOUTH);content.add(grid);revalidate();repaint();reload(shortcut);
    }
    private void reload(){reload(null);}
    private void reload(Command shortcut){
        var i=new Input(Map.of("du",from.getText(),"au",to.getText(),"praticien",doctor.getText()));
        ctl.submit(()->ctl.service.read(page,i),rs->{rows=rs;offset=0;render();if(shortcut!=null)run(shortcut);},()->{rows=List.of();render();});
    }
    private String human(String key){
        return switch(key){
            case "id"->"N°";case "prenom"->"Prénom";case "medecin_id"->"Médecin";case "telephone"->"Téléphone";
            case "date_naissance"->"Naissance";case "archive"->"Archivé";case "debut"->"Début";case "arrivee_at"->"Arrivée";
            case "etat_paiement"->"État du paiement";case "reste_exigible"->"Reste à payer";case "total_paye"->"Total payé";
            case "actif"->"Actif";case "libelle"->"Libellé";case "categorie"->"Catégorie";case "quantite"->"Quantité";
            case "role_code"->"Rôles";case "libelle_acte_snapshot"->"Acte";case "nom_medicament_snapshot"->"Médicament";
            case "EN_COURS"->"En cours";case "PLANIFIE"->"Planifié";case "RECU"->"Reçu";case "ARRIVE"->"Arrivé";case "VALIDEE"->"Validée";
            case "PAYEE"->"Payée";case "IMPAYEE"->"Impayée";case "ANNULE"->"Annulé";case "ANNULEE"->"Annulée";case "CONFIRME"->"Confirmé";
            case ""->"—";
            default->Character.toUpperCase(key.charAt(0))+key.substring(1).replace("_id","").replace('_',' ').toLowerCase(Locale.FRENCH);
        };
    }
    private String display(String key,String s){
        if(s==null)return "—";
        if(Set.of("archive","actif").contains(key))return Set.of("1","true","TRUE").contains(s)?"Oui":"Non";
        if(s.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}( [0-9:]+([.][0-9]+)?)?"))
            return s.substring(8,10)+"/"+s.substring(5,7)+"/"+s.substring(0,4)+(s.length()>=16?"  "+s.substring(11,16):"");
        return s;
    }
    private void render(){
        String q=filter.getText().strip().toLowerCase(Locale.ROOT);
        visible=rows.stream().filter(r->r.entrySet().stream().anyMatch(x->(x.getValue()+" "+display(x.getKey(),x.getValue())).toLowerCase(Locale.ROOT).contains(q))).toList();
        int end=Math.min(visible.size(),offset+25);
        var model=new DefaultTableModel(){public boolean isCellEditable(int r,int c){return false;}};
        if(!rows.isEmpty())model.setColumnIdentifiers(rows.get(0).keySet().stream().map(this::human).toArray());
        for(int j=offset;j<end;j++)model.addRow(visible.get(j).entrySet().stream().map(e->display(e.getKey(),e.getValue())).toArray());
        table.setModel(model);selection.forEach(b->b.setEnabled(false));table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        int total=0;
        for(int k=0;k<model.getColumnCount();k++){
            int width=Math.max(70,table.getTableHeader().getFontMetrics(font(13,true)).stringWidth(model.getColumnName(k))+40);
            for(int j=0;j<model.getRowCount();j++)width=Math.max(width,table.getFontMetrics(font(14,true)).stringWidth(model.getValueAt(j,k).toString())+34);
            width=Math.min(width,310);total+=width;table.getColumnModel().getColumn(k).setPreferredWidth(width);
        }
        if(total<grid.getWidth()-38)table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        Component old=((BorderLayout)grid.getLayout()).getLayoutComponent(BorderLayout.CENTER);if(old!=null)grid.remove(old);
        if(end==0){
            var empty=text(q.isBlank()?"Aucun enregistrement à afficher":"Aucun résultat pour cette recherche",16,MUTED,false);
            empty.setHorizontalAlignment(SwingConstants.CENTER);grid.add(empty);
        }else if(page.title().equals("Pilotage")){
            var metrics=block(new GridLayout(0,3,12,12));
            visible.get(0).forEach((k,v)->{
                var tile=card(new BorderLayout(),BG,18);tile.add(text(k,14,MUTED,true),BorderLayout.NORTH);
                tile.add(text(v,25,ACCENT,true));metrics.add(tile);
            });grid.add(metrics);
        }else grid.add(scroll(table));
        status.setText(end==0?"0 résultat":(offset+1)+" à "+end+" sur "+visible.size());
        prev.setEnabled(offset>0);next.setEnabled(end<visible.size());grid.revalidate();grid.repaint();
    }
    private void run(Command c){
        var data=new LinkedHashMap<String,String>();
        if(c.selected()){
            int r=table.getSelectedRow();
            if(r<0){JOptionPane.showMessageDialog(this,"Sélectionnez une ligne.");return;}
            var row=visible.get(offset+table.convertRowIndexToModel(r));
            data.put("ID",row.values().iterator().next());
            if(c.name().startsWith("Modifier")||c.name().startsWith("Déplacer"))data.putAll(row);
        }
        data.put("reference",UUID.randomUUID().toString());
        ctl.submit(()->{
            var lists=new HashMap<String,List<Row>>();
            for(String key:c.fields().replace("?","").split(";"))if(key.endsWith("_id"))lists.put(key,ctl.service.choices(key));
            return lists;
        },lists->form(c,data,lists),()->{});
    }
    private void form(Command c,Map<String,String> data,Map<String,List<Row>> lists){
        var panel=new JPanel(new GridLayout(0,2,12,9));var fields=new LinkedHashMap<String,Supplier<String>>();
        for(String spec:c.fields().split(";")){
            if(spec.isBlank())continue;
            String[] parts=spec.replace("?","").split("=");String key=parts[0];
            boolean optional=spec.contains("?");
            String initial=Objects.toString(data.get(key),"");
            boolean time=Set.of("debut","fin","date_consultation","date_charge").contains(key);
            if(time&&initial.isEmpty())initial=(page.title().equals("Agenda")&&from.getText().equals(to.getText())?LocalDateTime.of(LocalDate.parse(from.getText()),LocalTime.now()):LocalDateTime.now()).plusMinutes(key.equals("fin")?30:0).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
            String hint=time?" (AAAA-MM-JJ HH:mm)":key.startsWith("date_")?" (AAAA-MM-JJ)":"";
            String label=key.replace("_id","").replace('_',' ').replace("Secret","Mot de passe").replace("role code","Rôles").replace("medecin","médecin").replace("prenom","prénom").replace("quantite","quantité").replace("debut","début");
            panel.add(new JLabel(Character.toUpperCase(label.charAt(0))+label.substring(1)+hint+(optional?"":" *")));
            if(parts.length>1||lists.containsKey(key)){
                var combo=new JComboBox<String>();var ids=new ArrayList<String>();
                combo.addItem("— Choisir —");ids.add("");
                if(parts.length>1)for(String x:parts[1].split(",")){combo.addItem(x);ids.add(x);}
                else for(Row x:lists.get(key)){combo.addItem(x.str("id")+" • "+x.str("label"));ids.add(x.str("id"));}
                combo.setSelectedIndex(Math.max(0,ids.indexOf(initial)));
                panel.add(combo);fields.put(key,()->ids.get(combo.getSelectedIndex()));
            }else{
                JTextField f=key.startsWith("Secret")?new JPasswordField(24):new JTextField(initial,24);
                panel.add(f);fields.put(key,f::getText);
            }
        }
        if(fields.isEmpty())panel.add(new JLabel(c.name()+"   •   n° "+data.get("ID")+" ?"));
        if(JOptionPane.showConfirmDialog(this,panel,c.name(),JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)!=0)return;
        fields.forEach((k,v)->data.put(k,v.get()));
        ctl.submit(()->ctl.service.execute(page,c,new Input(data)),s->{
            if(s.startsWith("#PRINT#"))preview(s.substring(7));
            else {JOptionPane.showMessageDialog(this,s);reload();}
        },()->{if(!fields.isEmpty())form(c,data,lists);});
    }
    private void preview(String body){
        JTextArea text=new JTextArea(body,23,60);text.setBorder(pad(22,22));text.setFont(font(15,false));text.setEditable(false);text.setLineWrap(true);text.setWrapStyleWord(true);
        if(JOptionPane.showOptionDialog(this,new JScrollPane(text),"Aperçu",0,-1,null,new String[]{"Imprimer","Fermer"},"Fermer")==0)
            try{text.print();}catch(Exception ex){JOptionPane.showMessageDialog(this,"Impression indisponible.");}
    }
}
