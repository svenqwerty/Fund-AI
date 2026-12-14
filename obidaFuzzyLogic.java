import java.util.Scanner;

public class obidaFuzzyLogic {

    // Output singletons for Weighted Average Defuzzification
    private static final double URGENCY_WAIT   = 20.0;
    private static final double URGENCY_NUDGE  = 55.0;
    private static final double URGENCY_URGENT = 90.0;

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        boolean running = true;

        System.out.println("======================================================");
        System.out.println("    FUZZY LOGIC SMARTWATCH HYDRATION REMINDER         ");
        System.out.println("======================================================");

        while (running) {
            System.out.println("\n1. Check Hydration Alert (Custom Input + Math Trace)");
            System.out.println("2. Run Sample Scenarios (Idle, Walking, Workout)");
            System.out.println("3. View Fuzzy Rule Base");
            System.out.println("4. Exit");
            System.out.print("Enter choice (1-4): ");

            String choice = sc.nextLine().trim();
            switch (choice) {
                case "1" -> handleCustomInput(sc);
                case "2" -> runSampleScenarios();
                case "3" -> printRuleBase();
                case "4" -> {
                    System.out.println("Stay hydrated! Closing simulator.");
                    running = false;
                }
                default -> System.out.println("Invalid choice. Please enter 1 to 4.");
            }
        }
        sc.close();
    }

    // ==================================================================
    // MEMBERSHIP FUNCTIONS
    // ==================================================================
    private static double leftShoulder(double x, double a, double b) {
        if (x <= a) return 1.0;
        if (x >= b) return 0.0;
        return (b - x) / (b - a);
    }

    private static double triangle(double x, double a, double b, double c) {
        if (x <= a || x >= c) return 0.0;
        if (x == b) return 1.0;
        if (x < b) return (x - a) / (b - a);
        return (c - x) / (c - b);
    }

    private static double rightShoulder(double x, double a, double b) {
        if (x <= a) return 0.0;
        if (x >= b) return 1.0;
        return (x - a) / (b - a);
    }

    // ==================================================================
    // FUZZY INFERENCE ENGINE
    // ==================================================================
    private static double evaluate(double activity, double minsSinceDrink, boolean showTrace) {
        // 1. FUZZIFICATION
        double actIdle     = leftShoulder(activity, 20.0, 45.0);
        double actModerate = triangle(activity, 25.0, 55.0, 80.0);
        double actActive   = rightShoulder(activity, 65.0, 85.0);

        double timeRecent   = leftShoulder(minsSinceDrink, 30.0, 60.0);
        double timeModerate = triangle(minsSinceDrink, 30.0, 90.0, 150.0);
        double timeLong     = rightShoulder(minsSinceDrink, 110.0, 150.0);

        // 2. RULE EVALUATION (AND = Math.min)
        double r1 = Math.min(actIdle,     timeRecent);   // -> Wait
        double r2 = Math.min(actIdle,     timeModerate); // -> Wait
        double r3 = Math.min(actIdle,     timeLong);     // -> Nudge
        double r4 = Math.min(actModerate, timeRecent);   // -> Wait
        double r5 = Math.min(actModerate, timeModerate); // -> Nudge
        double r6 = Math.min(actModerate, timeLong);     // -> Urgent
        double r7 = Math.min(actActive,   timeRecent);   // -> Nudge
        double r8 = Math.min(actActive,   timeModerate); // -> Urgent
        double r9 = Math.min(actActive,   timeLong);     // -> Urgent

        // 3. AGGREGATION (OR = Math.max per output category)
        double outWait   = Math.max(r1, Math.max(r2, r4));
        double outNudge  = Math.max(r3, Math.max(r5, r7));
        double outUrgent = Math.max(r6, Math.max(r8, r9));

        // 4. DEFUZZIFICATION (Weighted Average)
        double numerator = (outWait * URGENCY_WAIT)
                         + (outNudge * URGENCY_NUDGE)
                         + (outUrgent * URGENCY_URGENT);
        double denominator = outWait + outNudge + outUrgent;
        double urgency = (denominator == 0.0) ? 0.0 : (numerator / denominator);

        if (showTrace) {
            System.out.println("\n================ FUZZY LOGIC TRACE ================");
            System.out.printf("Inputs -> Activity Level: %.1f/100 | Time Since Drink: %.1f mins%n",
                    activity, minsSinceDrink);

            System.out.println("\n[Step 1: Fuzzification]");
            System.out.printf("  Activity -> Idle: %.2f | Moderate: %.2f | Active: %.2f%n",
                    actIdle, actModerate, actActive);
            System.out.printf("  Time     -> Recent: %.2f | Moderate: %.2f | Long: %.2f%n",
                    timeRecent, timeModerate, timeLong);

            System.out.println("\n[Step 2: Active Rules (MIN for AND)]");
            printRule("R1: Idle     AND Recent   -> Wait",   r1);
            printRule("R2: Idle     AND Moderate -> Wait",   r2);
            printRule("R3: Idle     AND Long     -> Nudge",  r3);
            printRule("R4: Moderate AND Recent   -> Wait",   r4);
            printRule("R5: Moderate AND Moderate -> Nudge",  r5);
            printRule("R6: Moderate AND Long     -> Urgent", r6);
            printRule("R7: Active   AND Recent   -> Nudge",  r7);
            printRule("R8: Active   AND Moderate -> Urgent", r8);
            printRule("R9: Active   AND Long     -> Urgent", r9);

            System.out.println("\n[Step 3: Aggregation (MAX per Output)]");
            System.out.printf("  Wait (20%%): %.2f | Gentle Nudge (55%%): %.2f | Urgent (90%%): %.2f%n",
                    outWait, outNudge, outUrgent);

            System.out.println("\n[Step 4: Defuzzification (Weighted Average)]");
            System.out.printf("  (%.2f*20 + %.2f*55 + %.2f*90) / (%.2f + %.2f + %.2f)%n",
                    outWait, outNudge, outUrgent, outWait, outNudge, outUrgent);
            System.out.printf("  => Hydration Urgency: %.2f%% | Watch Action: %s%n",
                    urgency, watchAction(urgency));
            System.out.println("===================================================");
        }

        return urgency;
    }

    private static void printRule(String label, double strength) {
        if (strength > 0.0) {
            System.out.printf("  %-36s => %.2f%n", label, strength);
        }
    }

    private static String watchAction(double urgency) {
        if (urgency < 40.0) {
            return "SILENT (No alert needed yet)";
        } else if (urgency < 72.5) {
            return "GENTLE NUDGE (Soft chime: Take a sip of water)";
        } else {
            return "URGENT ALERT (Strong vibrate: Drink water now!)";
        }
    }

    // ==================================================================
    // MENU HANDLERS
    // ==================================================================
    private static void handleCustomInput(Scanner sc) {
        try {
            System.out.print("Enter Activity Level (0 = resting, 100 = intense workout): ");
            double activity = Double.parseDouble(sc.nextLine().trim());
            System.out.print("Enter Minutes Since Last Drink (0 - 180): ");
            double mins = Double.parseDouble(sc.nextLine().trim());

            if (activity < 0 || activity > 100 || mins < 0 || mins > 180) {
                System.out.println("Error: Enter Activity (0-100) and Minutes (0-180).");
                return;
            }
            evaluate(activity, mins, true);
        } catch (NumberFormatException e) {
            System.out.println("Error: Please enter valid numbers.");
        }
    }

    private static void runSampleScenarios() {
        Object[][] scenarios = {
            {"Sitting / Studying",   15.0,  40.0},
            {"Resting too long",     10.0, 140.0},
            {"Brisk Walking",        50.0,  75.0},
            {"Mid-Workout",          75.0,  50.0},
            {"Heavy Run (No Water)", 90.0, 120.0}
        };

        System.out.println("\n---------------------- SAMPLE SCENARIOS ----------------------");
        for (Object[] s : scenarios) {
            String name = (String) s[0];
            double act = (double) s[1];
            double mins = (double) s[2];
            double score = evaluate(act, mins, false);
            System.out.printf("%-22s | Act: %4.0f | Mins: %3.0f => %5.1f%% (%s)%n",
                    name, act, mins, score, watchAction(score));
        }
        System.out.println("--------------------------------------------------------------");
        System.out.println("Tip: Try Option 1 with Activity=75 and Mins=50 for a clean overlapping trace.");
    }

    private static void printRuleBase() {
        System.out.println("\n---------------- FUZZY RULE BASE ------------------");
        System.out.println("Activity \\ Time |   Recent    |   Moderate   |    Long");
        System.out.println("----------------+-------------+--------------+-----------");
        System.out.println("Idle / Resting  | Wait  (20%) | Wait   (20%) | Nudge (55%)");
        System.out.println("Moderate        | Wait  (20%) | Nudge  (55%) | Urgent(90%)");
        System.out.println("Active / Intense| Nudge (55%) | Urgent (90%) | Urgent(90%)");
        System.out.println("---------------------------------------------------");
    }
}