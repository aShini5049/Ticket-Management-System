package com.myproject.ticket.main;

import com.myproject.ticket.actor.Customer;
import com.myproject.ticket.actor.Vendor;
import com.myproject.ticket.model.TicketPool;
import com.myproject.ticket.config.Configuration;

import java.util.Scanner;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.*;
import java.io.*;
import java.util.Properties;
import java.util.ArrayList;
import java.util.List;

public class TicketingSystem {
    private static final Logger LOGGER = Logger.getLogger(TicketingSystem.class.getName());
    private static final String CONFIG_FILE = "last_config.properties";
    private static String eventName;
    private static volatile boolean isSystemRunning = true;
    private static List<Vendor> vendors = new ArrayList<>();
    private static List<Customer> customers = new ArrayList<>();

    private static final String[] EVENT_SPECTACLES = {
            "🎭 Esala Perahera: Cultural Pageant Spectacular",
            "🎵 Lanka Rhythms: Traditional Music Festival",
            "🏏 Cricket Carnival: Premier Sports Championship",
            "🍜 Taste of Ceylon: Culinary Experience Expo",
            "🎨 Artisan Lanka: Heritage Crafts Showcase"
    };

    private static final String[][] SPECTACLE_EVENTS = {
            {"Royal Kandyan Night: Dance & Drum Spectacular", "Temple of Sacred Tooth: Cultural Exhibition", "Parade of Tuskers: Ceremonial Procession"},
            {"Raban Ensemble: Drum Masters Concert", "Vannam Spectacular: Traditional Dance Show", "Folk Music Fusion: Modern Meets Traditional"},
            {"T20 Cricket Bash: Island Championship", "Beach Sports Festival: Coastal Games", "Traditional Sports Revival: Ancient Games Showcase"},
            {"Spice Trail Experience: Culinary Journey", "Tea Estates Heritage: Plantation Culture", "Street Food Carnival: Local Flavors Fest"},
            {"Masks of Lanka: Traditional Art Exhibition", "Batik Showcase: Textile Arts Festival", "Handicraft Village: Artisan Market"}
    };

    static {
        setupLogger();
    }

    private static void setupLogger() {
        try {
            SimpleFormatter formatter = new SimpleFormatter() {
                @Override
                public String format(LogRecord record) {
                    return String.format("%1$tb %1$td, %1$tY %1$tl:%1$tM:%1$tS %1$tp %2$s%n%nINFO: %5$s%n%n",
                            record.getMillis(),
                            record.getSourceClassName() + " " + record.getSourceMethodName(),
                            record.getLevel(),
                            record.getThreadID(),
                            record.getMessage());
                }
            };

            Logger rootLogger = Logger.getLogger("");
            for (Handler handler : rootLogger.getHandlers()) {
                rootLogger.removeHandler(handler);
            }

            FileHandler fileHandler = new FileHandler("ticketing_system.log", true);
            fileHandler.setFormatter(formatter);
            rootLogger.addHandler(fileHandler);

            ConsoleHandler consoleHandler = new ConsoleHandler();
            consoleHandler.setFormatter(formatter);
            rootLogger.addHandler(consoleHandler);
        } catch (Exception e) {
            LOGGER.warning("Logger setup failed: " + e.getMessage());
        }
    }

    private static Configuration loadLastConfiguration() {
        Properties props = new Properties();
        try (FileInputStream in = new FileInputStream(CONFIG_FILE)) {
            props.load(in);
            eventName = props.getProperty("eventName");
            return new Configuration(
                    Integer.parseInt(props.getProperty("totalTickets")),
                    Integer.parseInt(props.getProperty("ticketReleaseRate")),
                    Integer.parseInt(props.getProperty("customerRetrievalRate")),
                    Integer.parseInt(props.getProperty("maxTicketCapacity"))
            );
        } catch (Exception e) {
            LOGGER.warning("Failed to load last configuration: " + e.getMessage());
            return null;
        }
    }

