package com.pms.service;

import com.pms.dao.ActivityDAO;
import com.pms.dao.PaymentDAO;
import com.pms.dao.RentalDAO;
import com.pms.database.DatabaseConnection;
import com.pms.model.Payment;
import com.pms.model.Rental;
import com.pms.util.NumberUtils;
import com.pms.util.ValidationUtils;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/** Payments: validation plus an activity entry for every received payment. */
public class PaymentService {

    private final PaymentDAO payments = new PaymentDAO();
    private final RentalDAO rents = new RentalDAO();
    private final ActivityDAO activities = new ActivityDAO();

    public Payment create(Payment payment, String actor) throws ServiceException {
        validate(payment);
        try {
            // Read-only lookup first, so the transaction stays free of checked
            // exceptions other than SQL errors.
            fillFromRent(payment);
            return DatabaseConnection.inTransaction(conn -> {
                payment.setCreatedDate(LocalDate.now());
                payments.create(conn, payment);
                if (Payment.STATUS_PAID.equalsIgnoreCase(payment.getStatus())) {
                    activities.insert(conn, entry(actor, "PAYMENT", "PAYMENT", payment.getId(),
                            paymentLabel(payment)));
                } else {
                    activities.insert(conn, entry(actor, "CREATE", "PAYMENT", payment.getId(),
                            "Payment recorded as " + payment.getStatus() + ": "
                                    + NumberUtils.formatRupees(payment.getAmount())));
                }
                return payment;
            });
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ServiceException("Unable to save this payment. Please check the entered information.", e);
        }
    }

    public void update(Payment payment, String actor) throws ServiceException {
        validate(payment);
        try {
            if (payments.findById(payment.getId()).isEmpty()) {
                throw new ServiceException("This payment no longer exists.");
            }
            payments.update(payment);
            if (Payment.STATUS_PAID.equalsIgnoreCase(payment.getStatus())) {
                activities.log(actor, "UPDATE", "PAYMENT", payment.getId(),
                        paymentLabel(payment));
            }
        } catch (SQLException e) {
            throw new ServiceException("Unable to update this payment. Please check the entered information.", e);
        }
    }

    public void delete(int paymentId, String actor) throws ServiceException {
        try {
            Payment payment = payments.findById(paymentId)
                    .orElseThrow(() -> new ServiceException("This payment no longer exists."));
            payments.delete(paymentId);
            activities.log(actor, "DELETE", "PAYMENT", paymentId,
                    "Payment deleted: " + NumberUtils.formatRupees(payment.getAmount()));
        } catch (SQLException e) {
            throw new ServiceException("Unable to delete this payment.", e);
        }
    }

    /**
     * When the payment is linked to a rent, the renter and property are copied
     * from the rent so the table can always show who paid.
     */
    private void fillFromRent(Payment payment) throws ServiceException, SQLException {
        if (payment.getRentId() == null) {
            return;
        }
        Rental rent = rents.findById(payment.getRentId())
                .orElseThrow(() -> new ServiceException("The selected rent record no longer exists."));
        if (payment.getTenantId() == null) {
            payment.setTenantId(rent.getTenantId());
        }
        if (payment.getPropertyId() == null) {
            payment.setPropertyId(rent.getPropertyId());
        }
    }

    private String paymentLabel(Payment p) {
        String who = p.getPropertyName() != null ? p.getPropertyName()
                : (p.getRenterName() != null ? p.getRenterName() : p.getPaymentType());
        return "Payment received: " + NumberUtils.formatRupees(p.getAmount()) + " for " + who;
    }

    public List<Payment> search(String keyword, String from, String to, Integer renterId,
                                Integer propertyId, String status) throws ServiceException {
        try {
            return payments.search(keyword, from, to, renterId, propertyId, status);
        } catch (SQLException e) {
            throw new ServiceException("Unable to load payments.", e);
        }
    }

    public List<Payment> findByRent(int rentId) throws ServiceException {
        try {
            return payments.findByRent(rentId);
        } catch (SQLException e) {
            throw new ServiceException("Unable to load payments.", e);
        }
    }

    public Payment findById(int id) throws ServiceException {
        try {
            return payments.findById(id)
                    .orElseThrow(() -> new ServiceException("This payment no longer exists."));
        } catch (SQLException e) {
            throw new ServiceException("Unable to load this payment.", e);
        }
    }

    static void validate(Payment p) throws ServiceException {
        if (p == null) {
            throw new ServiceException("No payment information was entered.");
        }
        if (Double.isNaN(p.getAmount()) || p.getAmount() <= 0) {
            throw new ServiceException("Amount must be greater than zero.");
        }
        if (p.getPaymentDate() == null) {
            throw new ServiceException("Payment date is required.");
        }
        if (!ValidationUtils.isRequired(p.getPaymentType())) {
            throw new ServiceException("Please choose a payment type.");
        }
        if (!ValidationUtils.isRequired(p.getPaymentMethod())) {
            throw new ServiceException("Please choose a payment method.");
        }
        if (!ValidationUtils.isRequired(p.getStatus())) {
            throw new ServiceException("Please choose a status.");
        }
    }

    private com.pms.model.Activity entry(String actor, String action, String type, Integer id, String message) {
        com.pms.model.Activity a = new com.pms.model.Activity();
        a.setActor(actor);
        a.setAction(action);
        a.setEntityType(type);
        a.setEntityId(id);
        a.setMessage(message);
        return a;
    }
}
