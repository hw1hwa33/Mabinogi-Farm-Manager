import javax.swing.*;
import java.awt.*;
import java.nio.file.Path;

/** User-visible controls for the independent farm application. Automatic checks are quiet;
 * a manual check reports its result explicitly, and installation always requires approval. */
final class UpdateController {
    final FarmManager app;
    final JFrame frame;
    final Path root;
    final JButton button;
    final JLabel status=FarmManager.label("업데이트 대기");
    final JPopupMenu menu;
    final JCheckBoxMenuItem auto=new JCheckBoxMenuItem("새 버전 자동 다운로드");
    final JMenuItem check=new JMenuItem("프로그램 업데이트 확인"),apply=new JMenuItem("새 버전 적용 및 재시작");
    final Timer timer;
    boolean busy,stopped;
    ReleaseUpdater.Release pending;
    Path pendingZip;
    String message="업데이트 확인 대기";
    UpdateController(FarmManager app,JFrame frame,Path root){
        this.app=app;this.frame=frame;this.root=root;this.button=app.settingsButton;this.menu=app.settingsMenu;
        status.setForeground(FarmManager.MUTED);status.setFont(FarmManager.BASE.deriveFont(12f));
        auto.setSelected(app.s.autoProgramUpdate);
        auto.addActionListener(e->{
            app.s.autoProgramUpdate=auto.isSelected();
            app.save();
            if(auto.isSelected())check(false);
            else{message=pending!=null?"다운로드 완료 · 적용 가능":"자동 다운로드 꺼짐";refresh();}
        });
        check.addActionListener(e->check(true));
        apply.addActionListener(e->apply());
        menu.addSeparator();menu.add(auto);menu.add(check);menu.add(apply);
        app.updateSlot.add(status);
        timer=new Timer(60*60*1000,e->check(false));
        refresh();
    }
    void start(){if(root!=null){timer.start();if(app.s.autoProgramUpdate)check(false);}}
    void stop(){stopped=true;timer.stop();}
    void refresh(){
        boolean supported=root!=null;
        status.setText(supported?(busy?"업데이트 작업 중":pending!=null?"새 버전 준비됨":!app.s.autoProgramUpdate?"자동 다운로드 꺼짐":message):"포터블 EXE에서 업데이트 지원");
        status.setToolTipText(message);button.setToolTipText(message);status.setVisible(busy||pending!=null);
        button.setText(pending!=null?"설정 · 새 버전":"설정");
        auto.setEnabled(supported&&!busy);check.setEnabled(supported&&!busy);apply.setEnabled(supported&&!busy&&pending!=null);
    }
    void manualResult(String report,boolean error){JOptionPane.showMessageDialog(frame,report,"프로그램 업데이트",error?JOptionPane.WARNING_MESSAGE:JOptionPane.INFORMATION_MESSAGE);}
    void check(boolean manual){
        if(stopped||busy||root==null||(!manual&&!app.s.autoProgramUpdate))return;
        busy=true;message="정식 버전 확인 중";refresh();
        new SwingWorker<ReleaseUpdater.Release,Void>(){
            Path zip;
            protected ReleaseUpdater.Release doInBackground() throws Exception {
                var release=ReleaseUpdater.latest();
                if(release!=null)zip=ReleaseUpdater.download(release,app.savePath.toAbsolutePath().getParent().resolve("updates"));
                return release;
            }
            protected void done(){
                busy=false;if(stopped)return;
                boolean error=false;String report;
                try{
                    pending=get();pendingZip=zip;
                    message=pending==null?"최신 버전 사용 중":"v"+pending.version()+" 다운로드 완료";
                    report=pending==null?"현재 최신 정식 버전(v"+FarmManager.VERSION+")을 사용 중입니다.":message+"\n설정에서 '새 버전 적용 및 재시작'을 선택하세요.";
                }catch(Exception e){
                    Throwable cause=e.getCause()==null?e:e.getCause();
                    message=pending==null?(String.valueOf(cause.getMessage()).contains("공식 릴리즈가 아직 공개되지")?"정식 배포 전":"업데이트 확인 실패"):"다운로드 완료 · 최신 확인 실패";
                    report=message+"\n"+cause.getMessage()+"\n기존 프로그램을 유지합니다.";error=true;
                }
                refresh();if(manual)manualResult(report,error);
            }
        }.execute();
    }
    void apply(){
        if(stopped||busy||root==null||pending==null||pendingZip==null)return;
        // Freeze the exact candidate before the modal dialog dispatches other Swing events.
        var release=pending;var zip=pendingZip;
        busy=true;message="설치 확인 대기";refresh();
        int answer=JOptionPane.showConfirmDialog(frame,"v"+release.version()+" 업데이트를 적용하고 재시작할까요?\n확보량·계획·골드 기록과 설정은 유지됩니다.\n배포 파일은 코드 서명되지 않았으며 GitHub SHA-256을 검증합니다.","프로그램 업데이트",JOptionPane.YES_NO_OPTION);
        if(answer!=JOptionPane.YES_OPTION||stopped){busy=false;message="업데이트 적용 대기";refresh();return;}
        message="설치 준비 중";refresh();
        new SwingWorker<Path,Void>(){
            protected Path doInBackground()throws Exception{return UpdateInstaller.prepare(root,zip,release);}
            protected void done(){
                busy=false;if(stopped)return;
                try{
                    Path work=get();
                    app.persistBeforeUpdate();
                    UpdateInstaller.start(root,work);
                    stop();frame.dispose();System.exit(0);
                }catch(Exception e){message="설치 준비 실패";refresh();manualResult(message+" · 기존 프로그램 유지\n"+(e.getCause()==null?e.getMessage():e.getCause().getMessage()),true);}
            }
        }.execute();
    }
}



