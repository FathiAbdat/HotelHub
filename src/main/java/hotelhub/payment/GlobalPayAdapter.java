package hotelhub.payment;

import com.thirdparty.GlobalPayGateway;
import hotelhub.exception.PaymentException;
import hotelhub.model.Money;

import java.util.Objects;

public final class GlobalPayAdapter implements PaymentGateway {
    public static final String ID = "GLOBALPAY";
    private final GlobalPayGateway gateway;
    private final String apiToken;

    public GlobalPayAdapter(GlobalPayGateway gateway, String apiToken) {
        this.gateway = Objects.requireNonNull(gateway, "gateway");
        this.apiToken = Objects.requireNonNull(apiToken, "apiToken");
    }

    @Override public String id() { return ID; }

    @Override
    public PaymentReceipt charge(Money amount, String currency, String reference) {
        try {
            String transactionId = gateway.charge(apiToken, amount.asBigDecimal(), currency, reference);
            return new PaymentReceipt(id(), transactionId);
        } catch (GlobalPayGateway.GlobalPayException exception) {
            throw new PaymentException("GlobalPay " + exception.getMessage(), exception);
        }
    }

    @Override
    public void refund(PaymentReceipt receipt, Money amount) {
        try {
            gateway.refund(apiToken, receipt.transactionId(), amount.asBigDecimal());
        } catch (GlobalPayGateway.GlobalPayException exception) {
            throw new PaymentException("GlobalPay " + exception.getMessage(), exception);
        }
    }
}
