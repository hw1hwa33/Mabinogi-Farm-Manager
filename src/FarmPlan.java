import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;

final class FarmPlan {
    static final int CROPS=9, BASE=29, SEED=29, POWDER=38, FRUIT=39, BRANCH=40, FISH=41, GEM=42, N=43, M=32;
    static final String[] SEED_NAMES={"블랙베리 씨앗","오크라 씨앗","재스민 씨앗","붉은 배나무 영양제","고무나무 영양제","거미 영양제","석영 영양제","꽃양배추 씨앗","황금 호박 씨앗"};
    static final String[] RAW={"탈틴 농장 시즈닝 파우더","나무열매","나뭇가지","생선","보석"};
    static final int[] RAW_IDS={FRUIT,BRANCH,FISH,GEM,BRANCH,FISH,GEM};
    static final String[] REWARD_NAMES={"생활 협회 열쇠","저장고 벽돌","저장고 철판","저장고 도료","저장고 유리"};
    // Only prices independently corroborated; -1 means unconfirmed, never free.
    static final long[] REWARD_DEFAULT={25000,-1,-1,-1,40000};
    static final ZoneId KST=ZoneId.of("Asia/Seoul");
    static LocalDate today(){return LocalDate.now(KST);}
    static ZonedDateTime now(){return ZonedDateTime.now(KST);}
    static LocalDate dailyKey(ZonedDateTime clock,int hour){return clock.withZoneSameInstant(KST).minusHours(hour).toLocalDate();}
    static LocalDate weeklyKey(ZonedDateTime clock){return dailyKey(clock,7).with(java.time.temporal.TemporalAdjusters.previousOrSame(DayOfWeek.THURSDAY));}
    static LocalDate dateOr(String text,LocalDate fallback){try{return LocalDate.parse(text);}catch(Exception e){return fallback;}}
    static String name(int i){return i<BASE?FarmData.ITEMS.get(i).name():i<POWDER?SEED_NAMES[i-SEED]:RAW[i-POWDER];}
    static String category(int i){return i<CROPS?"작물":i<BASE?"가공품":i<POWDER?"씨앗·영양제":"제작 재료";}
    static int batch(int id){return id>=SEED&&id<SEED+3?3:1;}
    static Map<Integer,Integer> recipe(int id){
        if(id<CROPS)return Map.of(SEED+id,1); // planning assumption: 1 harvested crop per planting
        if(id<BASE)return FarmData.parse(FarmData.ITEMS.get(id).recipe());
        if(id>=SEED&&id<SEED+7)return Map.of(POWDER,1,RAW_IDS[id-SEED],1);
        return Map.of();
    }
    static long npc(int i){if(i==POWDER)return 1000;if(i>=SEED&&i<SEED+3)return 1200;if(i>=SEED+3&&i<SEED+7)return 5000;return -1;}
    static long npc(int i,LocalDate date){long value=npc(i);return value>=0&&date.getDayOfWeek()==DayOfWeek.WEDNESDAY?value*95/100:value;}
    static long missing(long req,long stock){return Math.max(0,req-stock);}
    static long batches(long qty,int output){return (qty+output-1)/output;}
    static String recipeText(int id){
        var parts=new ArrayList<String>();recipe(id).entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(e->parts.add(name(e.getKey())+" × "+e.getValue()));
        if(parts.isEmpty())return id>=SEED+7&&id<POWDER?"협동 미션 등으로 획득 (제작·NPC 가격 미확인)":"직접 채집 또는 구매";
        return String.join(" + ",parts)+" → "+name(id)+" × "+batch(id)+(id<CROPS?" (기본 수확 1개 가정)":"");
    }
    record Cash(LocalDate date,long amount,String note){
        Cash {Objects.requireNonNull(date);Objects.requireNonNull(note);if(amount==0||amount>1_000_000_000_000L||amount< -1_000_000_000_000L)throw new IllegalArgumentException("골드 범위 오류");if(note.length()>250)throw new IllegalArgumentException("메모 길이 오류");}
    }
    record Round(int order,String day,long amount,String rewardText) {}
    static final class State {
        long[] stock=new long[N], target=new long[CROPS], rewardUnit=REWARD_DEFAULT.clone();
        boolean[] make=new boolean[CROPS], picked=new boolean[M], complete=new boolean[M], confirmed=new boolean[M], favorite=new boolean[M];
        int[][] rewards=new int[M][5];long[] extra=new long[M];int[] repeat=new int[M],finished=new int[M];int[][] grades=new int[M][CROPS];long[] upfrontBase=new long[M];long targetProfit=50_000;ArrayList<Round> rounds=new ArrayList<>();
        ArrayList<Cash> cash=new ArrayList<>();
        boolean autoProgramUpdate=true,autoDailyReset=true;int resetHour=7;LocalDate lastDaily=dailyKey(now(),resetHour),lastWeekly=weeklyKey(now());boolean[] weeklyDone=new boolean[3];
        State(){Arrays.fill(make,0,7,true);Arrays.fill(repeat,1);Arrays.fill(upfrontBase,-1);}
        int upfrontBonus(int i){int sum=0;for(int item:FarmData.ORDERS.get(i).requirements().keySet())if(item<CROPS)sum+=switch(grades[i][item]){case 1->30;case 2->70;default->0;};return sum;}
        OptionalLong upfront(int i){return upfrontBase[i]<0?OptionalLong.empty():OptionalLong.of(upfrontBase[i]+upfrontBonus(i));}
        void setGrade(int i,int crop,int grade){if(crop<0||crop>=CROPS||!FarmData.ORDERS.get(i).requirements().containsKey(crop)||grade<0||grade>2)throw new IllegalArgumentException();grades[i][crop]=grade;}
        String upfrontSnapshot(int i){var n=upfront(i);return "선수금 예상: "+(n.isPresent()?n.getAsLong()+" (품질 추가 +"+upfrontBonus(i)+")":"기본 미확인 · 품질 추가 +"+upfrontBonus(i));}
        int remaining(int i){return picked[i]?Math.max(0,repeat[i]-finished[i]):0;}
        void setRepeat(int i,int n){if(n<1||n>1000||n<finished[i])throw new IllegalArgumentException();repeat[i]=n;picked[i]=true;complete[i]=finished[i]>=n;}
        long possible(int i){return FarmData.ORDERS.get(i).requirements().entrySet().stream().mapToLong(e->stock[e.getKey()]/e.getValue()).min().orElse(0);}
        void configureDaily(boolean enabled,int hour,ZonedDateTime clock){if(hour<0||hour>23)throw new IllegalArgumentException();autoDailyReset=enabled;resetHour=hour;lastDaily=dailyKey(clock,hour);}
        boolean advanceTime(ZonedDateTime clock){
            LocalDate nextDay=dailyKey(clock,resetHour),nextWeek=weeklyKey(clock);boolean changed=false;
            if(nextDay.isAfter(lastDaily)){
                if(autoDailyReset){Arrays.fill(finished,0);Arrays.fill(complete,false);Arrays.fill(confirmed,false);Arrays.fill(extra,0);for(var r:rewards)Arrays.fill(r,0);}
                lastDaily=nextDay;changed=true;
            }
            if(nextWeek.isAfter(lastWeekly)){Arrays.fill(weeklyDone,false);lastWeekly=nextWeek;changed=true;}
            return changed;
        }
        String rewardDescription(int i){if(!confirmed[i])return "미입력";var parts=new ArrayList<String>();for(int j=0;j<5;j++)if(rewards[i][j]>0)parts.add(REWARD_NAMES[j]+" × "+rewards[i][j]);if(extra[i]>0)parts.add("기타 "+extra[i]+" G");return parts.isEmpty()?"골드 보상 없음":String.join(", ",parts);}
        void archive(int i,String day){rounds.add(new Round(i,day,reward(i).orElse(-1),rewardDescription(i)+(day.equals("이전 버전")?"":" / "+upfrontSnapshot(i))));confirmed[i]=false;extra[i]=0;Arrays.fill(rewards[i],0);}
        OptionalLong reward(int i){
            if(!confirmed[i])return OptionalLong.empty();
            long sum=extra[i];
            for(int j=0;j<5;j++){if(rewards[i][j]>0&&rewardUnit[j]<0)return OptionalLong.empty();sum+=Math.max(0,rewardUnit[j])*rewards[i][j];}
            return OptionalLong.of(sum);
        }
        boolean ready(int i){return FarmData.ORDERS.get(i).requirements().entrySet().stream().allMatch(e->stock[e.getKey()]>=e.getValue());}
        boolean finish(int i){if(complete[i]||finished[i]>=repeat[i])return false;picked[i]=true;FarmData.ORDERS.get(i).requirements().forEach((k,v)->stock[k]=Math.max(0,stock[k]-v));finished[i]++;complete[i]=finished[i]>=repeat[i];archive(i,today().toString());return true;}
        // Mark actual production, not acquisition of a previously finished product.
        // Secured crop quantities represent already prepared material, not a mandatory inventory ledger.
        boolean finishProduction(int item,long target){
            if(item<CROPS||item>=BASE||target<=0||target>1_000_000)return false;
            long made=missing(target,stock[item]);if(made==0)return false;
            recipe(item).forEach((crop,q)->stock[crop]=Math.max(0,stock[crop]-made*q));
            stock[item]=target;return true;
        }        void clearOrders(){Arrays.fill(picked,false);Arrays.fill(complete,false);Arrays.fill(confirmed,false);Arrays.fill(extra,0);Arrays.fill(repeat,1);Arrays.fill(finished,0);for(var r:rewards)Arrays.fill(r,0);}
        long income(LocalDate d){return cash.stream().filter(c->c.date.equals(d)&&c.amount>0).mapToLong(Cash::amount).sum();}
        long expense(LocalDate d){return -cash.stream().filter(c->c.date.equals(d)&&c.amount<0).mapToLong(Cash::amount).sum();}
    }
    record Plan(long[] need,long[] action,long knownNormal,long knownToday,int unknownKinds) {
        long shortOf(State s,int id){return missing(need[id],s.stock[id]);}
    }
    static long[] finalNeeds(State s){
        long[] need=new long[N];
        for(int i=0;i<M;i++){int remaining=s.remaining(i);if(remaining>0)FarmData.ORDERS.get(i).requirements().forEach((id,q)->need[id]+=(long)q*remaining);}
        return need;
    }
    static Plan calculate(State s,LocalDate day){
        long[] need=finalNeeds(s),action=new long[N];
        // Aggregate final products before allocating inventory, then expand only shortages.
        for(int id=BASE-1;id>=CROPS;id--){long shortQty=missing(need[id],s.stock[id]);action[id]=shortQty;recipe(id).forEach((k,q)->need[k]+=shortQty*q);}
        for(int id=0;id<CROPS;id++){
            long shortQty=missing(need[id],s.stock[id]);action[id]=shortQty;
            need[SEED+id]=Math.max(shortQty,s.target[id]);
        }
        long normal=0,actual=0;int unknown=0;
        for(int i=0;i<CROPS;i++){
            int id=SEED+i;long shortQty=missing(need[id],s.stock[id]);
            if(s.make[i]&&i<7){long times=batches(shortQty,batch(id));action[id]=times*batch(id);recipe(id).forEach((k,q)->need[k]+=times*q);}
            else{action[id]=shortQty;if(shortQty>0){if(npc(id)<0)unknown++;else{normal+=shortQty*npc(id);actual+=shortQty*npc(id,day);}}}
        }
        for(int id=POWDER;id<N;id++){long shortQty=missing(need[id],s.stock[id]);action[id]=shortQty;if(shortQty>0){if(npc(id)<0)unknown++;else{normal+=shortQty*npc(id);actual+=shortQty*npc(id,day);}}}
        return new Plan(need,action,normal,actual,unknown);
    }
    static OptionalLong referenceCost(int order,LocalDate day){
        State one=new State();Arrays.fill(one.make,false);one.picked[order]=true;Plan p=calculate(one,day);
        return p.unknownKinds()>0?OptionalLong.empty():OptionalLong.of(p.knownToday());
    }
    static OptionalLong threshold(State s,int order,LocalDate day){var cost=referenceCost(order,day);return cost.isEmpty()?OptionalLong.empty():OptionalLong.of(cost.getAsLong()+s.targetProfit);}
    static long keysFor(long threshold,long keyPrice){return keyPrice>0?batches(threshold,(int)keyPrice):-1;}
    static List<Integer> prepOrder(){var out=new ArrayList<Integer>();for(int i=POWDER;i<N;i++)out.add(i);for(int i=SEED;i<POWDER;i++)out.add(i);for(int i=0;i<CROPS;i++)out.add(i);for(int i=CROPS;i<BASE;i++)out.add(i);return List.copyOf(out);}
    static boolean acquisition(State s,int id){return id>=POWDER||(id>=SEED&&id<POWDER&&(id>=SEED+7||!s.make[id-SEED]));}
    static boolean depends(int product,int material){if(product==material)return true;for(int k:recipe(product).keySet())if(depends(k,material))return true;return false;}
    static List<Integer> productsUsing(int material){var r=new ArrayList<Integer>();for(int i=0;i<POWDER;i++)if(i!=material&&depends(i,material))r.add(i);return r;}
    static List<Integer> ordersUsing(int material){var r=new ArrayList<Integer>();for(int i=0;i<M;i++)if(FarmData.ORDERS.get(i).requirements().keySet().stream().anyMatch(p->depends(p,material)))r.add(i);return r;}
    static long number(Properties p,String k,long def,long low,long high){try{long n=Long.parseLong(p.getProperty(k));return n>=low&&n<=high?n:def;}catch(Exception e){return def;}}
    static boolean flag(Properties p,String k,boolean def){return Boolean.parseBoolean(p.getProperty(k,Boolean.toString(def)));}
    static void write(State s,Path file)throws IOException{
        Properties p=new Properties();p.setProperty("schema","5");p.setProperty("autoDailyReset",""+s.autoDailyReset);p.setProperty("resetHour",""+s.resetHour);p.setProperty("lastDaily",s.lastDaily.toString());p.setProperty("lastWeekly",s.lastWeekly.toString());for(int j=0;j<3;j++)p.setProperty("weeklyDone."+j,""+s.weeklyDone[j]);p.setProperty("targetProfit",""+s.targetProfit);p.setProperty("autoProgramUpdate",""+s.autoProgramUpdate);
        for(int i=0;i<N;i++)p.setProperty("stock."+i,""+s.stock[i]);
        for(int i=0;i<CROPS;i++){p.setProperty("target."+i,""+s.target[i]);p.setProperty("make."+i,""+s.make[i]);}
        for(int j=0;j<5;j++)p.setProperty("rewardUnit."+j,""+s.rewardUnit[j]);
        for(int i=0;i<M;i++){p.setProperty("upfrontBase."+i,""+s.upfrontBase[i]);for(int k=0;k<CROPS;k++)p.setProperty("grade."+i+"."+k,""+s.grades[i][k]);p.setProperty("repeat."+i,""+s.repeat[i]);p.setProperty("finished."+i,""+s.finished[i]);p.setProperty("favorite."+i,""+s.favorite[i]);p.setProperty("picked."+i,""+s.picked[i]);p.setProperty("complete."+i,""+s.complete[i]);p.setProperty("confirmed."+i,""+s.confirmed[i]);p.setProperty("extra."+i,""+s.extra[i]);for(int j=0;j<5;j++)p.setProperty("reward."+i+"."+j,""+s.rewards[i][j]);}
        p.setProperty("round.count",""+s.rounds.size());for(int i=0;i<s.rounds.size();i++){Round r=s.rounds.get(i);p.setProperty("round."+i+".order",""+r.order());p.setProperty("round."+i+".date",r.day());p.setProperty("round."+i+".amount",""+r.amount());p.setProperty("round."+i+".reward",r.rewardText());}
        p.setProperty("cash.count",""+s.cash.size());
        for(int i=0;i<s.cash.size();i++){Cash c=s.cash.get(i);p.setProperty("cash."+i+".date",c.date.toString());p.setProperty("cash."+i+".amount",""+c.amount);p.setProperty("cash."+i+".note",c.note);}
        Path parent=file.toAbsolutePath().getParent();Files.createDirectories(parent);Path temp=Files.createTempFile(parent,"farm-",".tmp");
        try{try(OutputStream out=Files.newOutputStream(temp)){p.store(out,"Farm Manager local state");}try{Files.move(temp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException e){Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING);}}finally{Files.deleteIfExists(temp);}
    }
    static State read(Path file)throws IOException{
        State s=new State();if(!Files.exists(file))return s;Properties p=new Properties();try(InputStream in=Files.newInputStream(file)){p.load(in);}
        boolean legacy="1".equals(p.getProperty("schema"));boolean v4="4".equals(p.getProperty("schema"))||"5".equals(p.getProperty("schema"));if(!legacy&&!v4&&!"3".equals(p.getProperty("schema")))throw new IOException("지원하지 않는 저장 형식입니다.");
        s.autoProgramUpdate=flag(p,"autoProgramUpdate",true);s.autoDailyReset=flag(p,"autoDailyReset",true);s.resetHour=(int)number(p,"resetHour",7,0,23);s.lastDaily=dateOr(p.getProperty("lastDaily"),dailyKey(now(),s.resetHour));s.lastWeekly=dateOr(p.getProperty("lastWeekly"),weeklyKey(now()));for(int j=0;j<3;j++)s.weeklyDone[j]=flag(p,"weeklyDone."+j,false);s.targetProfit=number(p,"targetProfit",50_000,0,1_000_000_000);
        for(int i=0;i<N;i++){if(legacy&&i<BASE)s.stock[i]=Math.max(0,number(p,"holding."+i,0,0,1_000_000)-number(p,"reserve."+i,0,0,1_000_000));else s.stock[i]=number(p,"stock."+i,0,0,1_000_000);}
        for(int i=0;i<CROPS;i++){s.target[i]=number(p,"target."+i,0,0,1_000_000);s.make[i]=flag(p,"make."+i,i<7)&&i<7;}
        for(int j=0;j<5;j++)if(!legacy)s.rewardUnit[j]=number(p,"rewardUnit."+j,REWARD_DEFAULT[j],-1,100_000_000);
        for(int i=0;i<M;i++){s.favorite[i]=flag(p,"favorite."+i,false);s.complete[i]=flag(p,"complete."+i,false);s.confirmed[i]=flag(p,"confirmed."+i,false);s.picked[i]=flag(p,"picked."+i,legacy&&s.confirmed[i]&&!s.complete[i]);s.extra[i]=number(p,"extra."+i,0,0,1_000_000_000L);for(int j=0;j<5;j++)s.rewards[i][j]=(int)number(p,"reward."+i+"."+j,0,0,10000);}
        for(int i=0;i<M;i++){s.upfrontBase[i]=number(p,"upfrontBase."+i,-1,-1,100000000);for(int k=0;k<CROPS;k++)s.grades[i][k]=(int)number(p,"grade."+i+"."+k,0,0,2);s.repeat[i]=(int)number(p,"repeat."+i,1,1,1000);s.finished[i]=(int)number(p,"finished."+i,s.complete[i]?1:0,0,s.repeat[i]);s.complete[i]=s.finished[i]>=s.repeat[i];if(!v4&&s.complete[i]){s.picked[i]=true;s.archive(i,"이전 버전");}}
        int rounds=(int)number(p,"round.count",0,0,100000);for(int i=0;i<rounds;i++){int order=(int)number(p,"round."+i+".order",-1,0,M-1);if(order<0)throw new IOException("회차 기록 오류");long amount=number(p,"round."+i+".amount",-1,-1,Long.MAX_VALUE);s.rounds.add(new Round(order,p.getProperty("round."+i+".date","이전 버전"),amount,p.getProperty("round."+i+".reward","미입력")));}
        int n=(int)number(p,"cash.count",0,0,100000);
        for(int i=0;i<n;i++){try{s.cash.add(new Cash(LocalDate.parse(p.getProperty("cash."+i+".date")),Long.parseLong(p.getProperty("cash."+i+".amount")),p.getProperty("cash."+i+".note","")));}catch(Exception e){throw new IOException("골드 기록을 읽을 수 없습니다.",e);}}
        return s;
    }
}








