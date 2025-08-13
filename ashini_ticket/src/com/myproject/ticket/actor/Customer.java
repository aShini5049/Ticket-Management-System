package com.myproject.ticket.actor;

import com.myproject.ticket.model.TicketPool;
import java.util.logging.Logger;

public class Customer implements Runnable {
    private static final Logger LOGGER = Logger.getLogger(Customer.class.getName());
    protected final String customerId;
    protected final TicketPool ticketPool;
    protected final int retrievalRate;
    protected volatile boolean isRunning = true;
    protected int ticketsPurchased = 0;

    public Customer(String customerId, TicketPool ticketPool, int retrievalRate) {
        this.customerId = customerId;
        this.ticketPool = ticketPool;
        this.retrievalRate = retrievalRate;
    }

    public String getCustomerId() {
        return customerId;
    }

    public int getTicketsPurchased() {
        return ticketsPurchased;
    }

    public void stop() {
        isRunning = false;
    }

    @Override
    public void run() {
        while (isRunning && !ticketPool.isAllTicketsSold()) {
            if (ticketPool.purchaseTicket(this)) {
                ticketsPurchased++;
                LOGGER.info(customerId + " successfully purchased a ticket. Total tickets: " + ticketsPurchased);
            }

            try {
                Thread.sleep(retrievalRate);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }
}