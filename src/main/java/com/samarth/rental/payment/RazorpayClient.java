package com.samarth.rental.payment;

import com.samarth.rental.common.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import java.math.BigDecimal;
import java.util.Map;

@Component
public class RazorpayClient {
 private final String keyId;
 private final String keySecret;
 private final RestClient client;
 public RazorpayClient(@Value("${app.razorpay.key-id:}") String keyId,
                       @Value("${app.razorpay.key-secret:}") String keySecret) {
  this.keyId=keyId;this.keySecret=keySecret;
  this.client=RestClient.builder().baseUrl("https://api.razorpay.com/v1")
   .defaultHeaders(h->h.setBasicAuth(keyId,keySecret)).build();
 }
 public String getKeyId(){return keyId;}
 public String getKeySecret(){return keySecret;}
 public String createOrder(BigDecimal amount,String receipt){
  if(keyId.isBlank()||keySecret.isBlank())throw ApiException.badRequest("Payment gateway is not configured. Add Razorpay test keys.");
  long paise=amount.multiply(BigDecimal.valueOf(100)).longValueExact();
  Map<?,?> response=client.post().uri("/orders").body(Map.of("amount",paise,"currency","INR","receipt",receipt))
   .retrieve().body(Map.class);
  if(response==null||response.get("id")==null)throw ApiException.badRequest("Payment gateway did not return an order ID");
  return response.get("id").toString();
 }
}