    private static void saveConfiguration(String eventName, Configuration config) {
        Properties props = new Properties();
        props.setProperty("eventName", eventName);
        props.setProperty("totalTickets", String.valueOf(config.getTotalTickets()));
        props.setProperty("ticketReleaseRate", String.valueOf(config.getTicketReleaseRate()));
        props.setProperty("customerRetrievalRate", String.valueOf(config.getCustomerRetrievalRate()));
        props.setProperty("maxTicketCapacity", String.valueOf(config.getMaxTicketCapacity()));

        try (FileOutputStream out = new FileOutputStream(CONFIG_FILE)) {
            props.store(out, "Ticketing System Configuration");
        } catch (IOException e) {
            LOGGER.warning("Failed to save configuration: " + e.getMessage());
        }
    }

    private static void displayMainMenu() {
        System.out.println("\n--- Ticketing System Menu ---");
        System.out.println("\n----------------------------------");
        System.out.println("\n1. Start New Event");
        System.out.println("2. Load Previous Configuration");
        System.out.println("3. Exit System");
        System.out.println("\n----------------------------------");
        System.out.print("\nChoose an option: ");
    }

    private static void displayEventsFormat() {
        System.out.println("\n Epic Event Spectacles ");
        System.out.println("-----------------------------");

        for (int i = 0; i < EVENT_SPECTACLES.length; i++) {
            System.out.println((i + 1) + ". " + EVENT_SPECTACLES[i] + ":");
            for (int j = 0; j < SPECTACLE_EVENTS[i].length; j++) {
                System.out.printf("%d.%d.%s%n", (i + 1), (j + 1), SPECTACLE_EVENTS[i][j]);
            }
            System.out.println();
        }

        System.out.println("Enter your choice (1.1): ");
    }

    private static String selectEvent(Scanner scanner) {
        displayEventsFormat();

        while (true) {
            try {
                String input = scanner.nextLine().trim();
                String[] choices = input.split("\\.");

                if (choices.length != 2) {
                    System.out.println(" Please enter in format: main.sub (example: 1.1)");
                    continue;
                }

                int mainChoice = Integer.parseInt(choices[0]);
                int subChoice = Integer.parseInt(choices[1]);

                if (mainChoice < 1 || mainChoice > EVENT_SPECTACLES.length) {
                    System.out.println("Invalid main event choice. Please choose between 1-" + EVENT_SPECTACLES.length);
                    continue;
                }

                if (subChoice < 1 || subChoice > SPECTACLE_EVENTS[mainChoice - 1].length) {
                    System.out.println("Invalid sub-event choice. Please choose between 1-" + SPECTACLE_EVENTS[mainChoice - 1].length);
                    continue;
                }

                System.out.println("\nSelected Event:");
                System.out.println("\n----------------------------------");
                System.out.println("Main Event: " + EVENT_SPECTACLES[mainChoice - 1]);
                System.out.println("Sub Event: " + SPECTACLE_EVENTS[mainChoice - 1][subChoice - 1]);

                return SPECTACLE_EVENTS[mainChoice - 1][subChoice - 1];

            } catch (NumberFormatException e) {
                System.out.println("Please enter valid numbers in format: main.sub (example: 1.1)");
            }
        }
    }

    private static Configuration getUserConfiguration(Scanner scanner) {
        int totalTickets = getPositiveInteger(scanner, "\nEnter total number of tickets:");
        int ticketReleaseRate = getPositiveInteger(scanner, "Enter ticket release rate (ms):");
        int customerRetrievalRate = getPositiveInteger(scanner, "Enter customer retrieval rate (ms):");

        int maxTicketCapacity;
        while (true) {
            maxTicketCapacity = getPositiveInteger(scanner, "Enter maximum ticket capacity (cannot exceed total tickets):");
            if (maxTicketCapacity <= totalTickets) {
                break;
            }
            System.out.println("Error: Maximum capacity cannot be greater than total tickets (" + totalTickets + ")");
        }

        Configuration config = new Configuration(totalTickets, ticketReleaseRate, customerRetrievalRate, maxTicketCapacity);
        saveConfiguration(eventName, config);
        return config;
    }

