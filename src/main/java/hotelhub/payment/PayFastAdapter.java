package hotelhub.payment;

import com.thirdparty.PayFastClient;
import hotelhub.exception.PaymentException;
import hotelhub.model.Money;

import java.util.Objects;
import java.util.UUID;

public final class PayFastAdapter implements PaymentGateway {
    public static final String ID = "PAYFAST";
    private final PayFastClient client;
    private final String merchantKey;

    public PayFastAdapter(PayFastClient client, String merchantKey) {
        this.client = Objects.requireNonNull(client, "client");
        this.merchantKey = Objects.requireNonNull(merchantKey, "merchantKey");
    }

    @Override public String id() { return ID; }

    @Override
    public PaymentReceipt charge(Money amount, String currency, String reference) {
        int code = client.makeTxn(merchantKey, amount.toCents(), currency);
        if (code != 0) {
            throw new PaymentException(messageFor(code));
        }
        return new PaymentReceipt(id(), "PF-" + UUID.randomUUID());
    }

    @Override
    public void refund(PaymentReceipt receipt, Money amount) {
        int code = client.reverseTxn(merchantKey, amount.toCents());
        if (code != 0) {
            throw new PaymentException("PayFast refund declined: " + messageFor(code));
        }
    }

    private String messageFor(int code) {
        return switch (code) {
            case 402 -> "PayFast declined the transaction: invalid amount";
            case 451 -> "PayFast declined the transaction: amount exceeds the 5000.00 limit";
            default -> "PayFast declined the transaction with code " + code;
        };
    }
}
