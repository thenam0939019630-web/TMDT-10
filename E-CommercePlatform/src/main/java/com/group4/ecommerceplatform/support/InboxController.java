package com.group4.ecommerceplatform.support;

import com.group4.ecommerceplatform.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping({"/staff/inbox","/admin/messages/inbox"})
public class InboxController {
    private final SupportInbox inbox;

    @GetMapping
    Object list(@AuthenticationPrincipal CustomUserDetails actor) { return inbox.list(actor); }

    @PostMapping("/{id}/{action}")
    Object act(@AuthenticationPrincipal CustomUserDetails actor,@PathVariable int id,@PathVariable String action,
               @RequestParam(required=false) Integer target,@RequestParam(required=false) String body) {
        return inbox.act(actor,id,action,target,body);
    }
}
