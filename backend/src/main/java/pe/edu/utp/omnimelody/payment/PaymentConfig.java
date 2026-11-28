package pe.edu.utp.omnimelody.payment;

import java.security.SecureRandom;
import java.time.Clock;
import java.util.HexFormat;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class PaymentConfig {

    private static final int TRANSACTION_BYTES = 6;
    private static final SecureRandom RANDOM = new SecureRandom();

    @Bean
    PaymentGateway paymentGateway(Clock clock) {
        return new SimulatedPaymentGateway(clock, PaymentConfig::newTransactionId);
    }

    private static String newTransactionId() {
        byte[] bytes = new byte[TRANSACTION_BYTES];
        RANDOM.nextBytes(bytes);
        return "TX-" + HexFormat.of().withUpperCase().formatHex(bytes);
    }
}
