package our.domain

public record Payment(
    double amount;
    String userId;
    DateTime bookedAt;
) { 
    public void book() {
        bookedAt = DateTime.now();
    }
};

package our.application;
import our.domain.Payment;

public interface Communication {
    void notify(String userId, String message);
}

public class Accounting {
    private final Communication communication;

    public BookPayment(Communication communication) {
        this.communication = communication;
    }

    public processPayment(Payment payment) {
        /* .. process the payment with domain logic .. */
        // after processing
        payment.book();
        communication.notify(payment.userId(), "Your payment of " + payment.amount() + " has been booked.");
    }
}

package our.infrastructure.network;
import our.application.Communication;

public class NotificationService implements Communication {
    @Override
    public void notify(String userId, String message) {
        // send notification to some microservice
    }
}

public class AndroidNotifications implements Communication {
    @Override
    public void notify(String userId, String message) {
        // trigger Android push notification 
    }
}