import javax.swing.*;
import javax.swing.table.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;

public final class FarmManager {
    static final String VERSION="0.4.3";
    static final Color WHITE=Color.WHITE,PAPER=new Color(244,247,246),INK=new Color(30,48,45),MUTED=new Color(91,111,107),GREEN=new Color(23,109,87),PALE=new Color(226,241,233),LINE=new Color(222,230,227),RED=new Color(170,64,53);
    static final Font BASE=new Font("Malgun Gothic",Font.PLAIN,13);
    static final Path DIR=Path.of(System.getProperty("user.home"),".mabi-farm-manager"),STATE=DIR.resolve("state-v5.properties");
    final FarmPlan.State s; final Path savePath; final JPanel root=new JPanel(new BorderLayout(0,12)),updateSlot=new JPanel(new FlowLayout(FlowLayout.RIGHT,8,0));
    final JCheckBox[] weeklyChecks={new JCheckBox("초보 농부 (2)"),new JCheckBox("숙련 농부 (5)"),new JCheckBox("고수 농부 (7)")};final JLabel weeklyLabel=title("",22);final JLabel dayLabel=label(""),selectionTotal=label(""),rewardTotal=label(""),cashTotal=label(""),status=label(" "),planTotal=label(""),detailTitle=title("의뢰 상세",19),detailReward=title("",17),detailProgress=label(""),detailCost=muted(""),ledgerTotal=title("",16);
    final JPopupMenu settingsMenu=new JPopupMenu();final JButton settingsButton=button("설정");final JTabbedPane tabs=new JTabbedPane();final JPanel orderDetails=panel(new BorderLayout(0,10)),detailMaterials=panel(new BorderLayout());
    final JTextField search=new JTextField(12);final JCheckBox selectedOnly=new JCheckBox("선택만"),favoriteOnly=new JCheckBox("★ 즐겨찾기만"),requiredOnly=new JCheckBox("필요 재료만",true),missingOnly=new JCheckBox("미확보만");
    final JComboBox<String> category=new JComboBox<>(new String[]{"전체","제작 재료","씨앗·영양제","작물","가공품"});
    final List<Integer> itemRows=new ArrayList<>(); final OrderModel om=new OrderModel();final ItemModel im=new ItemModel();final CashModel cm=new CashModel();
    final JTable orders=new JTable(om),items=new JTable(im),cash=new JTable(cm);
    final TableRowSorter<OrderModel> orderSorter=new TableRowSorter<>(om);
    final JSpinner[] seedTargets=new JSpinner[FarmPlan.CROPS];final JComboBox<?>[] seedModes=new JComboBox<?>[FarmPlan.CROPS];final JLabel[] seedNeeds=new JLabel[FarmPlan.CROPS];final JLabel prepProgress=title("",14);boolean settingSeed=false;final JSpinner orderTarget=new JSpinner(new SpinnerNumberModel(1,1,1000,1));boolean settingGoal=false;final JButton favoriteOrder=button("☆"),upfrontButton=button("선수금 기준 설정"),rewardEdit=button("보상 입력 (선택)"),history=button("회차 기록"),finish=primary("1회 납품 완료"),selectOrder=button("준비 목록에 추가");
    FarmDashboard dashboard; JPanel catalogPage,seedPage,ledgerPage; FarmPlan.Plan plan;LocalDate date=FarmPlan.today();int selected=-1;boolean refreshing=false;
    static String fmt(long n){return String.format("%,d",n);}
    static String gold(long n){return fmt(n)+" G";}
    static JPanel panel(LayoutManager l){JPanel p=new JPanel(l);p.setBackground(WHITE);return p;}
    static JPanel flow(){return panel(new FlowLayout(FlowLayout.LEFT,8,4));}
    static JLabel label(String t){JLabel x=new JLabel(t);x.setForeground(INK);x.setFont(BASE);return x;}
    static JLabel title(String t,int n){JLabel x=label(t);x.setFont(BASE.deriveFont(Font.BOLD,(float)n));return x;}
    static JLabel muted(String t){JLabel x=label(t);x.setForeground(MUTED);return x;}
    static final class FarmButton extends JButton {
        private boolean accent;
        FarmButton(String text,boolean primary){
            super(text);accent=primary;
            setUI(new javax.swing.plaf.basic.BasicButtonUI());
            setFont(BASE.deriveFont(Font.BOLD,14f));setContentAreaFilled(false);setOpaque(false);setFocusPainted(false);setRolloverEnabled(true);
            setForeground(primary?WHITE:GREEN);setBackground(primary?GREEN:WHITE);
            setBorder(new CompoundBorder(new LineBorder(primary?GREEN:LINE,1,true),new EmptyBorder(primary?9:7,primary?13:11,primary?9:7,primary?13:11)));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }
        @Override protected void paintComponent(Graphics g){
            Graphics2D gg=(Graphics2D)g.create();gg.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            Color bg=isEnabled()?getBackground():new Color(231,235,232);
            ButtonModel m=getModel();if(isEnabled()&&(m.isPressed()&&m.isArmed()||m.isRollover()))bg=accent?new Color(15,81,64):PALE;
            gg.setColor(bg);gg.fillRoundRect(0,0,getWidth(),getHeight(),9,9);gg.dispose();
            super.paintComponent(g);
            if(isFocusOwner()){Graphics2D focus=(Graphics2D)g.create();focus.setColor(accent?WHITE:GREEN);focus.setStroke(new BasicStroke(1.3f));focus.drawRoundRect(3,3,getWidth()-7,getHeight()-7,6,6);focus.dispose();}
        }
    }
    static JButton button(String t){return new FarmButton(t,false);}
    static JButton primary(String t){return new FarmButton(t,true);}    static void pad(JComponent c,int n){c.setBorder(new EmptyBorder(n,n,n,n));}
    static JPanel card(LayoutManager l){JPanel p=panel(l);p.setBorder(new CompoundBorder(new LineBorder(LINE,1,true),new EmptyBorder(12,14,12,14)));return p;}
    static JPanel wrap(Component c){JPanel p=panel(new BorderLayout());p.add(c);return p;}
    static JScrollPane scroll(Component c){JScrollPane sc=new JScrollPane(c);sc.setBorder(new LineBorder(LINE));sc.getViewport().setBackground(WHITE);if(c instanceof JTable t)sc.setColumnHeaderView(t.getTableHeader());sc.getVerticalScrollBar().setUnitIncrement(18);return sc;}
    static void tableStyle(JTable t,int... widths){
        t.setFont(BASE);t.setRowHeight(33);t.setShowGrid(false);t.setIntercellSpacing(new Dimension(0,1));t.setBackground(WHITE);t.setForeground(INK);t.setSelectionBackground(PALE);t.setSelectionForeground(INK);t.setFillsViewportHeight(true);t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);t.putClientProperty("terminateEditOnFocusLost",true);
        JTableHeader h=t.getTableHeader();h.setPreferredSize(new Dimension(1,35));h.setReorderingAllowed(false);h.setDefaultRenderer(new DefaultTableCellRenderer(){public Component getTableCellRendererComponent(JTable t,Object v,boolean selected,boolean focus,int row,int col){super.getTableCellRendererComponent(t,v,false,false,row,col);setFont(BASE.deriveFont(Font.BOLD));setForeground(MUTED);setBackground(PAPER);setBorder(new EmptyBorder(0,8,0,6));setHorizontalAlignment(col==0?CENTER:LEFT);return this;}});
        t.setDefaultRenderer(Object.class,new DefaultTableCellRenderer(){public Component getTableCellRendererComponent(JTable t,Object v,boolean sel,boolean focus,int row,int col){super.getTableCellRendererComponent(t,v,sel,false,row,col);setFont(BASE);setForeground(sel?INK:v instanceof String a&&a.equals("완료")?GREEN:INK);setBackground(sel?PALE:row%2==0?WHITE:new Color(250,252,251));setBorder(new EmptyBorder(0,8,0,6));setHorizontalAlignment(v instanceof Number?RIGHT:LEFT);if(v instanceof Number x)setText(fmt(x.longValue()));return this;}});
        t.setDefaultRenderer(Long.class,t.getDefaultRenderer(Object.class));
        for(int i=0;i<widths.length;i++){var col=t.getColumnModel().getColumn(i);col.setPreferredWidth(widths[i]);if(i==0&&widths[i]<70){col.setMinWidth(widths[i]);col.setMaxWidth(widths[i]+12);}}
    }
    FarmManager(FarmPlan.State s,Path p){
        this.s=s;savePath=p;root.setBackground(PAPER);pad(root,14);root.setPreferredSize(new Dimension(1200,790));
        JPanel header=panel(new BorderLayout(12,0));pad(header,8);
        JLabel brandTitle=title("탈틴 농장 매니저",24); Image icon=appIcon();if(icon!=null){brandTitle.setIcon(new ImageIcon(icon.getScaledInstance(36,36,Image.SCALE_SMOOTH)));brandTitle.setIconTextGap(10);}header.add(brandTitle,BorderLayout.WEST);
        JPanel right=flow();dayLabel.setForeground(GREEN);right.add(dayLabel);
        updateSlot.setOpaque(false);updateSlot.add(muted("v"+VERSION));right.add(updateSlot);
        JButton settings=settingsButton;right.add(settings);
        JPopupMenu menu=settingsMenu;
        JMenuItem reset=new JMenuItem("일일 초기화 설정"),goal=new JMenuItem("회당 목표 차액"),ledger=new JMenuItem("골드 기록"),all=new JMenuItem("전체 의뢰");
        menu.add(reset);menu.add(goal);menu.add(ledger);menu.add(all);
        reset.addActionListener(e->editReset());goal.addActionListener(e->editGoal());ledger.addActionListener(e->openModule(ledgerPage,"골드 기록"));all.addActionListener(e->openCatalog(-1));
        settings.addActionListener(e->menu.show(settings,0,settings.getHeight()));
        header.add(right,BorderLayout.EAST);root.add(header,BorderLayout.NORTH);
        catalogPage=orderTab();seedPage=prepTab();ledgerPage=ledgerTab();dashboard=new FarmDashboard(this);
        tabs.setFont(BASE.deriveFont(Font.BOLD,15f));tabs.setBackground(WHITE);tabs.setForeground(GREEN);tabs.addTab("오늘의 농장",dashboard.home);tabs.addTab("제작 · 작물 준비",dashboard.prep);root.add(tabs,BorderLayout.CENTER);
        status.setForeground(MUTED);status.setFont(BASE.deriveFont(12f));status.setVisible(false);root.add(status,BorderLayout.SOUTH);        refresh();if(orders.getRowCount()>0)orders.setRowSelectionInterval(0,0);
    }
    JPanel weeklyCard(){JPanel p=card(new BorderLayout(0,6));p.setBackground(PALE);p.setBorder(new CompoundBorder(new LineBorder(new Color(149,196,178),1,true),new EmptyBorder(8,12,8,12)));JPanel heading=panel(new BorderLayout(5,0));heading.setOpaque(false);JLabel h=title("주간 농부 목표",16);h.setForeground(GREEN);heading.add(h);weeklyLabel.setForeground(GREEN);heading.add(weeklyLabel,BorderLayout.EAST);p.add(heading,BorderLayout.NORTH);JPanel buttons=panel(new GridLayout(1,3,5,0));buttons.setOpaque(false);for(int j=0;j<3;j++){final int k=j;JCheckBox b=weeklyChecks[j];b.setFont(BASE.deriveFont(Font.BOLD,13f));b.setOpaque(true);b.setBorderPainted(true);b.setBorder(new CompoundBorder(new LineBorder(LINE,1,true),new EmptyBorder(6,5,6,4)));b.setToolTipText("생활 목표 "+new int[]{2,5,7}[j]+"개 달성 시 해금 · 완료 체크");b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));b.addActionListener(e->{boolean choice=b.isSelected();s.advanceTime(FarmPlan.now());s.weeklyDone[k]=choice;change();});buttons.add(b);}p.add(buttons);JLabel note=muted("목요일 07:00 초기화");note.setFont(BASE.deriveFont(11f));p.add(note,BorderLayout.SOUTH);return p;}
    JPanel metric(String heading,JLabel value){JPanel p=card(new BorderLayout(0,5));p.add(muted(heading),BorderLayout.NORTH);value.setFont(BASE.deriveFont(Font.BOLD,23f));value.setForeground(GREEN);p.add(value);return p;}
    JPanel orderTab(){
        JPanel page=panel(new BorderLayout(10,8));pad(page,10);
        JPanel left=panel(new BorderLayout(0,8));JPanel bar=flow();bar.add(title("의뢰 32종",17));bar.add(muted("검색"));bar.add(search);bar.add(selectedOnly);bar.add(favoriteOnly);
        JButton clear=button("계획 초기화");bar.add(clear);clear.addActionListener(e->{if(confirm("현재 의뢰 계획과 진행 횟수를 초기화할까요?\n확보량, 완료 회차 기록, 골드 기록은 유지됩니다.")){s.clearOrders();change();}});
        JPanel orderHead=panel(new BorderLayout(0,2));orderHead.add(bar,BorderLayout.NORTH);left.add(orderHead,BorderLayout.NORTH);tableStyle(orders,48,42,228,180,115);orders.getColumnModel().getColumn(1).setMinWidth(42);orders.getColumnModel().getColumn(1).setMaxWidth(48);orders.getColumnModel().getColumn(1).setCellRenderer(new DefaultTableCellRenderer(){public Component getTableCellRendererComponent(JTable t,Object v,boolean sel,boolean focus,int row,int col){super.getTableCellRendererComponent(t,v,sel,false,row,col);setHorizontalAlignment(CENTER);setFont(BASE.deriveFont(Font.BOLD,18f));setForeground("★".equals(v)?new Color(190,137,34):MUTED);setBackground(sel?PALE:row%2==0?WHITE:new Color(250,252,251));return this;}});orders.getColumnModel().getColumn(4).setCellRenderer(new DefaultTableCellRenderer(){public Component getTableCellRendererComponent(JTable t,Object v,boolean sel,boolean focus,int row,int col){super.getTableCellRendererComponent(t,v,sel,false,row,col);setHorizontalAlignment(CENTER);setFont(BASE.deriveFont(Font.BOLD));setForeground("—".equals(v)?MUTED:GREEN);setBackground(sel?PALE:row%2==0?WHITE:new Color(250,252,251));return this;}});orders.setRowSorter(orderSorter);orderSorter.setSortKeys(java.util.List.of(new RowSorter.SortKey(0,SortOrder.DESCENDING)));orderSorter.setSortsOnUpdates(true);orders.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);left.add(scroll(orders));
        search.getDocument().addDocumentListener(new javax.swing.event.DocumentListener(){public void insertUpdate(javax.swing.event.DocumentEvent e){filterOrders();}public void removeUpdate(javax.swing.event.DocumentEvent e){filterOrders();}public void changedUpdate(javax.swing.event.DocumentEvent e){filterOrders();}});selectedOnly.addActionListener(e->filterOrders());favoriteOnly.addActionListener(e->filterOrders());orders.addMouseListener(new MouseAdapter(){public void mouseClicked(MouseEvent e){int row=orders.rowAtPoint(e.getPoint()),col=orders.columnAtPoint(e.getPoint());if(row>=0&&col==1){toggleFavorite(orders.convertRowIndexToModel(row));}else if(row>=0&&col==4&&e.getClickCount()==2){orderTarget.requestFocusInWindow();if(orderTarget.getEditor() instanceof JSpinner.DefaultEditor ed){ed.getTextField().requestFocusInWindow();ed.getTextField().selectAll();}}}});
        orders.getSelectionModel().addListSelectionListener(e->{if(!e.getValueIsAdjusting()&&!refreshing){int r=orders.getSelectedRow();selected=r<0?-1:orders.convertRowIndexToModel(r);refreshDetail();}});
        JPanel side=card(new BorderLayout(0,10));side.setPreferredSize(new Dimension(365,450));JPanel detailHeading=panel(new BorderLayout(8,0));detailHeading.add(detailTitle);favoriteOrder.setToolTipText("즐겨찾기 추가 또는 해제");favoriteOrder.addActionListener(e->{if(selected>=0)toggleFavorite(selected);});detailHeading.add(favoriteOrder,BorderLayout.EAST);side.add(detailHeading,BorderLayout.NORTH);
        JPanel body=panel(new BorderLayout(0,6));JPanel head=panel(new BorderLayout(0,4));JPanel roundLine=panel(new BorderLayout(8,0));roundLine.add(detailProgress);JPanel goalRow=panel(new FlowLayout(FlowLayout.RIGHT,4,0));goalRow.add(muted("오늘 목표"));orderTarget.setPreferredSize(new Dimension(65,27));goalRow.add(orderTarget);goalRow.add(muted("회"));roundLine.add(goalRow,BorderLayout.EAST);head.add(roundLine);orderTarget.addChangeListener(e->{if(!settingGoal&&selected>=0)applyTarget(((Number)orderTarget.getValue()).intValue());});body.add(head,BorderLayout.NORTH);body.add(detailMaterials,BorderLayout.CENTER);
        JPanel bottom=panel(new BorderLayout(0,6));JPanel figures=panel(new BorderLayout(0,3));figures.add(muted("NPC 씨앗 구매 기준 · 기타 비용 제외"),BorderLayout.NORTH);figures.add(detailReward);JPanel amounts=panel(new BorderLayout(0,3));amounts.add(detailCost,BorderLayout.NORTH);amounts.add(upfrontButton,BorderLayout.SOUTH);figures.add(amounts,BorderLayout.SOUTH);bottom.add(figures,BorderLayout.NORTH);JPanel actions=panel(new GridLayout(0,1,0,5));JPanel optional=panel(new GridLayout(1,2,5,0));optional.add(rewardEdit);optional.add(history);actions.add(optional);JPanel planning=panel(new GridLayout(1,2,5,0));planning.add(selectOrder);actions.add(planning);bottom.add(actions,BorderLayout.CENTER);body.add(bottom,BorderLayout.SOUTH);JScrollPane detailScroll=scroll(body);detailScroll.setBorder(null);detailScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);side.add(detailScroll);side.add(finish,BorderLayout.SOUTH);
        upfrontButton.addActionListener(e->editUpfront());rewardEdit.addActionListener(e->editReward());history.addActionListener(e->showHistory());selectOrder.addActionListener(e->{if(selected>=0)setOrderSelected(selected,!s.picked[selected]);});finish.addActionListener(e->{if(selected<0)return;s.advanceTime(FarmPlan.now());if(confirm("실제 납품 1회를 마쳤나요?\n확보 체크 수량에서 1회분만 차감하고 완료 횟수를 기록합니다.")){s.finish(selected);change();}});
        JSplitPane split=new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,left,side);split.setBorder(null);split.setDividerSize(8);split.setResizeWeight(.66);page.add(split);return page;
    }
        void openModule(JPanel page,String name){
        if(GraphicsEnvironment.isHeadless()||page.isShowing())return;
        JDialog dialog=new JDialog(SwingUtilities.getWindowAncestor(root),name,Dialog.ModalityType.APPLICATION_MODAL);
        JPanel shell=panel(new BorderLayout(0,8));shell.add(page);JButton close=button("닫기");close.addActionListener(e->dialog.dispose());JPanel foot=flow();foot.add(close);shell.add(foot,BorderLayout.SOUTH);
        dialog.setContentPane(shell);dialog.setSize(1100,Math.min(740,GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds().height));dialog.setLocationRelativeTo(root);dialog.setVisible(true);
    }
    void openCatalog(int id){if(id>=0)navigateOrder(id);openModule(catalogPage,"납품 의뢰 추가 · 상세");}
    void setOrderSelected(int i,boolean selected){s.advanceTime(FarmPlan.now());s.picked[i]=selected;change();}
    void toggleFavorite(int i){s.favorite[i]=!s.favorite[i];change();}
    void applyTarget(int n){if(selected<0)return;try{s.setRepeat(selected,n);change();}catch(Exception ex){status.setText("목표는 완료 횟수 이상, 1~1,000 사이입니다.");refreshDetail();}}
    void filterOrders(){String q=search.getText().trim().toLowerCase(Locale.ROOT);orderSorter.setRowFilter(new RowFilter<>(){public boolean include(Entry<? extends OrderModel,? extends Integer> e){int i=e.getIdentifier();return (!selectedOnly.isSelected()||s.picked[i])&&(!favoriteOnly.isSelected()||s.favorite[i])&&(q.isEmpty()||FarmData.ORDERS.get(i).name().toLowerCase(Locale.ROOT).contains(q)||FarmData.ORDERS.get(i).requirements().keySet().stream().anyMatch(k->FarmPlan.name(k).contains(q)));}});}
    JPanel prepTab(){
        JPanel page=panel(new BorderLayout(10,8));pad(page,10);
        JPanel left=panel(new BorderLayout(0,8));JPanel desc=panel(new BorderLayout(0,4));desc.add(title("씨앗 · 영양제 제작 계획",17),BorderLayout.NORTH);left.add(desc,BorderLayout.NORTH);
        JPanel sheet=panel(new GridLayout(0,1,0,1));sheet.setBackground(LINE);
        JPanel headings=seedRow(PAPER);addSeedCell(headings,muted("씨앗 · 영양제"),0,1);addSeedCell(headings,muted("목표 수량"),1,0);addSeedCell(headings,muted("필요"),2,0);addSeedCell(headings,muted("확보 방식"),3,0);sheet.add(headings);
        for(int i=0;i<FarmPlan.CROPS;i++){final int row=i,id=FarmPlan.SEED+i;JPanel rowPanel=seedRow(i%2==0?WHITE:new Color(250,252,251));JButton link=button(FarmPlan.name(id));link.setBorder(new EmptyBorder(5,4,5,2));link.setHorizontalAlignment(SwingConstants.LEFT);link.setBackground(rowPanel.getBackground());link.addActionListener(e->relation(id));addSeedCell(rowPanel,link,0,1);
            seedTargets[i]=new JSpinner(new SpinnerNumberModel(0L,0L,1_000_000L,1L));seedTargets[i].setPreferredSize(new Dimension(72,25));seedTargets[i].setToolTipText("최소 확보 목표량");seedTargets[i].addChangeListener(e->{if(!settingSeed){s.target[row]=((Number)seedTargets[row].getValue()).longValue();change();}});addSeedCell(rowPanel,seedTargets[i],1,0);
            seedNeeds[i]=title("0",13);seedNeeds[i].setHorizontalAlignment(SwingConstants.RIGHT);seedNeeds[i].setPreferredSize(new Dimension(55,25));addSeedCell(rowPanel,seedNeeds[i],2,0);
            JComboBox<String> mode=new JComboBox<>(i<7?new String[]{"제작","NPC 구매"}:new String[]{"직접 확보"});mode.setEnabled(i<7);mode.setPreferredSize(new Dimension(96,25));seedModes[i]=mode;mode.addActionListener(e->{if(!settingSeed&&row<7){s.make[row]=mode.getSelectedIndex()==0;change();}});addSeedCell(rowPanel,mode,3,0);sheet.add(rowPanel);
        }
        JPanel sheetWrap=panel(new BorderLayout());sheetWrap.add(sheet,BorderLayout.NORTH);left.add(scroll(sheetWrap));left.setPreferredSize(new Dimension(430,400));
        JPanel right=panel(new BorderLayout(0,8));JPanel bar=panel(new BorderLayout(4,5));JPanel heading=panel(new BorderLayout(6,0));heading.add(title("재료 준비 체크리스트",17));prepProgress.setForeground(GREEN);heading.add(prepProgress,BorderLayout.EAST);bar.add(heading,BorderLayout.NORTH);
        JPanel steps=panel(new GridLayout(0,1,0,5));JPanel filters=flow();filters.add(category);filters.add(requiredOnly);filters.add(missingOnly);JButton copy=button("복사");filters.add(copy);JPopupMenu menu=new JPopupMenu();JMenuItem shown=new JMenuItem("화면에 보이는 부족분 복사"),buy=new JMenuItem("구매·채집 목록 복사");menu.add(shown);menu.add(buy);copy.addActionListener(e->menu.show(copy,0,copy.getHeight()));shown.addActionListener(e->copyPrep(false));buy.addActionListener(e->copyPrep(true));steps.add(filters);bar.add(steps);right.add(bar,BorderLayout.NORTH);
        tableStyle(items,48,185,65,65,65,150);items.getColumnModel().getColumn(1).setCellRenderer(new DefaultTableCellRenderer(){public Component getTableCellRendererComponent(JTable t,Object v,boolean sel,boolean focus,int row,int col){super.getTableCellRendererComponent(t,v,sel,false,row,col);setFont(BASE.deriveFont(Font.BOLD));setForeground(GREEN);setBackground(sel?PALE:row%2==0?WHITE:new Color(250,252,251));setBorder(new EmptyBorder(0,8,0,4));setToolTipText("클릭하면 제작 관계와 연결된 납품 의뢰 표시");return this;}});
        items.getColumnModel().getColumn(4).setCellRenderer(new DefaultTableCellRenderer(){public Component getTableCellRendererComponent(JTable t,Object v,boolean sel,boolean focus,int row,int col){super.getTableCellRendererComponent(t,v,sel,false,row,col);long n=v instanceof Number x?x.longValue():0;setHorizontalAlignment(RIGHT);setFont(BASE.deriveFont(Font.BOLD));setText(fmt(n));setForeground(n>0?new Color(170,83,35):GREEN);setBackground(sel?PALE:row%2==0?WHITE:new Color(250,252,251));setBorder(new EmptyBorder(0,6,0,8));return this;}});right.add(scroll(items));requiredOnly.addActionListener(e->refresh());missingOnly.addActionListener(e->refresh());category.addActionListener(e->refresh());
        items.addMouseListener(new MouseAdapter(){public void mouseClicked(MouseEvent e){int r=items.rowAtPoint(e.getPoint()),c=items.columnAtPoint(e.getPoint());if(r>=0&&c==1&&e.getClickCount()==1)relation(itemRows.get(r));}});
        JPanel note=panel(new GridLayout(0,1,0,4));planTotal.setForeground(GREEN);planTotal.setFont(BASE.deriveFont(Font.BOLD,14f));note.add(planTotal);
        JSplitPane split=new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,left,right);split.setBorder(null);split.setDividerSize(8);split.setResizeWeight(.35);split.setDividerLocation(450);page.add(split);page.add(note,BorderLayout.SOUTH);return page;
    }
    JPanel seedRow(Color color){JPanel p=panel(new GridBagLayout());p.setBackground(color);p.setPreferredSize(new Dimension(410,28));return p;}
    void addSeedCell(JPanel p,JComponent c,int col,double weight){GridBagConstraints g=new GridBagConstraints();g.gridx=col;g.gridy=0;g.weightx=weight;g.fill=GridBagConstraints.HORIZONTAL;g.insets=new Insets(1,3,1,3);if(col==0)c.setMinimumSize(new Dimension(80,24));else if(col==1)c.setPreferredSize(new Dimension(72,25));else if(col==2)c.setPreferredSize(new Dimension(55,25));else c.setPreferredSize(new Dimension(96,25));p.add(c,g);}
    void refreshSeedRows(){settingSeed=true;try{for(int r=0;r<FarmPlan.CROPS;r++){if(seedTargets[r]==null)continue;int id=FarmPlan.SEED+r;seedTargets[r].setValue(s.target[r]);if(r<7)seedModes[r].setSelectedIndex(s.make[r]?0:1);long need=plan==null?0:plan.need()[id];seedNeeds[r].setText(fmt(need));seedNeeds[r].setForeground(need>0&&s.stock[id]<need?new Color(170,83,35):GREEN);seedNeeds[r].setToolTipText("확보 "+fmt(s.stock[id])+"개 · 부족 "+fmt(plan==null?0:plan.shortOf(s,id))+"개");}}finally{settingSeed=false;}}
    String prepCopy(boolean acquisitionOnly){
        StringBuilder b=new StringBuilder();List<Integer> ids=acquisitionOnly?FarmPlan.prepOrder():itemRows;for(int id:ids){if(acquisitionOnly&&!FarmPlan.acquisition(s,id))continue;long n=plan.shortOf(s,id);if(n>0)b.append(FarmPlan.name(id)).append(" × ").append(n).append(" (").append(actionText(id)).append(")\n");}return b.toString();
    }
    void copyPrep(boolean acquisitionOnly){String b=prepCopy(acquisitionOnly);if(b.isBlank()){message("복사할 부족 재료가 없습니다.");return;}Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(b),null);status.setText(acquisitionOnly?"구매·채집 목록을 복사했습니다.":"화면에 보이는 부족분을 복사했습니다.");}
    JPanel ledgerTab(){
        JPanel page=panel(new BorderLayout(0,12));pad(page,12);
        JPanel bar=card(new BorderLayout());JPanel head=panel(new GridLayout(0,1,0,5));head.add(title("실제 골드 수입 · 지출",19));head.add(muted("판매 완료 금액과 실제 구입 비용만 기록합니다. 예정 보상은 포함하지 않습니다."));head.add(ledgerTotal);bar.add(head);
        JPanel controls=flow();JButton addIncome=primary("수입 기록"),addExpense=button("지출 기록"),del=button("선택 삭제");controls.add(addIncome);controls.add(addExpense);controls.add(del);bar.add(controls,BorderLayout.SOUTH);page.add(bar,BorderLayout.NORTH);
        tableStyle(cash,120,110,130,400);page.add(scroll(cash));
        addIncome.addActionListener(e->editCash(true));addExpense.addActionListener(e->editCash(false));del.addActionListener(e->{int r=cash.getSelectedRow();if(r>=0&&confirm("선택한 골드 기록 한 건을 삭제할까요?")){s.cash.remove(s.cash.size()-1-r);change();}});return page;
    }
    void editCash(boolean income){
        JTextField amount=new JTextField(15),note=new JTextField(18),day=new JTextField(date.toString(),12);JPanel p=panel(new GridLayout(0,2,8,8));p.add(label("일자 (YYYY-MM-DD)"));p.add(day);p.add(label("실제 골드"));p.add(amount);p.add(label("메모"));p.add(note);
        while(JOptionPane.showConfirmDialog(root,p,income?"실제 수입 기록":"실제 지출 기록",JOptionPane.OK_CANCEL_OPTION)==JOptionPane.OK_OPTION){
            try{long v=parse(amount.getText(),1,1_000_000_000_000L);s.cash.add(new FarmPlan.Cash(LocalDate.parse(day.getText().trim()),income?v:-v,note.getText().trim()));change();return;}catch(Exception ex){message("날짜와 양수 골드 금액을 확인하세요. 메모는 250자 이하입니다.");}
        }
    }
    void editUpfront(){if(selected<0)return;int i=selected;String v=JOptionPane.showInputDialog(root,"일반 품질 납품 시 게임에 표시되는 기본 선수금 수량을 입력하세요.\n빈칸은 미확인입니다. 품질을 선택하면 공식 추가량을 더합니다.",s.upfrontBase[i]<0?"":s.upfrontBase[i]);if(v!=null)try{s.upfrontBase[i]=v.isBlank()?-1:parse(v,0,100000000);change();}catch(Exception e){message("0 이상의 정수 또는 빈칸을 입력하세요.");}}
    void editGoal(){String v=JOptionPane.showInputDialog(root,"회당 목표 차액 (G) — 씨앗·영양제 NPC 구매 비용 제외",s.targetProfit);if(v!=null)try{s.targetProfit=parse(v,0,1_000_000_000);change();}catch(Exception ex){message("0 이상 올바른 골드 금액을 입력하세요.");}}
    void editReset(){JCheckBox auto=new JCheckBox("일일 자동 초기화",s.autoDailyReset);JSpinner hour=new JSpinner(new SpinnerNumberModel(s.resetHour,0,23,1));JPanel p=panel(new GridLayout(0,1,0,7));p.add(auto);JPanel row=flow();row.add(label("한국 시간"));row.add(hour);row.add(label("시"));p.add(row);p.add(muted("기본 07시 (납품 초기화 시각은 게임에서 확인)"));p.add(muted("완료 횟수·미완료 보상만 초기화. 주간 목표는 목요일 07시."));if(JOptionPane.showConfirmDialog(root,p,"일일 초기화 설정",JOptionPane.OK_CANCEL_OPTION)==JOptionPane.OK_OPTION){s.configureDaily(auto.isSelected(),((Number)hour.getValue()).intValue(),FarmPlan.now());change();}}
    void showHistory(){if(selected<0)return;int id=selected;StringBuilder b=new StringBuilder();int n=0;for(var r:s.rounds)if(r.order()==id){b.append(++n).append("회 · ").append(r.day()).append(" · ").append(r.amount()<0?"판매가 미확인":gold(r.amount())).append("\n").append(r.rewardText()).append("\n\n");}if(n==0)b.append("아직 완료 회차가 없어요.");JTextArea t=new JTextArea(b.toString(),12,50);t.setEditable(false);t.setFont(BASE);t.setCaretPosition(0);JOptionPane.showMessageDialog(root,scroll(t),FarmData.ORDERS.get(id).name()+" 완료 기록",JOptionPane.INFORMATION_MESSAGE);}
    String thresholdText(int id){var t=FarmPlan.threshold(s,id,date);if(t.isEmpty())return "비용 미확인";long key=FarmPlan.keysFor(t.getAsLong(),s.rewardUnit[0]);return gold(t.getAsLong())+(key>=0?" / 열쇠 "+key:"");}
    void editReward(){
        if(selected<0)return;int id=selected;JPanel p=panel(new GridLayout(0,3,8,7));p.add(title("보상 품목",13));p.add(title("수량",13));p.add(title("NPC 판매 단가 G",13));JTextField[] qty=new JTextField[5],unit=new JTextField[5];
        for(int j=0;j<5;j++){p.add(label(FarmPlan.REWARD_NAMES[j]));qty[j]=new JTextField(""+s.rewards[id][j],5);unit[j]=new JTextField(s.rewardUnit[j]<0?"":""+s.rewardUnit[j],8);unit[j].setToolTipText("미확인 가격은 비워 두세요");p.add(qty[j]);p.add(unit[j]);}
        JTextField extra=new JTextField(""+s.extra[id]);p.add(label("기타 확정 골드"));p.add(extra);p.add(label("코인 제외"));
        JPanel wrap=panel(new BorderLayout(0,8));wrap.add(muted("게임 화면에서 확인한 수량을 입력하세요. 빈 단가는 미확인으로 표시됩니다."),BorderLayout.NORTH);wrap.add(p);
        while(JOptionPane.showConfirmDialog(root,wrap,"보상 입력 / "+FarmData.ORDERS.get(id).name(),JOptionPane.OK_CANCEL_OPTION)==JOptionPane.OK_OPTION){
            try{int[] q=new int[5];long[] u=new long[5];for(int j=0;j<5;j++){q[j]=(int)parse(qty[j].getText(),0,10000);u[j]=unit[j].getText().isBlank()?-1:parse(unit[j].getText(),1,100_000_000);}long ex=parse(extra.getText(),0,1_000_000_000);s.rewards[id]=q;s.rewardUnit=u;s.extra[id]=ex;s.confirmed[id]=true;change();return;}catch(Exception ex){message("수량은 0 이상, 단가는 양수 또는 빈칸으로 입력하세요.");}
        }
    }
    void refreshDetail(){
        detailMaterials.removeAll();JPanel rows=panel(new GridLayout(0,1,0,5));detailMaterials.add(rows,BorderLayout.NORTH);boolean active=selected>=0;upfrontButton.setEnabled(active);favoriteOrder.setEnabled(active);orderTarget.setEnabled(active);rewardEdit.setEnabled(active&&!s.complete[Math.max(0,selected)]);history.setEnabled(active);finish.setEnabled(active&&!s.complete[Math.max(0,selected)]);selectOrder.setEnabled(active);
        if(!active){detailTitle.setText("의뢰를 선택하세요");favoriteOrder.setText("☆");detailProgress.setText(" ");detailReward.setText(" ");detailCost.setText(" ");upfrontButton.setText("선수금 기준 설정");selectOrder.setText("준비 목록에 추가");}
        else{
            int id=selected;var o=FarmData.ORDERS.get(id);detailTitle.setText("<html>"+o.name()+"</html>");favoriteOrder.setText(s.favorite[id]?"★":"☆");favoriteOrder.setForeground(s.favorite[id]?new Color(190,137,34):MUTED);settingGoal=true;try{orderTarget.setValue(s.repeat[id]);}finally{settingGoal=false;}detailProgress.setText(s.finished[id]+" / "+s.repeat[id]+"회 완료");
            for(var e:o.requirements().entrySet()){
                int item=e.getKey();long qty=(long)e.getValue()*Math.max(1,s.remaining(id));JPanel row=panel(new BorderLayout(5,0));row.setBorder(new CompoundBorder(new LineBorder(LINE),new EmptyBorder(3,5,3,5)));JCheckBox cb=new JCheckBox();cb.setBackground(WHITE);cb.setSelected(s.stock[item]>=qty);cb.setToolTipText("이 의뢰 남은 계획량 확보");cb.setEnabled(!s.complete[id]);cb.addActionListener(ev->{setCheck(item,qty,cb.isSelected());});
                JButton link=button(FarmPlan.name(item));link.addActionListener(ev->relation(item));JButton count=button(fmt(s.stock[item])+" / "+qty);count.addActionListener(ev->stockDialog(item));row.add(cb,BorderLayout.WEST);row.add(link);JPanel rowEnd=panel(new FlowLayout(FlowLayout.RIGHT,4,0));if(item<FarmPlan.CROPS){JComboBox<String> grade=new JComboBox<>(new String[]{"일반","고급","최고급"});grade.setSelectedIndex(s.grades[id][item]);grade.setToolTipText("이 농작물 항목의 납품 품질");grade.addActionListener(ev->{s.setGrade(id,item,grade.getSelectedIndex());change();});rowEnd.add(grade);}rowEnd.add(count);row.add(rowEnd,BorderLayout.EAST);rows.add(row);
            }
            OptionalLong val=s.reward(id),ref=FarmPlan.referenceCost(id,date);detailReward.setText("<html>필요 보상 "+thresholdText(id)+"</html>");detailReward.setForeground(ref.isPresent()?GREEN:MUTED);detailCost.setText("<html>회당 씨앗 비용: "+(ref.isPresent()?gold(ref.getAsLong()):"미확인")+"<br>현재 보상: "+(val.isPresent()?gold(val.getAsLong()):"선택 입력")+"</html>");var upfront=s.upfront(id);int bonus=s.upfrontBonus(id);int remaining=Math.max(1,s.remaining(id));upfrontButton.setText("<html>선수금 / 회: "+(upfront.isPresent()?fmt(upfront.getAsLong()):"기본 미확인")+" · 품질 +"+bonus+(remaining>1?"<br>남은 "+remaining+"회: "+(upfront.isPresent()?fmt(upfront.getAsLong()*remaining):"추가 +"+fmt((long)bonus*remaining)):"")+"</html>");upfrontButton.setToolTipText("클릭하여 일반 품질 기본 선수금 설정. 골드 환산하지 않음.");selectOrder.setText(s.picked[id]?"- 제거":"+ 추가");
        }
        detailMaterials.revalidate();detailMaterials.repaint();
    }
    void relation(int id){
        JPanel p=panel(new BorderLayout(0,9));pad(p,8);JPanel head=panel(new GridLayout(0,1,0,5));head.add(title(FarmPlan.name(id),20));JTextArea recipe=new JTextArea(FarmPlan.recipeText(id));recipe.setEditable(false);recipe.setLineWrap(true);recipe.setWrapStyleWord(true);recipe.setRows(3);recipe.setBackground(PAPER);recipe.setFont(BASE);head.add(recipe);p.add(head,BorderLayout.NORTH);
        JPanel lists=panel(new GridLayout(1,2,9,0));var products=FarmPlan.productsUsing(id);var uses=FarmPlan.ordersUsing(id);
        DefaultListModel<String> pl=new DefaultListModel<>(),ol=new DefaultListModel<>();for(int x:products)pl.addElement(FarmPlan.name(x));for(int x:uses)ol.addElement(FarmData.ORDERS.get(x).name());JList<String> product=new JList<>(pl),order=new JList<>(ol);product.setFont(BASE);order.setFont(BASE);
        JPanel a=panel(new BorderLayout(0,4));a.add(title("연결된 제작품",14),BorderLayout.NORTH);a.add(scroll(product));JPanel b=panel(new BorderLayout(0,4));b.add(title("사용되는 의뢰",14),BorderLayout.NORTH);b.add(scroll(order));lists.add(a);lists.add(b);p.add(lists);
        JDialog dlg=new JDialog(SwingUtilities.getWindowAncestor(root),"제작 관계",Dialog.ModalityType.APPLICATION_MODAL);JPanel buttons=flow();JButton goItem=button("제작품 상세"),goOrder=primary("의뢰로 이동"),close=button("닫기");buttons.add(goItem);buttons.add(goOrder);buttons.add(close);p.add(buttons,BorderLayout.SOUTH);goItem.addActionListener(e->{int i=product.getSelectedIndex();if(i>=0){dlg.dispose();SwingUtilities.invokeLater(()->relation(products.get(i)));}});goOrder.addActionListener(e->{int i=order.getSelectedIndex();if(i>=0){dlg.dispose();openCatalog(uses.get(i));}});close.addActionListener(e->dlg.dispose());dlg.setContentPane(p);dlg.setSize(680,440);dlg.setLocationRelativeTo(root);dlg.setVisible(true);
    }
    void navigateOrder(int id){tabs.setSelectedIndex(0);search.setText("");selectedOnly.setSelected(false);favoriteOnly.setSelected(false);filterOrders();int v=orders.convertRowIndexToView(id);if(v>=0){orders.setRowSelectionInterval(v,v);orders.scrollRectToVisible(orders.getCellRect(v,0,true));selected=id;refreshDetail();}}
    void stockDialog(int id){String v=JOptionPane.showInputDialog(root,FarmPlan.name(id)+" 확보 수량",s.stock[id]);if(v!=null)try{s.stock[id]=parse(v,0,1_000_000);change();}catch(Exception e){message("0~1,000,000 사이의 정수를 입력하세요.");}}
    void setCheck(int id,long need,boolean yes){if(need==0)return;if(yes)s.stock[id]=Math.max(s.stock[id],need);else if(confirm(FarmPlan.name(id)+"의 확보량을 0으로 초기화할까요?"))s.stock[id]=0;change();}
    String actionText(int id){
        long n=plan.action()[id];if(n==0)return "확보 완료";if(id<FarmPlan.CROPS)return "재배 "+fmt(n)+"개";if(id<FarmPlan.BASE)return "가공 "+fmt(n)+"개";if(id<FarmPlan.POWDER){int i=id-FarmPlan.SEED;if(i<7&&s.make[i])return "제작 "+fmt(n)+"개 / "+fmt(FarmPlan.batches(n,FarmPlan.batch(id)))+"회";if(i<7)return "NPC 구매 "+gold(n*FarmPlan.npc(id,date));return "직접 확보";}
        return FarmPlan.npc(id)>=0?"NPC 구매 "+gold(n*FarmPlan.npc(id,date)):"직접 채집·구매";
    }
    void refresh(){
        if(refreshing)return;refreshing=true;try{
            int old=selected,oldItem=items.getSelectedRow()>=0&&items.getSelectedRow()<itemRows.size()?itemRows.get(items.getSelectedRow()):-1;
            boolean reset=s.advanceTime(FarmPlan.now());if(reset)save();date=FarmPlan.today();plan=FarmPlan.calculate(s,date);int weeklyCount=0;for(int k=0;k<3;k++){weeklyChecks[k].setSelected(s.weeklyDone[k]);weeklyChecks[k].setBackground(s.weeklyDone[k]?GREEN:WHITE);weeklyChecks[k].setForeground(s.weeklyDone[k]?WHITE:GREEN);if(s.weeklyDone[k])weeklyCount++;}weeklyLabel.setText(weeklyCount+"/3");
            String day=date.format(DateTimeFormatter.ofPattern("yyyy.MM.dd (EEE)",Locale.KOREAN));int wait=(DayOfWeek.WEDNESDAY.getValue()-date.getDayOfWeek().getValue()+7)%7;
            dayLabel.setText(day+"  ·  "+(wait==0?"상점 할인일":wait==1?"내일 상점 할인":"상점 할인 D-"+wait)+"  ·  "+(s.autoDailyReset?String.format("일일 %02d:00",s.resetHour):"일일 초기화 OFF"));
            int n=0,done=0;for(int i=0;i<FarmPlan.M;i++)if(s.picked[i]){n+=s.repeat[i];done+=s.finished[i];}
            selectionTotal.setText(done+" / "+n+"회 완료");rewardTotal.setText(gold(s.targetProfit));rewardTotal.setFont(BASE.deriveFont(Font.BOLD,23f));
            long in=s.income(date),out=s.expense(date);cashTotal.setText(gold(in-out));cashTotal.setForeground(in-out<0?RED:GREEN);ledgerTotal.setText("오늘 수입 "+gold(in)+"    ·    지출 "+gold(out)+"    ·    순수입 "+gold(in-out));
            planTotal.setText("전체 예상 NPC 구매비 "+gold(plan.knownToday())+(plan.knownNormal()!=plan.knownToday()?"  ·  할인 절약 "+gold(plan.knownNormal()-plan.knownToday()):"")+(plan.unknownKinds()>0?"  ·  별도 재료 "+plan.unknownKinds()+"종 (가격 미확인)":""));
            om.fireTableDataChanged();filterOrders();if(old>=0){int v=orders.convertRowIndexToView(old);if(v>=0)orders.setRowSelectionInterval(v,v);else{orders.clearSelection();selected=-1;}}
            itemRows.clear();String cat=String.valueOf(category.getSelectedItem());int needed=0,secured=0;for(int id:FarmPlan.prepOrder()){if(plan.need()[id]>0){needed++;if(plan.shortOf(s,id)==0)secured++;}if((!requiredOnly.isSelected()||plan.need()[id]>0)&&(!missingOnly.isSelected()||plan.shortOf(s,id)>0)&&("전체".equals(cat)||FarmPlan.category(id).equals(cat)))itemRows.add(id);}prepProgress.setText("확보 "+secured+"/"+needed+" 품목");
            im.fireTableDataChanged();if(oldItem>=0&&itemRows.contains(oldItem)){int v=itemRows.indexOf(oldItem);items.setRowSelectionInterval(v,v);}refreshSeedRows();cm.fireTableDataChanged();refreshDetail();if(dashboard!=null)dashboard.refresh();
        }finally{refreshing=false;}
    }
    void change(){if(refreshing)return;refresh();save();}
    void save(){if(savePath==null)return;try{FarmPlan.write(s,savePath);status.setText("저장 완료   ·   오프라인 계산   ·   재료/보상은 직접 확인");}catch(Exception ex){status.setVisible(true);status.setText("저장 실패: "+ex.getMessage());}}
    void persistBeforeUpdate()throws IOException{s.advanceTime(FarmPlan.now());for(JSpinner sp:seedTargets)if(sp!=null)try{sp.commitEdit();}catch(java.text.ParseException e){throw new IOException("씨앗 목표 수량을 확인하세요.",e);}if(selected>=0)try{orderTarget.commitEdit();}catch(java.text.ParseException e){throw new IOException("목표 횟수를 확인하세요.",e);}for(JTable t:new JTable[]{orders,items,cash})if(t.isEditing()&&!t.getCellEditor().stopCellEditing())throw new IOException("편집값을 확인하세요.");if(savePath!=null)FarmPlan.write(s,savePath);}
    void message(String t){JOptionPane.showMessageDialog(root,t,"탈틴 농장 납품 매니저",JOptionPane.INFORMATION_MESSAGE);}
    boolean confirm(String t){return JOptionPane.showConfirmDialog(root,t,"확인",JOptionPane.OK_CANCEL_OPTION)==JOptionPane.OK_OPTION;}
    static long parse(Object o,long min,long max){long v=Long.parseLong(o.toString().replace(",","").trim());if(v<min||v>max)throw new IllegalArgumentException();return v;}
    class OrderModel extends AbstractTableModel{
        final String[] names={"선택","★","납품 의뢰","최소 보상 (회당)","진행 (완료/목표)"};
        public int getRowCount(){return FarmPlan.M;}public int getColumnCount(){return names.length;}public String getColumnName(int c){return names[c];}
        public Class<?> getColumnClass(int c){return c==0?Boolean.class:Object.class;}public boolean isCellEditable(int r,int c){return c==0;}
        public Object getValueAt(int r,int c){var o=FarmData.ORDERS.get(r);return switch(c){case 0->s.picked[r];case 1->s.favorite[r]?"★":"☆";case 2->o.name();case 3->thresholdText(r);default->s.picked[r]||s.finished[r]>0?s.finished[r]+"/"+s.repeat[r]+"회":"—";};}
        public void setValueAt(Object v,int r,int c){if(c==0)setOrderSelected(r,(Boolean)v);}
    }
    class ItemModel extends AbstractTableModel{
        final String[] names={"확보","재료 (클릭: 상세)","필요","확보량","부족","준비 방법"};
        public int getRowCount(){return itemRows.size();}public int getColumnCount(){return names.length;}public String getColumnName(int c){return names[c];}public Class<?> getColumnClass(int c){return c==0?Boolean.class:c>=2&&c<=4?Long.class:Object.class;}
        public boolean isCellEditable(int r,int c){return c==3||c==0&&plan.need()[itemRows.get(r)]>0;}
        public Object getValueAt(int r,int c){int id=itemRows.get(r);long need=plan.need()[id];return switch(c){case 0->need>0&&s.stock[id]>=need;case 1->FarmPlan.name(id);case 2->need;case 3->s.stock[id];case 4->plan.shortOf(s,id);default->need==0?"계획 없음":actionText(id);};}
        public void setValueAt(Object v,int r,int c){int id=itemRows.get(r);if(c==0)setCheck(id,plan.need()[id],(Boolean)v);else try{s.stock[id]=parse(v,0,1_000_000);change();}catch(Exception e){status.setText("수량을 확인하세요.");fireTableRowsUpdated(r,r);}}
    }
    class CashModel extends AbstractTableModel{
        final String[] names={"일자","구분","실제 골드","메모"};
        public int getRowCount(){return s==null?0:s.cash.size();}public int getColumnCount(){return names.length;}public String getColumnName(int c){return names[c];}
        public Object getValueAt(int r,int c){var val=s.cash.get(s.cash.size()-1-r);return switch(c){case 0->val.date().toString();case 1->val.amount()>0?"수입":"지출";case 2->gold(val.amount());default->val.note();};}
    }
    static java.nio.channels.FileChannel instanceChannel;
    static java.nio.channels.FileLock instanceLock;
    static boolean acquireInstance()throws IOException{
        Files.createDirectories(DIR);instanceChannel=java.nio.channels.FileChannel.open(DIR.resolve("instance-v5.lock"),StandardOpenOption.CREATE,StandardOpenOption.WRITE);
        try{instanceLock=instanceChannel.tryLock();if(instanceLock!=null)return true;}catch(java.nio.channels.OverlappingFileLockException e){}instanceChannel.close();return false;
    }
    static Image appIcon(){try(var in=FarmManager.class.getResourceAsStream("/farm-icon.png")){return in==null?null:ImageIO.read(in);}catch(IOException e){return null;}}
    static void style(){
        try{for(var info:UIManager.getInstalledLookAndFeels())if(info.getName().equals("Windows")){UIManager.setLookAndFeel(info.getClassName());break;}}catch(Exception e){}
        for(Object k:UIManager.getDefaults().keySet())if(UIManager.get(k) instanceof Font)UIManager.put(k,BASE);UIManager.put("Panel.background",WHITE);UIManager.put("Table.selectionBackground",PALE);
    }
    static void layoutTree(Container c){c.doLayout();for(Component child:c.getComponents())if(child instanceof Container cc)layoutTree(cc);}
    static void demoState(FarmPlan.State s){s.setRepeat(8,2);s.favorite[8]=true;s.favorite[4]=true;s.setGrade(8,2,2);s.confirmed[8]=true;s.rewards[8][0]=4;s.picked[4]=true;s.setRepeat(12,1);s.finish(12);s.weeklyDone[0]=true;s.stock[2]=18;s.confirmed[4]=true;s.rewards[4][4]=3;s.target[0]=30;s.target[1]=12;s.stock[FarmPlan.FRUIT]=3;s.stock[FarmPlan.POWDER]=5;}
    public static void main(String[] args)throws Exception{
        style();if(args.length==1&&args[0].equals("--test")){FarmTests.main(new String[0]);return;}
        if(args.length>=2&&args[0].equals("--preview")){
            SwingUtilities.invokeAndWait(()->{try{FarmPlan.State st=new FarmPlan.State();demoState(st);FarmManager app=new FarmManager(st,null);app.navigateOrder(8);if(args.length>=3)app.tabs.setSelectedIndex(Integer.parseInt(args[2]));app.root.setSize(1200,790);layoutTree(app.root);BufferedImage image=new BufferedImage(1200,790,BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();app.root.printAll(g);g.dispose();ImageIO.write(image,"png",new File(args[1]));}catch(Exception e){throw new RuntimeException(e);}});return;
        }
        SwingUtilities.invokeLater(()->{
            try{
                if(!acquireInstance()){JOptionPane.showMessageDialog(null,"이미 새 농장 매니저가 실행 중입니다.");return;}
                Path previous=Files.exists(DIR.resolve("state-v4.properties"))?DIR.resolve("state-v4.properties"):Files.exists(DIR.resolve("state-v3.properties"))?DIR.resolve("state-v3.properties"):DIR.resolve("state.properties");FarmPlan.State st=FarmPlan.read(Files.exists(STATE)?STATE:previous);FarmManager app=new FarmManager(st,STATE);app.save();JFrame frame=new JFrame("탈틴 농장 납품 매니저 v"+VERSION);Image icon=appIcon();if(icon!=null)frame.setIconImage(icon);frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);frame.setContentPane(app.root);
                UpdateController updater=new UpdateController(app,frame,ReleaseUpdater.installRoot());frame.addWindowListener(new WindowAdapter(){public void windowClosing(WindowEvent e){try{app.persistBeforeUpdate();updater.stop();frame.dispose();System.exit(0);}catch(IOException ex){app.message("저장 실패: "+ex.getMessage()+"\n저장 후 다시 종료해 주세요.");}}});
                frame.pack();frame.setMinimumSize(new Dimension(980,690));var b=GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();frame.setSize(Math.min(frame.getWidth(),b.width),Math.min(frame.getHeight(),b.height));frame.setLocationRelativeTo(null);frame.setVisible(true);updater.start();
                new javax.swing.Timer(15000,e->{boolean rollover=app.s.advanceTime(FarmPlan.now());if(rollover||!FarmPlan.today().equals(app.date)){app.refresh();app.save();}}).start();
            }catch(Exception e){JOptionPane.showMessageDialog(null,"저장 데이터를 열지 못했습니다.\n"+e.getMessage(),"시작 오류",JOptionPane.ERROR_MESSAGE);}
        });
    }
}






















