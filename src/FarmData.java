import java.util.*;
final class FarmData {
    static final String SOURCE="https://mabi.spkuma.com/taltin-farm-calculator";
    record Item(String name,String recipe) {}
    record Order(String name,Map<Integer,Integer> requirements) {}
    static final List<Item> ITEMS=List.of(
      new Item("블랙베리",""),new Item("오크라",""),
      new Item("재스민",""),new Item("붉은 배",""),
      new Item("고무",""),new Item("마법 거미줄",""),
      new Item("석영",""),new Item("꽃양배추",""),
      new Item("황금 호박",""),
      new Item("블랙베리 주스","0:1,2:1"),
      new Item("레드문 귀걸이","6:1,3:1"),
      new Item("자색 원단","5:1,0:1"),
      new Item("강력 접착제","4:1,5:1"),
      new Item("붉은 배 잼","1:1,3:1"),
      new Item("방수 원단","5:1,4:1"),
      new Item("달콤 케이크","0:1,3:1"),
      new Item("석영 파우더","5:1,6:1"),
      new Item("천연 고무","1:1,4:1"),
      new Item("별무늬 샐러드","3:1,0:1,1:2"),
      new Item("꽃무늬 원피스","2:1,5:1"),
      new Item("누름꽃 공예 함","2:1,4:1"),
      new Item("퓨어 블러썸 머리핀","6:1,2:1"),
      new Item("강화 섬유","1:1,4:1,5:2"),
      new Item("미드나잇 펄 페인트","0:1,4:1,6:2"),
      new Item("황혼의 류트","0:1,2:1,3:2"),
      new Item("새벽의 활","6:1,1:1,3:2"),
      new Item("이브닝 드레스","2:1,6:1,5:2"),
      new Item("장식용 크리스탈 검","4:1,1:1,6:2"),
      new Item("재스민 향수","1:1,0:1,2:2")
    );
    static Map<Integer,Integer> parse(String txt) { Map<Integer,Integer> m=new LinkedHashMap<>(); if(!txt.isEmpty()) for(String kv:txt.split(",")){String[] s=kv.split(":");m.put(Integer.parseInt(s[0]),Integer.parseInt(s[1]));} return Collections.unmodifiableMap(m);}
    static Order o(String n,String r){return new Order(n,parse(r));}
    static final List<Order> ORDERS=List.of(
      o("던바튼 학교 선생님","0:7,2:5"),o("드래곤 유적 고고학자","1:4,5:2"),
      o("반호르 대장장이","3:2,6:2"),o("티르 코네일 주민","4:3,0:6"),
      o("탈틴 화가","9:2,10:2"),o("코리브 계곡 여행 가이드","11:2,12:2"),
      o("블랙베리 집중 주문","0:18"),o("오크라 집중 주문","1:12"),
      o("재스민 집중 주문","2:9"),o("붉은 배 집중 주문","3:6"),
      o("고무 집중 주문","4:6"),o("마법 거미줄 집중 주문","5:3"),
      o("석영 집중 주문","6:3"),o("두갈드 아일 목수","0:1,11:2,13:2"),
      o("슬리아브 퀼린 광부","1:1,12:1,14:2"),o("레자르 양조장 관리인","2:2,10:2,15:1"),
      o("탈틴 괴짜 연금술사","3:1,9:1,16:2"),o("케안 항구 선원","4:2,17:1,18:1"),
      o("센 마이 상점가 점원","5:2,19:1,20:1"),o("반호르 시계 장인","6:1,21:1,22:1"),
      o("이멘 마하 인테리어 전문가","11:1,23:2,14:1"),o("음유시인 캠프 방랑자","21:2,24:1,16:1"),
      o("던바튼 주민","10:1,25:1,20:1"),o("오스나 사일 산지기","15:1,26:2,13:2"),
      o("티르 코네일 보부상","12:2,27:1,17:2"),o("카브 항구 의상 디자이너","9:2,28:1,19:1"),
      o("케안 항구 무역 사무원","18:2,25:2,26:2"),o("아브 네아 상점가 점원","22:2,27:2,24:2"),
      o("타라 큰손","26:2,23:2,28:2"),o("라흐 왕성 시종","28:2,27:2,25:2"),
      o("꽃양배추 집중 주문","7:6"),o("황금 호박 집중 주문","8:6")
    );
}


