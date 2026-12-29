package ua.vortex.client;

import static com.mojang.blaze3d.platform.InputConstants.*;
import static ua.vortex.client.Features.*;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;

final class VortexMenu extends Screen {
    private static final int WHITE=0xfff5f6fc, MUTED=0xffa2a9bd;

    static final String[] TABS_UI={"Combat","Movement","Render","Player","World","Settings"};
    private static final int W=640,H=386, PAGE=12;
    private static final int PW=90,PH=22;
    private static final String[][] CARDS={
        {"AURA","CPS","DIST","MULTI"},{"VELOCITY","VELOCITY","BLAST"},{"SPEED","SPEED_MODE","BOOST"},
        {"FLY","LIFT"},{"REACH","EXTEND"},{"CRITS","CRIT_MODE"},
        {"MONSTERS","ESP_MODE","ACCENT"},{"CHAMS"},{"custom"}
    };
    private static final int[][] POS={{156,55},{314,55},{472,55},{156,165},{314,146},{472,146},
        {156,237},{314,220},{314,271}};
    private static final int[][] ICONS={
        {7,15,31,62,572,312,240,96,240,280,512},
        {192,448,960,992,496,248,127,63,0,511,0},
        {0,248,396,546,1105,1105,546,396,248,0,0},
        {112,248,248,248,112,0,508,1022,1022,1022,0},
        {248,324,546,2047,1105,1105,2047,546,324,248,0},
        {112,626,1022,1935,1783,1783,1935,1022,626,112,0},
        {2047,1025,1025,1025,1025,1025,2047,32,32,248,0}
    };
    private final KeyMapping toggle;
    private final List<Cell> cells=new ArrayList<>();
    private Features features;
    private List<Entry> results;
    private EditBox search;
    private String query="";
    private Cell sliding;
    private Entry picker;
    private int px,py,pcols,prows,selected,tab,page,pages;
    private float scale,ox,oy;
    private boolean mini,hudOnly;
    private long warningUntil;
    private final int[] trailX=new int[9],trailY=new int[9];

    VortexMenu(KeyMapping toggle) {
        super(Component.literal("VORTEX"));
        this.toggle=toggle;
    }

    @Override
    protected void init(){
        if(features==null) features=new Features(minecraft.options);
        cells.clear(); picker=null; sliding=null;
        float fit=Math.min((width-12f)/W,(height-14f)/H);
        float ratio=minecraft.getWindow().getHeight()>=720?.73f:.94f;
        scale=Math.min(fit,Math.max(.42f,fit*ratio));
        ox=(width-W*scale)/2; oy=(height-H*scale)/2;
        search=new EditBox(font,413,16,155,13,Component.literal(tr("search")));
        search.setBordered(false); search.setTextShadow(false);
        search.setTextColor(WHITE); search.setHint(Component.literal(tr("search")));
        search.setMaxLength(48); search.setValue(query);
        search.setResponder(s->{query=s; page=0; hudOnly=false; filter();});
        addRenderableWidget(search);
        for(int i=0;i<6;i++) addRenderableWidget(new Cell(12,55+i*34,117,29,i,TABS_UI[i]));
        for(int i=0;i<24;i++) cells.add(addRenderableWidget(new Cell(0,0,148,40,-1,"")));
        addRenderableWidget(new Cell(561,358,30,22,-2,"<"));
        addRenderableWidget(new Cell(596,358,30,22,-3,">"));
        addRenderableWidget(new Cell(608,8,23,24,-4,"x"));
        addRenderableWidget(new Cell(580,8,23,24,-5,"-"));
        filter();
    }

    static int category(Entry e) {
        return switch(e.id()){
            case "SPEED_MODE","SPEED","BOOST","FLY","LIFT","HIGHJUMP","STEP","SWIM","GRAVITY","NOFALL","SPRINT" -> 1;
            case "MINE","BUILD","FIRE","BREATH","DIM","CHUNK","BLOCK","COORDS","CLOCKGAME" -> 4;
            case "HEAL","FEED","SHIELD","hand" -> 3;
            case "ZOOM","ZOOMFOV","GLOW","GAP","DOT","CROSS","SIZE_CROSS" -> 2;
            default -> switch(e.group()){
                case 8 -> 0;
                case 4 -> 1;
                case 3 -> 2;
                case 2 -> 3;
                case 1 -> 4;
                default -> 5;
            };
        };
    }

