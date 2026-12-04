package com.ticketing.service;

import com.ticketing.dto.SummaryResponse;
import com.ticketing.exception.PayoutNotAllowedException;
import com.ticketing.exception.UnauthorizedActionException;
import com.ticketing.model.Admin;
import com.ticketing.model.Event;
import com.ticketing.model.EventStatus;
import com.ticketing.model.MoneyTransaction;
import com.ticketing.model.Organizer;
import com.ticketing.model.Payment;
import com.ticketing.model.Payout;
import com.ticketing.model.Refund;
import com.ticketing.model.User;
import com.ticketing.repository.MoneyTransactionRepository;
import com.ticketing.rule.CommissionPayoutRule;
import com.ticketing.rule.FixedFeePayoutRule;
import com.ticketing.rule.PayoutRule;
import com.ticketing.rule.PayoutRuleType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@Transactional
public class PayoutService {

    private final MoneyTransactionRepository transactionRepository;
    private final EventService eventService;
    private final AuditService auditService;
    private final NotificationSender notificationSender;

    public PayoutService(MoneyTransactionRepository transactionRepository, EventService eventService,
                         AuditService auditService, NotificationSender notificationSender) {
        this.transactionRepository = transactionRepository;
        this.eventService = eventService;
        this.auditService = auditService;
        this.notificationSender = notificationSender;
    }

    public Payout payOrganizer(User user, Long eventId, PayoutRuleType type, BigDecimal value) {
        checkAdmin(user);
        Event event = eventService.getEvent(eventId);
        if (event.getStatus() != EventStatus.COMPLETED) {
            throw new PayoutNotAllowedException("Event " + event.getCode() + " is not completed yet");
        }
        if (event.isPaidOut()) {
            throw new PayoutNotAllowedException("Event " + event.getCode() + " was already paid out");
        }

        // net sales are the payments minus the refunds
        BigDecimal net = BigDecimal.ZERO;
        for (MoneyTransaction transaction : transactionRepository.findByEvent(event)) {
            net = net.add(transaction.signedAmount());
        }

        PayoutRule rule;
        if (type == PayoutRuleType.COMMISSION) {
            rule = new CommissionPayoutRule(value);
        } else {
            rule = new FixedFeePayoutRule(value);
        }
        // if the admin clicks twice, the event's @Version makes the second payout fail
        event.markPaidOut();
        Organizer organizer = event.getOrganizer();
        Payout payout = new Payout(event, rule.payout(net), rule.describe(), organizer.getIban());
        transactionRepository.save(payout);
        auditService.record(user.getEmail(), "PAYOUT",
                event.getCode() + ", " + payout.getAmount() + " to " + organizer.getName() + " (" + rule.describe() + ")");
        notificationSender.send(organizer.getEmail(), "Payout for " + event.getTitle(),
                payout.getAmount() + " EUR was sent to " + organizer.getIban() + " (" + rule.describe() + ")");
        return payout;
    }

    @Transactional(readOnly = true)
    public SummaryResponse summary(User user, Long eventId) {
        checkAdmin(user);
        Event event = eventService.getEvent(eventId);
        BigDecimal sales = BigDecimal.ZERO;
        BigDecimal refunds = BigDecimal.ZERO;
        BigDecimal paidOut = BigDecimal.ZERO;
        BigDecimal balance = BigDecimal.ZERO;

        for (MoneyTransaction transaction : transactionRepository.findByEvent(event)) {
            if (transaction instanceof Payment) {
                sales = sales.add(transaction.getAmount());
            } else if (transaction instanceof Refund) {
                refunds = refunds.add(transaction.getAmount());
            } else if (transaction instanceof Payout) {
                paidOut = paidOut.add(transaction.getAmount());
            }
            balance = balance.add(transaction.signedAmount());
        }
        return new SummaryResponse(event.getCode(), event.getTitle(), event.getStatus(), sales, refunds, paidOut, balance,
                event.isPaidOut());
    }

    private void checkAdmin(User user) {
        if (!(user instanceof Admin)) {
            throw new UnauthorizedActionException("Only the admin can see and pay out money");
        }
    }
}
