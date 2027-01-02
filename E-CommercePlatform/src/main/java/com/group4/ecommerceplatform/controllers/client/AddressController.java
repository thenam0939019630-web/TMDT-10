package com.group4.ecommerceplatform.controllers.client;

import com.group4.ecommerceplatform.security.CurrentUserHelper;
import com.group4.ecommerceplatform.services.client.AddressBook;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/account/addresses")
public class AddressController {
    private final AddressBook book;
    private final CurrentUserHelper current;
    public AddressController(AddressBook book, CurrentUserHelper current) { this.book=book; this.current=current; }
    @GetMapping
    public String list(Model model) {
        Integer user=current.getCurrentUserId();
        if(user==null)return "redirect:/auth/login";
        model.addAttribute("addresses",book.list(user));
        return "client/addresses";
    }
    @PostMapping("/save")
    public String save(@RequestParam(required=false) Integer id,@RequestParam String label,@RequestParam String phone,
                       @RequestParam String address,RedirectAttributes flash) {
        Integer user=current.getCurrentUserId();
        if(user==null)return "redirect:/auth/login";
        try { book.save(user,id,label,phone,address); flash.addFlashAttribute("success","Đã lưu địa chỉ"); }
        catch(IllegalArgumentException ex){flash.addFlashAttribute("error",ex.getMessage());}
        return "redirect:/account/addresses";
    }
    @PostMapping("/{id}/default")
    public String defaultAddress(@PathVariable int id,RedirectAttributes flash){
        Integer user=current.getCurrentUserId();if(user==null)return "redirect:/auth/login";
        try{book.setDefault(user,id);}catch(IllegalArgumentException ex){flash.addFlashAttribute("error",ex.getMessage());}
        return "redirect:/account/addresses";
    }
    @PostMapping("/{id}/delete")
    public String delete(@PathVariable int id,RedirectAttributes flash) {
        Integer user=current.getCurrentUserId();
        if(user==null)return "redirect:/auth/login";
        try{book.delete(user,id);}catch(IllegalArgumentException ex){flash.addFlashAttribute("error",ex.getMessage());}
        return "redirect:/account/addresses";
    }
}