    private boolean featured(){return tab==0 && query.isBlank() && !hudOnly;}
    private boolean home(){return featured() && page==0;}
    private void filter(){
        sliding=null;
        results=features.entries.stream().filter(e->!query.isBlank()?e.matches(0,query):
                hudOnly?e.group()==7:category(e)==tab).toList();
        pages=Math.max(1,Math.ceilDiv(results.size(),PAGE)+(featured()?1:0));
        page=Math.clamp(page,0,pages-1);
        for(Cell c:cells){c.visible=false;c.entry=null;c.knob=-1;}
        if(home()){
            int k=0;
            for(int i=0;i<CARDS.length;i++){
                int x=POS[i][0],y=POS[i][1];
                for(int j=0;j<CARDS[i].length;j++){
                    String id=CARDS[i][j];
                    Entry e=id.equals("custom")?new Entry(7,"custom","",()->"",n->showHud()):
                            features.entries.stream().filter(t->t.id().equals(id)).findFirst().orElseThrow();
                    cells.get(k++).place(e,x,y+(j==0?0:40+(j-1)*19),148,j==0?40:19,j>0);
                }
            }
        }else{
            int start=(page-(featured()?1:0))*PAGE;
            for(int i=0;i<PAGE && start+i<results.size();i++)
                cells.get(i).place(results.get(start+i),156+i%3*158,55+i/3*74,148,66,false);
        }
    }

    private void showHud(){
        search.setValue("");tab=5;page=0;hudOnly=true;filter();
    }
    private void scroll(int d){page=Math.clamp(page+d,0,pages-1);filter();}

    @Override
    public boolean mouseScrolled(double mx,double my,double dx,double dy){
        if(!mini && picker==null && sliding==null && dy!=0) scroll(dy>0?-1:1);
        return true;
    }

    private void apply(Entry entry,int i){
        if(entry.group()==8 && !Practice.solo()){
            warningUntil=System.nanoTime()+3000000000L;
            return;
        }
        features.dirty=true;
        entry.select(i);
    }
    private MouseButtonEvent local(MouseButtonEvent e){
        return new MouseButtonEvent((e.x()-ox)/scale,(e.y()-oy)/scale,e.buttonInfo());
    }

    private void open(Entry entry) {
        picker=entry;
        selected=Math.max(0,entry.index());
        pcols=Math.ceilDiv(entry.modes().size(),Math.max(1,(H-56)/PH));
        prows=Math.ceilDiv(entry.modes().size(),pcols);
        px=(W-pcols*PW)/2;
        py=(H-prows*PH)/2+9;
        search.setFocused(false);
    }

    private int choice(double mx,double my) {
        if (mx<px || my<py || mx>=px+pcols*PW || my>=py+prows*PH) return -1;
        int i=(int)(my-py)/PH*pcols+(int)(mx-px)/PW;
        return i<picker.modes().size()?i:-1;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e,boolean twice) {
        e=local(e);
        if(mini){
            if(e.y()>=0 && e.y()<40 && e.x()>=0 && e.x()<W){
                if(e.x()>607) onClose(); else mini=false;
            }
            return true;
        }
        if (picker==null) return super.mouseClicked(e,twice);
        int i=choice(e.x(),e.y());
        if (i>=0 && e.button()==MOUSE_BUTTON_LEFT) apply(picker,i);
        picker=null;
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e,double dx,double dy) {
        e=local(e);
        if (sliding==null) return picker!=null || super.mouseDragged(e,dx/scale,dy/scale);
        sliding.slide(e.x());
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        sliding=null;
        return super.mouseReleased(local(e));
    }