    private static int getPositiveInteger(Scanner scanner, String prompt) {
        int value;
        while (true) {
            System.out.println(prompt);
            try {
                value = Integer.parseInt(scanner.nextLine());
                if (value < 0) {
                    System.out.println("Error: Value cannot be negative. Please re-enter.");
                } else {
                    return value;
                }
            } catch (NumberFormatException e) {
                System.out.println("Error: Invalid input. Please enter a valid integer.");
            }
        }
    }

    private static void startSystem(Configuration config) {
        TicketPool ticketPool = new TicketPool(eventName, config.getMaxTicketCapacity(), config.getTotalTickets());
        ExecutorService executorService = Executors.newCachedThreadPool();

        Thread monitorThread = new Thread(() -> {
            while (isSystemRunning) {
                if (ticketPool.isAllTicketsSold()) {
                    LOGGER.info("All tickets have been sold. Initiating system shutdown...");
                    isSystemRunning = false;
                    break;
                }
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        });
        monitorThread.start();

        startVendors(executorService, ticketPool, config);
        startCustomers(executorService, ticketPool, config);

        try {
            while (isSystemRunning && !ticketPool.isAllTicketsSold()) {
                Thread.sleep(1000);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        stopSystem(executorService, ticketPool);
        monitorThread.interrupt();
    }

    private static void startVendors(ExecutorService executorService, TicketPool ticketPool, Configuration config) {
        for (int i = 0; i < 3; i++) {
            Vendor vendor = new Vendor("Vendor " + (i + 1), ticketPool, config.getTicketReleaseRate());
            vendors.add(vendor);
            executorService.submit(vendor);
        }
    }

    private static void startCustomers(ExecutorService executorService, TicketPool ticketPool, Configuration config) {
        for (int i = 0; i < 5; i++) {
            Customer customer = new Customer("Customer " + (i + 1), ticketPool, config.getCustomerRetrievalRate());
            customers.add(customer);
            executorService.submit(customer);
        }
    }

    private static void stopSystem(ExecutorService executorService, TicketPool ticketPool) {
        vendors.forEach(Vendor::stop);
        customers.forEach(Customer::stop);

        executorService.shutdown();
        try {
            if (!executorService.awaitTermination(10, TimeUnit.SECONDS)) {
                executorService.shutdownNow();
            }
        } catch (InterruptedException e) {
            executorService.shutdownNow();
        }

        printFinalStatistics(ticketPool);
    }

    private static void printFinalStatistics(TicketPool ticketPool) {
        System.out.println("\nFinal Statistics:");
        System.out.println("\nEvent: " + eventName);
        System.out.println("\nTotal tickets initially available: " + ticketPool.getTotalTickets());
        System.out.println("Remaining tickets in pool: " + ticketPool.getAvailableTickets());
        System.out.println("Tickets sold by vendors: " + ticketPool.getTicketsSoldByVendors());
        System.out.println("Tickets bought by customers: " + ticketPool.getTicketsBoughtByCustomers());

        System.out.println("\nCustomer Statistics:");
        customers.forEach(customer ->
                System.out.println(customer.getCustomerId() +
                        " purchased: " + customer.getTicketsPurchased() + " tickets")
        );
    }

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        while (true) {
            displayMainMenu();
            String choice = scanner.nextLine();

            switch (choice) {
                case "1":
                    eventName = selectEvent(scanner);
                    Configuration config = getUserConfiguration(scanner);
                    startSystem(config);
                    break;
                case "2":
                    Configuration loadedConfig = loadLastConfiguration();
                    if (loadedConfig != null) {
                        System.out.println("\nLoaded previous configuration for: " + eventName);
                        startSystem(loadedConfig);
                    } else {
                        System.out.println("No previous configuration found.");
                    }
                    break;
                case "3":
                    System.out.println("Exiting Ticketing System. Goodbye!");
                    scanner.close();
                    return;
                default:
                    System.out.println("Invalid option. Please try again.");
            }
        }
    }
}
