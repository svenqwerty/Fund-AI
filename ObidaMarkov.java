import java.util.*;

public class ObidaMarkov {

    // States
    static final int MAIN_GATE = 0;
    static final int LOBBY     = 1;
    static final int CANTEEN   = 2;
    static final int LIBRARY   = 3;
    static final int STAIRS    = 4;
    static final int CLASSROOM = 5; // Goal State

    static final String[] STATE_NAMES = {
        "S0: Main Gate", "S1: Lobby", "S2: Canteen",
        "S3: Library", "S4: Stairs", "S5: Classroom (GOAL)"
    };

    // Actions
    static final int WALK     = 0;
    static final int SHORTCUT = 1;
    static final int STAIRS_A = 2;

    static final String[] ACTION_NAMES = {"WALK", "SHORTCUT", "STAIRS"};

    // Scoring Rules
    static final double MOVE_COST       = -2.0;
    static final double INVALID_PENALTY = -5.0;
    static final double GOAL_REWARD     = +50.0;
    static final double GAMMA           = 0.9; // Discount factor for Value Iteration

    static class Outcome {
        int nextState;
        double prob;
        double reward;
        boolean invalid;
        String note;

        Outcome(int nextState, double prob, double reward, boolean invalid, String note) {
            this.nextState = nextState;
            this.prob = prob;
            this.reward = reward;
            this.invalid = invalid;
            this.note = note;
        }
    }

    // Transition Model: P(s' | s, a) and R(s, a, s')
    static List<Outcome> getOutcomes(int state, int action) {
        List<Outcome> list = new ArrayList<>();
        if (state == CLASSROOM) return list;

        switch (state) {
            case MAIN_GATE -> {
                if (action == WALK) {
                    list.add(new Outcome(LOBBY, 1.0, MOVE_COST, false, "Walked into the Lobby."));
                } else if (action == SHORTCUT) {
                    list.add(new Outcome(CANTEEN, 0.8, MOVE_COST, false, "Shortcut through Canteen worked!"));
                    list.add(new Outcome(LOBBY,   0.2, MOVE_COST, false, "Canteen path crowded; rerouted to Lobby."));
                } else {
                    list.add(new Outcome(MAIN_GATE, 1.0, INVALID_PENALTY, true, "Invalid: No stairs at the Main Gate!"));
                }
            }
            case LOBBY -> {
                if (action == WALK) {
                    list.add(new Outcome(LIBRARY, 1.0, MOVE_COST, false, "Walked past the Library."));
                } else if (action == SHORTCUT) {
                    list.add(new Outcome(CANTEEN, 1.0, MOVE_COST, false, "Cut across to the Canteen."));
                } else {
                    list.add(new Outcome(LOBBY, 1.0, INVALID_PENALTY, true, "Invalid: Reach the stairwell first!"));
                }
            }
            case CANTEEN -> {
                if (action == WALK) {
                    list.add(new Outcome(STAIRS, 1.0, MOVE_COST, false, "Walked from Canteen to the Stairs."));
                } else if (action == SHORTCUT) {
                    list.add(new Outcome(CANTEEN, 1.0, INVALID_PENALTY, true, "Invalid: Kitchen door is staff-only!"));
                } else {
                    list.add(new Outcome(CANTEEN, 1.0, INVALID_PENALTY, true, "Invalid: No stairs inside the Canteen!"));
                }
            }
            case LIBRARY -> {
                if (action == WALK) {
                    list.add(new Outcome(STAIRS, 1.0, MOVE_COST, false, "Walked from Library to the Stairs."));
                } else if (action == SHORTCUT) {
                    list.add(new Outcome(LIBRARY, 1.0, INVALID_PENALTY, true, "Invalid: Quiet zone, no shortcut!"));
                } else {
                    list.add(new Outcome(LIBRARY, 1.0, INVALID_PENALTY, true, "Invalid: No stairs inside the Library!"));
                }
            }
            case STAIRS -> {
                if (action == WALK) {
                    list.add(new Outcome(LOBBY, 1.0, MOVE_COST, false, "Walked back down to the Lobby."));
                } else if (action == SHORTCUT) {
                    list.add(new Outcome(STAIRS, 1.0, INVALID_PENALTY, true, "Invalid: No shortcut on the stairwell!"));
                } else {
                    list.add(new Outcome(CLASSROOM, 0.9, GOAL_REWARD, false, "Climbed stairs and reached Classroom!"));
                    list.add(new Outcome(STAIRS,    0.1, MOVE_COST,   false, "Stairwell crowded; delayed on the Stairs."));
                }
            }
        }
        return list;
    }

    // Stochastic transition roll
    static Outcome sampleOutcome(int state, int action, Random rng) {
        List<Outcome> outcomes = getOutcomes(state, action);
        double roll = rng.nextDouble();
        double cumulative = 0.0;
        for (Outcome o : outcomes) {
            cumulative += o.prob;
            if (roll <= cumulative) return o;
        }
        return outcomes.get(outcomes.size() - 1);
    }

    // ==================================================================
    // VALUE ITERATION (SOLVES OPTIMAL POLICY)
    // ==================================================================
    static double[] values = new double[STATE_NAMES.length];
    static int[] optimalPolicy = new int[STATE_NAMES.length];

    static void solveMDP() {
        Arrays.fill(values, 0.0);
        for (int iter = 0; iter < 100; iter++) {
            double[] nextV = new double[STATE_NAMES.length];
            for (int s = 0; s < CLASSROOM; s++) {
                double bestQ = Double.NEGATIVE_INFINITY;
                int bestA = 0;
                for (int a = 0; a < ACTION_NAMES.length; a++) {
                    double q = 0.0;
                    for (Outcome o : getOutcomes(s, a)) {
                        q += o.prob * (o.reward + GAMMA * values[o.nextState]);
                    }
                    if (q > bestQ) {
                        bestQ = q;
                        bestA = a;
                    }
                }
                nextV[s] = bestQ;
                optimalPolicy[s] = bestA;
            }
            values = nextV;
        }
    }

