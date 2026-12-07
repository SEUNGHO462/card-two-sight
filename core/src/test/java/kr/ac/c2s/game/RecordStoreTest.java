package kr.ac.c2s.game;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import kr.ac.c2s.common.Protocol.*;
import static org.junit.jupiter.api.Assertions.*;

class RecordStoreTest {
    @TempDir Path directory;
    @Test void koreanRecordsPersistAndDuplicateFinalDoesNotCountTwice() throws Exception {
        String previous=System.getProperty("c2s.dataDir");
        System.setProperty("c2s.dataDir",directory.toString());
        try {
            RecordStore store=new RecordStore();store.nickname="승호";store.character="male_handsome";
            Snapshot s=new Snapshot();s.phase=Phase.FINAL;s.matchId="one-match";s.you=0;s.winner=0;
            store.record(s);store.record(s);
            assertEquals(1,store.wins);assertTrue(store.lastError.isEmpty());
            String json=Files.readString(directory.resolve("기록.json"));assertTrue(json.contains("닉네임"));assertTrue(json.contains("승리"));
            RecordStore restored=new RecordStore();assertEquals("승호",restored.nickname);assertEquals(1,restored.wins);
            restored.record(s);assertEquals(1,restored.wins);
            s.matchId="draw-match";s.winner=-1;restored.record(s);assertEquals(1,new RecordStore().draws);
        } finally {if(previous==null)System.clearProperty("c2s.dataDir");else System.setProperty("c2s.dataDir",previous);}
    }

    @Test void connectionPreferencesSurviveRestartWithoutOverwritingRemoteAddress() throws Exception {
        String previous=System.getProperty("c2s.dataDir");System.setProperty("c2s.dataDir",directory.toString());
        try {
            RecordStore store=new RecordStore();store.nickname="연결 설정";store.wins=7;
            store.serverHost="192.168.0.42";store.serverPort=55001;store.localServerPort=55002;store.hostLocally=false;store.save();
            RecordStore restored=new RecordStore();assertEquals("192.168.0.42",restored.serverHost);assertEquals(55001,restored.serverPort);assertFalse(restored.hostLocally);
            restored.hostLocally=true;restored.save();restored=new RecordStore();
            assertTrue(restored.hostLocally);assertEquals("192.168.0.42",restored.serverHost);assertEquals(55001,restored.serverPort);assertEquals(55002,restored.localServerPort);assertEquals(7,restored.wins);
        } finally {if(previous==null)System.clearProperty("c2s.dataDir");else System.setProperty("c2s.dataDir",previous);}
    }
    @Test void olderRecordFilesKeepExistingRecordsAndUseDefaultConnectionSettings() throws Exception {
        String previous=System.getProperty("c2s.dataDir");System.setProperty("c2s.dataDir",directory.toString());
        try {
            Files.writeString(directory.resolve("기록.json"),"{\"닉네임\":\"기존 사용자\",\"승리\":3}");
            RecordStore restored=new RecordStore();assertEquals("기존 사용자",restored.nickname);assertEquals(3,restored.wins);assertEquals("",restored.serverHost);assertEquals(54555,restored.serverPort);assertEquals(54555,restored.localServerPort);assertTrue(restored.hostLocally);
        } finally {if(previous==null)System.clearProperty("c2s.dataDir");else System.setProperty("c2s.dataDir",previous);}
    }
}
