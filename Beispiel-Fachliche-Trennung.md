## Entkopplung: Trennung und Nutzung nach echter Fachlichkeit

Negativbeispiel: Eine Util-Klasse für zwei Fachbereiche.

```java
package our.utils;

public class Users {

    /** Returns a sorted list. */
    public static List<User> sortByName(List<User> users) {
        return users.stream()
            .sorted(Comparator.comparing(User::getLastName)
                .thenComparing(User::getFirstName))
            .toList();
    }
}

package our.customerservice;
import our.utils.Users;

public class CustomerService {
    List<User> getCustomers() {
        return Users.sortByName(customerRepo.findAll());  // ✅ Nachname, Vorname
    }
}

package our.accounting;
import our.utils.Users;

public class InvoiceGenerator {
    void generateMonthlyInvoices() {
        List<User> sorted = Users.sortByName(userRepo.findAll());  // ✅ Nachname, Vorname
        for (User u : sorted) {
            createInvoice(u);  // Rechnungsnummer basiert auf Sortierung
        }
    }
}
```

- Implementierung ändert sich → Andere Domäne betroffen

**Kundenservice:** "Wir brauchen Sortierung nach Vorname – so kennen wir unsere Kunden!"
Spezifikation erlaubt diese Änderung.

```diff
public class UserSorter {

-    /** Returns a sorted list. */
+    /** Returns a list that is sorted by first names of users (and then last names), in ascending order (A-Z). */
    public static List<User> sortByName(List<User> users) {
        return users.stream()
-            .sorted(Comparator.comparing(User::getLastName)
-                .thenComparing(User::getFirstName))
+            .sorted(Comparator.comparing(User::getFirstName)
+                .thenComparing(User::getLastName))
            .toList();
    }
}
```

```java
class InvoiceGenerator {
    void generateMonthlyInvoices() {
        List<User> sorted = UserSorter.sortByName(userRepo.findAll());
        // ❌ Rechnungen plötzlich in falscher Reihenfolge!
        // ❌ Rechnungsnummern falsch vergeben!
        // ❌ Steuerprüfung erwartet Nachname-Sortierung!
    }
}
```

Lösung 1: Logik nach Fachlichkeit trennen.
Lösung 2: Verhalten genau spezifizieren.
Lösung 3: Vorsicht vor impliziten Annahmen!

```java
package our.customerservice.utils;

public class Customers {

    /** Returns a list that is sorted by some order that makes sense for display. */
    public static List<Customer> sortForDisplay(List<Customer> customers) {
        return customers.stream()
            .sorted(Comparator.comparing(Customer::getFirstName)
                .thenComparing(Customer::getLastName))
            .collect(Collectors.toList());
    }
}

package our.customerservice;
import our.customerservice.utils.Customers;

class CustomerServiceController {
    List<Customer> getCustomers() {
        return CustomerListSorter.sortForDisplay(customers);
    }
}


package our.accounting.utils;

public class InvoiceRecipients {

    /** Returns a list that is sorted by last names of users (and then first names), in ascending order (A-Z). */
    public static List<InvoiceRecipient> sortForAccounting(List<InvoiceRecipient> recipients) {
        return recipients.stream()
            .sorted(Comparator.comparing(InvoiceRecipient::getLastName)
                .thenComparing(InvoiceRecipient::getFirstName))
            .collect(Collectors.toList());
    }
}

package our.accounting;
import our.accounting.utils.InvoiceRecipients;

class InvoiceGenerator {
    void generateMonthlyInvoices() {
        List<InvoiceRecipient> sorted = InvoiceRecipientSorter.sortForAccounting(recipients);
    }
}
```