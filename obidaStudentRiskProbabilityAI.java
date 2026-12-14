import java.util.*;

public class obidaStudentRiskProbabilityAI {

    static class StudentRecord {
        final int id;
        final double attendance;
        final double quizScore;
        final boolean passed;

        StudentRecord(int id, double attendance, double quizScore, boolean passed) {
            this.id = id;
            this.attendance = attendance;
            this.quizScore = quizScore;
            this.passed = passed;
        }
    }

    private static final List<StudentRecord> DATASET = Arrays.asList(
        new StudentRecord(1,  95, 90, true),
        new StudentRecord(2,  80, 75, true),
        new StudentRecord(3,  60, 55, false),
        new StudentRecord(4,  70, 65, false),
        new StudentRecord(5,  90, 85, true),
        new StudentRecord(6,  50, 40, false),
        new StudentRecord(7,  85, 80, true),
        new StudentRecord(8,  65, 60, false),
        new StudentRecord(9,  75, 70, true),
        new StudentRecord(10, 55, 45, false)
    );

    public static String classifyRisk(double attendance, double quizScore) {
        boolean lowAttendance = attendance < 75.0;
        boolean lowQuiz = quizScore < 70.0;

        if (lowAttendance && lowQuiz) {
            return "HIGH";
        } else if (lowAttendance ^ lowQuiz) {
            return "MODERATE";
        } else {
            return "LOW";
        }
    }

    public static String getRecommendation(String risk) {
        switch (risk) {
            case "HIGH":     return "Immediate academic intervention";
            case "MODERATE": return "Academic monitoring";
            default:         return "Continue regular learning";
        }
    }

    public static void displayProbabilitySummary() {
        int total = DATASET.size();
        int failCount = 0;
        int passCount = 0;
        int lowAttCount = 0;
        int failGivenLowAtt = 0;
        int highQuizCount = 0;
        int passGivenHighQuiz = 0;

        for (StudentRecord r : DATASET) {
            if (r.passed) passCount++;
            else failCount++;

            if (r.attendance < 75.0) {
                lowAttCount++;
                if (!r.passed) failGivenLowAtt++;
            }

            if (r.quizScore >= 70.0) {
                highQuizCount++;
                if (r.passed) passGivenHighQuiz++;
            }
        }

        System.out.println("\n================ HISTORICAL DATASET (10 RECORDS) ================");
        System.out.printf("%-8s | %-14s | %-12s | %-8s | %-10s%n",
                "Student", "Attendance(%)", "Quiz Score", "Result", "Risk Group");
        System.out.println("-----------------------------------------------------------------");
        for (StudentRecord r : DATASET) {
            System.out.printf("%-8d | %-14.0f | %-12.0f | %-8s | %-10s%n",
                    r.id, r.attendance, r.quizScore,
                    r.passed ? "Pass" : "Fail",
                    classifyRisk(r.attendance, r.quizScore));
        }

        System.out.println("\n============ EMPIRICAL & CONDITIONAL PROBABILITIES =============");
        printProbability("1. P(Fail)",                    failCount,         total);
        printProbability("2. P(Pass)",                    passCount,         total);
        printProbability("3. P(Fail | Attendance < 75%)", failGivenLowAtt,   lowAttCount);
        printProbability("4. P(Pass | Quiz Score >= 70)", passGivenHighQuiz, highQuizCount);
        System.out.println("=================================================================");
    }

    private static void printProbability(String label, int numerator, int denominator) {
        if (denominator == 0) {
            System.out.printf("%-32s = Undefined (denominator is 0)%n", label);
            return;
        }
        double decimal = (double) numerator / denominator;
        System.out.printf("%-32s = %d/%d = %.2f (%.1f%%)%n",
                label, numerator, denominator, decimal, decimal * 100.0);
    }

    public static void evaluateStudent(double attendance, double quizScore) {
        String risk = classifyRisk(attendance, quizScore);
        String recommendation = getRecommendation(risk);

        int matchingRecords = 0;
        int matchingFails = 0;

        for (StudentRecord r : DATASET) {
            if (classifyRisk(r.attendance, r.quizScore).equals(risk)) {
                matchingRecords++;
                if (!r.passed) {
                    matchingFails++;
                }
            }
        }

        System.out.println("\n------------------- AI RISK ASSESSMENT -------------------");
        System.out.printf("Input Attendance        : %.1f%%%n", attendance);
        System.out.printf("Input Quiz Score        : %.1f%n", quizScore);
        System.out.printf("Risk Classification     : %s%n", risk);
        System.out.printf("Matching Hist. Records  : %d%n", matchingRecords);

        if (matchingRecords == 0) {
            System.out.println("Historical Failure Rate : Insufficient historical data.");
        } else {
            double failRate = ((double) matchingFails / matchingRecords) * 100.0;
            System.out.printf("Historical Failure Rate : %d/%d (%.1f%%)%n",
                    matchingFails, matchingRecords, failRate);
        }

        System.out.printf("AI Recommendation       : %s%n", recommendation);
        System.out.println("----------------------------------------------------------");
    }

    private static double readScore(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = sc.nextLine().trim();
            try {
                double val = Double.parseDouble(input);
                if (val < 0.0 || val > 100.0) {
                    System.out.println("Error: Value must be between 0 and 100.");
                    continue;
                }
                return val;
            } catch (NumberFormatException e) {
                System.out.println("Error: Please enter a valid number.");
            }
        }
    }

    private static void runSampleTestCases() {
        System.out.println("\n================ BUILT-IN DEMO TEST CASES ================");
        System.out.println("[Case 1: High Risk]");
        evaluateStudent(65, 60);

        System.out.println("[Case 2: Moderate Risk]");
        evaluateStudent(85, 60);

        System.out.println("[Case 3: Low Risk]");
        evaluateStudent(85, 80);
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        boolean running = true;

        System.out.println("==========================================================");
        System.out.println("           PROBABILITY-BASED AI DECISION SYSTEM           ");
        System.out.println("            Student Academic Risk Prediction              ");
        System.out.println("==========================================================");

        while (running) {
            System.out.println("\nMAIN MENU:");
            System.out.println("1. View Dataset & Conditional Probabilities");
            System.out.println("2. Predict Student Risk (Interactive Input)");
            System.out.println("3. Run Built-in Test Cases (High / Moderate / Low)");
            System.out.println("4. Exit");
            System.out.print("Enter choice (1-4): ");

            String choice = sc.nextLine().trim();
            switch (choice) {
                case "1":
                    displayProbabilitySummary();
                    break;
                case "2":
                    double att = readScore(sc, "Enter Attendance % (0 - 100): ");
                    double quiz = readScore(sc, "Enter Quiz Score (0 - 100): ");
                    evaluateStudent(att, quiz);
                    break;
                case "3":
                    runSampleTestCases();
                    break;
                case "4":
                    System.out.println("Exiting Probability-Based AI Decision System. Goodbye!");
                    running = false;
                    break;
                default:
                    System.out.println("Invalid choice. Please enter 1 to 4.");
            }
        }
        sc.close();
    }
}