    // ==================================================================
    // MAIN MENU
    // ==================================================================
    public static void main(String[] args) {
        solveMDP();
        Scanner sc = new Scanner(System.in);
        Random rng = new Random();
        boolean running = true;

        System.out.println("======================================================");
        System.out.println("      CAMPUS COMMUTER - MARKOV DECISION PROCESS       ");
        System.out.println("======================================================");

        while (running) {
            System.out.println("\n1. Interactive Commute (Play & Test Invalid Moves)");
            System.out.println("2. Run AI Optimal Policy Simulation (with Trace)");
            System.out.println("3. View Learned State Values & Optimal Policy");
            System.out.println("4. View Scoring Rules & Transition Table");
            System.out.println("5. Exit");
            System.out.print("Enter choice (1-5): ");

            String choice = sc.nextLine().trim();
            switch (choice) {
                case "1" -> runInteractive(sc, rng);
                case "2" -> runAISimulation(rng);
                case "3" -> printPolicy();
                case "4" -> printRulesAndTable();
                case "5" -> {
                    System.out.println("Exiting Campus Commuter MDP. Good luck in class!");
                    running = false;
                }
                default -> System.out.println("Invalid choice. Please enter 1 to 5.");
            }
        }
        sc.close();
    }

    static void runInteractive(Scanner sc, Random rng) {
        int state = MAIN_GATE;
        double score = 0.0;
        int steps = 0;

        System.out.println("\n--- INTERACTIVE MODE (Reach S5: Classroom) ---");
        while (state != CLASSROOM) {
            System.out.printf("%nCurrent State: %s | Score: %.1f | Steps: %d%n",
                    STATE_NAMES[state], score, steps);
            System.out.print("Choose action -> [1] WALK  [2] SHORTCUT  [3] STAIRS  [0] Quit: ");
            String in = sc.nextLine().trim();
            if ("0".equals(in)) return;

            int action;
            try {
                action = Integer.parseInt(in) - 1;
                if (action < 0 || action >= ACTION_NAMES.length) throw new NumberFormatException();
            } catch (NumberFormatException e) {
                System.out.println("Please enter 1, 2, 3, or 0.");
                continue;
            }

            Outcome o = sampleOutcome(state, action, rng);
            score += o.reward;
            steps++;
            System.out.printf("  Action: %-8s -> %s (Reward: %+.1f)%n",
                    ACTION_NAMES[action], o.note, o.reward);
            state = o.nextState;
        }
        System.out.printf("%nGOAL REACHED: %s! Final Score: %+.1f in %d steps.%n",
                STATE_NAMES[CLASSROOM], score, steps);
    }

    static void runAISimulation(Random rng) {
        int state = MAIN_GATE;
        double score = 0.0;
        int step = 1;

        System.out.println("\n============== AI OPTIMAL POLICY TRACE ==============");
        while (state != CLASSROOM && step <= 20) {
            int action = optimalPolicy[state];
            Outcome o = sampleOutcome(state, action, rng);
            score += o.reward;
            System.out.printf("Step %d: %-14s --[%s]--> %-20s | Reward: %+5.1f | Total: %+6.1f%n",
                    step++, STATE_NAMES[state], ACTION_NAMES[action],
                    STATE_NAMES[o.nextState], o.reward, score);
            System.out.println("        Note: " + o.note);
            state = o.nextState;
        }
        System.out.printf("Episode Finished! Final Score: %+.1f%n", score);
        System.out.println("=====================================================");
    }

    static void printPolicy() {
        System.out.println("\n--------- VALUE ITERATION RESULTS (gamma=0.9) ---------");
        for (int s = 0; s < CLASSROOM; s++) {
            System.out.printf("%-16s | Value V(s): %6.2f | Best Action: %s%n",
                    STATE_NAMES[s], values[s], ACTION_NAMES[optimalPolicy[s]]);
        }
        System.out.printf("%-16s | Value V(s): %6.2f | Terminal Goal State%n",
                STATE_NAMES[CLASSROOM], 0.0);
        System.out.println("-------------------------------------------------------");
    }

    static void printRulesAndTable() {
        System.out.println("\n------------------- SCORING RULES ---------------------");
        System.out.printf("  Valid Movement   : %+.1f%n", MOVE_COST);
        System.out.printf("  Invalid Movement : %+.1f (stays in current state)%n", INVALID_PENALTY);
        System.out.printf("  Goal Reward      : %+.1f (reaching Classroom)%n", GOAL_REWARD);
        System.out.println("\n----------------- TRANSITION SUMMARY ------------------");
        System.out.println("  S0 Main Gate : WALK->Lobby | SHORTCUT->Canteen(0.8)/Lobby(0.2) | STAIRS->Invalid");
        System.out.println("  S1 Lobby     : WALK->Library | SHORTCUT->Canteen | STAIRS->Invalid");
        System.out.println("  S2 Canteen   : WALK->Stairs | SHORTCUT->Invalid | STAIRS->Invalid");
        System.out.println("  S3 Library   : WALK->Stairs | SHORTCUT->Invalid | STAIRS->Invalid");
        System.out.println("  S4 Stairs    : WALK->Lobby | SHORTCUT->Invalid | STAIRS->Classroom(0.9)/Stairs(0.1)");
        System.out.println("-------------------------------------------------------");
    }
}