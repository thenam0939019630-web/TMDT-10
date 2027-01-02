package com.group4.ecommerceplatform.services.client;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;
import com.group4.ecommerceplatform.entities.CartProduct;
import com.group4.ecommerceplatform.entities.OrderDetail;
import java.math.BigDecimal;
import java.util.List;
import java.time.Clock;

@Component
public class CheckoutQuotes {
    private final QuoteCodec codec;
    private final BigDecimal shippingFee;
    public CheckoutQuotes(@Value("${checkout.quote-secret:}") String configured,@Value("${checkout.shipping-fee:30000}") BigDecimal shippingFee){
        if(shippingFee.signum()<0 || shippingFee.scale()>2 || shippingFee.compareTo(new BigDecimal("10000000"))>0)throw new IllegalArgumentException("Invalid shipping fee");
        this.shippingFee=shippingFee;
        byte[] secret;
        if(configured.isBlank()){secret=new byte[32];new java.security.SecureRandom().nextBytes(secret);}
        else secret=java.util.Base64.getDecoder().decode(configured);
        codec=new QuoteCodec(secret,Clock.systemUTC());
    }
    public BigDecimal fee(){return shippingFee;}
    public List<QuoteCodec.Line> cartLines(List<CartProduct> items){
        return items.stream().map(i->new QuoteCodec.Line(i.getProductId(),i.getQuantity(),i.getProduct().getPrice())).toList();
    }
    public List<QuoteCodec.Line> orderLines(List<OrderDetail> items){
        return items.stream().map(i->new QuoteCodec.Line(i.getProductId(),i.getQuantity(),i.getPrice())).toList();
    }
    public String issue(int user,String nonce,List<CartProduct> items,String coupon,BigDecimal discount){
        return codec.issue(user,nonce,cartLines(items),coupon,discount,shippingFee);
    }
    public void verifyCart(String quote,int user,String nonce,List<CartProduct> items,String coupon,BigDecimal discount){
        codec.verify(quote,user,nonce,cartLines(items),coupon,discount,shippingFee);
    }
    public void verifyOrder(String quote,int user,String nonce,List<OrderDetail> items,String coupon,BigDecimal discount,BigDecimal fee){
        codec.verify(quote,user,nonce,orderLines(items),coupon,discount,fee);
    }
}
