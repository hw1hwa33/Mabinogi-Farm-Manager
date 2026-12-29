import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.util.*;
import java.util.stream.Collectors;

final class FarmDashboard {
    final FarmManager app;
    final FarmPlan.State s;
    final JPanel home,prep,orders,feed,products,crops,seeds;
    final JLabel daily=FarmManager.title("",15),feedCount=FarmManager.title("",14),productCount=FarmManager.title("",14);
    final JProgressBar feedProgress=new JProgressBar();
    final HashMap<Integer,JButton> finishButtons=new HashMap<>(),removeButtons=new HashMap<>();final HashMap<Integer,JPanel> productCards=new HashMap<>();final HashMap<Integer,JLabel> shortageLabels=new HashMap<>();
    final HashMap<Integer,JCheckBox> feedChecks=new HashMap<>(),cropChecks=new HashMap<>(),productChecks=new HashMap<>();
    final JButton add=FarmManager.primary("+ 의뢰 추가");
    final JButton seedToggle=FarmManager.button("펼치기");
    boolean seedOpen;
    long[] finalNeed=new long[FarmPlan.N];
    FarmDashboard(FarmManager app) {
        this.app=app; s=app.s;
        orders=vertical();feed=vertical();products=vertical();crops=vertical();seeds=vertical();
        JPanel dailyCard=FarmManager.card(new BorderLayout(0,10));
        JPanel leftHeader=FarmManager.panel(new BorderLayout());JPanel h=vertical();h.add(FarmManager.title("일일 납품",19));daily.setForeground(FarmManager.GREEN);h.add(daily);leftHeader.add(h);leftHeader.add(add,BorderLayout.EAST);dailyCard.add(leftHeader,BorderLayout.NORTH);dailyCard.add(listScroll(orders,384));add.addActionListener(e->showAddDialog());
        JPanel homeLeft=column(dailyCard,app.weeklyCard());
        JPanel feedCard=FarmManager.card(new BorderLayout(0,10));feedCard.setBorder(new CompoundBorder(new LineBorder(new Color(166,203,183),1,true),new EmptyBorder(13,15,13,15)));
        JPanel fHeader=vertical();fHeader.add(heading("오늘 납품할 물품",feedCount));feedProgress.setPreferredSize(new Dimension(1,7));feedProgress.setForeground(FarmManager.GREEN);feedProgress.setBackground(FarmManager.PALE);feedProgress.setBorderPainted(false);fHeader.add(Box.createVerticalStrut(8));fHeader.add(feedProgress);feedCard.add(fHeader,BorderLayout.NORTH);feedCard.add(listScroll(feed,510));
        JButton go=FarmManager.primary("제작 · 작물 준비 보기 →");go.addActionListener(e->app.tabs.setSelectedIndex(1));feedCard.add(go,BorderLayout.SOUTH);
        home=page(homeLeft,column(feedCard));
        JPanel productCard=FarmManager.card(new BorderLayout(0,8));productCard.add(heading("만들어야 하는 생산품",productCount),BorderLayout.NORTH);productCard.add(products);
        JPanel cropCard=FarmManager.card(new BorderLayout(0,10));cropCard.add(FarmManager.title("모아야 하는 작물",19),BorderLayout.NORTH);
        JPanel cropBody=vertical();cropBody.add(crops);cropBody.add(Box.createVerticalStrut(12));JPanel seedHeading=FarmManager.panel(new BorderLayout());seedHeading.setBorder(new EmptyBorder(8,0,0,0));seedHeading.add(FarmManager.title("씨앗 · 영양제 준비",15));seedHeading.add(seedToggle,BorderLayout.EAST);cropBody.add(seedHeading);cropBody.add(seeds);seeds.setVisible(false);
        seedToggle.addActionListener(e->{seedOpen=!seedOpen;seeds.setVisible(seedOpen);seedToggle.setText(seedOpen?"접기":"펼치기");cropBody.revalidate();cropBody.repaint();});
        cropCard.add(cropBody);prep=page(column(productCard),column(cropCard));
    }
    static JScrollPane listScroll(JPanel content,int limit){
        JScrollPane sc=new JScrollPane(content){public Dimension getPreferredSize(){Dimension d=content.getPreferredSize();return new Dimension(Math.min(d.width,540),Math.min(d.height,limit));}};
        sc.setBorder(null);sc.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);sc.getViewport().setBackground(FarmManager.WHITE);sc.getVerticalScrollBar().setUnitIncrement(20);return sc;
    }
    static JPanel vertical(){JPanel p=FarmManager.panel(new BorderLayout());p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));return p;}
    static JPanel column(JComponent... cards){
        JPanel p=vertical();p.setOpaque(false);
        for(JComponent c:cards){if(p.getComponentCount()>0)p.add(Box.createVerticalStrut(12));c.setAlignmentX(Component.LEFT_ALIGNMENT);p.add(c);}
        return p;
    }
    static JPanel page(JPanel left,JPanel right){
        JPanel sheet=new JPanel(new GridBagLayout());sheet.setBackground(FarmManager.PAPER);FarmManager.pad(sheet,14);
        GridBagConstraints g=new GridBagConstraints();g.gridy=0;g.fill=GridBagConstraints.HORIZONTAL;g.anchor=GridBagConstraints.NORTHWEST;g.weighty=1;
        g.gridx=0;g.weightx=.56;g.insets=new Insets(0,0,0,8);left.setPreferredSize(new Dimension(520,left.getPreferredSize().height));sheet.add(left,g);
        g.gridx=1;g.weightx=.44;g.insets=new Insets(0,8,0,0);right.setPreferredSize(new Dimension(415,right.getPreferredSize().height));sheet.add(right,g);
        // Columns must grow with new cards; width is governed by weights, not a fixed height.
        left.setPreferredSize(null);right.setPreferredSize(null);
        JScrollPane sc=new JScrollPane(sheet);sc.setBorder(null);sc.getViewport().setBackground(FarmManager.PAPER);sc.getVerticalScrollBar().setUnitIncrement(22);sc.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        JPanel p=new JPanel(new BorderLayout());p.add(sc);return p;
    }
    static JPanel heading(String name,JLabel count){JPanel p=FarmManager.panel(new BorderLayout(8,0));p.add(FarmManager.title(name,19));count.setForeground(FarmManager.GREEN);p.add(count,BorderLayout.EAST);return p;}
    static void append(JPanel p,JComponent row){if(p.getComponentCount()>0)p.add(Box.createVerticalStrut(7));row.setAlignmentX(Component.LEFT_ALIGNMENT);row.setMaximumSize(new Dimension(Integer.MAX_VALUE,row.getPreferredSize().height));p.add(row);}
    static JPanel line(){return FarmManager.card(new BorderLayout(8,3));}
    static JLabel number(long qty){JLabel l=FarmManager.title(FarmManager.fmt(qty)+"개",19);l.setHorizontalAlignment(SwingConstants.RIGHT);return l;}
    static JButton link(String text,Runnable action){JButton b=FarmManager.button(text);b.setHorizontalAlignment(SwingConstants.LEFT);b.setFont(FarmManager.BASE.deriveFont(Font.BOLD,15f));b.setBorder(new EmptyBorder(1,0,1,0));b.addActionListener(e->action.run());return b;}
    JCheckBox checkbox(String text,boolean checked,Runnable action){JCheckBox b=new JCheckBox(text,checked);b.setFont(FarmManager.BASE);b.setBackground(FarmManager.WHITE);b.setForeground(FarmManager.GREEN);b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));b.setIcon(new CheckIcon(false));b.setSelectedIcon(new CheckIcon(true));b.addActionListener(e->action.run());return b;}
    static class CheckIcon implements Icon{
        final boolean checked;CheckIcon(boolean b){checked=b;}public int getIconWidth(){return 23;}public int getIconHeight(){return 23;}
        public void paintIcon(Component c,Graphics g,int x,int y){Graphics2D gg=(Graphics2D)g.create();gg.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);gg.setColor(checked?FarmManager.GREEN:FarmManager.LINE);gg.fillOval(x+1,y+1,21,21);if(!checked){gg.setColor(FarmManager.WHITE);gg.fillOval(x+3,y+3,17,17);}else{gg.setColor(FarmManager.WHITE);gg.setStroke(new BasicStroke(2.4f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));gg.drawLine(x+6,y+11,x+10,y+15);gg.drawLine(x+10,y+15,x+17,y+7);}gg.dispose();}
    }
    // The picker is also usable in headless UI tests: both lists update immediately.
    final class OrderPicker extends JPanel {
        final JTextField search=new JTextField();
        final JCheckBox favorites=new JCheckBox("즐겨찾기만");
        final JLabel selectedCount=FarmManager.title("",14);
        final JPanel list=vertical();
        final JScrollPane scroll=FarmManager.scroll(list);
        final HashMap<Integer,JButton> buttons=new HashMap<>();
        final ArrayList<Integer> visibleIds=new ArrayList<>();
        OrderPicker(){
            super(new BorderLayout(0,10));setBackground(FarmManager.WHITE);FarmManager.pad(this,14);
            JPanel top=FarmManager.panel(new BorderLayout(8,6));
            JPanel searchRow=FarmManager.panel(new BorderLayout(8,0));searchRow.add(FarmManager.label("의뢰 검색"),BorderLayout.WEST);
            search.setFont(FarmManager.BASE);search.setToolTipText("의뢰 또는 품목 검색");searchRow.add(search);
            favorites.setBackground(FarmManager.WHITE);searchRow.add(favorites,BorderLayout.EAST);
            top.add(searchRow,BorderLayout.NORTH);selectedCount.setForeground(FarmManager.GREEN);top.add(selectedCount,BorderLayout.SOUTH);add(top,BorderLayout.NORTH);
            scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);add(scroll);
            search.getDocument().addDocumentListener(new javax.swing.event.DocumentListener(){public void insertUpdate(javax.swing.event.DocumentEvent e){rebuild(false);}public void removeUpdate(javax.swing.event.DocumentEvent e){rebuild(false);}public void changedUpdate(javax.swing.event.DocumentEvent e){rebuild(false);}});
            favorites.addActionListener(e->rebuild(false));rebuild(false);
        }
        void rebuild(boolean keepScroll){
            int oldY=keepScroll?scroll.getVerticalScrollBar().getValue():0;
            list.removeAll();buttons.clear();visibleIds.clear();
            String q=search.getText().trim().toLowerCase(Locale.ROOT);
            int registered=0;for(boolean picked:s.picked)if(picked)registered++;
            selectedCount.setText("등록된 의뢰 "+registered+"개 / "+FarmPlan.M+"개");
            for(boolean picked:new boolean[]{true,false}){
                ArrayList<Integer> group=new ArrayList<>();
                for(int i=0;i<FarmPlan.M;i++){
                    if(s.picked[i]!=picked||favorites.isSelected()&&!s.favorite[i])continue;
                    if(!FarmData.ORDERS.get(i).name().toLowerCase(Locale.ROOT).contains(q)&&!requirements(i).toLowerCase(Locale.ROOT).contains(q))continue;
                    group.add(i);
                }
                JLabel heading=FarmManager.title((picked?"등록된 의뢰":"추가 가능한 의뢰")+" ("+group.size()+")",15);
                heading.setForeground(picked?FarmManager.GREEN:FarmManager.MUTED);append(list,heading);
                if(group.isEmpty()){append(list,FarmManager.muted(q.isEmpty()&&!favorites.isSelected()&&picked?"등록된 의뢰 없음":"해당 의뢰 없음"));continue;}
                for(int id:group){
                    visibleIds.add(id);
                    JPanel row=line();if(picked)row.setBackground(FarmManager.PALE);
                    JPanel words=vertical();words.setOpaque(false);words.add(FarmManager.title(FarmData.ORDERS.get(id).name(),15));words.add(FarmManager.muted(requirements(id)));
                    if(picked||s.finished[id]>0)words.add(FarmManager.muted(s.finished[id]+"/"+s.repeat[id]+"회 완료"+(picked?"":" · 이전 기록 유지")));
                    row.add(words);
                    JPanel actions=FarmManager.panel(new FlowLayout(FlowLayout.RIGHT,5,0));actions.setOpaque(false);
                    JButton star=FarmManager.button(s.favorite[id]?"★":"☆");star.setToolTipText("즐겨찾기");star.addActionListener(e->{app.toggleFavorite(id);rebuild(true);});actions.add(star);
                    JButton action=picked?FarmManager.button("- 제거"):FarmManager.primary("+ 추가");
                    if(picked)action.setForeground(FarmManager.RED);
                    action.setToolTipText(picked?"목록에서 제거 (완료 기록과 확보량 유지)":"오늘의 납품 의뢰에 추가");
                    action.addActionListener(e->{app.setOrderSelected(id,!picked);rebuild(true);});buttons.put(id,action);actions.add(action);
                    row.add(actions,BorderLayout.EAST);append(list,row);
                }
            }
            invalidateTree(list);list.revalidate();list.repaint();
            SwingUtilities.invokeLater(()->scroll.getVerticalScrollBar().setValue(oldY));
        }
    }
    void showAddDialog(){
        if(GraphicsEnvironment.isHeadless())return;
        JDialog dlg=new JDialog(SwingUtilities.getWindowAncestor(app.root),"납품 의뢰 관리",Dialog.ModalityType.APPLICATION_MODAL);
        OrderPicker picker=new OrderPicker();JButton close=FarmManager.primary("닫기");close.addActionListener(e->dlg.dispose());picker.add(close,BorderLayout.SOUTH);
        dlg.setContentPane(picker);dlg.setSize(690,Math.min(720,GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds().height));dlg.setLocationRelativeTo(app.root);dlg.setVisible(true);
    }
    void activate(int i,int delta){s.advanceTime(FarmPlan.now());if(!s.picked[i])return;int n=Math.max(Math.max(1,s.finished[i]),Math.min(1000,s.repeat[i]+delta));s.setRepeat(i,n);app.change();}
    void complete(int i){s.advanceTime(FarmPlan.now());if(s.picked[i]&&s.finish(i))app.change();}
    // The final delivery feed and expanded crop list share the same secured quantities.
    void check(int id,long need,boolean yes){if(need<=0)return;app.setCheck(id,need,yes);}
    void completeProduction(int item){
        s.advanceTime(FarmPlan.now());
        long need=FarmPlan.finalNeeds(s)[item];
        if(need==0){app.change();return;}
        if(s.stock[item]>=need){app.setCheck(item,need,false);return;}
        if(s.finishProduction(item,need))app.change();
    }
    void openProduct(int item){
        app.tabs.setSelectedIndex(1);
        SwingUtilities.invokeLater(()->{JPanel card=productCards.get(item);if(card!=null){card.scrollRectToVisible(new Rectangle(0,0,card.getWidth(),card.getHeight()));}});
    }
    static String quantityText(long have,long need){long missing=Math.max(0,need-have);return missing>0?"부족 "+FarmManager.fmt(missing)+"개":FarmManager.fmt(need)+"개";}
    String requirements(int i){return FarmData.ORDERS.get(i).requirements().entrySet().stream().map(x->FarmPlan.name(x.getKey())+" "+x.getValue()+"개").collect(Collectors.joining(" · "));}
    String origins(int id){return java.util.stream.IntStream.range(0,FarmPlan.M).filter(i->s.remaining(i)>0&&FarmData.ORDERS.get(i).requirements().containsKey(id)).mapToObj(i->FarmData.ORDERS.get(i).name()).collect(Collectors.joining(" · "));}
    static JLabel clipped(String text){JLabel l=FarmManager.muted(text);l.setToolTipText(text);return l;}
    void refresh(){
        finalNeed=FarmPlan.finalNeeds(s);orders.removeAll();feed.removeAll();products.removeAll();crops.removeAll();seeds.removeAll();finishButtons.clear();removeButtons.clear();productCards.clear();shortageLabels.clear();feedChecks.clear();cropChecks.clear();productChecks.clear();
        int n=0,done=0,selected=0;
        for(int i=0;i<FarmPlan.M;i++)if(s.picked[i]){
            final int id=i;selected++;n+=s.repeat[i];done+=s.finished[i];JPanel r=line();JPanel info=vertical();info.setOpaque(false);info.add(link(FarmData.ORDERS.get(i).name(),()->app.openCatalog(id)));info.add(clipped(requirements(i)));r.add(info);
            JPanel controls=FarmManager.panel(new FlowLayout(FlowLayout.RIGHT,4,0));controls.setOpaque(false);JLabel progress=FarmManager.title(s.finished[i]+"/"+s.repeat[i]+"회",15);progress.setForeground(FarmManager.GREEN);controls.add(progress);JButton minus=FarmManager.button("-"),plus=FarmManager.button("+");minus.setEnabled(s.repeat[i]>Math.max(1,s.finished[i]));plus.setEnabled(s.repeat[i]<1000);minus.addActionListener(e->activate(id,-1));plus.addActionListener(e->activate(id,1));controls.add(minus);controls.add(plus);
            minus.setToolTipText("목표 횟수 감소");plus.setToolTipText("목표 횟수 증가");JButton finish=FarmManager.primary(s.remaining(i)==0?"완료":"1회 완료");finish.setEnabled(s.remaining(i)>0);finish.addActionListener(e->complete(id));finishButtons.put(i,finish);JButton remove=FarmManager.button("- 제거");remove.setForeground(FarmManager.RED);remove.setToolTipText("목록에서 제거 (완료 기록과 확보량 유지)");remove.addActionListener(e->app.setOrderSelected(id,false));removeButtons.put(id,remove);JPanel actions=FarmManager.panel(new FlowLayout(FlowLayout.RIGHT,4,0));actions.setOpaque(false);actions.add(remove);actions.add(finish);JPanel stack=vertical();stack.setOpaque(false);stack.add(controls);stack.add(actions);r.add(stack,BorderLayout.EAST);if(s.remaining(i)==0)r.setBackground(FarmManager.PALE);append(orders,r);
        }
        daily.setText("목표 대비 완료  "+done+"/"+n+"회");
        if(selected==0){JButton first=FarmManager.button("+ 첫 의뢰 추가");first.addActionListener(e->showAddDialog());append(orders,first);}
        int kinds=0,ready=0,pc=0;long productQty=0;
        for(int i=0;i<FarmPlan.BASE;i++)if(finalNeed[i]>0){
            final int id=i;long qty=finalNeed[i];boolean secured=s.stock[i]>=qty;kinds++;if(secured)ready++;
            JPanel r=line();JPanel info=vertical();JButton name=link(FarmPlan.name(i)+(i>=FarmPlan.CROPS?" ↗":""),()->{if(id>=FarmPlan.CROPS){openProduct(id);}else app.relation(id);});info.add(name);info.add(clipped(origins(i)));r.add(info);
            JPanel end=FarmManager.panel(new FlowLayout(FlowLayout.RIGHT,8,0));JLabel qtyLabel=FarmManager.title(quantityText(s.stock[i],qty),19);qtyLabel.setForeground(secured?FarmManager.GREEN:new Color(153,76,28));shortageLabels.put(i,qtyLabel);JPanel quantities=vertical();qtyLabel.setAlignmentX(Component.RIGHT_ALIGNMENT);quantities.add(qtyLabel);if(!secured){JLabel partial=FarmManager.muted(FarmManager.fmt(Math.min(s.stock[i],qty))+" / "+FarmManager.fmt(qty)+"개 확보");partial.setAlignmentX(Component.RIGHT_ALIGNMENT);quantities.add(partial);}end.add(quantities);JCheckBox ck=checkbox("",secured,()->check(id,finalNeed[id],! (s.stock[id]>=finalNeed[id])));ck.setToolTipText("확보 "+FarmManager.fmt(s.stock[i])+" / "+FarmManager.fmt(qty));end.add(ck);feedChecks.put(i,ck);r.add(end,BorderLayout.EAST);append(feed,r);
            if(i>=FarmPlan.CROPS){
                long shortage=app.plan.shortOf(s,i);if(shortage>0){pc++;productQty+=shortage;}
                JPanel p=line();JPanel nameRow=FarmManager.panel(new BorderLayout());nameRow.add(link(FarmPlan.name(i),()->app.relation(id)));nameRow.add(number(secured?qty:shortage),BorderLayout.EAST);p.add(nameRow,BorderLayout.NORTH);
                JPanel chips=FarmManager.panel(new FlowLayout(FlowLayout.LEFT,8,3));for(var e:FarmPlan.recipe(i).entrySet()){if(secured)break;JLabel chip=FarmManager.title(FarmPlan.name(e.getKey())+" "+FarmManager.fmt(shortage*e.getValue())+"개",13);chip.setOpaque(true);chip.setBackground(FarmManager.PALE);chip.setBorder(new EmptyBorder(5,7,5,7));chips.add(chip);}if(!secured)p.add(chips);
                JCheckBox made=checkbox(secured?"확보 완료":"제작 완료",secured,()->completeProduction(id));made.setToolTipText("실제 제작을 마친 경우 체크. 이미 확보한 완제품은 오늘 납품할 물품에서 체크.");productChecks.put(i,made);p.add(made,BorderLayout.SOUTH);productCards.put(i,p);append(products,p);
            }
        }
        feedCount.setText(ready+"/"+kinds+" 품목 확보");feedProgress.setMaximum(Math.max(1,kinds));feedProgress.setValue(kinds==0?1:ready);
        productCount.setText(pc+"종 · "+FarmManager.fmt(productQty)+"개 제작");
        if(kinds==0)append(feed,FarmManager.muted("남은 납품 없음"));
        if(products.getComponentCount()==0)append(products,FarmManager.muted("제작할 생산품 없음"));
        JPanel table=crops;int row=0;JPanel cropRow=cropLine();
        for(int c=0;c<5;c++)cell(cropRow,FarmManager.muted(new String[]{"작물","필요","확보","부족","체크"}[c]),c,row,c==0?1:0);append(table,cropRow);
        for(int i=0;i<FarmPlan.CROPS;i++)if(app.plan.need()[i]>0){
            final int id=i;long qty=app.plan.need()[i],have=s.stock[i],missing=Math.max(0,qty-have);row++;cropRow=cropLine();
            JLabel nm=FarmManager.title(FarmPlan.name(i),14);nm.setToolTipText("직접 납품 "+finalNeed[i]+" · 제작 "+(qty-finalNeed[i]));cell(cropRow,nm,0,row,1);
            cell(cropRow,FarmManager.label(FarmManager.fmt(qty)),1,row,0);cell(cropRow,FarmManager.label(FarmManager.fmt(have)),2,row,0);
            JLabel shortLabel=FarmManager.title(FarmManager.fmt(missing),14);shortLabel.setForeground(missing>0?new Color(170,83,35):FarmManager.GREEN);cell(cropRow,shortLabel,3,row,0);
            JCheckBox ck=checkbox("",missing==0,()->check(id,app.plan.need()[id],s.stock[id]<app.plan.need()[id]));cropChecks.put(i,ck);cell(cropRow,ck,4,row,0);append(table,cropRow);
        }
        if(row==0){crops.removeAll();append(crops,FarmManager.muted("필요한 작물 없음"));}
        int seedCount=0;for(int i=FarmPlan.SEED;i<FarmPlan.POWDER;i++)if(app.plan.need()[i]>0){seedCount++;JPanel r=FarmManager.panel(new BorderLayout());r.add(FarmManager.label(FarmPlan.name(i)));r.add(FarmManager.title(FarmManager.fmt(app.plan.shortOf(s,i))+"개 부족",13),BorderLayout.EAST);append(seeds,r);}
        if(seedCount==0)append(seeds,FarmManager.muted("필요한 씨앗 · 영양제 없음"));
        JButton details=FarmManager.button("씨앗 · 영양제 상세");details.addActionListener(e->app.openModule(app.seedPage,"씨앗 · 영양제 준비"));append(seeds,details);
        seeds.setVisible(seedOpen);
        for(JPanel p:new JPanel[]{home,prep}){invalidateTree(p);p.revalidate();p.repaint();}
    }
    static void invalidateTree(Container c){for(Component child:c.getComponents())if(child instanceof Container cc)invalidateTree(cc);if(c.getLayout() instanceof BoxLayout b)b.invalidateLayout(c);c.invalidate();}
    static JPanel cropLine(){JPanel p=FarmManager.panel(new BorderLayout(4,0));JPanel nums=FarmManager.panel(new GridLayout(1,4,5,0));nums.setPreferredSize(new Dimension(210,29));p.add(nums,BorderLayout.EAST);return p;}
    static void cell(JPanel panel,JComponent c,int col,int row,double weight){
        if(col==0){if(c instanceof JLabel l)l.setHorizontalAlignment(SwingConstants.LEFT);panel.add(c,BorderLayout.CENTER);return;}
        if(c instanceof JLabel l)l.setHorizontalAlignment(SwingConstants.CENTER);
        if(c instanceof JCheckBox ck)ck.setHorizontalAlignment(SwingConstants.CENTER);
        ((JPanel)((BorderLayout)panel.getLayout()).getLayoutComponent(BorderLayout.EAST)).add(c);
    }
}


