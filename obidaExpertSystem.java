import java.util.*;

public class obidaExpertSystem {

    static class Rule {
        String id;
        List<String> conditions;
        String conclusion;
        String solution;

        Rule(String id, List<String> conditions, String conclusion) {
            this(id, conditions, conclusion, null);
        }

        Rule(String id, List<String> conditions, String conclusion, String solution) {
            this.id = id;
            this.conditions = conditions;
            this.conclusion = conclusion;
            this.solution = solution;
        }
    }

    static final List<Rule> KNOWLEDGE_BASE = Arrays.asList(
        new Rule("R1",  Arrays.asList("no_internet", "router_off"), "power_issue"),
        new Rule("R2",  Arrays.asList("no_internet", "router_on", "wan_down"), "isp_outage"),
        new Rule("R3",  Arrays.asList("no_internet", "router_on", "wan_ok"), "router_freeze"),
        new Rule("R4",  Arrays.asList("slow_internet", "heavy_load"), "bandwidth_congestion"),
        new Rule("R5",  Arrays.asList("slow_internet", "normal_load", "weak_signal"), "weak_wifi_signal"),
        new Rule("R6",  Arrays.asList("slow_internet", "normal_load", "good_signal"), "router_bufferbloat"),
        new Rule("R7",  Arrays.asList("wifi_issue", "wrong_pass"), "auth_mismatch"),
        new Rule("R8",  Arrays.asList("wifi_issue", "no_pass_error", "no_wan_access"), "dns_failure"),
        new Rule("R9",  Arrays.asList("wifi_issue", "no_pass_error", "cant_join"), "radio_hang"),

        new Rule("R10", Arrays.asList("power_issue"), "DIAG_POWER",
            "Check that the router power adapter is plugged into a working outlet and press the Power button."),
        new Rule("R11", Arrays.asList("isp_outage"), "DIAG_ISP",
            "Check the fiber/WAN cable for loose plugs. A blinking red LOS light means an ISP outage—contact your provider."),
        new Rule("R12", Arrays.asList("router_freeze"), "DIAG_FREEZE",
            "Unplug the router for 30 seconds and plug it back in to refresh its gateway and IP lease."),
        new Rule("R13", Arrays.asList("bandwidth_congestion"), "DIAG_CONGESTION",
            "Disconnect unused devices or pause large downloads and 4K streams."),
        new Rule("R14", Arrays.asList("weak_wifi_signal"), "DIAG_SIGNAL",
            "Move closer to the router or switch from 5GHz to 2.4GHz Wi-Fi for better wall range."),
        new Rule("R15", Arrays.asList("router_bufferbloat"), "DIAG_CACHE",
            "Restart the router to clear its memory cache, or test with a wired Ethernet cable."),
        new Rule("R16", Arrays.asList("auth_mismatch"), "DIAG_PASSWORD",
            "Click 'Forget Network' on your device, check Caps Lock, and re-enter the exact Wi-Fi password."),
        new Rule("R17", Arrays.asList("dns_failure"), "DIAG_DNS",
            "Restart your router or set your device DNS to 8.8.8.8 (Google) or 1.1.1.1 (Cloudflare)."),
        new Rule("R18", Arrays.asList("radio_hang"), "DIAG_RADIO",
            "Toggle Airplane Mode ON for 10 seconds on your device and reboot your router.")
    );

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int choice;

        do {
            System.out.println("\n=== INTERNET TROUBLESHOOTING EXPERT SYSTEM ===");
            System.out.println("1. Start Troubleshooting Diagnosis");
            System.out.println("2. View Knowledge Base (IF-THEN Rules)");
            System.out.println("3. Exit");
            choice = askChoice(sc, "Enter choice (1-3): ", 1, 3);

            if (choice == 1) {
                startDiagnosis(sc);
            } else if (choice == 2) {
                showKnowledgeBase();
            } else {
                System.out.println("Thank you for using the system!");
            }
        } while (choice != 3);

