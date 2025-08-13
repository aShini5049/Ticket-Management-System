package com.myproject.ticket.actor;

import com.myproject.ticket.model.TicketPool;
import java.util.logging.Logger;

public class Vendor implements Runnable {
    private static final Logger LOGGER = Logger.getLogger(Vendor.class.getName());
    private final String vendorId;
    private final TicketPool ticketPool;
    private final int releaseRate;
    private volatile boolean isRunning = true;
    private int ticketsReleased = 0;

    public Vendor(String vendorId, TicketPool ticketPool, int releaseRate) {
        this.vendorId = vendorId;
        this.ticketPool = ticketPool;
        this.releaseRate = releaseRate;
    }

    public String getVendorId() {
        return vendorId;
    }

    public int getTicketsReleased() {
        return ticketsReleased;
    }

    public void stop() {
        isRunning = false;
    }

    @Override
    public void run() {
        while (isRunning && !ticketPool.isAllTicketsSold()) {
            if (ticketPool.releaseTicket(this)) {
                ticketsReleased++;
                LOGGER.info(vendorId + " released a ticket. Total released: " + ticketsReleased);
            }

            try {
                Thread.sleep(releaseRate);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }
}