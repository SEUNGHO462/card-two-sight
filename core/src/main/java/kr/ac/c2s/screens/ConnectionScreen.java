package kr.ac.c2s.screens;
import kr.ac.c2s.C2SGame;
import kr.ac.c2s.common.Protocol;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.utils.Align;

public final class ConnectionScreen extends BaseScreen {
    private TextField nickname,host,port,password;
    private boolean localServer=true;
    private String remoteHost="",remotePort,localPort;
    private TextButton create,join,practice,localMode,remoteMode;
    private Label modeHelp;
    public ConnectionScreen(C2SGame app){
        super(app);localServer=app.records.hostLocally;remoteHost=app.records.serverHost;
        remotePort=""+app.records.serverPort;localPort=""+app.records.localServerPort;build();
    }
    private void build(){heading("테이블 입장","혼자 연습하거나, 서버 연결 방식을 선택해 두 사람이 접속하세요.");
        panel(85,185,580,550);portrait(app.records.character,185,420,380,280,true);
        label("닉네임",130,380,150,40,"small",Align.left);nickname=field(app.records.nickname,"닉네임 1~12자",280,375,320,48);nickname.setMaxLength(12);
        practice=button("연습 테이블 입장",140,270,470,70,"primary",()->{if(saveName())app.practice();});practice.setName("practice");
        label("연습 상대와 9라운드 전체 흐름을 확인합니다.",110,210,530,42,"small",Align.center);
        panel(715,185,800,550);gold("2인 온라인 테이블",780,653,670,56,"title");
        localMode=button("내 PC에서 방 열기",765,588,335,52,"small",()->selectMode(true));localMode.setName("connection-local");
        remoteMode=button("다른 서버에 접속",1115,588,335,52,"small",()->selectMode(false));remoteMode.setName("connection-remote");
        label("서버 주소",760,518,180,40,"small",Align.left);host=field(localServer?"127.0.0.1":remoteHost,"접속할 서버 PC의 IP 주소",960,515,490,48);host.setName("connection-host");
        label("포트",760,448,180,40,"small",Align.left);port=field(localServer?localPort:remotePort,"포트",960,445,200,48);port.setMaxLength(5);port.setName("connection-port");
        label("방 비밀번호",760,378,180,40,"small",Align.left);password=field("","방 만들기·입장에 사용할 비밀번호 3~16자",960,375,490,48);password.setMaxLength(16);password.setName("connection-password");
        modeHelp=label("",770,301,680,59,"small",Align.topLeft);modeHelp.setWrap(true);
        create=button("",770,237,680,60,"primary",()->enter(true));create.setName("connection-create");
        join=button("기존 방 입장",1125,237,325,60,"default",()->enter(false));join.setName("connection-join");
        paragraph("팀원은 방장 IP·포트·방 비밀번호로 접속하세요.\n외부망 대전에는 별도 네트워크 설정이 필요합니다.",765,190,700,45);
        button("뒤로",60,70,170,50,"small",()->app.go(new CharacterSelectScreen(app)));
        updateMode();
    }
    private void selectMode(boolean local){
        if(app.connecting)return;
        if(localServer!=local){
            if(localServer)localPort=port.getText();else{remoteHost=host.getText();remotePort=port.getText();}
            localServer=local;host.setText(local?"127.0.0.1":remoteHost);port.setText(local?localPort:remotePort);
        }
        updateMode();
    }
    private void updateMode(){
        localMode.setChecked(localServer);remoteMode.setChecked(!localServer);
        host.setDisabled(localServer||app.connecting);
        create.setText(localServer?"서버 실행하고 방 만들기":"새 방 만들기");
        create.setWidth(localServer?680:325);fitText(create);
        join.setVisible(!localServer);join.setDisabled(localServer||app.connecting);
        modeHelp.setText(localServer
            ?"이 게임에서 서버를 자동으로 켭니다. 서버 실행 파일을 따로 열 필요가 없습니다.\n이미 별도 서버를 켰다면 ‘다른 서버에 접속’을 선택하세요."
            :"이미 실행 중인 서버에 연결합니다. 이 PC에서 서버를 추가로 켜지 않습니다.\n서버 주소를 입력한 뒤 새 방을 만들거나 기존 방에 입장하세요.");
    }
    private boolean saveName(){try{app.records.nickname=Protocol.cleanName(nickname.getText());app.records.save();return true;}catch(IllegalArgumentException e){app.toast(e.getMessage());return false;}}
    private void enter(boolean making){
        if(app.connecting||localServer&&!making)return;
        if(!saveName())return;
        try{String word=Protocol.cleanPassword(password.getText());int n=Integer.parseInt(port.getText());if(n<1024||n>65535)throw new IllegalArgumentException("포트는 1024~65535로 입력하세요.");
            String address=localServer?"127.0.0.1":host.getText().strip();if(address.isBlank())throw new IllegalArgumentException("접속할 서버 주소를 입력하세요.");
            app.records.hostLocally=localServer;
            if(localServer)app.records.localServerPort=n;
            else{app.records.serverHost=address;app.records.serverPort=n;}
            app.records.save();
            app.online(address,n,word,making,localServer&&making);
        }catch(IllegalArgumentException e){app.toast(e instanceof NumberFormatException?"포트 번호를 숫자로 입력하세요.":e.getMessage());}
    }
    @Override public void render(float delta){
        create.setDisabled(app.connecting);join.setDisabled(localServer||app.connecting);practice.setDisabled(app.connecting);
        localMode.setDisabled(app.connecting);remoteMode.setDisabled(app.connecting);host.setDisabled(localServer||app.connecting);port.setDisabled(app.connecting);password.setDisabled(app.connecting);nickname.setDisabled(app.connecting);
        super.render(delta);
    }
    @Override protected void back(){app.disconnect();app.go(new CharacterSelectScreen(app));}
}
