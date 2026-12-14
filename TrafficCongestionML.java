import java.util.*;

public class TrafficCongestionML {

    private static final String[] DAYS = {
        "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"
    };
    private static final String[] WEATHERS = {"Sunny", "Cloudy", "Rainy"};
    private static final String[] ROADS = {"Main Road", "Residential Road", "Highway"};
    private static final String[] LABELS = {"Low", "Moderate", "High"};

    static class TrafficRecord {
        final int hour;
        final String day;
        final String weather;
        final String road;
        final int label;
        final double[] features;

        TrafficRecord(int hour, String day, String weather, String road, int label) {
            this.hour = hour;
            this.day = day;
            this.weather = weather;
            this.road = road;
            this.label = label;
            this.features = encode(hour, day, weather, road);
        }
    }

    static class Node {
        boolean isLeaf;
        int predictedClass;
        int featureIndex;
        double threshold;
        Node left;
        Node right;

        Node(int predictedClass) {
            this.isLeaf = true;
            this.predictedClass = predictedClass;
        }

        Node(int featureIndex, double threshold, Node left, Node right) {
            this.isLeaf = false;
            this.featureIndex = featureIndex;
            this.threshold = threshold;
            this.left = left;
            this.right = right;
        }
    }

    private static double[] encode(int hour, String day, String weather, String road) {
        double[] x = new double[14];
        x[0] = hour;
        for (int i = 0; i < DAYS.length; i++) {
            if (DAYS[i].equalsIgnoreCase(day)) x[1 + i] = 1.0;
        }
        for (int i = 0; i < WEATHERS.length; i++) {
            if (WEATHERS[i].equalsIgnoreCase(weather)) x[8 + i] = 1.0;
        }
        for (int i = 0; i < ROADS.length; i++) {
            if (ROADS[i].equalsIgnoreCase(road)) x[11 + i] = 1.0;
        }
        return x;
    }

    private static List<TrafficRecord> generateDataset(int count, long seed) {
        Random rng = new Random(seed);
        List<TrafficRecord> data = new ArrayList<>();

        for (int i = 0; i < count; i++) {
            int hour = rng.nextInt(24);
            String day = DAYS[rng.nextInt(DAYS.length)];
            String weather = WEATHERS[rng.nextInt(WEATHERS.length)];
            String road = ROADS[rng.nextInt(ROADS.length)];

            int score = 0;
            if ((hour >= 7 && hour <= 9) || (hour >= 16 && hour <= 18)) score += 2;
            if (day.equals("Saturday") || day.equals("Sunday")) score -= 1;
            if (weather.equals("Rainy")) score += 1;
            if (road.equals("Main Road")) score += 2;
            else if (road.equals("Highway")) score += 1;

            int label = (score >= 3) ? 2 : (score >= 1 ? 1 : 0);
            data.add(new TrafficRecord(hour, day, weather, road, label));
        }
        return data;
    }

    private static void stratifiedSplit(List<TrafficRecord> data, double testRatio, long seed,
                                        List<TrafficRecord> trainOut, List<TrafficRecord> testOut) {
        Random rng = new Random(seed);
        for (int c = 0; c < LABELS.length; c++) {
            List<TrafficRecord> bucket = new ArrayList<>();
            for (TrafficRecord r : data) {
                if (r.label == c) bucket.add(r);
            }
            Collections.shuffle(bucket, rng);
            int testCount = (int) Math.round(bucket.size() * testRatio);
            for (int i = 0; i < bucket.size(); i++) {
                if (i < testCount) testOut.add(bucket.get(i));
                else trainOut.add(bucket.get(i));
            }
        }
    }

    private static double gini(List<TrafficRecord> subset) {
        if (subset.isEmpty()) return 0.0;
        int[] counts = new int[LABELS.length];
        for (TrafficRecord r : subset) counts[r.label]++;
        double sumSq = 0.0;
        for (int count : counts) {
            double p = (double) count / subset.size();
            sumSq += p * p;
        }
        return 1.0 - sumSq;
    }

    private static int majorityClass(List<TrafficRecord> subset) {
        int[] counts = new int[LABELS.length];
        for (TrafficRecord r : subset) counts[r.label]++;
        int best = 0;
        for (int i = 1; i < counts.length; i++) {
            if (counts[i] > counts[best]) best = i;
        }
        return best;
    }

    private static Node buildTree(List<TrafficRecord> subset) {
        int majority = majorityClass(subset);
        double parentGini = gini(subset);
        if (subset.size() <= 1 || parentGini == 0.0) {
            return new Node(majority);
        }

        int bestFeature = -1;
        double bestThreshold = 0.0;
        double bestGini = parentGini;
        List<TrafficRecord> bestLeft = null;
        List<TrafficRecord> bestRight = null;

        for (int f = 0; f < 14; f++) {
            TreeSet<Double> unique = new TreeSet<>();
            for (TrafficRecord r : subset) unique.add(r.features[f]);
            List<Double> vals = new ArrayList<>(unique);

            for (int i = 0; i < vals.size() - 1; i++) {
                double threshold = (vals.get(i) + vals.get(i + 1)) / 2.0;
                List<TrafficRecord> left = new ArrayList<>();
                List<TrafficRecord> right = new ArrayList<>();

                for (TrafficRecord r : subset) {
                    if (r.features[f] <= threshold) left.add(r);
                    else right.add(r);
                }
                if (left.isEmpty() || right.isEmpty()) continue;

                double weightedGini = ((double) left.size() / subset.size()) * gini(left)
                                    + ((double) right.size() / subset.size()) * gini(right);

                if (weightedGini < bestGini) {
                    bestGini = weightedGini;
                    bestFeature = f;
                    bestThreshold = threshold;
                    bestLeft = left;
                    bestRight = right;
                }
            }
        }

        if (bestFeature == -1) {
            return new Node(majority);
        }
        return new Node(bestFeature, bestThreshold, buildTree(bestLeft), buildTree(bestRight));
    }