    private void drawPicker(GuiGraphicsExtractor g,int mx,int my) {
        
        int pw=PW*pcols;
        g.fill(0,0,W,H,0x99070a15);
        int box=Math.max(pw+16,160);
        round(g,(W-box)/2,py-28,box,prows*PH+36,10,0xff343b52);
        round(g,(W-box)/2+1,py-27,box-2,prows*PH+34,9,0xff191c29);
        String title=tr(picker.id());
        g.text(font,title,(W-font.width(title))/2,py-18,WHITE,false);
        for (int i=0;i<picker.modes().size();i++) {
            int a=px+i%pcols*PW,b=py+i/pcols*PH;
            boolean hover=choice(mx,my)==i;
            int color=hover?0xff47587d:i==picker.index()?0xff30446e:i==selected?0xff353a51:0xff222635;
            round(g,a+1,b+1,PW-2,PH-2,5,color);
            String s=picker.modes().get(i);
            g.text(font,s,a+(PW-font.width(s))/2,b+5,i==picker.index()?VortexHud.accent():WHITE,false);
        }
    }

    private static void icon(GuiGraphicsExtractor g,int x,int y,int group,int color) {
        int[] mask=ICONS[group];
        for(int r=0;r<mask.length;r++) for(int c=0;c<11;c++)
            if((mask[r]&(1024>>c))!=0)g.fill(x+c,y+r,x+c+1,y+r+1,color);
    }

    private String titleOf(Entry e){
        if(!home())return tr(e.id());
        return switch(e.id()){
            case "SPEED_MODE","CRIT_MODE","ESP_MODE" -> "Mode";
            case "custom" -> "HUD Customizer";
            case "DIST" -> "Range";
            case "MULTI" -> "Multi-Target";
            case "BOOST" -> "Speed %";
            case "SPRINT" -> "State HUD";
            case "CPS" -> "CPS";
            case "BLAST" -> "Blast";
            case "LIFT" -> "Lift";
            case "EXTEND" -> "Range +";
            case "ACCENT" -> "Color";
            case "RANGE" -> "Range";
            default -> tr(e.id());
        };
    }

    private final class Cell extends AbstractButton {
        final int type;
        double knob=-1;
        long lastFrame;
        Entry entry;
        boolean compact;
        void place(Entry e,int x,int y,int w,int h,boolean small){
            entry=e;compact=small;visible=true;
            setX(x);setY(y);setWidth(w);setHeight(h);
            setMessage(Component.literal(titleOf(e)));
        }
        boolean resistance(){return home() && !compact && entry!=null && entry.id().equals("VELOCITY");}
        int trackX(){return getX()+(compact?66:10);}
        int trackSize(){return getWidth()-(compact?101:20);}
        Cell(int x,int y,int w,int h,int type,String label) {
            super(x,y,w,h,Component.literal(label));
            this.type = type;
        }

        @Override
        protected boolean isValidClickButton(MouseButtonInfo info) {
            return info.button()==MOUSE_BUTTON_LEFT || (entry!=null && info.button()==MOUSE_BUTTON_RIGHT);
        }

        @Override
        public void onClick(MouseButtonEvent event,boolean twice) {
            if (entry!=null && entry.slider() && !resistance() && (compact?event.x()>=trackX()-3 && event.x()<=trackX()+trackSize()+3:event.y()>=getY()+getHeight()-19) && event.button()==MOUSE_BUTTON_LEFT) {
                sliding=this;
                slide(event.x());
            } else onPress(event);
        }

        void slide(double mx) {
            int last=entry.modes().size()-1;
            int index=Math.clamp(Math.round((mx-trackX())*last/trackSize()),0,last);
            if (index!=entry.index()) apply(entry,index);
        }

