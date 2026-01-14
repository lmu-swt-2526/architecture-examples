## Entkopplung: Eigene Typen pro System

Negativbeispiel:

```java
package some.api;
record PaymentRequest(
    String cardNumber;
    String cvv;
    double amount;
    String currency;
) {} // in der API definiert

package our.payment.system;
import some.api.PaymentRequest;

@Path("/checkout")
public class CheckoutResource {
    
    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    public Response checkout(PaymentRequest request) {
        // Direkte Nutzung des API-Typs
        validatePayment(request);
        processOrder(request);
        sendConfirmation(request);
        return Response.ok().build();
    }
    
    void validatePayment(PaymentRequest payment) {
        if (payment.amount() < 0) {
            throw new IllegalArgumentException();
        }
        if (payment.currency() == null) {
            throw new IllegalArgumentException();
        }
    }
    
    void processOrder(PaymentRequest payment) {
        Order order = new Order();
        order.total = payment.amount();  // Logik nutzt amount
        orderRepository.save(order);
    }
    
    void sendConfirmation(PaymentRequest payment) {
        email.send("Bezahlt: " + payment.amount() + " " + payment.currency());
    }
}
```

Negativbeispiel (Änderung):

```java
package some.api;
record PaymentRequest(
    String cardNumber;
    String cvv;
    long amountInCent;
    String currency;
) {} // in der API definiert
```

```diff
package our.payment.system;
import some.api.PaymentRequest;

@Path("/checkout")
public class CheckoutResource {
    
    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    public Response checkout(PaymentRequest request) {
        // Direkte Nutzung des API-Typs
        validatePayment(request);
        processOrder(request);
        sendConfirmation(request);
        return Response.ok().build();
    }
    
    void validatePayment(PaymentRequest payment) {
-        if (payment.amount() < 0) {
+        if (payment.amountInCent() < 0) {
            throw new IllegalArgumentException();
        }
        if (payment.currency() == null) {
            throw new IllegalArgumentException();
        }
    }
    
    void processOrder(PaymentRequest payment) {
        Order order = new Order();
-        order.total = payment.amount();  // Logik nutzt amount
+        order.total = payment.amountInCent() / 100.0; // Order.total benutzt noch Dollar
        orderRepository.save(order);
    }
    
    void sendConfirmation(PaymentRequest payment) {
-        email.send("Bezahlt: " + payment.amount() + " " + req.currency());
+        email.send("Bezahlt: " + (payment.amountInCent() / 100.0) + " " + payment.currency());
    }
}
```

Lösung: Eigene interne Repräsentation

```java
package some.api;
record PaymentRequest(
    String cardNumber;
    String cvv;
    double amount;
    String currency;
) {} // in der API definiert

package our.payment.system;
import some.api.PaymentRequest;

record Payment(
    String cardNumber;
    String cvv;
    double amount;
    String currency;
) {} // interne Repräsentation

@Path("/checkout")
public class CheckoutResource {
    
    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    public Response checkout(PaymentRequest request) {
        Payment payment = mapToInternalRepresentation(request);

        validatePayment(payment);
        processOrder(payment);
        sendConfirmation(payment);
        return Response.ok().build();
    }

    private Payment mapToInternalRepresentation(PaymentRequest request) {
        return new Payment(
            request.cardNumber(),
            request.cvv(),
            request.amount(),
            request.currency()
        );
    }
    
    void validatePayment(Payment payment) {
        if (payment.amount() < 0) {
            throw new IllegalArgumentException();
        }
        if (payment.currency() == null) {
            throw new IllegalArgumentException();
        }
    }
    
    void processOrder(Payment payment) {
        Order order = new Order();
        order.total = payment.amount();
        orderRepository.save(order);
    }
    
    void sendConfirmation(Payment payment) {
        email.send("Bezahlt: " + payment.amount() + " " + payment.currency());
    }
}
```

Lösung: Eigene interne Repräsentation.
Änderung -> Nur Mapping ändert sich.

```diff
package some.api;
record PaymentRequest(
     String cardNumber;
     String cvv;
-    double amount;
+    long amountInCents;
     String currency;
) {} // in der API definiert

package our.payment.system;
import some.api.PaymentRequest;

record Payment(
    String cardNumber;
    String cvv;
    double amount;
    String currency;
) {} // interne Repräsentation

@Path("/checkout")
public class CheckoutResource {
    
    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    public Response checkout(PaymentRequest request) {
        Payment payment = mapToInternalRepresentation(request);

        validatePayment(payment);
        processOrder(payment);
        sendConfirmation(payment);
        return Response.ok().build();
    }

    private Payment mapToInternalRepresentation(PaymentRequest request) {
        return new Payment(
             request.cardNumber(),
             request.cvv(),
-            request.amount(),
+            request.amountInCents() / 100.0,
             request.currency()
        );
    }
    
    void validatePayment(Payment payment) {
        if (payment.amount() < 0) {
            throw new IllegalArgumentException();
        }
        if (payment.currency() == null) {
            throw new IllegalArgumentException();
        }
    }
    
    void processOrder(Payment payment) {
        Order order = new Order();
        order.total = payment.amount();
        orderRepository.save(order);
    }
    
    void sendConfirmation(Payment payment) {
        email.send("Bezahlt: " + payment.amount() + " " + payment.currency());
    }
}
```