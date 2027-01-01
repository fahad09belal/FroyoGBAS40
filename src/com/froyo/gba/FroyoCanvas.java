package com.froyo.gba;

import java.io.InputStream;
import javax.microedition.io.Connector;
import javax.microedition.io.InputConnection;
import javax.microedition.io.Connection;
import javax.microedition.lcdui.*;
import javax.microedition.midlet.MIDlet;
import javax.microedition.io.file.FileConnection;
import javax.microedition.io.file.FileSystemRegistry;
import java.util.Enumeration;
import java.util.Vector;

/** Menu, ROM loader, configurable keypad and game screen for MIDP 2.0. */
public final class FroyoCanvas extends Canvas implements Runnable, CommandListener {
    private static final int MENU=0, GAME=1, SETTINGS=2, ASSIGN=3, HELP=4;
    private static final String[] MENU_ITEMS={"Start / Resume","Load Game","Settings","Instructions","Exit"};
    private static final String[] SET_ITEMS={"Display: ","Sound: ","Assign buttons","Back"};
    private static final String[] BUTTON_NAMES={"Left","Right","Up","Down","A","B","Start","Select","L","R"};
    private static final int[] MASKS={GbaInput.LEFT,GbaInput.RIGHT,GbaInput.UP,GbaInput.DOWN,GbaInput.A,GbaInput.B,GbaInput.START,GbaInput.SELECT,GbaInput.L,GbaInput.R};
    private final MIDlet owner;
    private final GbaMachine machine;
    private final GbaProfiler profiler=new GbaProfiler();
    private final int[] keyCodes=new int[10];
    private Thread loopThread;
    private volatile boolean running, paused;
    private int[] phonePixels=new int[128*160];
    private int frameCounter, screen=MENU, menuIndex, settingsIndex, assignIndex=-1;
    private boolean showFps=true, soundEnabled=false, waitingForKey=false;
    private String status="Ready";
    private List browserList;
    private String browserDirectory;
    private final Vector browserUrls=new Vector();
    private final Vector browserDirectories=new Vector();
    private boolean browserAtRoots=true;
    private final Command loadCommand=new Command("Load",Command.OK,1);
    private final Command cancelCommand=new Command("Cancel",Command.BACK,2);
    private final Command openBrowserCommand=new Command("Boot / Open",Command.OK,1);

