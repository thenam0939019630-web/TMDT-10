package com.group4.ecommerceplatform.services.competitive;
import com.group4.ecommerceplatform.entities.Product;
import com.group4.ecommerceplatform.dto.PcBuildSelectionItemDto;
import com.group4.ecommerceplatform.repositories.ProductRepository;
import com.group4.ecommerceplatform.repositories.ProductSpecificationRepository;
import com.group4.ecommerceplatform.services.client.PcBuilderService;
import com.group4.ecommerceplatform.services.client.PcCompatibilityService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.*;

@Service
@Transactional(readOnly=true)
public class SmartRecommendationService {
    private final ProductRepository products;
    private final ProductSpecificationRepository specs;
    private final PcCompatibilityService compatibility;
    private final PcBuilderService builder;
    public SmartRecommendationService(ProductRepository products,ProductSpecificationRepository specs,PcCompatibilityService compatibility,PcBuilderService builder){
        this.products=products;this.specs=specs;this.compatibility=compatibility;this.builder=builder;
    }
    public record Part(int id,String name,String slot,BigDecimal price,String thumbnail,int stock){}
    public record Combo(List<Part> parts,BigDecimal total,int cores,int ramGb,String socket,String ramType){}
    public record Upgrade(Part part,int before,int after,String unit,double score,List<String> cautions){}
    private record Catalog(Map<String,List<Product>> slots,Map<Integer,Map<String,String>> specs){}
    private boolean active(Product p){return Boolean.TRUE.equals(p.getIsActive())&&p.getCategory()!=null&&Boolean.TRUE.equals(p.getCategory().getIsActive())&&p.getCategory().getCode()!=null&&!p.getCategory().getCode().isBlank()&&(p.getBrand()==null||Boolean.TRUE.equals(p.getBrand().getIsActive()));}
    private boolean available(Product p){return active(p)&&p.getStockQuantity()!=null&&p.getStockQuantity()>0&&p.getPrice()!=null&&p.getPrice().signum()>0;}
    private String slot(Product p){return p.getCategory().getCode().trim().toUpperCase(Locale.ROOT);}
    private Part part(Product p){return new Part(p.getId(),p.getName(),slot(p),p.getPrice(),p.getThumbnailUrl(),p.getStockQuantity());}
    private Catalog catalog(){
        var all=products.findByIsActiveTrueOrderByPriceAsc().stream().filter(this::active).toList();
        Map<String,List<Product>> groups=new LinkedHashMap<>();
        for(var p:all)groups.computeIfAbsent(slot(p),k->new ArrayList<>()).add(p);
        Map<Integer,Map<String,String>> sm=new HashMap<>();
        if(!all.isEmpty())for(var s:specs.findByProductIdIn(all.stream().map(Product::getId).toList())){
            if(s.getSpecKey()!=null&&s.getSpecValue()!=null)sm.computeIfAbsent(s.getProduct().getId(),k->new HashMap<>()).put(s.getSpecKey().trim().toLowerCase(Locale.ROOT),s.getSpecValue().trim());
        }
        return new Catalog(groups,sm);
    }
    public Map<String,List<Part>> options(){
        var result=new LinkedHashMap<String,List<Part>>();
        catalog().slots().forEach((key,value)->result.put(key,value.stream().map(this::part).toList()));
        return result;
    }
    private Map<String,String> spec(Catalog c,Product p){return c.specs().getOrDefault(p.getId(),Map.of());}
    private List<Product> choices(Catalog c,String slot){return c.slots().getOrDefault(slot,List.of()).stream().filter(this::available).limit(30).toList();}
    public List<Combo> combos(BigDecimal budget,String goal){
        CompetitiveRules.validBudget(budget);RecommendationRules.weight(goal,"CPU");
        Catalog c=catalog();List<Combo> results=new ArrayList<>();
        for(var cpu:choices(c,"CPU"))for(var mb:choices(c,"MAINBOARD"))for(var ram:choices(c,"RAM")){
            var a=spec(c,cpu);var b=spec(c,mb);var r=spec(c,ram);
            if(!RecommendationRules.platform(a,b,r))continue;
            BigDecimal total=cpu.getPrice().add(mb.getPrice()).add(ram.getPrice());if(total.compareTo(budget)>0)continue;
            int cores=RecommendationRules.metric("CPU",a),capacity=RecommendationRules.metric("RAM",r);
            if(cores<=0||capacity<=0)continue;
            results.add(new Combo(List.of(part(cpu),part(mb),part(ram)),total,cores,capacity,a.get("socket"),r.get("ram_type")));
        }
        Comparator<Combo> rank="STUDY".equals(goal)?Comparator.comparing(Combo::total):
                Comparator.<Combo>comparingDouble(x->-((x.cores()*2.0+x.ramGb()/8.0)/Math.max(1,x.total().doubleValue()/1000000))).thenComparing(Combo::total);
        return results.stream().sorted(rank).limit(8).toList();
    }
    private Product resolve(Catalog c,String slot,Integer id){
        if(id==null||id<=0)throw new IllegalArgumentException("Thiếu linh kiện "+slot);
        return c.slots().getOrDefault(slot,List.of()).stream().filter(p->p.getId().equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("Linh kiện không hợp lệ: "+slot));
    }
    @Transactional
    public int addCombo(int user,int cpu,int mb,int ram,BigDecimal budget){
        CompetitiveRules.validBudget(budget);Catalog c=catalog();
        Product a=resolve(c,"CPU",cpu),b=resolve(c,"MAINBOARD",mb),r=resolve(c,"RAM",ram);
        if(!available(a)||!available(b)||!available(r)||!RecommendationRules.platform(spec(c,a),spec(c,b),spec(c,r))||a.getPrice().add(b.getPrice()).add(r.getPrice()).compareTo(budget)>0)
            throw new IllegalArgumentException("Combo không còn đáp ứng giá, tồn kho hoặc tương thích.");
        return builder.addSelectionToCart(user,List.of(new PcBuildSelectionItemDto("CPU",cpu,1),new PcBuildSelectionItemDto("MAINBOARD",mb,1),new PcBuildSelectionItemDto("RAM",ram,1)));
    }
    public List<Upgrade> upgrade(Map<String,Integer> selected,BigDecimal budget,String goal){
        CompetitiveRules.validBudget(budget);RecommendationRules.weight(goal,"CPU");
        Catalog c=catalog();Map<String,Product> current=new LinkedHashMap<>();
        for(String required:List.of("CPU","MAINBOARD","RAM","PSU","CASE"))current.put(required,resolve(c,required,selected.get(required)));
        for(String optional:List.of("GPU","COOLER"))if(selected.get(optional)!=null&&selected.get(optional)>0)current.put(optional,resolve(c,optional,selected.get(optional)));
        if(!RecommendationRules.platform(spec(c,current.get("CPU")),spec(c,current.get("MAINBOARD")),spec(c,current.get("RAM"))))throw new IllegalArgumentException("Cấu hình hiện tại thiếu dữ liệu tương thích hoặc sai socket/DDR.");
        List<Upgrade> out=new ArrayList<>();
        for(String slot:List.of("CPU","RAM","GPU")){
            int old=current.containsKey(slot)?RecommendationRules.metric(slot,spec(c,current.get(slot))):0;
            if(current.containsKey(slot)&&old<=0)continue;
            for(Product p:choices(c,slot)){
                if(current.containsKey(slot)&&current.get(slot).getId().equals(p.getId())||p.getPrice().compareTo(budget)>0)continue;
                int after=RecommendationRules.metric(slot,spec(c,p));double score=RecommendationRules.score(goal,slot,old,after);
                if(score<=0)continue;
                Map<String,Product> replaced=new LinkedHashMap<>(current);replaced.put(slot,p);
                if(!RecommendationRules.platform(spec(c,replaced.get("CPU")),spec(c,replaced.get("MAINBOARD")),spec(c,replaced.get("RAM"))))continue;
                // Do not suggest on missing crucial power / physical-fit specifications.
                if(RecommendationRules.number(spec(c,replaced.get("CPU")),"tdp_watt")<=0||RecommendationRules.number(spec(c,replaced.get("PSU")),"psu_wattage")<=0)continue;
                if(!RecommendationRules.present(spec(c,replaced.get("MAINBOARD")).get("form_factor"))||!RecommendationRules.present(spec(c,replaced.get("CASE")).get("supported_form_factors")))continue;
                if(replaced.containsKey("GPU")&&(RecommendationRules.number(spec(c,replaced.get("GPU")),"gpu_length_mm")<=0||RecommendationRules.number(spec(c,replaced.get("GPU")),"tdp_watt")<=0||RecommendationRules.number(spec(c,replaced.get("GPU")),"recommended_psu_watt")<=0||RecommendationRules.number(spec(c,replaced.get("CASE")),"max_gpu_length_mm")<=0))continue;
                if(replaced.containsKey("COOLER")&&(!RecommendationRules.present(spec(c,replaced.get("COOLER")).get("supported_sockets"))||RecommendationRules.number(spec(c,replaced.get("COOLER")),"tdp_support_watt")<=0||RecommendationRules.number(spec(c,replaced.get("COOLER")),"cooler_height_mm")<=0||RecommendationRules.number(spec(c,replaced.get("CASE")),"max_cooler_height_mm")<=0))continue;
                var parts=new LinkedHashMap<String,PcCompatibilityService.SelectedComponent>();
                replaced.forEach((k,v)->parts.put(k,new PcCompatibilityService.SelectedComponent(v,1)));
                var check=compatibility.checkCompatibility(parts);
                if(!check.isCompatible()||check.getWarnings().stream().anyMatch(w->Set.of("COOLER_TDP_LOW","PSU_BELOW_RECOMMENDED").contains(w.getCode())))continue;
                var cautions=new ArrayList<String>();cautions.add("Đối chiếu BIOS, đầu nguồn, khe cắm và thông số hãng trước khi mua.");
                if(!replaced.containsKey("COOLER"))cautions.add("Chưa cung cấp tản nhiệt; cần tự kiểm tra.");
                out.add(new Upgrade(part(p),old,after,RecommendationRules.metricLabel(slot),score,cautions));
            }
        }
        return out.stream().sorted(Comparator.comparingDouble(Upgrade::score).reversed().thenComparing(x->x.part().price())).limit(8).toList();
    }
}
