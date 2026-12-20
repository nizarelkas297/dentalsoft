package ma.dentalsoft.clinic;

import java.awt.*;
import java.awt.geom.*;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.plaf.basic.*;

final class Design {
    static final Color INK=new Color(0x132F40), MUTED=new Color(0x536F80), ACCENT=new Color(0x007769),
        MINT=new Color(0xD8F6ED), WHITE=Color.WHITE, BG=new Color(0xF3F7F9), EDGE=new Color(0xDFE9ED),
        RAIL=new Color(0x102F3E), LIGHT=new Color(0xC0D4DC);
    static Font font(int size,boolean bold){return new Font("Segoe UI",bold?Font.BOLD:Font.PLAIN,size);}
    static void setup(){
        for(String key:new String[]{"Label","TextField","PasswordField","ComboBox","Button","Table","TextArea","OptionPane","TableHeader"})
            UIManager.put(key+".font",font(14,false));
        UIManager.put("Panel.background",WHITE);UIManager.put("OptionPane.background",WHITE);
        UIManager.put("Label.foreground",INK);UIManager.put("Button.foreground",INK);
        UIManager.put("Button.background",BG);UIManager.put("Button.select",MINT);
        UIManager.put("OptionPane.cancelButtonText","Annuler");UIManager.put("OptionPane.okButtonText","Valider");
        for(String k:new String[]{"TextField","PasswordField","ComboBox"}){
            UIManager.put(k+".background",WHITE);UIManager.put(k+".foreground",INK);
            UIManager.put(k+".border",new CompoundBorder(new LineBorder(EDGE,1,true),pad(7,10)));
        }
    }
    static Border pad(int y,int x){return BorderFactory.createEmptyBorder(y,x,y,x);}
    static JLabel text(String s,int n,Color color,boolean strong){
        var l=new JLabel(s);l.setForeground(color);l.setFont(font(n,strong));return l;
    }
    static JPanel block(LayoutManager layout){var p=new JPanel(layout);p.setOpaque(false);return p;}
    static JPanel stack(){var p=block(null);p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));return p;}
    static void put(JPanel p,JComponent c,int height){
        c.setAlignmentX(0);c.setMaximumSize(new Dimension(3000,height));c.setPreferredSize(new Dimension(100,height));
        c.setMinimumSize(new Dimension(1,height));p.add(c);
    }
    static JPanel row(Component... items){
        var p=block(new FlowLayout(FlowLayout.LEFT,6,0));for(var x:items)p.add(x);return p;
    }
    static Graphics2D smooth(Graphics g){
        Graphics2D a=(Graphics2D)g.create();a.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        a.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,RenderingHints.VALUE_STROKE_PURE);return a;
    }
    static JPanel card(LayoutManager layout,Color fill,int gap){
        var p=new JPanel(layout){
            protected void paintComponent(Graphics g){
                var a=smooth(g);a.setColor(fill);a.fillRoundRect(0,0,getWidth(),getHeight(),24,24);
                if(WHITE.equals(fill)){a.setColor(EDGE);a.drawRoundRect(1,1,getWidth()-2,getHeight()-2,23,23);}a.dispose();
            }
        };p.setOpaque(false);p.setBorder(pad(gap,gap));return p;
    }
    static JButton action(String s,String icon,Color bg,Color fg,Runnable fn){
        var b=new JButton(s){
            protected void paintComponent(Graphics g){
                var a=smooth(g);
                var base=isSelected()?ACCENT:bg;
                boolean hover=getModel().isRollover()&&isEnabled();
                a.setColor(getModel().isPressed()?ACCENT.darker():hover?(base.equals(RAIL)?new Color(0x204757):base.equals(ACCENT)?new Color(0x006458):MINT):base);
                a.fillRoundRect(0,0,getWidth(),getHeight(),15,15);
                if(bg.equals(WHITE)||isFocusOwner()){
                    a.setColor(isFocusOwner()?new Color(0x55CABA):EDGE);a.drawRoundRect(1,1,getWidth()-2,getHeight()-2,14,14);
                }
                a.dispose();super.paintComponent(g);
            }
        };
        b.setUI(new BasicButtonUI());b.setOpaque(false);b.setContentAreaFilled(false);b.setFocusPainted(false);
        b.setForeground(fg);b.setFont(font(14,true));b.setRolloverEnabled(true);b.setBorder(pad(9,13));
        if(icon!=null)b.setIcon(glyph(icon,fg));b.setIconTextGap(9);b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addActionListener(e->fn.run());return b;
    }
    static JScrollPane scroll(Component c){
        var s=new JScrollPane(c);s.setBorder(null);s.setOpaque(false);s.getViewport().setOpaque(false);
        s.getVerticalScrollBar().setUnitIncrement(28);
        for(JScrollBar bar:new JScrollBar[]{s.getVerticalScrollBar(),s.getHorizontalScrollBar()}){
            bar.setUI(new BasicScrollBarUI(){
                protected JButton createDecreaseButton(int orientation){JButton b=new JButton();b.setPreferredSize(new Dimension());return b;}
                protected JButton createIncreaseButton(int orientation){return createDecreaseButton(orientation);}
                protected void paintTrack(Graphics g,JComponent c,Rectangle r){}
                protected void paintThumb(Graphics g,JComponent c,Rectangle r){
                    g.setColor(new Color(125,155,168,145));g.fillRoundRect(r.x,r.y,r.width,r.height,8,8);
                }
            });bar.setOpaque(false);bar.setPreferredSize(new Dimension(8,8));
        }return s;
    }
    static Icon glyph(String key,Color color){
        return new Icon(){
            public int getIconHeight(){return 20;}public int getIconWidth(){return 20;}
            public void paintIcon(Component c,Graphics g,int x,int y){
                var a=smooth(g);a.translate(x,y);a.setColor(color);a.setStroke(new BasicStroke(1.65f,1,1));
                switch(key){
                    case "home" -> {for(int i:new int[]{2,11})for(int j:new int[]{2,11})a.drawRoundRect(i,j,6,6,2,2);}
                    case "people" -> {a.drawOval(5,2,7,7);a.drawArc(2,11,13,12,0,180);a.drawArc(12,3,5,6,-80,160);a.drawArc(13,11,6,10,0,75);}
                    case "calendar" -> {a.drawRoundRect(2,4,16,14,3,3);a.drawLine(2,8,18,8);for(int xx:new int[]{6,14})a.drawLine(xx,2,xx,6);a.fillOval(6,11,3,3);}
                    case "clock" -> {a.drawOval(2,2,16,16);a.drawLine(10,5,10,10);a.drawLine(10,10,14,12);}
                    case "plus" -> {a.drawLine(10,3,10,17);a.drawLine(3,10,17,10);}
                    case "search" -> {a.drawOval(3,3,11,11);a.drawLine(13,13,18,18);}
                    case "reload" -> {a.drawArc(3,3,14,14,45,280);a.drawLine(15,1,15,6);a.drawLine(10,6,15,6);}
                    case "finance" -> {a.drawRoundRect(2,4,16,13,3,3);a.drawLine(2,8,18,8);a.drawLine(5,13,9,13);}
                    case "exit" -> {a.drawLine(10,10,18,10);a.drawLine(14,6,18,10);a.drawLine(14,14,18,10);a.drawPolyline(new int[]{10,3,3,10},new int[]{3,3,17,17},4);}
                    case "chart" -> {for(int i=0;i<3;i++)a.drawRoundRect(2+i*6,11-i*4,3,6+i*4,1,1);}
                    case "arrow" -> {a.drawLine(4,10,16,10);a.drawLine(11,5,16,10);a.drawLine(11,15,16,10);}
                    case "tooth" -> {a.translate(1,1);a.scale(.18,.18);a.fill(tooth());}
                    default -> {a.drawRoundRect(4,2,12,16,3,3);a.drawLine(7,7,13,7);a.drawLine(7,11,13,11);}
                }a.dispose();
            }
        };
    }
    static Path2D tooth(){
        Path2D p=new Path2D.Double();p.moveTo(50,10);
        p.curveTo(13,-7,-3,16,11,46);p.curveTo(20,64,17,94,31,95);
        p.curveTo(43,96,39,60,50,60);p.curveTo(61,60,57,96,69,95);
        p.curveTo(83,94,80,64,89,46);p.curveTo(103,16,87,-7,50,10);return p;
    }
    static JPanel banner(boolean tall){
        var panel=new JPanel(new BorderLayout()){
            protected void paintComponent(Graphics g){
                var a=smooth(g);int w=getWidth(),h=getHeight();
                a.setPaint(new GradientPaint(0,0,new Color(0x10384A),w,h,new Color(0x008778)));
                a.fillRoundRect(0,0,w,h,32,32);
                a.translate(tall?w*.5:w-137,tall?h*.59:h*.5);
                double scale=tall?1.75:.96;a.scale(scale,scale);
                a.setColor(new Color(255,255,255,35));
                for(int r=65;r<270;r+=23)a.drawOval(-r,-r,2*r,2*r);
                a.setColor(new Color(122,255,225,44));a.fillOval(-64,-64,128,128);
                a.rotate(.2);a.translate(-50,-50);
                a.setPaint(new GradientPaint(0,20,WHITE,80,90,new Color(0x8AE8D6)));a.fill(tooth());
                a.setColor(WHITE);
                for(int[] xy:new int[][]{{98,-7},{112,8},{-5,78}}){
                    int x=xy[0],y=xy[1];a.fillPolygon(new int[]{x,x+2,x+8,x+2,x,x-2,x-8,x-2},new int[]{y-10,y-2,y,y+2,y+10,y+2,y,y-2},8);
                }a.dispose();
            }
        };panel.setOpaque(false);return panel;
    }
}