        @Override
        public void onPress(InputWithModifiers input) {
            switch (type) {
                case -4 -> onClose();
                case -5 -> {mini=true;VortexMenu.this.setFocused(null);}
                case -3 -> scroll(1);
                case -2 -> scroll(-1);
                case -1 -> {
                    if (entry==null) return;
                    if (resistance()) apply(entry,entry.index()>0?0:10);
                    else if (entry.modes().isEmpty()) apply(entry,0);
                    else if (entry.toggle()) apply(entry,entry.index()==1?0:1);
                    else open(entry);
                }
                default -> {
                    tab = type;
                    page=0; hudOnly=false;
                    search.setValue("");
                    filter();
                }
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput out) {
            defaultButtonNarrationText(out);
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float delta) {
            int a=getX(),b=getY(),cw=getWidth(),ch=getHeight(),line=b+(ch-8)/2;
            int accent=menuColor();
            boolean hover=picker==null && (isMouseOver(mx,my) || isFocused());
            String name=getMessage().getString();
            if(entry==null){
                boolean chosen=type>=0 && type==tab && query.isBlank();
                if(chosen || hover){
                    if(chosen && ViewSettings.FX.on()) round(g,a-3,b-3,cw+6,ch+6,8,0x23b469ff);
                    round(g,a,b,cw,ch,6,chosen?accent:0xff594474);
                    round(g,a+1,b+1,cw-2,ch-2,5,chosen?0xff37274e:0xff28223c);
                }
                if(type>=0)icon(g,a+10,line-1,type,chosen?WHITE:MUTED);
                g.text(font,name,type>=0?a+31:a+(cw-font.width(name))/2,line,chosen||hover?WHITE:MUTED,false);
                return;
            }
            if(!home()){
                round(g,a,b,cw,ch,6,hover?accent:0xff39334e);
                round(g,a+1,b+1,cw-2,ch-2,5,hover?0xff2b2142:0xff1c1a2e);
            }else if(hover)round(g,a+3,b+1,cw-6,ch-2,4,0x554f3a70);
            int end=a+cw-10;
            boolean isSwitch=entry.toggle() || resistance();
            boolean active=isSwitch && entry.index()>0 && (entry.group()!=8 || Practice.solo());
            if(compact){
                if(entry.id().equals("VELOCITY"))name="Horizontal";
                g.text(font,name,a+9,line,hover?WHITE:MUTED,false);
            }else{
                int iy=b+(home()?11:13);
                icon(g,a+9,iy,entry.id().equals("custom")?6:category(entry),accent);
                if(entry.id().equals("custom")){
                    g.text(font,name,a+27,line,WHITE,false);return;
                }
                String first=font.plainSubstrByWidth(name,cw-(isSwitch?68:36));
                g.text(font,first,a+27,iy-1,WHITE,false);
                String sub=first.length()<name.length()?name.substring(first.length()).strip():
                    isSwitch?(active?"ENABLED":"DISABLED"):tr(TABS[entry.group()]);
                g.text(font,font.plainSubstrByWidth(sub,cw-31),a+27,iy+11,active?accent:MUTED,false);
            }
            if(isSwitch){
                int sy=compact?line-2:b+12;
                long now=System.nanoTime();
                double target=active?1:0;
                knob=knob<0 || !ViewSettings.FX.on()?target:knob+(target-knob)*(1-Math.exp(-(now-lastFrame)/52000000.));
                lastFrame=now;
                if(active && ViewSettings.FX.on())round(g,end-29,sy-3,32,20,10,0x45ab48ff);
                round(g,end-26,sy,26,14,7,active?accent:0xff46405b);
                round(g,end-24+(int)Math.round(knob*12),sy+2,10,10,5,active?WHITE:0xffb6aec6);
                if(!home())g.text(font,entry.value().get(),a+10,b+46,active?accent:MUTED,false);
                return;
            }
            String v=entry.value().get();
            if(entry.slider()){
                int tx=trackX(),len=trackSize(),dy=compact?line+3:b+54;
                int dx=Math.max(0,entry.index())*len/(entry.modes().size()-1);
                round(g,tx,dy,len,3,1,0xff453e59);
                if(dx>0)round(g,tx,dy,dx,3,1,accent);
                round(g,tx+dx-4,dy-2,8,8,4,accent);
                g.text(font,v,end-font.width(v),compact?line:b+39,WHITE,false);
            }else{
                int vx=compact?a+51:a+9,vy=compact?line:b+45;
                round(g,vx,vy-4,end-vx,16,4,0xff2f2944);
                g.text(font,font.plainSubstrByWidth(v,end-vx-17),vx+5,vy,WHITE,false);
                g.text(font,"v",end-11,vy,MUTED,false);
            }
        }
    }

