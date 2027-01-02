package com.group4.ecommerceplatform;
import com.group4.ecommerceplatform.entities.User;
import com.group4.ecommerceplatform.repositories.UserRepository;
import com.group4.ecommerceplatform.repositories.OrderRepository;
import com.group4.ecommerceplatform.services.mail.*;
import com.group4.ecommerceplatform.services.BusinessAudit;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.*;
import java.sql.Timestamp;
import java.time.Instant;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:PCGearV13;MODE=MSSQLServer;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1",
    "pcgear.mail.enabled=true","pcgear.mail.initial-delay-ms=3600000"})
@ActiveProfiles("h2")
class V13AuthenticationAndMailTests {
    @Autowired EmailWorkflow workflow;
    @Autowired UserRepository users;
    @Autowired OrderRepository orders;
    @Autowired com.group4.ecommerceplatform.repositories.StatsRepository stats;
    @Autowired JdbcTemplate jdbc;
    @Autowired TransactionTemplate tx;
    @Autowired PasswordEncoder passwords;
    @Autowired BusinessAudit audit;
    @Autowired OrderMailOutbox outbox;
    @MockitoBean StoreMail mail;
    private final Map<String,String> codes=new HashMap<>();
    @BeforeEach void prepareMail(){
        when(mail.available()).thenReturn(true);
        doAnswer(inv->{codes.put(inv.getArgument(0),inv.getArgument(1));return null;}).when(mail).otp(anyString(),anyString(),anyString());
    }
    private User registration(String email){
        User u=new User();u.setEmail(email);u.setFullName("OTP User");u.setPassword("Testpass123");return u;
    }
    private String unique(){return "v13-"+UUID.randomUUID()+"@example.invalid";}
    @Test void accountExistsOnlyAfterOtpAndCodeCannotBeReplayed(){
        String email=unique();String id=workflow.register(registration(email));
        assertTrue(users.findByEmail(email).isEmpty());
        String code=codes.get(email);assertNotNull(code);
        var row=jdbc.queryForMap("select code_digest,password_hash,attempts_left from email_challenges where challenge_id=?",id);
        assertNotEquals(code,row.get("code_digest"));assertNotEquals("Testpass123",row.get("password_hash"));
        assertFalse(workflow.verify(UUID.randomUUID().toString(),EmailWorkflow.REGISTER,code,null));
        String wrong=code.equals("000000")?"000001":"000000";
        assertFalse(workflow.verify(id,EmailWorkflow.REGISTER,wrong,null));
        assertTrue(workflow.verify(id,EmailWorkflow.REGISTER,code,null));
        var u=users.findByEmail(email).orElseThrow();
        assertEquals("USER",u.getRole());assertNotNull(u.getEmailVerifiedAt());assertTrue(passwords.matches("Testpass123",u.getPassword()));
        assertFalse(workflow.verify(id,EmailWorkflow.REGISTER,code,null));
    }
    @Test void cooldownExpiryAttemptLimitAndResendInvalidateOldToken(){
        String email=unique(), id=workflow.register(registration(email)),code=codes.get(email);
        assertThrows(IllegalArgumentException.class,()->workflow.resend(id,EmailWorkflow.REGISTER));
        String wrong=code.equals("000000")?"000001":"000000";
        for(int i=0;i<5;i++)assertFalse(workflow.verify(id,EmailWorkflow.REGISTER,wrong,null));
        assertFalse(workflow.verify(id,EmailWorkflow.REGISTER,code,null));
        jdbc.update("update email_challenges set next_send_at=?,expires_at=? where challenge_id=?",Timestamp.from(Instant.now().minusSeconds(10)),Timestamp.from(Instant.now().minusSeconds(10)),id);
        String newId=workflow.resend(id,EmailWorkflow.REGISTER);assertNotEquals(id,newId);
        assertFalse(workflow.verify(id,EmailWorkflow.REGISTER,code,null));
        assertTrue(workflow.verify(newId,EmailWorkflow.REGISTER,codes.get(email),null));
    }
    @Test void resetRevokesOldSessionVersionAndRejectsOldPasswordAndReplay(){
        String email=unique();String id=workflow.register(registration(email));
        assertTrue(workflow.verify(id,EmailWorkflow.REGISTER,codes.get(email),null));
        long old=users.findByEmail(email).orElseThrow().getSessionVersion();
        String reset=workflow.reset(email);String code=codes.get(email);
        assertTrue(workflow.verify(reset,EmailWorkflow.RESET,code,"Changedpass123"));
        var u=users.findByEmail(email).orElseThrow();
        assertEquals(old+1,u.getSessionVersion());assertFalse(passwords.matches("Testpass123",u.getPassword()));
        assertTrue(passwords.matches("Changedpass123",u.getPassword()));
        assertFalse(workflow.verify(reset,EmailWorkflow.RESET,code,"Otherpass123"));
        assertFalse(workflow.verify(workflow.reset(unique()),EmailWorkflow.RESET,"000000","Testpass123"));
    }
    @Test void failedSmtpDoesNotCreateAccountOrLeaveValidChallenge(){
        String email=unique();
        doThrow(new IllegalStateException("SMTP offline")).when(mail).otp(eq(email),anyString(),anyString());
        assertThrows(IllegalStateException.class,()->workflow.register(registration(email)));
        assertTrue(users.findByEmail(email).isEmpty());
        assertTrue(jdbc.queryForObject("select consumed from email_challenges where email=? and purpose='REGISTER'",Boolean.class,email));
        assertNull(jdbc.queryForObject("select password_hash from email_challenges where email=? and purpose='REGISTER'",String.class,email));
    }
    @Test void orderNotificationCommitsOnceAndRollbackDoesNotQueue(){
        int id=jdbc.queryForObject("select min(id) from orders",Integer.class);
        Integer uid=jdbc.queryForObject("select user_id from orders where id=?",Integer.class,id);
        jdbc.update("update users set email_verified_at=CURRENT_TIMESTAMP where id=?",uid);
        int n=jdbc.queryForObject("select count(*) from email_outbox where order_id=?",Integer.class,id);
        tx.executeWithoutResult(s->{audit.order(orders.findById(id).orElseThrow(),"CREATED",null);s.setRollbackOnly();});
        assertEquals(n,jdbc.queryForObject("select count(*) from email_outbox where order_id=?",Integer.class,id));
        tx.executeWithoutResult(s->audit.order(orders.findById(id).orElseThrow(),"CREATED",null));
        assertEquals(n+1,jdbc.queryForObject("select count(*) from email_outbox where order_id=?",Integer.class,id));
        outbox.sendPending();
        assertEquals(1,jdbc.queryForObject("select count(*) from email_outbox where order_id=? and state='SENT'",Integer.class,id));
        outbox.sendPending();
        verify(mail,times(1)).send(anyString(),anyString(),anyString());
    }
    @Test void dashboardStatusCountsUseSameMonthAsTotalAndSpecValidationRejectsMismatch(){
        var month=java.time.YearMonth.from(orders.findAll().getFirst().getCreatedAt());
        var start=month.atDay(1).atStartOfDay();
        long expected=stats.countOrdersInMonthLong(month.getMonthValue(),month.getYear());
        assertEquals(expected,stats.countByShippingStatus(start,start.plusMonths(1)).stream().mapToLong(row->((Number)row[1]).longValue()).sum());
        assertEquals(expected,stats.countByPaymentStatus(start,start.plusMonths(1)).stream().mapToLong(row->((Number)row[1]).longValue()).sum());
        assertThrows(IllegalArgumentException.class,()->com.group4.ecommerceplatform.services.admin.impl.SpecificationRules.validate("CPU","psu_wattage","750"));
        assertDoesNotThrow(()->com.group4.ecommerceplatform.services.admin.impl.SpecificationRules.validate("CPU","socket","AM5"));
    }
    }
