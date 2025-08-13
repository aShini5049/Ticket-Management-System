package com.myproject.ticket.model;

import com.myproject.ticket.actor.Customer;
import com.myproject.ticket.actor.Vendor;
import java.util.concurrent.PriorityBlockingQueue;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;
import java.util.Comparator;

public class TicketPool {
    private static final Logger LOGGER = Logger.getLogger(TicketPool.class.getName());
    private final String eventName;
    private final int maxCapacity;
    private final int totalTickets;
    private final AtomicInteger availableTickets;
    private final AtomicInteger ticketsSoldByVendors = new AtomicInteger(0);
    private final AtomicInteger ticketsBoughtByCustomers = new AtomicInteger(0);
    private final PriorityBlockingQueue<Customer> customerQueue;

    public TicketPool(String eventName, int maxCapacity, int totalTickets) {
        if (maxCapacity > totalTickets) {
            throw new IllegalArgumentException("Maximum ticket capacity cannot exceed total tickets");
        }
        this.eventName = eventName;
        this.maxCapacity = maxCapacity;
        this.totalTickets = totalTickets;
        this.availableTickets = new AtomicInteger(0);
        this.customerQueue = new PriorityBlockingQueue<>(11,
                Comparator.comparing(Customer::getCustomerId));
    }

    public synchronized boolean releaseTicket(Vendor vendor) {
        if (ticketsSoldByVendors.get() < totalTickets && availableTickets.get() < maxCapacity) {
            availableTickets.incrementAndGet();
            ticketsSoldByVendors.incrementAndGet();
            LOGGER.info(vendor.getVendorId() + " released a ticket. Available: " + availableTickets.get());
            notifyAll();
            return true;
        }
        return false;
    }

    public synchronized boolean purchaseTicket(Customer customer) {
        if (!customerQueue.contains(customer)) {
            customerQueue.offer(customer);
        }

        while (availableTickets.get() == 0 || customerQueue.peek() != customer) {
            if (isAllTicketsSold()) {
                customerQueue.remove(customer);
                return false;
            }
            try {
                wait();
            } catch (InterruptedException e) {
                customerQueue.remove(customer);
                Thread.currentThread().interrupt();
                return false;
            }
        }

        if (availableTickets.get() > 0) {
            customerQueue.poll(); // Remove the current customer from queue
            availableTickets.decrementAndGet();
            ticketsBoughtByCustomers.incrementAndGet();
            LOGGER.info(customer.getCustomerId() + " bought a ticket. Remaining: " + availableTickets.get());
            notifyAll(); // Notify other waiting customers
            return true;
        }

        customerQueue.remove(customer);
        return false;
    }

    public boolean isAllTicketsSold() {
        return ticketsSoldByVendors.get() >= totalTickets;
    }

    public int getAvailableTickets() {
        return availableTickets.get();
    }

    public int getTotalTickets() {
        return totalTickets;
    }

    public int getTicketsSoldByVendors() {
        return ticketsSoldByVendors.get();
    }

    public int getTicketsBoughtByCustomers() {
        return ticketsBoughtByCustomers.get();
    }

    public String getEventName() {
        return eventName;
    }
}