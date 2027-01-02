package com.group4.ecommerceplatform.security;

import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.socket.*;
import org.springframework.security.core.Authentication;
import com.group4.ecommerceplatform.repositories.UserRepository;

@Component
public class SocketRevocation {
    public record AccountChanged(int userId){}
    private record Connection(WebSocketSession session,CustomUserDetails principal){}
    private final ConcurrentHashMap<String,Connection> sessions=new ConcurrentHashMap<>();
    private final UserRepository users;
    public SocketRevocation(UserRepository users){this.users=users;}
    public boolean register(WebSocketSession session)throws java.io.IOException {
        if(!(session.getPrincipal() instanceof Authentication a) || !(a.getPrincipal() instanceof CustomUserDetails d)){
            session.close(CloseStatus.POLICY_VIOLATION);return false;
        }
        sessions.put(session.getId(),new Connection(session,d));
        if(!valid(d)){remove(session);session.close(CloseStatus.POLICY_VIOLATION);return false;}
        return true;
    }
    private boolean valid(CustomUserDetails d){
        return users.findById(d.getId()).filter(u->Boolean.TRUE.equals(u.getIsActive()) &&
            u.getSessionVersion()==d.getSessionVersion() && d.getRole().equalsIgnoreCase(u.getRole())).isPresent();
    }
    public void remove(WebSocketSession s){sessions.remove(s.getId());}
    @TransactionalEventListener
    public void invalidate(AccountChanged event){
        sessions.values().stream().filter(c->c.principal().getId().equals(event.userId())).forEach(c->{
            try{c.session().close(CloseStatus.POLICY_VIOLATION);}catch(Exception ignored){}
            finally{remove(c.session());}
        });
    }
}
