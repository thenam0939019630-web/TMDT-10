package com.group4.ecommerceplatform.bank;

import com.google.zxing.WriterException;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class BankPaymentController {
    private final BankPaymentService payments;
    private final BankConfig bank;

    @GetMapping("/payment/bank-transfer/{id}")
    String page(@PathVariable int id, Model model) {
        var order=payments.view(id);
        model.addAttribute("order",order);
        if (bank.available() && order.isAwaitingTransfer()) model.addAttribute("bank",bank);
        return "client/bank-transfer";
    }

    @GetMapping(value="/payment/bank-transfer/{id}/qr",produces=MediaType.IMAGE_PNG_VALUE)
    ResponseEntity<byte[]> image(@PathVariable int id) throws IOException, WriterException {
        var order=payments.view(id);
        if (!bank.available() || !order.isAwaitingTransfer()) return ResponseEntity.notFound().build();
        String payload=VietQr.payload(bank,order.getFinalPrice(),order.getTransferMemo());
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(VietQr.png(payload));
    }

    @PostMapping("/payment/bank-transfer/{id}/report")
    String report(@PathVariable int id, RedirectAttributes flash) {
        try { payments.report(id); }
        catch (IllegalArgumentException e) { flash.addFlashAttribute("errorMessage",e.getMessage()); }
        return "redirect:/payment/bank-transfer/"+id;
    }

    @PostMapping("/admin/orders/{id}/bank")
    String review(@PathVariable int id, @RequestParam String action,
                  @RequestParam(defaultValue="") String reference, @RequestParam(defaultValue="") String note,
                  RedirectAttributes flash) {
        try {
            payments.review(id,action,reference,note);
            flash.addFlashAttribute("successMessage","Đã ghi nhận kết quả đối soát.");
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("errorMessage",e.getMessage());
        } catch (DataIntegrityViolationException e) {
            flash.addFlashAttribute("errorMessage","Không thể ghi giao dịch. Hãy kiểm tra mã tham chiếu.");
        }
        return "redirect:/admin/orders/detail/"+id;
    }
}
