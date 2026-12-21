package com.smashpoint.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
@Getter
@Setter
public class AppProperties {

    private String publicUrl = "http://localhost:8080";
    private String frontendUrl = "http://localhost:8081";
    private JwtProperties jwt = new JwtProperties();
    private OtpProperties otp = new OtpProperties();
    private CorsProperties cors = new CorsProperties();
    private PaymentProperties payment = new PaymentProperties();
    private RazorpayProperties razorpay = new RazorpayProperties();
    private StorageProperties storage = new StorageProperties();
    private SeedProperties seed = new SeedProperties();
    private LegalProperties legal = new LegalProperties();
    private RateLimitProperties rateLimit = new RateLimitProperties();
    private StoreSettingsProperties storeSettings = new StoreSettingsProperties();
    private MailProperties mail = new MailProperties();
}
