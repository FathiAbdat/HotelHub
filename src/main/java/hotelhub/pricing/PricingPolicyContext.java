package hotelhub.pricing;

import java.util.Objects;

public final class PricingPolicyContext {
    private PricingPolicy activePolicy;

    public PricingPolicyContext(PricingPolicy initialPolicy) {
        this.activePolicy = Objects.requireNonNull(initialPolicy, "initialPolicy");
    }

    public PricingPolicy activePolicy() { return activePolicy; }
    public void switchTo(PricingPolicy policy) { activePolicy = Objects.requireNonNull(policy, "policy"); }
}
