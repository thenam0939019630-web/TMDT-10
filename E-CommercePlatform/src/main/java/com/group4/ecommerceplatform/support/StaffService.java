package com.group4.ecommerceplatform.support;

import com.group4.ecommerceplatform.entities.User;
import com.group4.ecommerceplatform.repositories.UserRepository;
import com.group4.ecommerceplatform.security.CustomUserDetails;
import jakarta.validation.constraints.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class StaffService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final ApplicationEventPublisher events;
    private final JdbcTemplate db;

    public record Profile(@NotBlank @Size(min=2,max=150) String name,
                          @NotBlank @Email @Size(max=200) String email,
                          @NotBlank @Pattern(regexp="[+]?[0-9]{9,15}") String phone) {}

    private User staff(int id) {
        return users.lockAccount(id).filter(u -> "STAFF".equals(u.getRole()))
                .orElseThrow(() -> new AccessDeniedException("Sai loại tài khoản"));
    }

    private String hash(String password) {
        if (password == null || password.strip().length() < 12 ||
                password.getBytes(StandardCharsets.UTF_8).length > 72)
            throw new IllegalArgumentException("Mật khẩu cần ít nhất 12 ký tự và tối đa 72 byte.");
        return encoder.encode(password);
    }

    private void revoke(User user) {
        user.setSessionVersion(user.getSessionVersion()+1);
        events.publishEvent(new StaffSessions.Revoked(user.getId()));
    }

    public void save(Integer id, Profile form, String password) {
        User user = id == null ? new User() : staff(id);
        String email = form.email().strip().toLowerCase(Locale.ROOT);
        if (form.name().strip().length()<2) throw new IllegalArgumentException("Tên quá ngắn.");
        if (users.findByEmailIgnoreCase(email).filter(u -> !u.getId().equals(id)).isPresent())
            throw new IllegalArgumentException("Email đã được sử dụng.");
        if (id == null) {
            user.setRole("STAFF");
            user.setPassword(hash(password));
        } else if (!email.equals(user.getEmail())) revoke(user);
        user.setFullName(form.name().strip());
        user.setEmail(email);
        user.setPhone(form.phone());
        users.saveAndFlush(user);
    }

    public void password(int id, String current, String next, CustomUserDetails actor) {
        if (!"ADMIN".equals(actor.getRole()) && id != actor.getId()) throw new AccessDeniedException("Sai tài khoản");
        User user = staff(id);
        User verifier = users.findById(actor.getId()).orElseThrow();
        if (!encoder.matches(current,verifier.getPassword()) || verifier.getSessionVersion()!=actor.getSessionVersion())
            throw new IllegalArgumentException("Mật khẩu xác nhận chưa đúng.");
        if (encoder.matches(next,user.getPassword())) throw new IllegalArgumentException("Cần chọn mật khẩu mới.");
        user.setPassword(hash(next));
        revoke(user);
    }

    public void active(int id, boolean active, int actor) {
        User user = staff(id);
        if (user.getIsActive()==active) return;
        user.setIsActive(active);
        revoke(user);
        if (active) return;
        var now = LocalDateTime.now();
        db.update("""
            INSERT INTO support_events(conversation_id,actor_id,previous_id,action_name,created_at)
            SELECT id,?,assigned_staff_id,'LOCK',? FROM support_conversations
            WHERE assigned_staff_id=? AND status='IN_PROGRESS'
            """,actor,now,id);
        db.update("""
            UPDATE support_conversations SET status='OPEN',assigned_staff_id=NULL,transfer_note=NULL,updated_at=?
            WHERE assigned_staff_id=? AND status='IN_PROGRESS'
            """,now,id);
    }

    @Transactional(readOnly=true)
    public Map<String,Object> list(String q, String state, int page) {
        String match = "%"+q.strip().toLowerCase(Locale.ROOT)+"%";
        String where = " FROM users u WHERE role='STAFF' AND (LOWER(full_name) LIKE ? OR LOWER(email) LIKE ?)"
                + switch(state) {case "active" -> " AND is_active=TRUE"; case "locked" -> " AND is_active=FALSE"; default -> "";};
        int count = db.queryForObject("SELECT COUNT(*)"+where,Integer.class,match,match);
        int offset = Math.max(0,Math.min(page,Math.max(0,(count-1)/10)))*10;
        return Map.of("total",count,"page",offset/10,"items",db.queryForList("""
            SELECT id,full_name,email,phone,is_active,created_at,
             (SELECT COUNT(*) FROM support_conversations WHERE assigned_staff_id=u.id AND status='IN_PROGRESS') working,
             (SELECT COUNT(*) FROM support_events WHERE owner_id=u.id AND action_name='CLOSE') completed
            """+where+" ORDER BY id DESC OFFSET ? ROWS FETCH NEXT 10 ROWS ONLY",match,match,offset));
    }

    public List<Map<String,Object>> history(int id) {
        staff(id);
        return db.queryForList("""
            SELECT conversation_id,action_name,created_at,actor_id,previous_id,owner_id,note FROM support_events
            WHERE actor_id=? OR previous_id=? OR owner_id=? ORDER BY id DESC
            """,id,id,id);
    }
}