    private static int predict(Node node, double[] x) {
        while (!node.isLeaf) {
            node = (x[node.featureIndex] <= node.threshold) ? node.left : node.right;
        }
        return node.predictedClass;
    }

    private static String matchOption(String input, String[] options) {
        for (String opt : options) {
            if (opt.equalsIgnoreCase(input.trim())) return opt;
        }
        return null;
    }

    public static void main(String[] args) {
        List<TrafficRecord> dataset = generateDataset(300, 42);

        System.out.println("TRAFFIC CONGESTION DATASET (First 10 Rows)");
        System.out.printf("%-6s %-11s %-9s %-18s %-10s%n", "Hour", "Day", "Weather", "Road", "Congestion");
        System.out.println("----------------------------------------------------------");
        for (int i = 0; i < 10; i++) {
            TrafficRecord r = dataset.get(i);
            System.out.printf("%-6d %-11s %-9s %-18s %-10s%n",
                    r.hour, r.day, r.weather, r.road, LABELS[r.label]);
        }
        System.out.println("Dataset size: (" + dataset.size() + ", 5)");

        int[] categoryCounts = new int[LABELS.length];
        for (TrafficRecord r : dataset) categoryCounts[r.label]++;
        System.out.println("\nCONGESTION CATEGORY COUNTS");
        for (int i = 0; i < LABELS.length; i++) {
            System.out.printf("%-10s: %d%n", LABELS[i], categoryCounts[i]);
        }

        List<TrafficRecord> trainSet = new ArrayList<>();
        List<TrafficRecord> testSet = new ArrayList<>();
        stratifiedSplit(dataset, 0.25, 42, trainSet, testSet);

        System.out.println("\nTraining rows: " + trainSet.size());
        System.out.println("Testing rows: " + testSet.size());

        Node model = buildTree(trainSet);
        System.out.println("\nModel training completed!");

        int correct = 0;
        int[][] matrix = new int[LABELS.length][LABELS.length];
        for (TrafficRecord r : testSet) {
            int pred = predict(model, r.features);
            matrix[r.label][pred]++;
            if (pred == r.label) correct++;
        }

        double accuracy = ((double) correct / testSet.size()) * 100.0;
        System.out.println("\nMODEL EVALUATION");
        System.out.printf("Accuracy: %.2f%%%n", accuracy);

        System.out.println("\nClassification Report:");
        System.out.printf("%-12s %-11s %-10s %-10s %-8s%n", "Class", "Precision", "Recall", "F1-Score", "Support");
        System.out.println("-------------------------------------------------------");
        for (int c = 0; c < LABELS.length; c++) {
            int tp = matrix[c][c];
            int fp = 0, fn = 0;
            for (int i = 0; i < LABELS.length; i++) {
                if (i != c) {
                    fp += matrix[i][c];
                    fn += matrix[c][i];
                }
            }
            int support = tp + fn;
            double precision = (tp + fp == 0) ? 0.0 : (double) tp / (tp + fp);
            double recall = (tp + fn == 0) ? 0.0 : (double) tp / (tp + fn);
            double f1 = (precision + recall == 0) ? 0.0 : 2.0 * precision * recall / (precision + recall);
            System.out.printf("%-12s %-11.2f %-10.2f %-10.2f %-8d%n",
                    LABELS[c], precision, recall, f1, support);
        }

        int samplePred = predict(model, encode(8, "Monday", "Rainy", "Main Road"));
        System.out.println("\nNEW TRAFFIC PREDICTION");
        System.out.println("Hour: 8 AM");
        System.out.println("Day: Monday");
        System.out.println("Weather: Rainy");
        System.out.println("Road: Main Road");
        System.out.println("Predicted congestion: " + LABELS[samplePred]);

        Scanner sc = new Scanner(System.in);
        System.out.println("\nTRY YOUR OWN TRAFFIC CONDITIONS");
        while (true) {
            System.out.print("\nEnter hour (0-23) or 'exit' to quit: ");
            String hourIn = sc.nextLine().trim();
            if (hourIn.equalsIgnoreCase("exit")) break;

            int hour;
            try {
                hour = Integer.parseInt(hourIn);
            } catch (NumberFormatException e) {
                System.out.println("Invalid hour. Please enter a number from 0 to 23.");
                continue;
            }

            System.out.print("Enter day (e.g., Monday): ");
            String day = matchOption(sc.nextLine(), DAYS);

            System.out.print("Enter weather (Sunny, Cloudy, Rainy): ");
            String weather = matchOption(sc.nextLine(), WEATHERS);

            System.out.print("Enter road type (Main Road, Residential Road, Highway): ");
            String road = matchOption(sc.nextLine(), ROADS);

            if (hour >= 0 && hour <= 23 && day != null && weather != null && road != null) {
                int pred = predict(model, encode(hour, day, weather, road));
                System.out.println("Predicted traffic congestion: " + LABELS[pred]);
            } else {
                System.out.println("Invalid input. Please check your spelling and values.");
            }
        }
        sc.close();
    }
}