    public FroyoCanvas(MIDlet midlet,GbaMachine gba) {
        owner=midlet; machine=gba; setFullScreenMode(true); KeyMapStore.load(keyCodes);
    }
    public synchronized void start() {
        if(loopThread==null){running=true;paused=false;loopThread=new Thread(this);loopThread.start();}
        else{paused=false;notifyAll();}
    }
    public synchronized void pause(){paused=true;saveIfPossible();}
    public synchronized void shutdown(){running=false;paused=false;notifyAll();loopThread=null;saveIfPossible();}
    private void saveIfPossible(){if(machine.isLoaded())GbaSaveStore.save(machine);}
    public void run(){
        while(running){
            long start=System.currentTimeMillis();
            if(paused||screen!=GAME||!machine.isLoaded()){
                synchronized(this){try{wait(100);}catch(InterruptedException e){}}
                continue;
            }
            boolean draw=(frameCounter&1)==0;
            int[] source=machine.step(draw);
            if(draw&&source!=null){
                int w=getWidth(),h=getHeight();
                int outW=w,outH=(w*2)/3;
                if(outH>h){outH=h;outW=(h*3)/2;}
                if(outW>0&&outH>0){
                    if(phonePixels.length!=outW*outH)phonePixels=new int[outW*outH];
                    for(int y=0;y<outH;y++){
                        int sy=y*160/outH;
                        int row=y*outW;
                        for(int x=0;x<outW;x++)phonePixels[row+x]=source[sy*240+(x*240/outW)];
                    }
                }
            }
            frameCounter++;
            if(draw){profiler.recordFrame(System.currentTimeMillis()-start);repaint();serviceRepaints();}
            long delay=17-(System.currentTimeMillis()-start);
            if(delay>0)try{Thread.sleep(delay);}catch(InterruptedException e){}
        }
    }
    protected void paint(Graphics g){
        int w=getWidth(),h=getHeight();g.setColor(0x10131a);g.fillRect(0,0,w,h);
        if(screen==GAME&&machine.isLoaded()){
            int dw=w,dh=(w*2)/3;
            if(dh>h){dh=h;dw=(h*3)/2;}
            if(dw>0&&dh>0&&phonePixels.length>=dw*dh)
                g.drawRGB(phonePixels,0,dw,(w-dw)/2,(h-dh)/2,dw,dh,false);
            g.setColor(0xffffff);g.drawString("FroyoGBA",4,2,Graphics.LEFT|Graphics.TOP);
            if(showFps)g.drawString("FPS "+profiler.framesPerSecond(),4,18,Graphics.LEFT|Graphics.TOP);
            g.setColor(0xffcc55);g.drawString("0: Menu",w-4,h-4,Graphics.RIGHT|Graphics.BOTTOM);
            g.setColor(0xffffff);g.drawString("ROM "+machine.romSize()+" B",4,34,Graphics.LEFT|Graphics.TOP);
            g.drawString("CPU unsupported: "+machine.unsupportedInstructions(),4,50,Graphics.LEFT|Graphics.TOP);
            return;
        }
        g.setColor(0x242b38);g.fillRect(0,0,w,35);
        g.setColor(0xffffff);g.drawString("FroyoGBA S40",8,8,Graphics.LEFT|Graphics.TOP);
        g.setColor(0x9daecc);g.drawString(screen==MENU?"MAIN MENU":screen==SETTINGS?"SETTINGS":screen==ASSIGN?"ASSIGN BUTTONS":"INSTRUCTIONS",8,43,Graphics.LEFT|Graphics.TOP);
        if(screen==MENU){
            for(int i=0;i<MENU_ITEMS.length;i++)drawItem(g,w,72+i*29,MENU_ITEMS[i],i==menuIndex);
            g.setColor(0x9daecc);g.drawString(machine.isLoaded()?"Game: loaded ("+machine.romSize()+" bytes)":"No game loaded",8,h-38,Graphics.LEFT|Graphics.TOP);
            g.drawString(status,8,h-20,Graphics.LEFT|Graphics.TOP);
        }else if(screen==SETTINGS){
            for(int i=0;i<SET_ITEMS.length;i++){String s=SET_ITEMS[i];if(i==0)s+=showFps?"On":"Off";if(i==1)s+=soundEnabled?"On":"Off";drawItem(g,w,78+i*34,s,i==settingsIndex);}
        }else if(screen==ASSIGN){
            g.setColor(0xffffff);g.drawString(waitingForKey?"Press the key for:":"Choose a GBA control",8,70,Graphics.LEFT|Graphics.TOP);
            for(int i=0;i<BUTTON_NAMES.length;i++){
                String s=BUTTON_NAMES[i]+": "+(keyCodes[i]==0?"Not assigned":keyLabel(keyCodes[i]));
                drawItem(g,w,96+i*22,s,i==assignIndex);
            }
            if(waitingForKey){g.setColor(0xffcc55);g.drawString("Press a phone key now",8,h-24,Graphics.LEFT|Graphics.TOP);}
        }else{
            String[] lines={"D-pad / assigned keys move the game.","A and B are separate configurable keys.","Start and Select can be assigned too.","L and R shoulder buttons are supported.","Load Game accepts a file:/// URL.","Choose a .gba file from phone storage.","Storage permission is requested by Java ME.","SRAM saves automatically to app storage.","Use 0 / Back to return to the menu."};
            for(int i=0;i<lines.length;i++){g.setColor(0xffffff);g.drawString(lines[i],8,72+i*19,Graphics.LEFT|Graphics.TOP);}
        }
        g.setColor(0xbac5d8);g.drawString("5/8: Select   2/8: Back",8,h-20,Graphics.LEFT|Graphics.BOTTOM);
    }
    private void drawItem(Graphics g,int w,int y,String label,boolean selected){
        if(selected){g.setColor(0x345b91);g.fillRoundRect(4,y-3,w-8,25,5,5);}
        g.setColor(selected?0xffffff:0xd6deeb);g.drawString(label,12,y,Graphics.LEFT|Graphics.TOP);
    }
    private String keyLabel(int key){return key>=32&&key<=126?String.valueOf((char)key):String.valueOf(key);}
    protected void keyPressed(int key){
        if(screen==ASSIGN&&waitingForKey){keyCodes[assignIndex]=key;KeyMapStore.save(keyCodes);waitingForKey=false;status=BUTTON_NAMES[assignIndex]+" assigned";repaint();return;}
        if(screen==GAME){
            int mask=maskForKey(key);
            if((key=='0'||key==KEY_POUND)&&mask==0){saveIfPossible();screen=MENU;menuIndex=0;repaint();return;}
            if(mask!=0)machine.input().press(mask);return;
        }
        int action=getGameAction(key);
        if(screen==MENU){
            if(action==UP||key==KEY_NUM2)menuIndex=(menuIndex+MENU_ITEMS.length-1)%MENU_ITEMS.length;
            else if(action==DOWN||key==KEY_NUM8)menuIndex=(menuIndex+1)%MENU_ITEMS.length;
            else if(action==FIRE||key==KEY_NUM5||key==KEY_NUM8+100)activateMenu();
            else if(key==KEY_NUM0||key==KEY_POUND)menuIndex=4;
        }else if(screen==SETTINGS){
            if(action==UP||key==KEY_NUM2)settingsIndex=(settingsIndex+SET_ITEMS.length-1)%SET_ITEMS.length;
            else if(action==DOWN||key==KEY_NUM8)settingsIndex=(settingsIndex+1)%SET_ITEMS.length;
            else if(action==FIRE||key==KEY_NUM5)activateSetting();
            else if(key==KEY_NUM0||key==KEY_POUND){screen=MENU;}
        }else if(screen==ASSIGN){
            if(action==UP||key==KEY_NUM2)assignIndex=(assignIndex+BUTTON_NAMES.length-1)%BUTTON_NAMES.length;
            else if(action==DOWN||key==KEY_NUM8)assignIndex=(assignIndex+1)%BUTTON_NAMES.length;
            else if(action==FIRE||key==KEY_NUM5){waitingForKey=true;}
            else if(key==KEY_NUM0||key==KEY_POUND){screen=SETTINGS;waitingForKey=false;}
        }else if(screen==HELP&&(key==KEY_NUM0||key==KEY_POUND||action==FIRE)){screen=MENU;}
        repaint();
    }
    protected void keyReleased(int key){if(screen==GAME){int mask=maskForKey(key);if(mask!=0)machine.input().release(mask);}}
    private int maskForKey(int key){
        for(int i=0;i<keyCodes.length;i++)if(keyCodes[i]!=0&&keyCodes[i]==key)return MASKS[i];
        int action=getGameAction(key);
        if(action==LEFT)return GbaInput.LEFT;if(action==RIGHT)return GbaInput.RIGHT;
        if(action==UP)return GbaInput.UP;if(action==DOWN)return GbaInput.DOWN;
        return 0;
    }
    private void activateMenu(){
        if(menuIndex==0){if(machine.isLoaded()){screen=GAME;paused=false;status="Resumed";}else status="Load a game first";}
        else if(menuIndex==1)showLoadPrompt();
        else if(menuIndex==2){screen=SETTINGS;settingsIndex=0;}
        else if(menuIndex==3)screen=HELP;
        else{saveIfPossible();owner.notifyDestroyed();}
        repaint();
    }
    private void activateSetting(){
        if(settingsIndex==0)showFps=!showFps;
        else if(settingsIndex==1)soundEnabled=!soundEnabled;
        else if(settingsIndex==2){screen=ASSIGN;assignIndex=0;}
        else screen=MENU;
        repaint();
    }
    private void showLoadPrompt(){
        if(System.getProperty("microedition.io.file.FileConnection.version")==null){
            status="File browser unavailable: JSR-75 missing";screen=MENU;repaint();return;
        }
        showStorageRoots();
    }
    private void showStorageRoots(){
        browserAtRoots=true;browserDirectory=null;browserUrls.removeAllElements();browserDirectories.removeAllElements();
        browserList=new List("Select storage",List.EXCLUSIVE);
        try{
            Enumeration roots=FileSystemRegistry.listRoots();
            while(roots.hasMoreElements()){
                String root=(String)roots.nextElement();
                String url="file:///"+root;
                browserList.append(root,null);browserUrls.addElement(url);browserDirectories.addElement(Boolean.TRUE);
            }
            if(browserList.size()==0)throw new Exception("No storage roots found");
            browserList.setCommandListener(this);
            browserList.addCommand(openBrowserCommand);
            browserList.addCommand(new Command("Cancel",Command.BACK,2));
            Display.getDisplay(owner).setCurrent(browserList);
        }catch(Exception e){status="Storage access failed: "+e.toString();screen=MENU;Display.getDisplay(owner).setCurrent(this);repaint();}
    }
    private void showDirectory(String url){
        FileConnection fc=null;
        browserAtRoots=false;browserDirectory=url;browserUrls.removeAllElements();browserDirectories.removeAllElements();
        browserList=new List("GBA ROMs and ZIP archives",List.EXCLUSIVE);
        try{
            fc=(FileConnection)Connector.open(url,Connector.READ);
            if(!fc.isDirectory())throw new Exception("Not a directory");
            String parent=parentUrl(url);
            if(parent!=null){browserList.append("../",null);browserUrls.addElement(parent);browserDirectories.addElement(Boolean.TRUE);}
            Enumeration entries=fc.list();
            while(entries.hasMoreElements()){
                String name=(String)entries.nextElement();
                boolean dir=name.endsWith("/");
                if(!dir&&!isGbaRomName(name)&&!isZipArchiveName(name))continue;
                String child=url+name;
                browserList.append(name,null);browserUrls.addElement(child);browserDirectories.addElement(dir?Boolean.TRUE:Boolean.FALSE);
            }
            if(browserList.size()==0){
                browserList.append("No .gba or .zip files in this folder",null);
                browserUrls.addElement(null);browserDirectories.addElement(Boolean.FALSE);
            }
            browserList.setCommandListener(this);
            browserList.addCommand(openBrowserCommand);
            browserList.addCommand(cancelCommand);
            Display.getDisplay(owner).setCurrent(browserList);
        }catch(Exception e){status="Cannot browse: "+e.toString();screen=MENU;Display.getDisplay(owner).setCurrent(this);repaint();}
        finally{if(fc!=null)try{fc.close();}catch(Exception ignored){}}
    }
    private String parentUrl(String url){
        if(url==null||url.length()==0)return null;
        if(url.endsWith(":/"))return null;
        int end=url.endsWith("/")?url.length()-1:url.length();
        int slash=url.lastIndexOf('/',end-1);
        if(slash<0)return null;
        String parent=url.substring(0,slash+1);
        if(parent.equals("file:///")||parent.equals("file://"))return null;
        return parent;
    }
    public void commandAction(Command c,Displayable d){
        if(d==browserList){
            if(c==cancelCommand||c.getCommandType()==Command.BACK){
                if(browserAtRoots){Display.getDisplay(owner).setCurrent(this);screen=MENU;repaint();}
                else{String p=parentUrl(browserDirectory);if(p==null)showStorageRoots();else showDirectory(p);}
                return;
            }
            int index=browserList.getSelectedIndex();
            if(index<0||index>=browserUrls.size()){
                showBrowserMessage("Select a folder or .gba ROM first");
                return;
            }
            String url=(String)browserUrls.elementAt(index);
            boolean dir=((Boolean)browserDirectories.elementAt(index)).booleanValue();
            if(dir){
                if(url==null)showStorageRoots();else showDirectory(url);
                return;
            }
            String selectedName=browserList.getString(index);
            if(url==null){
                showBrowserMessage("Choose a ROM file");
                return;
            }
            if(isZipArchiveName(selectedName)){
                showBrowserMessage("ZIP archive found: extract the .gba file first. ZIP launching is not implemented yet.");
                return;
            }
            if(!isGbaRomName(selectedName)){
                showBrowserMessage("Choose a .gba ROM file");
                return;
            }
            try{
                status="Loading "+browserList.getString(index)+"...";
                loadRom(url);
                status="ROM loaded: "+browserList.getString(index);
                screen=GAME;paused=false;
                Display.getDisplay(owner).setCurrent(this);
                start();
                repaint();
            }catch(Exception e){
                status="ROM load failed: "+e.toString();
                showBrowserMessage(status);
            }
            return;
        }
        Display.getDisplay(owner).setCurrent(this);screen=MENU;repaint();
    }
    private boolean isGbaRomName(String name){
        return name!=null&&name.length()>=4&&name.toLowerCase().endsWith(".gba");
    }
    private boolean isZipArchiveName(String name){
        return name!=null&&name.length()>=4&&name.toLowerCase().endsWith(".zip");
    }
    private void showBrowserMessage(String message){
        Alert alert=new Alert("FroyoGBA",message,null,AlertType.INFO);
        alert.setTimeout(2500);
        Display.getDisplay(owner).setCurrent(alert,browserList);
    }
    private void loadRom(String path)throws Exception{
        if(path==null||path.length()==0)throw new Exception("No ROM selected");
        FileConnection c=null;InputStream in=null;
        try{
            c=(FileConnection)Connector.open(path,Connector.READ);
            if(!c.exists()||c.isDirectory())throw new Exception("Not a readable ROM file");
            long size=c.fileSize();
            if(size<192)throw new Exception("File is too small to be a GBA ROM");
            if(size>16L*1024L*1024L)throw new Exception("ROM is larger than the current 16 MiB memory limit");
            in=c.openInputStream();
            byte[] data=new byte[256*1024];int used=0,n;
            while(true){
                if(used==data.length){
                    if(data.length>=16*1024*1024)throw new Exception("ROM exceeds 16 MiB memory limit");
                    byte[] bigger=new byte[data.length*2];
                    System.arraycopy(data,0,bigger,0,used);data=bigger;
                }
                n=in.read(data,used,data.length-used);
                if(n<0)break;
                if(n==0)continue;
                used+=n;
            }
            if(used<0xc0)throw new Exception("Invalid or short GBA ROM");
            if((data[0xb2]&255)!=0x96)throw new Exception("File is not a valid GBA ROM (header check failed)");
            byte[] rom=new byte[used];System.arraycopy(data,0,rom,0,used);
            machine.loadRom(rom);
            try{GbaSaveStore.load(machine);}catch(Exception saveError){
                status="ROM loaded; save restore unavailable: "+saveError.toString();
            }
        }finally{if(in!=null)try{in.close();}catch(Exception ignored){}if(c!=null)try{c.close();}catch(Exception ignored){}}
    }
}
