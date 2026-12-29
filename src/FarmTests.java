import java.nio.file.*;
import java.time.*;
import java.util.*;
import javax.swing.*;

final class FarmTests {
    static int count=0;
    static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);count++;}
    public static void main(String[] args)throws Exception{
        LocalDate tue=LocalDate.of(2026,12,29),wed=tue.plusDays(1);
        check(FarmData.ITEMS.size()==29,"29 products");
        check(FarmData.ORDERS.size()==32,"32 orders");
        for(int i=0;i<FarmPlan.N;i++){check(!FarmPlan.name(i).isBlank(),"name "+i);for(var e:FarmPlan.recipe(i).entrySet())check(e.getKey()!=i&&e.getValue()>0,"recipe edge");}
        for(var order:FarmData.ORDERS){check(!order.requirements().isEmpty(),"nonempty order");for(var e:order.requirements().entrySet())check(e.getKey()<FarmPlan.BASE&&e.getValue()>0,"valid requirement");}
        var s=new FarmPlan.State();
        check(FarmPlan.calculate(s,tue).knownToday()==0,"empty plan");
        s.target[0]=10;s.target[1]=5;s.target[3]=2;
        var p=FarmPlan.calculate(s,tue);
        check(p.action()[29]==12,"ceil 10 to 12 seeds");check(p.action()[30]==6,"ceil 5 to 6 seeds");
        check(p.need()[FarmPlan.POWDER]==8,"powder sum");check(p.need()[FarmPlan.FRUIT]==4,"fruit batches");check(p.need()[FarmPlan.BRANCH]==2,"branch batches");check(p.need()[FarmPlan.GEM]==2,"gem units");
        check(p.knownToday()==8000,"NPC powder cost");
        check(FarmPlan.calculate(s,wed).knownToday()==7600,"Wednesday discount");
        check(FarmPlan.npc(29,wed)==1140&&FarmPlan.npc(32,wed)==4750&&FarmPlan.npc(FarmPlan.POWDER,wed)==950,"Wednesday unit prices");
        check(FarmPlan.npc(36,wed)==-1,"rare price unknown");
        s.stock[FarmPlan.POWDER]=5;s.stock[29]=4;check(FarmPlan.calculate(s,tue).need()[FarmPlan.POWDER]==6,"stock reduces batches");check(FarmPlan.calculate(s,tue).knownToday()==1000,"stock reduces NPC spend");
        s.target[0]=14;check(s.stock[29]==4&&s.stock[FarmPlan.POWDER]==5,"target change preserves stock");
        s=new FarmPlan.State();s.picked[8]=true; s.target[2]=4;
        p=FarmPlan.calculate(s,tue);check(p.need()[2]==9,"order demand");check(p.need()[31]==9,"seed not double counted");
        s.stock[2]=5;p=FarmPlan.calculate(s,tue);check(p.need()[31]==4,"crop stock reduces seed demand");
        s.make[2]=false;check(FarmPlan.calculate(s,tue).knownToday()==4800,"direct seed purchases");
        s.stock[31]=1;check(FarmPlan.calculate(s,wed).knownToday()==3420,"Wednesday missing seeds only");
        s=new FarmPlan.State();s.picked[4]=true;p=FarmPlan.calculate(s,tue);
        check(p.need()[9]==2&&p.need()[10]==2,"crafted product demand");
        check(p.need()[0]==2&&p.need()[2]==2&&p.need()[6]==2&&p.need()[3]==2,"craft expansion");
        s.stock[9]=2;check(FarmPlan.calculate(s,tue).need()[0]==0,"owned craft not re-expanded");
        s.stock[10]=2;check(s.ready(4),"ready");check(s.finish(4),"finish");check(s.complete[4]&&s.stock[9]==0&&s.stock[10]==0,"deduct only actual direct materials");
        check(!s.finish(4),"cannot double finish");check(FarmPlan.calculate(s,tue).need()[9]==0,"completed excluded");
        check(FarmPlan.ordersUsing(FarmPlan.FRUIT).contains(4),"raw to indirect order");check(FarmPlan.ordersUsing(FarmPlan.BRANCH).contains(7),"raw to direct crop order");check(FarmPlan.productsUsing(FarmPlan.POWDER).contains(29),"raw to seed");check(FarmPlan.productsUsing(29).contains(9),"seed to final product");
        check(s.reward(4).isEmpty(),"not confirmed");s.confirmed[4]=true;s.rewards[4][0]=4;check(s.reward(4).orElseThrow()==100000,"4 keys");
        s.rewards[4][1]=1;check(s.reward(4).isEmpty(),"unknown brick not zero");s.rewardUnit[1]=10000;check(s.reward(4).orElseThrow()==110000,"user confirmed NPC price");
        s.cash.add(new FarmPlan.Cash(tue,100000,"판매"));s.cash.add(new FarmPlan.Cash(tue,-1000,"시즈닝"));s.cash.add(new FarmPlan.Cash(wed,-950,"할인 구매"));check(s.income(tue)==100000&&s.expense(tue)==1000&&s.expense(wed)==950,"actual cash preserved");
        s.clearOrders();check(s.cash.size()==3&&s.rewardUnit[1]==10000,"reset preserves ledger and unit prices");
        Path dir=Files.createTempDirectory("farm-plan-test");
        try{
            s.stock[29]=17;s.target[0]=100;s.picked[8]=true;s.autoProgramUpdate=false;Path file=dir.resolve("state.properties");FarmPlan.write(s,file);var read=FarmPlan.read(file);
            check(read.stock[29]==17&&read.target[0]==100&&read.picked[8],"saved plan");check(read.cash.equals(s.cash),"saved cash");check(!read.autoProgramUpdate,"saved update preference");
            Path legacy=dir.resolve("legacy.properties");Files.writeString(legacy,"schema=1\nholding.5=37\nreserve.5=3\nconfirmed.11=true\nreward.11.0=4\nautoProgramUpdate=false\nprice.5=5\nrewardUnit.1=10000\n");
            var imported=FarmPlan.read(legacy);check(imported.stock[5]==34&&imported.confirmed[11]&&imported.picked[11]&&imported.rewards[11][0]==4,"legacy available inventory plus reward imported");check(imported.rewardUnit[1]==-1&&!imported.autoProgramUpdate,"no unverified old price migration");check(Files.readString(legacy).contains("holding.5=37"),"legacy file untouched");
        }finally{UpdateTests.clean(dir);}
        var repeats=new FarmPlan.State();
        repeats.setRepeat(8,3);check(FarmPlan.calculate(repeats,tue).need()[2]==27,"three repeat requirements");
        check(FarmPlan.referenceCost(8,tue).orElseThrow()==10800,"fixed NPC reference ignores existing inventory and make mode");
        check(FarmPlan.threshold(repeats,8,tue).orElseThrow()==60800,"target minimum reward");
        check(FarmPlan.keysFor(60800,25000)==3&&FarmPlan.keysFor(50000,25000)==2,"key equivalent ceil");
        check(FarmPlan.threshold(repeats,8,wed).orElseThrow()==60260,"Wednesday reference");
        check(FarmPlan.threshold(repeats,30,tue).isEmpty(),"rare seed no guessed threshold");
        repeats.setGrade(8,2,2);check(repeats.upfrontBonus(8)==70&&repeats.upfront(8).isEmpty(),"highest grade bonus per crop entry, unknown base");
        repeats.upfrontBase[8]=150;check(repeats.upfront(8).orElseThrow()==220,"estimated upfront base and grade");check(FarmPlan.threshold(repeats,8,tue).orElseThrow()==60800,"upfront not gold");
        repeats.setGrade(0,0,1);repeats.setGrade(0,2,2);check(repeats.upfrontBonus(0)==100,"different crop grades combined by item category");
        check(repeats.upfrontBonus(4)==0,"processed goods no crop bonus");
        repeats.stock[2]=27;repeats.confirmed[8]=true;repeats.rewards[8][0]=4;

        check(repeats.possible(8)==3&&repeats.finish(8),"complete first round without extra steps");
        check(repeats.finished[8]==1&&!repeats.complete[8]&&repeats.remaining(8)==2&&repeats.stock[2]==18,"one round only deducted");
        check(repeats.rounds.size()==1&&repeats.rounds.get(0).amount()==100000&&!repeats.confirmed[8],"reward snapshotted, next round blank");
        check(FarmPlan.calculate(repeats,tue).need()[2]==18,"plan update after a repeat");
        check(repeats.finish(8)&&repeats.rounds.get(1).amount()==-1,"optional reward allowed");
        repeats.confirmed[8]=true;repeats.rewards[8][0]=1;
        check(repeats.finish(8)&&repeats.complete[8]&&repeats.rounds.get(2).amount()==25000,"distinct reward on each round");
        check(!repeats.finish(8)&&repeats.stock[2]==0,"no repeat beyond planned count");
        repeats.setRepeat(8,5);check(!repeats.complete[8]&&repeats.remaining(8)==2,"extend plan after completion");
        check(FarmPlan.calculate(repeats,tue).need()[2]==18,"extend remaining only");
        repeats.clearOrders();check(repeats.rounds.size()==3&&repeats.finished[8]==0,"reset does not erase history");
        Path roundDir=Files.createTempDirectory("round-test");try{
            repeats.setRepeat(8,2);repeats.stock[2]=18;repeats.confirmed[8]=true;repeats.rewards[8][0]=3;repeats.finish(8);repeats.targetProfit=70000;
            Path roundFile=roundDir.resolve("state.properties");FarmPlan.write(repeats,roundFile);var again=FarmPlan.read(roundFile);
            check(again.repeat[8]==2&&again.finished[8]==1&&again.targetProfit==70000,"repeat and goal persisted");
            check(again.rounds.equals(repeats.rounds),"round history persisted");check(again.grades[8][2]==2&&again.upfrontBase[8]==150,"quality and upfront persisted");
            Path old=roundDir.resolve("old.properties");Files.writeString(old,"schema=3\npicked.8=true\ncomplete.8=true\nconfirmed.8=true\nreward.8.0=4\nstock.2=18\n");
            var migrated=FarmPlan.read(old);check(migrated.finished[8]==1&&migrated.complete[8]&&migrated.rounds.get(0).amount()==100000&&migrated.stock[2]==18,"v3 legacy complete migrated");
        }finally{UpdateTests.clean(roundDir);}
        var reset=new FarmPlan.State();
        ZonedDateTime before=ZonedDateTime.of(2026,12,31,6,59,59,0,FarmPlan.KST),after=before.plusSeconds(1);
        check(FarmPlan.dailyKey(before,7).equals(LocalDate.of(2026,12,30))&&FarmPlan.dailyKey(after,7).equals(LocalDate.of(2026,12,31)),"07:00 daily boundary");
        check(FarmPlan.weeklyKey(before).equals(LocalDate.of(2026,12,24))&&FarmPlan.weeklyKey(after).equals(LocalDate.of(2026,12,31)),"Thursday 07:00 weekly boundary");
        reset.lastDaily=FarmPlan.dailyKey(before,7);reset.lastWeekly=FarmPlan.weeklyKey(before);
        reset.setRepeat(8,3);reset.stock[2]=40;reset.target[0]=100;reset.setGrade(8,2,2);reset.upfrontBase[8]=150;reset.confirmed[8]=true;reset.rewards[8][0]=4;reset.finish(8);reset.weeklyDone[0]=true;reset.weeklyDone[1]=true;reset.cash.add(new FarmPlan.Cash(tue,25000,"판매"));
        check(!reset.advanceTime(before)&&reset.finished[8]==1&&reset.weeklyDone[0],"no early reset");
        long oldStock=reset.stock[2];check(reset.advanceTime(after),"day and week rollover");
        check(reset.finished[8]==0&&!reset.complete[8]&&reset.picked[8]&&reset.repeat[8]==3,"daily plan retained and completion reset");
        check(reset.stock[2]==oldStock&&reset.target[0]==100&&reset.grades[8][2]==2&&reset.upfrontBase[8]==150,"materials and grade/base retained");
        check(reset.rounds.size()==1&&reset.rounds.get(0).amount()==100000&&reset.cash.size()==1,"history and gold preserved");
        check(!reset.weeklyDone[0]&&!reset.weeklyDone[1],"weekly checks reset only");
        reset.weeklyDone[0]=true;reset.finish(8);check(!reset.advanceTime(after.plusMinutes(10))&&reset.finished[8]==1&&reset.weeklyDone[0],"no duplicate reset");
        check(!reset.advanceTime(before)&&reset.finished[8]==1,"backward clock no reset");
        check(reset.advanceTime(after.plusDays(1))&&reset.finished[8]==0&&reset.weeklyDone[0],"day rollover not weekly rollover");
        reset.setRepeat(7,1);check(reset.stock[1]==0&&reset.finish(7)&&reset.stock[1]==0,"actual finish permitted without double inventory entry");
        reset.favorite[7]=true;reset.configureDaily(false,7,after.plusDays(1));check(reset.advanceTime(after.plusDays(2))&&reset.finished[7]==1,"daily auto reset off retains progress");
        reset.configureDaily(true,8,after.plusDays(2));check(reset.resetHour==8&&reset.autoDailyReset,"configurable reset hour");
        Path resetDir=Files.createTempDirectory("farm-reset");try{Path file=resetDir.resolve("state");FarmPlan.write(reset,file);var again=FarmPlan.read(file);check(again.resetHour==8&&again.autoDailyReset&&again.weeklyDone[0]&&again.lastDaily.equals(reset.lastDaily)&&again.lastWeekly.equals(reset.lastWeekly),"saved rollover settings and checks");check(again.favorite[7],"favorite persisted");again.clearOrders();check(again.favorite[7],"favorite survives plan reset");}finally{UpdateTests.clean(resetDir);}
        SwingUtilities.invokeAndWait(()->{
            var st=new FarmPlan.State();FarmManager app=new FarmManager(st,null);
            app.om.setValueAt(true,8,0);check(st.picked[8]&&app.plan.need()[2]==9,"UI order selection updates checklist");
            app.navigateOrder(8);app.orderTarget.setValue(3);check(st.repeat[8]==3&&app.plan.need()[2]==27,"UI repeat count updates checklist");
            app.seedTargets[0].setValue(30L);check(app.plan.need()[29]==30,"UI seed target updates checklist");check(app.itemRows.get(0)>=FarmPlan.POWDER,"raw inputs displayed first");check(FarmPlan.prepOrder().size()==FarmPlan.N&&new HashSet<>(FarmPlan.prepOrder()).size()==FarmPlan.N,"prep order no duplicates");app.seedTargets[1].setValue(12L);check(st.target[1]==12,"visible seed target control updates");app.seedModes[1].setSelectedIndex(1);check(!st.make[1]&&FarmPlan.acquisition(st,30),"visible acquisition control updates");check(app.prepCopy(true).contains("오크라 씨앗")&&!app.prepCopy(true).contains("재배"),"purchase collection copy excludes downstream crop tasks");app.seedModes[1].setSelectedIndex(0);
            int row=app.itemRows.indexOf(FarmPlan.POWDER);check(row>=0,"visible powder row");
            app.im.setValueAt(true,row,0);check(st.stock[FarmPlan.POWDER]==app.plan.need()[FarmPlan.POWDER],"UI secure check");app.missingOnly.doClick();check(!app.itemRows.contains(FarmPlan.POWDER),"missing only hides secured materials");app.missingOnly.doClick();check(app.itemRows.contains(FarmPlan.POWDER),"all needs restores secured material");
            long was=st.stock[FarmPlan.POWDER];app.seedTargets[0].setValue(60L);check(st.stock[FarmPlan.POWDER]==was&&app.plan.shortOf(st,FarmPlan.POWDER)>0,"UI increase retains secured quantity");
            app.navigateOrder(4);check(app.selected==4,"UI order navigation");app.toggleFavorite(4);check(st.favorite[4]&&app.om.getValueAt(4,1).equals("★"),"favorite toggle and row");app.favoriteOnly.doClick();check(app.orders.getRowCount()==1,"favorite filter");app.navigateOrder(8);check(app.selected==8&&!app.favoriteOnly.isSelected(),"navigation clears favorites filter");check(app.om.getValueAt(8,4).equals("0/3회"),"combined progress display");
            app.root.setSize(1200,790);FarmManager.layoutTree(app.root);check(app.tabs.getTabCount()==2,"two main tabs");app.weeklyChecks[0].doClick();check(st.weeklyDone[0],"weekly UI checkbox");
            FarmPlan.State dashboardState=new FarmPlan.State();dashboardState.setRepeat(8,2);dashboardState.setRepeat(4,1);
            FarmManager d=new FarmManager(dashboardState,null);
            check(d.dashboard.finalNeed[2]==18&&d.plan.need()[2]==20,"dashboard separate direct versus crafting crop totals");
            d.dashboard.feedChecks.get(2).doClick();check(dashboardState.stock[2]==18&&d.plan.shortOf(dashboardState,2)==2,"feed check preserves shared crop shortage");
            d.dashboard.cropChecks.get(2).doClick();check(dashboardState.stock[2]==20&&d.dashboard.feedChecks.get(2).isSelected(),"crop check syncs feed");
            d.dashboard.productChecks.get(9).doClick();check(dashboardState.stock[9]==2&&d.dashboard.feedChecks.get(9).isSelected()&&d.plan.need()[2]==18&&dashboardState.stock[2]==18,"production consumes checked crop, reduces requirement and syncs feed");
            d.dashboard.activate(8,1);check(d.dashboard.finalNeed[2]==27&&dashboardState.stock[2]==18&&!d.dashboard.feedChecks.get(2).isSelected()&&d.dashboard.shortageLabels.get(2).getText().equals("부족 9개"),"target increase retains acquired quantity");
            d.dashboard.finishButtons.get(8).doClick();check(dashboardState.finished[8]==1&&d.dashboard.finalNeed[2]==18&&dashboardState.stock[2]==9,"one click completion removes one round");
            d.dashboard.finishButtons.get(4).doClick();check(!d.dashboard.feedChecks.containsKey(9)&&!d.dashboard.productChecks.containsKey(9),"completed order removed from feeds");
            var picker=d.dashboard.new OrderPicker();
            check(picker.visibleIds.subList(0,2).equals(java.util.List.of(4,8)),"registered orders sorted ahead of unregistered");
            check(picker.buttons.get(4).getText().equals("- 제거")&&picker.buttons.get(0).getText().equals("+ 추가"),"clear selection actions");
            check(picker.buttons.get(4).isEnabled(),"completed order can be removed");
            long checkedCrop=dashboardState.stock[2];int roundsBefore=dashboardState.rounds.size();
            picker.buttons.get(4).doClick();
            check(!dashboardState.picked[4]&&dashboardState.finished[4]==1&&dashboardState.rounds.size()==roundsBefore,"remove completed order without erasing history");
            check(picker.visibleIds.get(0)==8&&picker.buttons.get(4).getText().equals("+ 추가"),"removed order moves to available group");
            picker.buttons.get(4).doClick();
            check(dashboardState.picked[4]&&dashboardState.complete[4]&&dashboardState.finished[4]==1,"readd preserves completed order");
            d.dashboard.removeButtons.get(8).doClick();
            check(!dashboardState.picked[8]&&d.dashboard.finalNeed[2]==0&&dashboardState.stock[2]==checkedCrop,"main remove updates demand without losing acquired crops");
            check(dashboardState.finished[8]==1&&dashboardState.repeat[8]==3,"main remove retains progress and repeats");
            picker.rebuild(false);picker.buttons.get(8).doClick();
            check(dashboardState.picked[8]&&d.dashboard.finalNeed[2]==18&&dashboardState.stock[2]==checkedCrop,"readd restores remaining demand");
            picker.search.setText(FarmData.ORDERS.get(8).name());check(picker.visibleIds.equals(java.util.List.of(8)),"picker search filters visible rows");
            picker.search.setText("");picker.favorites.doClick();check(picker.visibleIds.isEmpty(),"picker favorite filter");
            picker.favorites.doClick();check(picker.visibleIds.size()==32,"picker list includes all orders once");
            check(d.orders.convertRowIndexToModel(0)==4&&d.orders.convertRowIndexToModel(1)==8,"detailed catalog registered-first sort");
            d.dashboard.seedToggle.doClick();check(d.dashboard.seeds.isVisible(),"seed details expandable");d.dashboard.seedToggle.doClick();check(!d.dashboard.seeds.isVisible(),"seed details collapsible");
                                    FarmPlan.State acquired=new FarmPlan.State();acquired.setRepeat(4,1);acquired.stock[0]=2;acquired.stock[2]=2;
            FarmManager acquiredApp=new FarmManager(acquired,null);acquiredApp.dashboard.feedChecks.get(9).doClick();
            check(acquired.stock[9]==2&&acquired.stock[0]==2&&acquired.stock[2]==2,"already acquired product does not consume crops");
            check(!acquired.finishProduction(9,2)&&acquired.stock[0]==2,"repeated production completion cannot consume twice");
            FarmPlan.State partial=new FarmPlan.State();partial.setRepeat(4,2);partial.stock[9]=1;partial.stock[0]=1;partial.stock[2]=9;
            check(partial.finishProduction(9,4)&&partial.stock[9]==4&&partial.stock[0]==0&&partial.stock[2]==6,"partial production consumes only additional units and never negative");
            check(!partial.finishProduction(2,4),"cannot complete production on a crop");
            check(FarmManager.appIcon()!=null,"packaged application icon");
            JButton primary=FarmManager.primary("테스트");primary.setSize(150,40);
            var img=new java.awt.image.BufferedImage(150,40,java.awt.image.BufferedImage.TYPE_INT_RGB);
            var gp=img.createGraphics();primary.paint(gp);gp.dispose();
            check(new java.awt.Color(img.getRGB(12,18)).equals(FarmManager.GREEN),"primary background explicitly painted");
            check(primary.getForeground().equals(FarmManager.WHITE),"primary readable text");
            primary.getModel().setRollover(true);gp=img.createGraphics();primary.paint(gp);gp.dispose();
            check(new java.awt.Color(img.getRGB(12,18)).equals(new java.awt.Color(15,81,64)),"primary hover dark readable");
            primary.setEnabled(false);gp=img.createGraphics();primary.paint(gp);gp.dispose();
            check(new java.awt.Color(img.getRGB(12,18)).equals(new java.awt.Color(231,235,232)),"disabled distinct background");
        });
        UpdateTests.run();System.out.println("PASS: "+count+" checks");
    }
}











