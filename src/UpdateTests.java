import java.io.*;
import java.net.URI;
import java.nio.file.*;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.*;
import java.util.zip.*;

final class UpdateTests {
    static void check(boolean ok,String name){FarmTests.check(ok,"updater: "+name);}
    interface IOAction {void run() throws Exception;}
    static void reject(IOAction action,String name)throws Exception{try{action.run();throw new AssertionError("accepted "+name);}catch(IllegalArgumentException|IOException expected){check(true,name);}}
    static String json(String tag,boolean draft,boolean pre,String url,long size,String digest){
        return "{\"draft\":"+draft+",\"prerelease\":"+pre+",\"tag_name\":\""+tag+"\",\"assets\":[{\"name\":\"MabiFarmManager-"+tag+"-Windows-x64-portable.zip\",\"browser_download_url\":\""+url+"\",\"state\":\"uploaded\",\"size\":"+size+",\"digest\":\""+digest+"\"}]}";
    }
    static String url(String tag){return ReleaseUpdater.REPO+"/releases/download/"+tag+"/MabiFarmManager-"+tag+"-Windows-x64-portable.zip";}
    static String sha(Path p)throws Exception{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(p)));}
    static Path zip(Path p,Map<String,String> entries)throws IOException{try(ZipOutputStream o=new ZipOutputStream(Files.newOutputStream(p))){for(var e:entries.entrySet()){o.putNextEntry(new ZipEntry(e.getKey()));o.write(e.getValue().getBytes(java.nio.charset.StandardCharsets.UTF_8));o.closeEntry();}}return p;}
    static void clean(Path p)throws IOException{try(var stream=Files.walk(p)){for(Path n:stream.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(n);}}
    static int run()throws Exception{
        int oldCount=FarmTests.count;
        String tag="v0.4.4",digest="sha256:"+"a".repeat(64);
        var release=ReleaseUpdater.parse(json(tag,false,false,url(tag),100,digest));
        check(release!=null&&release.version().equals("0.4.4")&&release.size()==100,"stable higher release");
        check(ReleaseUpdater.parse(json("v0.4.3",false,false,url("v0.4.3"),100,digest))==null,"equal version skipped");
        check(ReleaseUpdater.parse(json("v0.1.9",false,false,url("v0.1.9"),100,digest))==null,"older version skipped");
        check(ReleaseUpdater.parse(json(tag,true,false,url(tag),100,digest))==null,"draft skipped");
        check(ReleaseUpdater.parse(json(tag,false,true,url(tag),100,digest))==null,"prerelease skipped");
        check(ReleaseUpdater.parse(json("v0.4.3-beta",false,false,url("v0.4.3-beta"),100,digest))==null,"nonnumeric skipped");
        check(ReleaseUpdater.compare("0.10.0","0.4.40")>0,"numeric versions");
        reject(()->ReleaseUpdater.parse(json(tag,false,false,"https://evil.example/download.zip",100,digest)),"wrong repo URL");
        reject(()->ReleaseUpdater.parse(json(tag,false,false,url(tag),ReleaseUpdater.LIMIT+1,digest)),"oversized asset");
        reject(()->ReleaseUpdater.parse(json(tag,false,false,url(tag),100,"sha256:123")),"missing or invalid digest");
        reject(()->ReleaseUpdater.parse("{\"draft\":false,\"draft\":false}"),"duplicate JSON");
        check(ReleaseUpdater.allowedRedirect(URI.create("https://release-assets.githubusercontent.com/a")),"approved CDN");
        check(!ReleaseUpdater.allowedRedirect(URI.create("https://github.com.evil.example/a")),"lookalike host rejected");
        check(!ReleaseUpdater.allowedRedirect(URI.create("http://github.com/a")),"HTTP rejected");
        check(!ReleaseUpdater.allowedRedirect(URI.create("https://u@github.com/a")),"credential URL rejected");
        reject(()->ReleaseUpdater.copyBounded(new ByteArrayInputStream(new byte[21]),OutputStream.nullOutputStream(),20),"stream cap");
        long[] ticks={0};
        var in=ReleaseUpdater.deadline(new ByteArrayInputStream(new byte[2]),Duration.ofNanos(2),()->ticks[0]++);
        reject(()->in.read(),"body deadline");
        Path work=Files.createTempDirectory("farm-update-test");
        try{
            var entries=new LinkedHashMap<String,String>();
            for(String name:List.of("MabiFarmManager.exe","app/MabiFarmManager.jar","app/MabiFarmManager.cfg","runtime/bin/java.exe","runtime/bin/javaw.exe","runtime/lib/modules","README.txt"))entries.put(name,"new");
            Path archive=zip(work.resolve("good.zip"),entries);
            var r=new ReleaseUpdater.Release("0.4.4",URI.create(url(tag)),Files.size(archive),sha(archive));
            check(ReleaseUpdater.verify(archive,r),"expected digest");
            check(!ReleaseUpdater.verify(archive,new ReleaseUpdater.Release("0.4.4",r.url(),r.size(),"0".repeat(64))),"wrong digest");
            Path stage=Files.createDirectory(work.resolve("stage"));ReleaseUpdater.extract(archive,stage);
            check(Files.readString(stage.resolve("app/MabiFarmManager.jar")).equals("new"),"expected archive extraction");
            check(ReleaseUpdater.supportsPortable(stage,stage.resolve("app/MabiFarmManager.jar"),stage.resolve("runtime")),"portable identity");
            check(!ReleaseUpdater.supportsPortable(stage,stage.resolve("fake.jar"),stage.resolve("runtime")),"wrong jar unsupported");
            int i=0;
            for(String name:List.of("../outside","app/../bad","runtime/CON.txt","app/Bad.","app/evil:ads","app\\evil","extra.txt","README.txt/evil")){
                var bad=new LinkedHashMap<>(entries);bad.put(name,"bad");Path wrong=zip(work.resolve("bad"+i+".zip"),bad),dest=Files.createDirectory(work.resolve("bad"+i++));
                reject(()->ReleaseUpdater.extract(wrong,dest),"invalid archive entry "+name);
            }
            var duplicate=new LinkedHashMap<>(entries);duplicate.put("APP/MabiFarmManager.jar","bad");Path dup=zip(work.resolve("dup.zip"),duplicate);
            reject(()->ReleaseUpdater.extract(dup,Files.createDirectory(work.resolve("dup"))),"duplicate or unknown case path");
            var missing=new LinkedHashMap<>(entries);missing.remove("runtime/bin/javaw.exe");Path missingZip=zip(work.resolve("missing.zip"),missing);
            reject(()->ReleaseUpdater.extract(missingZip,Files.createDirectory(work.resolve("missing"))),"missing javaw");
            Path root=Files.createDirectory(work.resolve("installed")),backup=Files.createDirectory(work.resolve("backup"));
            Files.writeString(root.resolve("MabiFarmManager.exe"),"old");Files.writeString(root.resolve("my-notes.txt"),"keep");
            boolean[] launched={false};
            UpdateInstaller.replace(root,stage,backup,()->launched[0]=true);
            check(launched[0]&&Files.readString(root.resolve("MabiFarmManager.exe")).equals("new"),"apply moves new app");
            check(Files.readString(backup.resolve("MabiFarmManager.exe")).equals("old"),"backup kept");
            check(Files.readString(root.resolve("my-notes.txt")).equals("keep"),"unmanaged file preserved");
            Path rollback=Files.createDirectory(work.resolve("rollback"));ReleaseUpdater.extract(archive,rollback);
            Path backup2=Files.createDirectory(work.resolve("backup2"));
            Files.writeString(root.resolve("MabiFarmManager.exe"),"old again");
            reject(()->UpdateInstaller.replace(root,rollback,backup2,()->{throw new IOException("launch fail");}),"launch failure");
            check(Files.readString(root.resolve("MabiFarmManager.exe")).equals("old again"),"rollback old launcher");
            check(Files.exists(root.resolve("app/MabiFarmManager.jar"))&&Files.readString(root.resolve("my-notes.txt")).equals("keep"),"rollback preserves app and unmanaged");
            Path state=work.resolve("state.properties");var farm=new FarmPlan.State();
            farm.stock[5]=37;farm.target[0]=101;farm.confirmed[11]=true;farm.rewards[11][0]=4;farm.autoProgramUpdate=false;
            FarmPlan.write(farm,state);var read=FarmPlan.read(state);
            check(read.stock[5]==37&&read.target[0]==101&&read.confirmed[11]&&read.rewards[11][0]==4,"farm state saved");
            check(!read.autoProgramUpdate,"update preference saved");
            check(new FarmPlan.State().autoProgramUpdate,"first run default automatic");
        }finally{clean(work);}
        return FarmTests.count-oldCount;
    }
}









