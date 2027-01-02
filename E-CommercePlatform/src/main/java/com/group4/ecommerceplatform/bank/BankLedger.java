package com.group4.ecommerceplatform.bank;

import com.group4.ecommerceplatform.entities.*;
import com.group4.ecommerceplatform.repositories.TransactionHistoryRepository;
import java.time.LocalDateTime;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
@RequiredArgsConstructor
public class BankLedger {
    private final TransactionHistoryRepository history;

    @Transactional(propagation=Propagation.MANDATORY)
    public void record(Order order, User actor, String action, String status, String reference, String note) {
        TransactionHistory tx=new TransactionHistory();
        tx.setOrder(order);
        tx.setActor(actor);
        tx.setPaymentGateway("BANK_TRANSFER");
        tx.setTransactionCode(reference==null ? "EVENT:"+UUID.randomUUID() : reference);
        tx.setAmount(order.getFinalPrice());
        tx.setBankAction(action);
        tx.setStatus(status);
        tx.setBankNote(note);
        if (reference!=null) tx.setPaidAt(LocalDateTime.now());
        history.saveAndFlush(tx);
    }
}
