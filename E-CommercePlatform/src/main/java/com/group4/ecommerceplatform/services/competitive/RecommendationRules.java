package com.group4.ecommerceplatform.services.competitive;
import java.util.*;
public final class RecommendationRules {
    private RecommendationRules(){}
    public static boolean present(String s){return s!=null&&!s.isBlank();}
    public static boolean contains(String list,String value){
        return present(list)&&present(value)&&Arrays.stream(list.split("[,/;]")).anyMatch(x->x.trim().equalsIgnoreCase(value.trim()));
    }
    public static boolean platform(Map<String,String> cpu,Map<String,String> board,Map<String,String> ram){
        String socket=cpu.get("socket"),bs=board.get("socket"),rt=ram.get("ram_type");
        return present(socket)&&socket.equalsIgnoreCase(bs)&&contains(cpu.get("ram_type"),rt)&&contains(board.get("ram_type"),rt);
    }
    public static int number(Map<String,String> specs,String key){
        String raw=specs.get(key);if(!present(raw))return 0;
        try{return Integer.parseInt(raw.trim().split("[ /]")[0]);}catch(RuntimeException e){return 0;}
    }
    public static int metric(String slot,Map<String,String> specs){return number(specs,switch(slot){case "CPU"->"cores_threads";case "GPU"->"vram";case "RAM"->"capacity_gb";default->"";});}
    public static String metricLabel(String slot){return switch(slot){case "CPU"->"nhân CPU";case "GPU"->"GB VRAM";case "RAM"->"GB RAM";default->"thông số";};}
    public static int weight(String goal,String slot){
        if(!Set.of("GAMING","WORK","STUDY").contains(goal))throw new IllegalArgumentException("Nhu cầu không hợp lệ.");
        return switch(goal){case "GAMING"->switch(slot){case "GPU"->3;case "CPU"->2;default->1;};case "WORK"->switch(slot){case "CPU","RAM"->3;default->1;};default->"RAM".equals(slot)?3:1;};
    }
    public static double score(String goal,String slot,int old,int replacement){
        if(replacement<=old||replacement<=0)return 0;
        return weight(goal,slot)*(old==0?1.0:((double)replacement-old)/old);
    }
}
