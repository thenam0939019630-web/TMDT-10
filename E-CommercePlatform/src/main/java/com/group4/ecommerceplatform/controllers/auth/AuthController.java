package com.group4.ecommerceplatform.controllers.auth;

import com.group4.ecommerceplatform.entities.User;
import com.group4.ecommerceplatform.security.CurrentUserHelper;
import com.group4.ecommerceplatform.services.mail.EmailWorkflow;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/auth")
public class AuthController {

    @InitBinder("user")
    public void bindRegistrationFields(WebDataBinder binder) {
        binder.setAllowedFields("fullName", "email", "password", "phone", "address");
    }

    @Autowired
    private EmailWorkflow emailWorkflow;

    @Autowired
    private CurrentUserHelper currentUserHelper;

    @GetMapping("/login")
    public String showLoginPage(
            @RequestParam(value = "error", required = false) String error,
            @RequestParam(value = "logout", required = false) String logout,
            HttpSession session,
            Model model) {

        if (currentUserHelper.getCurrentUserId() != null) {
            return currentUserHelper.isAdmin() ? "redirect:/admin/dashboard" : "redirect:/products";
        }

        if (error != null && !model.containsAttribute("error")) {
            Object sessionError = session.getAttribute("AUTH_LOGIN_ERROR");
            if (sessionError != null) {
                model.addAttribute("error", sessionError.toString());
                session.removeAttribute("AUTH_LOGIN_ERROR");
            } else {
                model.addAttribute("error", "Email hoặc mật khẩu không đúng");
            }
        }

        if (logout != null && !model.containsAttribute("success")) {
            model.addAttribute("success", "Đăng xuất thành công");
        }

        model.addAttribute("title", "Login");
        return "auth/login";
    }

    @GetMapping("/register")
    public String showRegisterPage(Model model) {
        if (currentUserHelper.getCurrentUserId() != null) {
            return currentUserHelper.isAdmin() ? "redirect:/admin/dashboard" : "redirect:/products";
        }
        if (!model.containsAttribute("user")) {
            model.addAttribute("user", new User());
        }
        model.addAttribute("title", "Register");
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(@ModelAttribute User user,
                          @RequestParam String confirmPassword,
                          RedirectAttributes redirectAttributes, HttpSession session) {
        try {
            if (user.getPassword() == null || !user.getPassword().equals(confirmPassword)) {
                redirectAttributes.addFlashAttribute("error", "Mật khẩu không khớp");
                user.setPassword(null);
                redirectAttributes.addFlashAttribute("user", user);
                return "redirect:/auth/register";
            }

            user.setRole("USER");
            user.setIsActive(true);

            throttle(session);
            session.setAttribute("PCGEAR_REGISTER", emailWorkflow.register(user));
            redirectAttributes.addFlashAttribute("success", "Đã gửi mã xác minh. Vui lòng kiểm tra Email.");
            return "redirect:/auth/verify-email";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e instanceof IllegalArgumentException || e instanceof IllegalStateException ? e.getMessage() : "Không thể đăng ký với thông tin này.");
            user.setPassword(null);
            redirectAttributes.addFlashAttribute("user", user);
            return "redirect:/auth/register";
        }
    }

