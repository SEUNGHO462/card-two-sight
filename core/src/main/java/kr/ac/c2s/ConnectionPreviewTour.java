package kr.ac.c2s;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Timer;
import kr.ac.c2s.screens.*;
import kr.ac.c2s.server.GameServer;

/** Exercises both connection modes against real local TCP servers. */
public final class ConnectionPreviewTour {
    private final C2SGame app;
    private final FileHandle dir;
    private int step,ticks,port;
    private GameServer external;
    public ConnectionPreviewTour(C2SGame app){this.app=app;dir=Gdx.files.absolute(System.getProperty("c2s.smokeDir",".runtime/connection-preview"));dir.mkdirs();dir.child("PASS.txt").delete();dir.child("FAILED.txt").delete();}
    private Actor find(String name){return ((BaseScreen)app.getScreen()).stage.getRoot().findActor(name);}
    private TextField field(String name){return (TextField)find("connection-"+name);}
    private void click(String name){Actor a=find("connection-"+name);if(!(a instanceof TextButton b)||b.isDisabled())throw new IllegalStateException("Disabled/missing: "+name);b.fire(new ChangeListener.ChangeEvent());}
    private void require(boolean valid,String message){if(!valid)throw new IllegalStateException(message);}
    private void capture(String name){for(int i=0;i<3;i++)app.getScreen().render(.05f);Pixmap p=Pixmap.createFromFrameBuffer(0,0,Gdx.graphics.getBackBufferWidth(),Gdx.graphics.getBackBufferHeight());PixmapIO.writePNG(dir.child(name+".png"),p,-1,true);p.dispose();}
    private void connection(){app.disconnect();app.go(new ConnectionScreen(app));app.getScreen().render(.05f);}
    public void start(){Timer.schedule(new Timer.Task(){@Override public void run(){try{
        if(++ticks>100)throw new IllegalStateException("Connection preview timed out: "+app.toast);
        switch(step){
            case 0->{
                connection();require(field("host").isDisabled(),"Local address must be locked");require(!find("connection-join").isVisible(),"Local mode must not offer join");capture("01-local-server");
                click("remote");require(!field("host").isDisabled(),"Remote address must be editable");require(find("connection-join").isVisible(),"Remote mode must offer join");
                field("password").setText("Preview123");click("create");require(app.toast.contains("서버 주소"),"Empty remote address was accepted");
                field("host").setText("192.168.0.123");click("local");require(field("host").getText().equals("127.0.0.1"),"Local mode did not reset address");click("remote");require(field("host").getText().equals("192.168.0.123"),"Switching modes lost remote address");capture("02-existing-server");
                click("local");try(java.net.ServerSocket free=new java.net.ServerSocket(0)){port=free.getLocalPort();}
                field("port").setText(""+port);click("create");step++;
            }
            case 1->{if(app.getScreen() instanceof LobbyScreen){capture("03-local-room-connected");connection();click("remote");field("host").setText("127.0.0.1");field("port").setText(""+port);field("password").setText("Preview456");click("create");step++;}}
            case 2->{if(app.getScreen() instanceof LobbyScreen){capture("04-existing-server-connected");external=new GameServer(0,null);external.start();connection();click("local");field("port").setText(""+external.port());field("password").setText("Preview789");click("create");require(app.toast.contains("이미 실행"),"Duplicate port explanation absent");capture("05-duplicate-server-guidance");step++;}}
            case 3->{click("remote");field("host").setText("127.0.0.1");field("port").setText(""+external.port());click("create");step++;}
            case 4->{if(app.getScreen() instanceof LobbyScreen){capture("06-external-server-connected");
                kr.ac.c2s.game.RecordStore restored=new kr.ac.c2s.game.RecordStore();
                require(!restored.hostLocally&&restored.serverHost.equals("127.0.0.1")&&restored.serverPort==external.port(),"Connection settings were not persisted");
                connection();require(field("host").getText().equals("127.0.0.1")&&field("port").getText().equals(""+external.port()),"Connection screen did not restore settings");capture("07-restored-address-port");
                try(java.net.ServerSocket free=new java.net.ServerSocket(0)){port=free.getLocalPort();}
                field("port").setText(""+port);field("password").setText("Retry123");click("create");step++;
            }}
            case 5->{if(app.getScreen() instanceof ConnectionScreen&&!app.connecting){
                require(!field("host").isDisabled()&&field("host").getText().equals("127.0.0.1")&&field("port").getText().equals(""+port),"Failed connection lost address or port");
                require(new kr.ac.c2s.game.RecordStore().serverPort==port,"Failed connection was not saved to disk");capture("08-failed-connection-retained");
                dir.child("PASS.txt").writeString("Local/remote TCP connections and duplicate-port guidance passed. Address, port and mode restored from disk; connection failure preserved retry settings.",false,"UTF-8");app.disconnect();external.close();Gdx.app.exit();cancel();
            }}
        }
    }catch(Throwable e){e.printStackTrace();dir.child("FAILED.txt").writeString(e.toString(),false,"UTF-8");if(external!=null)external.close();Gdx.app.exit();cancel();}}},.6f,.5f);}
}
