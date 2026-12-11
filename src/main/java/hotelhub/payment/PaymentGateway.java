package hotelhub.payment;

import hotelhub.exception.PaymentException;
import hotelhub.model.Money;

public interface PaymentGateway {
    String id();
    PaymentReceipt charge(Money amount, String currency, String reference) throws PaymentException;
    void refund(PaymentReceipt receipt, Money amount) throws PaymentException;
}
