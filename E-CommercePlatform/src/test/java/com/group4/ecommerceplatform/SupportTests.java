package com.group4.ecommerceplatform;

import com.group4.ecommerceplatform.repositories.UserRepository;
import com.group4.ecommerceplatform.security.CustomUserDetails;
import com.group4.ecommerceplatform.support.*;
import java.util.UUID;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class SupportTests {
    @Autowired WebApplicationContext context;
    @Autowired UserRepository users;
    @Autowired JdbcTemplate db;
    @Autowired SupportInbox inbox;
    @Autowired StaffService staff;
    MockMvc mvc;
    CustomUserDetails admin;
    String password=UUID.randomUUID().toString();

    @BeforeEach void setup() {
        mvc=MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        admin=details("admin@pcgear.vn");
    }

    CustomUserDetails details(String email) {
        return new CustomUserDetails(users.findByEmail(email).orElseThrow());
    }

    CustomUserDetails create() throws Exception {
        String email=UUID.randomUUID()+"@example.org";
        mvc.perform(post("/admin/staff/api/save").with(user(admin)).with(csrf())
                .param("name","Tư vấn viên").param("email",email).param("phone","0901234567")
                .param("password",password).param("role","ADMIN"))
                .andExpect(status().isOk());
        var account=details(email);
        assertEquals("STAFF",account.getRole());
        assertNotEquals(password,account.getPassword());
        return account;
    }

    @Test @Transactional void limitsStaffAndRevokesOldSessionEvenAfterUnlock() throws Exception {
        var agent=create();
        mvc.perform(post("/auth/login").with(csrf()).param("email",agent.getEmail()).param("password",password))
                .andExpect(redirectedUrl("/staff/messages"));
        for(String path:new String[]{"/admin/dashboard","/admin/messages/api/customers","/admin/staff/api",
                "/admin/users","/orders","/api/chat/history/1","/cart","/api/admin/users"})
            mvc.perform(get(path).with(user(agent))).andExpect(status().isForbidden());
        mvc.perform(post("/admin/users/toggle/1").with(user(agent)).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(post("/staff/password").with(user(agent))).andExpect(status().isForbidden());
        mvc.perform(get("/staff/messages").with(user(details("khach1@pcgear.vn")))).andExpect(status().isForbidden());
        mvc.perform(get("/staff/inbox").with(user(agent))).andExpect(status().isOk());
        staff.active(agent.getId(),false,admin.getId());
        users.flush();
        mvc.perform(get("/staff/inbox").with(user(agent))).andExpect(status().isForbidden());
        staff.active(agent.getId(),true,admin.getId());
        users.flush();
        mvc.perform(get("/staff/inbox").with(user(agent))).andExpect(status().isForbidden());
    }

    int receive(int customer) {
        inbox.receive(customer,"Tư vấn CPU");
        return db.queryForObject("SELECT id FROM support_conversations WHERE customer_id=?",Integer.class,customer);
    }

    @Test @Transactional void assignmentTransferLockAndReopen() throws Exception {
        var first=create();
        var second=create();
        var customer=details("khach2@pcgear.vn");
        int id=receive(customer.getId());
        assertThrows(AccessDeniedException.class,()->inbox.act(first,id,"read",null,null));
        inbox.act(first,id,"claim",null,null);
        inbox.act(first,id,"reply",null,"Chào bạn");
        assertEquals(first.getId(),db.queryForObject("SELECT MAX(sender_id) FROM messages WHERE conversation_id=? AND type=1",Integer.class,id));
        inbox.act(first,id,"request",null,"Cần tư vấn thêm");
        inbox.act(admin,id,"assign",second.getId(),null);
        assertThrows(AccessDeniedException.class,()->inbox.act(first,id,"reply",null,"test"));
        staff.active(second.getId(),false,admin.getId());
        assertTrue(inbox.act(admin,id,"read",null,null).toString().contains("Chào bạn"));
        inbox.act(first,id,"claim",null,null);
        inbox.act(first,id,"close",null,null);
        assertEquals(id,receive(customer.getId()));
        assertEquals("OPEN",db.queryForObject("SELECT status FROM support_conversations WHERE id=?",String.class,id));
        assertThrows(AccessDeniedException.class,()->inbox.act(first,id,"read",null,null));
    }

    @Test @Transactional void validateAccountsAndProtectPasswordChanges() throws Exception {
        var agent=create();
        mvc.perform(post("/admin/staff/api/save").with(user(admin)).with(csrf())
                .param("name","Another").param("email",agent.getEmail().toUpperCase(java.util.Locale.ROOT))
                .param("phone","0900123456").param("password",password)).andExpect(status().isBadRequest());
        mvc.perform(post("/admin/staff/api/save").with(user(admin)).with(csrf())
                .param("id",admin.getId().toString()).param("name","Another").param("email",agent.getEmail())
                .param("phone","0900123456")).andExpect(status().isForbidden());
        mvc.perform(post("/admin/staff/api/"+agent.getId()+"/password").with(user(admin)).with(csrf())
                .param("current",password).param("next",UUID.randomUUID().toString())).andExpect(status().isBadRequest());
        var next=UUID.randomUUID().toString();
        mvc.perform(post("/staff/password").with(user(agent)).with(csrf()).param("id",admin.getId().toString())
                .param("current",password).param("next",next)).andExpect(status().isOk());
        users.flush();
        assertEquals(admin.getPassword(),details(admin.getEmail()).getPassword());
        mvc.perform(post("/auth/login").with(csrf()).param("email",agent.getEmail()).param("password",next))
                .andExpect(redirectedUrl("/staff/messages"));
    }

    @Test @Transactional void queueRedactsContentUntilClaimAndRoleCannotBeForged() throws Exception {
        var agent=create();
        var buyer=details("khach2@pcgear.vn");
        int id=receive(buyer.getId());
        String path="/staff/inbox/"+id;
        mvc.perform(get("/staff/inbox").with(user(agent))).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString(buyer.getFullName()))));
        mvc.perform(post(path+"/read").with(user(agent)).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(post(path+"/assign").with(user(agent)).with(csrf()).param("target",agent.getId().toString()))
                .andExpect(status().isForbidden());
        mvc.perform(post(path+"/claim").with(user(agent)).with(csrf())).andExpect(status().isOk());
        mvc.perform(post(path+"/reply").with(user(agent)).with(csrf()).param("senderId",admin.getId().toString())
                .param("receiverId",admin.getId().toString()).param("body","QA-"+agent.getEmail()))
                .andExpect(status().isOk());
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM messages WHERE sender_id=? AND receiver_id=? AND content=?",
                Integer.class,agent.getId(),buyer.getId(),"QA-"+agent.getEmail()));
        for(String period:new String[]{"day","week","month"}) {
            mvc.perform(get("/admin/staff/stats").with(user(admin)).param("period",period))
                    .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("Tư vấn viên")));
        }
    }

    @Test void onlyOneConcurrentClaim() throws Exception {
        try(var connection=db.getDataSource().getConnection()) {
            Assumptions.assumeTrue(connection.getMetaData().getURL().startsWith("jdbc:h2:mem:")
                    || connection.getCatalog().matches("PCGear(Staff|Bank)QA[0-9]+"));
        }
        var a=create();
        var b=create();
        int id=receive(details("khach3@pcgear.vn").getId());
        var start=new CyclicBarrier(2);
        try(var pool=Executors.newFixedThreadPool(2)) {
            var x=pool.submit(()->claim(a,id,start));
            var y=pool.submit(()->claim(b,id,start));
            assertEquals(1,x.get(10,TimeUnit.SECONDS)+y.get(10,TimeUnit.SECONDS));
        }
        inbox.act(admin,id,"close",null,null);
    }

    int claim(CustomUserDetails agent,int id,CyclicBarrier start) throws Exception {
        start.await(5,TimeUnit.SECONDS);
        try { inbox.act(agent,id,"claim",null,null); return 1; }
        catch(AccessDeniedException e) { return 0; }
    }
}