    // Separate session-bound challenges; POST forms retain Spring Security CSRF.
    private void throttle(HttpSession session){
        synchronized(session){
            long now=System.currentTimeMillis();
            Long last=(Long)session.getAttribute("PCGEAR_MAIL_LAST");
            if(last!=null&&now-last<60000)throw new IllegalArgumentException("Vui lòng đợi 60 giây trước khi gửi mã mới.");
            session.setAttribute("PCGEAR_MAIL_LAST",now);
        }
    }
    @GetMapping("/verify-email")
    public String verifyPage(HttpSession session){
        return session.getAttribute("PCGEAR_REGISTER")==null?"redirect:/auth/register":"auth/verify-email";
    }
    @PostMapping("/verify-email")
    public String verify(@RequestParam String code,HttpSession session,RedirectAttributes flash){
        try{
            if(emailWorkflow.verify((String)session.getAttribute("PCGEAR_REGISTER"),EmailWorkflow.REGISTER,code,null)){
                session.removeAttribute("PCGEAR_REGISTER");
                flash.addFlashAttribute("success","Xác minh thành công! Bạn có thể đăng nhập.");
                return "redirect:/auth/login";
            }
            flash.addFlashAttribute("error","Mã không hợp lệ, hết hạn hoặc đã hết lượt thử.");
        }catch(RuntimeException e){flash.addFlashAttribute("error","Không thể xác minh. Vui lòng thử lại.");}
        return "redirect:/auth/verify-email";
    }
    @PostMapping("/verify-email/resend")
    public String resendRegister(HttpSession session,RedirectAttributes flash){
        try{
            throttle(session);
            session.setAttribute("PCGEAR_REGISTER",emailWorkflow.resend((String)session.getAttribute("PCGEAR_REGISTER"),EmailWorkflow.REGISTER));
            flash.addFlashAttribute("success","Đã yêu cầu mã mới. Kiểm tra Email.");
        }catch(RuntimeException e){flash.addFlashAttribute("error","Không thể gửi lại. Đợi 60 giây hoặc đăng ký lại.");}
        return "redirect:/auth/verify-email";
    }
    @GetMapping("/forgot-password")
    public String forgotPage(){return "auth/forgot-password";}
    @PostMapping("/forgot-password")
    public String forgot(@RequestParam String email,HttpSession session,RedirectAttributes flash){
        try{
            throttle(session);
            session.setAttribute("PCGEAR_RESET",emailWorkflow.reset(email));
        }catch(RuntimeException e){
            // Same public response for unknown account, rate limits and SMTP errors.
            session.setAttribute("PCGEAR_RESET",java.util.UUID.randomUUID().toString());
        }
        flash.addFlashAttribute("success","Nếu Email đủ điều kiện, bạn sẽ nhận được mã đặt lại mật khẩu. Hãy kiểm tra hộp thư.");
        return "redirect:/auth/reset-password";
    }
    @GetMapping("/reset-password")
    public String resetPage(HttpSession session){return session.getAttribute("PCGEAR_RESET")==null?"redirect:/auth/forgot-password":"auth/reset-password";}
    @PostMapping("/reset-password/resend")
    public String resendReset(HttpSession session,RedirectAttributes flash){
        try{
            throttle(session);
            session.setAttribute("PCGEAR_RESET",emailWorkflow.resend((String)session.getAttribute("PCGEAR_RESET"),EmailWorkflow.RESET));
        }catch(RuntimeException ignored){}
        flash.addFlashAttribute("success","Nếu yêu cầu đủ điều kiện, mã mới sẽ được gửi.");
        return "redirect:/auth/reset-password";
    }
    @PostMapping("/reset-password")
    public String reset(@RequestParam String code,@RequestParam String password,@RequestParam String confirmPassword,HttpSession session,RedirectAttributes flash){
        try{
            if(!password.equals(confirmPassword))throw new IllegalArgumentException("Mật khẩu xác nhận không khớp.");
            if(emailWorkflow.verify((String)session.getAttribute("PCGEAR_RESET"),EmailWorkflow.RESET,code,password)){
                session.removeAttribute("PCGEAR_RESET");
                flash.addFlashAttribute("success","Đã đổi mật khẩu và thu hồi các phiên đăng nhập cũ.");
                return "redirect:/auth/login";
            }
            flash.addFlashAttribute("error","Mã không hợp lệ, hết hạn hoặc đã hết lượt thử.");
        }catch(IllegalArgumentException e){flash.addFlashAttribute("error",e.getMessage());}
        catch(RuntimeException e){flash.addFlashAttribute("error","Không thể đặt lại mật khẩu.");}
        return "redirect:/auth/reset-password";
    }
}
