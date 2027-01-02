package com.group4.ecommerceplatform.services.mail;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class StoreMail {
    private final ObjectProvider<JavaMailSender> sender;
    private final boolean enabled;
    private final String from;
    public StoreMail(ObjectProvider<JavaMailSender> sender,@Value("${pcgear.mail.enabled:false}") boolean enabled,@Value("${pcgear.mail.from:}") String from){
        this.sender=sender;this.enabled=enabled;this.from=from;
    }
    public boolean available(){return enabled&&!from.isBlank()&&sender.getIfAvailable()!=null;}
    public void send(String to,String subject,String body){
        if(!available())throw new IllegalStateException("Email chưa được cấu hình. Vui lòng liên hệ quản trị viên.");
        var message=new SimpleMailMessage();message.setFrom(from);message.setTo(to);message.setSubject(subject);message.setText(body);
        sender.getObject().send(message);
    }
    public void otp(String to,String code,String purpose){
        send(to,"PCGear Store – Mã xác minh Email","Mã "+("REGISTER".equals(purpose)?"đăng ký":"đặt lại mật khẩu")+" của bạn: "+code+
            "\nMã có hiệu lực 5 phút, chỉ dùng một lần. Không chia sẻ mã. Nếu bạn không yêu cầu, hãy bỏ qua thư này.");
    }
}
