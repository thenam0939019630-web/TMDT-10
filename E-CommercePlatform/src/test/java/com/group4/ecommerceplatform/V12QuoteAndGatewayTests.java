package com.group4.ecommerceplatform;
import com.group4.ecommerceplatform.services.client.QuoteCodec;
import org.junit.jupiter.api.Test;
import java.time.*;
import java.math.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class V12QuoteAndGatewayTests {
    @Test void quoteRejectsTamperingExpiryCrossUserAndPriceOrFeeChanges(){
        byte[] key=new byte[32];
        Clock time=Clock.fixed(Instant.parse("2027-01-02T00:00:00Z"),ZoneOffset.UTC);
        var codec=new QuoteCodec(key,time);
        var lines=List.of(new QuoteCodec.Line(1,2,new BigDecimal("100.00")));
        String nonce=UUID.randomUUID().toString();
        var discount=new BigDecimal("10");var fee=new BigDecimal("30");
        String token=codec.issue(1,nonce,lines,"TEST",discount,fee);
        assertDoesNotThrow(()->codec.verify(token,1,nonce,lines,"test",discount,fee));
        assertThrows(IllegalArgumentException.class,()->codec.verify(token,2,nonce,lines,"TEST",discount,fee));
        assertThrows(IllegalArgumentException.class,()->codec.verify(token,1,nonce,lines,"TEST",discount,BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class,()->codec.verify(token,1,nonce,List.of(new QuoteCodec.Line(2,2,new BigDecimal("100"))),"TEST",discount,fee));
        assertThrows(IllegalArgumentException.class,()->new QuoteCodec(key,Clock.offset(time,Duration.ofMinutes(10))).verify(token,1,nonce,lines,"TEST",discount,fee));
    }
    }