        sc.close();
    }

    static void startDiagnosis(Scanner sc) {
        Set<String> workingMemory = new LinkedHashSet<>();

        System.out.println("\nSelect Primary Issue:");
        System.out.println("1. No Internet");
        System.out.println("2. Slow Internet");
        System.out.println("3. Wi-Fi Not Connecting");
        int issue = askChoice(sc, "Enter issue (1-3): ", 1, 3);

        if (issue == 1) {
            workingMemory.add("no_internet");
            if (askYesNo(sc, "Are the router power lights turned ON? (y/n): ")) {
                workingMemory.add("router_on");
                boolean wanDown = askYesNo(sc, "Is the Internet/WAN/LOS light blinking RED or OFF? (y/n): ");
                workingMemory.add(wanDown ? "wan_down" : "wan_ok");
            } else {
                workingMemory.add("router_off");
            }
        } else if (issue == 2) {
            workingMemory.add("slow_internet");
            boolean heavy = askYesNo(sc, "Are multiple devices streaming or downloading right now? (y/n): ");
            workingMemory.add(heavy ? "heavy_load" : "normal_load");
            boolean far = askYesNo(sc, "Are you far from the router or behind thick walls? (y/n): ");
            workingMemory.add(far ? "weak_signal" : "good_signal");
        } else {
            workingMemory.add("wifi_issue");
            if (askYesNo(sc, "Does it say 'Incorrect Password' or 'Authentication Error'? (y/n): ")) {
                workingMemory.add("wrong_pass");
            } else {
                workingMemory.add("no_pass_error");
                boolean noWan = askYesNo(sc, "Does it say 'Connected, No Internet'? (y/n): ");
                workingMemory.add(noWan ? "no_wan_access" : "cant_join");
            }
        }

        runForwardChaining(workingMemory);
    }

    static void runForwardChaining(Set<String> facts) {
        System.out.println("\n--- AI INFERENCE TRACE ---");
        System.out.println("Initial Facts: " + facts);

        Set<String> fired = new HashSet<>();
        Rule finalDiagnosis = null;
        int pass = 1;
        boolean newFactAdded = true;

        while (newFactAdded) {
            newFactAdded = false;
            for (Rule r : KNOWLEDGE_BASE) {
                if (!fired.contains(r.id) && facts.containsAll(r.conditions)) {
                    fired.add(r.id);
                    facts.add(r.conclusion);
                    newFactAdded = true;
                    System.out.println("Pass " + pass + " | Fired " + r.id + ": IF "
                            + String.join(" AND ", r.conditions) + " THEN " + r.conclusion);
                    if (r.solution != null) {
                        finalDiagnosis = r;
                    }
                }
            }
            pass++;
        }

        System.out.println("\n--- FINAL DIAGNOSIS ---");
        if (finalDiagnosis != null) {
            System.out.println("Root Cause : " + finalDiagnosis.conditions.get(0));
            System.out.println("Solution   : " + finalDiagnosis.solution);
        } else {
            System.out.println("Solution   : Restart your router and check all cables.");
        }
    }

    static void showKnowledgeBase() {
        System.out.println("\n--- KNOWLEDGE BASE (18 IF-THEN RULES) ---");
        for (Rule r : KNOWLEDGE_BASE) {
            System.out.printf("%-4s: IF %-42s THEN %s%n",
                    r.id, String.join(" AND ", r.conditions), r.conclusion);
        }
    }

    static int askChoice(Scanner sc, String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            try {
                int val = Integer.parseInt(sc.nextLine().trim());
                if (val >= min && val <= max) return val;
            } catch (NumberFormatException ignored) {}
            System.out.println("Invalid input. Enter a number from " + min + " to " + max + ".");
        }
    }

    static boolean askYesNo(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            String ans = sc.nextLine().trim().toLowerCase();
            if (ans.equals("y") || ans.equals("yes")) return true;
            if (ans.equals("n") || ans.equals("no")) return false;
            System.out.println("Please enter y or n.");
        }
    }
}