    private static int menuColor() {
        return VortexHud.accent();
    }

    private void backdrop(GuiGraphicsExtractor g) {
        g.fillGradient(0,0,width,height,0xad0c0920,0xd2090719);
        if (!ViewSettings.FX.on()) return;
        double t=System.nanoTime()/1e9;
        for (int i=0;i<width;i+=40) g.fill(i,0,i+1,height,0x124e4577);
        for (int i=0;i<height;i+=40) g.fill(0,i,width,i+1,0x124e4577);
        for (int i=0;i<44;i++) {
            int u=(int)(width*(.5+.48*Math.sin(t*.18+i*9.17)));
            int v=height-1-(int)((i*71+t*(5+i%7))%height);
            g.fill(u,v,u+2,v+2,0x889c63de);
        }
    }

    static void round(GuiGraphicsExtractor g,int x,int y,int w,int h,int r,int color) {
        r = Math.min(r,Math.min(w,h)/2);
        if (h>2*r) g.fill(x,y+r,x+w,y+h-r,color);
        for (int i=0; i<r; i++) {
            double dy=r-i-.5;
            int inset=r-(int)Math.round(Math.sqrt(r*r-dy*dy));
            g.fill(x+inset,y+i,x+w-inset,y+i+1,color);
            g.fill(x+inset,y+h-i-1,x+w-inset,y+h-i,color);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g,int rawX,int rawY,float delta) {
        int mx=(int)Math.floor((rawX-ox)/scale),my=(int)Math.floor((rawY-oy)/scale);
        if(!mini)backdrop(g);
        var pose=g.pose();
        pose.pushMatrix();
        try{
            pose.translate(ox,oy);pose.scale(scale,scale);
            int accent=menuColor(), height=mini?41:H;
            if(!mini && oy/scale>=58 && ViewSettings.BRAND.on() && ViewSettings.HUD.on()){
                int u=-(int)(ox/scale)+16,v=-(int)(oy/scale)+10;
                VortexHud.logo(g,u,v,39);
                pose.pushMatrix();pose.translate(u+44,v+2);pose.scale(2.2f,2.2f);
                g.text(font,"VORTEX",0,0,0xffc9b3ff,false);
                pose.popMatrix();
                g.text(font,"CLIENT  [v0.5]",u+45,v+25,MUTED,false);
                g.fill(u+141,v,u+142,v+39,0xff49405b);
                if(ViewSettings.FPS_COUNT.on())g.text(font,"FPS: "+minecraft.getFps(),u+151,v,WHITE,false);
                var player=minecraft.player;
                if(player!=null){
                    if(ViewSettings.PING.on() && minecraft.getConnection()!=null){
                        var info=minecraft.getConnection().getPlayerInfo(player.getUUID());
                        if(info!=null)g.text(font,"PING: "+info.getLatency()+" ms",u+151,v+10,MUTED,false);
                    }
                    if(ViewSettings.BPS.on())g.text(font,"BPS: "+Math.round(Math.hypot(player.getX()-player.xOld,player.getZ()-player.zOld)*200)/10.,u+151,v+20,MUTED,false);
                    if(ViewSettings.COORDS.on())g.text(font,"XYZ: "+player.getBlockX()+" / "+player.getBlockY()+" / "+player.getBlockZ(),u+151,v+30,MUTED,false);
                }
            }
            if(ViewSettings.FX.on()) for(int i=4;i>0;i--){
                int r=i*3;
                round(g,-r,-r,W+2*r,height+2*r,10+r,0x0eae55ff);
            }
            round(g,0,0,W,height,10,0xff72578e);
            round(g,1,1,W-2,height-2,9,0xff100e20);
            round(g,2,2,W-4,37,8,0xff1c182e);
            VortexHud.logo(g,12,9,22);
            g.text(font,"VORTEX CLIENT",41,16,WHITE,false);
            g.text(font,"// MODULES",122,16,accent,false);
            if(mini){
                g.text(font,"+      x",585,16,WHITE,false);
                return;
            }
            g.fill(1,32,W-1,40,0xff1c182e);
            g.fill(1,40,W-1,41,0xff383048);
            g.fill(1,41,142,H-30,0xff1c192c);
            g.fill(141,41,142,H-30,0xff383048);
            round(g,405,9,168,23,6,search.isFocused()?accent:0xff302a43);
            round(g,406,10,166,21,5,0xff151223);
            if(home()){
                for(int i=0;i<CARDS.length;i++){
                    int a=POS[i][0],b=POS[i][1],ch=42+(CARDS[i].length-1)*19;
                    round(g,a,b,148,ch,6,0xff3e3753);
                    round(g,a+1,b+1,146,ch-2,5,0xff1c192e);
                }
            }
            if(results.isEmpty()) g.text(font,tr("none"),169,69,MUTED,false);
            if(pages>1){
                round(g,630,55,3,286,1,0xff211c31);
                int thumb=286/pages;
                round(g,630,55+page*(286-thumb)/(pages-1),3,thumb,1,accent);
            }
            int active=0;
            for(var e:features.entries)if(e.toggle() && e.index()==1 && (e.group()!=8 || Practice.solo()))active++;
            g.fill(1,H-30,W-1,H-29,0xff3b334f);
            g.text(font,"Active: "+active+" / "+features.entries.size(),14,367,MUTED,false);
            g.text(font,"User: "+font.plainSubstrByWidth(minecraft.getUser().getName(),86),145,367,MUTED,false);
            g.text(font,Practice.solo()?"Singleplayer":"Multiplayer",300,367,MUTED,false);
            g.text(font,"Page  "+(page+1)+" / "+pages,469,367,accent,false);
            g.text(font,"VORTEX  /  0.5.0",21,319,MUTED,false);
            g.text(font,minecraft.getFps()+" FPS",21,333,accent,false);
            super.extractRenderState(g,mx,my,delta);
            Entry hover=null;
            for(Cell c:cells)if(c.visible && c.isMouseOver(mx,my)){hover=c.entry;break;}
            String hint=Spotify.feedback();
            if(System.nanoTime()<warningUntil)hint=tr("soloMessage");
            else if(hint.isEmpty() && hover!=null)hint=tr(hover.id().equals("custom")?"hudMenu":hover.id()+".hint");
            if(!hint.isEmpty()){
                round(g,6,H-27,447,24,6,0xff211b32);
                var lines=font.split(Component.literal(hint),432);
                for(int i=0;i<Math.min(2,lines.size());i++)
                    g.text(font,lines.get(i),13,lines.size()>1?362+i*10:367,WHITE,false);
            }
            if(ViewSettings.TRAIL.on()){
                for(int i=trailX.length-1;i>0;i--){
                    trailX[i]=trailX[i-1];trailY[i]=trailY[i-1];
                    if(trailX[i]>0)round(g,trailX[i],trailY[i],4,4,2,((180-i*18)<<24)|(accent&0xffffff));
                }
                trailX[0]=mx;trailY[0]=my;
            }
            if(picker!=null) drawPicker(g,mx,my);
        }finally{pose.popMatrix();}
    }

    @Override
    public void removed() {
        if (features!=null && features.dirty) {
            minecraft.options.save();
            ViewSettings.save();
        }
        super.removed();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (toggle.matches(event)) {
            onClose();
            return true;
        }
        if(mini){if(event.key()==KEY_ESCAPE)onClose();else mini=false;return true;}
        if (picker!=null) {
            int count=picker.modes().size();
            switch(event.key()) {
                case KEY_ESCAPE -> picker=null;
                case KEY_RETURN,KEY_NUMPADENTER,KEY_SPACE -> { apply(picker,selected); picker=null; }
                case KEY_LEFT -> selected=Math.floorMod(selected-1,count);
                case KEY_RIGHT -> selected=(selected+1)%count;
                case KEY_UP -> selected=Math.floorMod(selected-pcols,count);
                case KEY_DOWN -> selected=(selected+pcols)%count;
            }
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
