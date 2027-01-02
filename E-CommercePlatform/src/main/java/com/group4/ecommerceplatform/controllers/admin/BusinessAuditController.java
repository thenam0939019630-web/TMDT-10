package com.group4.ecommerceplatform.controllers.admin;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import com.group4.ecommerceplatform.repositories.ReviewRepository;

@Controller
@RequestMapping("/admin/audit")
public class BusinessAuditController {
    private final JdbcTemplate jdbc;
    private final ReviewRepository reviews;
    public BusinessAuditController(JdbcTemplate jdbc, ReviewRepository reviews){this.jdbc=jdbc;this.reviews=reviews;}
    @GetMapping
    public String view(@RequestParam(defaultValue="0") int page, Model model) {
        int offset=Math.max(0,Math.min(page,100000))*50;
        model.addAttribute("stock",jdbc.queryForList("select i.*,p.name as product_name from inventory_transactions i join products p on p.id=i.product_id order by i.id desc offset ? rows fetch next 50 rows only",offset));
        model.addAttribute("history",jdbc.queryForList("select h.*,o.order_code from order_status_history h join orders o on o.id=h.order_id order by h.id desc offset ? rows fetch next 50 rows only",offset));
        model.addAttribute("contacts",jdbc.queryForList("select * from contact_requests order by id desc offset ? rows fetch next 50 rows only",offset));
        model.addAttribute("reviews",reviews.findAll(PageRequest.of(offset/50,50,Sort.by("id").descending())).getContent());
        model.addAttribute("mailQueue",jdbc.queryForList("select id,order_id,subject,state,attempts,created_at,sent_at from email_outbox order by id desc offset ? rows fetch next 50 rows only",offset));
        model.addAttribute("page",offset/50);
        model.addAttribute("title","Nhật ký nghiệp vụ và kiểm duyệt");
        return "admin/pages/business-audit";
    }
    @PostMapping("/reviews/{id}")
    public String moderate(@PathVariable int id,@RequestParam boolean visible){
        jdbc.update("update reviews set is_visible=? where id=?",visible,id);
        return "redirect:/admin/audit";
    }
    @PostMapping("/contacts/{id}")
    public String resolve(@PathVariable long id){
        jdbc.update("update contact_requests set resolved=TRUE where id=?",id);
        return "redirect:/admin/audit";
    }
}
