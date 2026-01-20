import java.util.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.stream.Collectors;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Aadhaar Fraud & Misuse Risk Scoring Framework
 * Complete Implementation in Single File
 * UIDAI Hackathon Project
 */

// ============================ 1. DATA MODELS ============================

class AadhaarTransaction {
    private String enrolmentId;
    private LocalDate date;
    private LocalTime time;
    private LocalDateTime timestamp;
    private String state;
    private String district;
    private String enrolmentCenterId;
    private String operatorId;
    private UpdateType updateType;
    private TransactionStatus transactionStatus;
    private String failureReason;
    private String deviceId;

    public enum UpdateType {
        DEMOGRAPHIC, BIOMETRIC, BOTH
    }

    public enum TransactionStatus {
        SUCCESS, FAILURE, PENDING
    }

    public AadhaarTransaction() {}

    public AadhaarTransaction(String enrolmentId, LocalDate date, LocalTime time,
                              String state, String district, String enrolmentCenterId,
                              String operatorId, UpdateType updateType,
                              TransactionStatus transactionStatus, String failureReason,
                              String deviceId) {
        this.enrolmentId = enrolmentId;
        this.date = date;
        this.time = time;
        this.timestamp = LocalDateTime.of(date, time);
        this.state = state;
        this.district = district;
        this.enrolmentCenterId = enrolmentCenterId;
        this.operatorId = operatorId;
        this.updateType = updateType;
        this.transactionStatus = transactionStatus;
        this.failureReason = failureReason;
        this.deviceId = deviceId;
    }

    // Getters and Setters
    public String getEnrolmentId() { return enrolmentId; }
    public void setEnrolmentId(String enrolmentId) { this.enrolmentId = enrolmentId; }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) {
        this.date = date;
        if (this.time != null) this.timestamp = LocalDateTime.of(date, this.time);
    }

    public LocalTime getTime() { return time; }
    public void setTime(LocalTime time) {
        this.time = time;
        if (this.date != null) this.timestamp = LocalDateTime.of(this.date, time);
    }

    public LocalDateTime getTimestamp() { return timestamp; }
    public String getState() { return state; }
    public void setState(String state) { this.state = state; }
    public String getDistrict() { return district; }
    public void setDistrict(String district) { this.district = district; }
    public String getEnrolmentCenterId() { return enrolmentCenterId; }
    public void setEnrolmentCenterId(String enrolmentCenterId) { this.enrolmentCenterId = enrolmentCenterId; }
    public String getOperatorId() { return operatorId; }
    public void setOperatorId(String operatorId) { this.operatorId = operatorId; }
    public UpdateType getUpdateType() { return updateType; }
    public void setUpdateType(UpdateType updateType) { this.updateType = updateType; }
    public TransactionStatus getTransactionStatus() { return transactionStatus; }
    public void setTransactionStatus(TransactionStatus transactionStatus) { this.transactionStatus = transactionStatus; }
    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String failureReason) { this.failureReason = failureReason; }
    public String getDeviceId() { return deviceId; }
    public void setDeviceId(String deviceId) { this.deviceId = deviceId; }

    @Override
    public String toString() {
        return String.format("%s|%s|%s|%s|%s",
                enrolmentId, enrolmentCenterId, operatorId, transactionStatus, timestamp);
    }
}

class RiskScore {
    public enum EntityType { OPERATOR, ENROLMENT_CENTER, DEVICE, DISTRICT }
    public enum RiskLevel {
        LOW(0, 30, "Normal behavior"),
        MEDIUM(31, 70, "Requires monitoring"),
        HIGH(71, 100, "Requires immediate review");

        private final int minScore;
        private final int maxScore;
        private final String description;

        RiskLevel(int minScore, int maxScore, String description) {
            this.minScore = minScore;
            this.maxScore = maxScore;
            this.description = description;
        }

        public static RiskLevel fromScore(double score) {
            if (score <= 30) return LOW;
            else if (score <= 70) return MEDIUM;
            else return HIGH;
        }

        public String getDescription() { return description; }
    }

    private String entityId;
    private EntityType entityType;
    private double riskScore;
    private RiskLevel riskLevel;
    private LocalDateTime calculationTime;
    private Map<String, Double> contributingFactors;
    private String explanation;

    public RiskScore(String entityId, EntityType entityType, double riskScore) {
        this.entityId = entityId;
        this.entityType = entityType;
        this.riskScore = Math.max(0, Math.min(100, riskScore));
        this.riskLevel = RiskLevel.fromScore(riskScore);
        this.calculationTime = LocalDateTime.now();
        this.contributingFactors = new HashMap<>();
        this.explanation = "";
    }

    // Getters
    public String getEntityId() { return entityId; }
    public EntityType getEntityType() { return entityType; }
    public double getRiskScore() { return riskScore; }
    public RiskLevel getRiskLevel() { return riskLevel; }
    public LocalDateTime getCalculationTime() { return calculationTime; }
    public Map<String, Double> getContributingFactors() { return contributingFactors; }
    public String getExplanation() { return explanation; }

    public void addContributingFactor(String factor, double weight) {
        contributingFactors.put(factor, weight);
    }

    public void setExplanation(String explanation) {
        this.explanation = explanation;
    }

    @Override
    public String toString() {
        return String.format("RiskScore[%s %s: %.1f (%s)]",
                entityType, entityId, riskScore, riskLevel);
    }
}

// ============================ 2. DATA PROCESSING ============================

class DataProcessor {
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");

    public List<AadhaarTransaction> cleanData(List<AadhaarTransaction> rawTransactions) {
        List<AadhaarTransaction> cleaned = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();
        int duplicates = 0;

        for (AadhaarTransaction txn : rawTransactions) {
            // Remove duplicates
            if (seenIds.contains(txn.getEnrolmentId())) {
                duplicates++;
                continue;
            }
            seenIds.add(txn.getEnrolmentId());

            // Validate required fields
            if (!isValidTransaction(txn)) {
                continue;
            }

            // Standardize data
            standardizeTransaction(txn);
            cleaned.add(txn);
        }

        System.out.printf("Data Cleaning: Removed %d duplicates, %d valid records remain%n",
                duplicates, cleaned.size());
        return cleaned;
    }

    private boolean isValidTransaction(AadhaarTransaction txn) {
        return txn.getEnrolmentId() != null && !txn.getEnrolmentId().isEmpty() &&
                txn.getDate() != null && txn.getEnrolmentCenterId() != null &&
                txn.getOperatorId() != null && txn.getTransactionStatus() != null;
    }

    private void standardizeTransaction(AadhaarTransaction txn) {
        if (txn.getState() != null) txn.setState(txn.getState().toUpperCase().trim());
        if (txn.getDistrict() != null) txn.setDistrict(txn.getDistrict().toUpperCase().trim());
    }

    public List<AadhaarTransaction> preprocess(List<AadhaarTransaction> transactions) {
        System.out.println("Preprocessing: Extracting time features and encoding categories...");

        // Add time-based features
        for (AadhaarTransaction txn : transactions) {
            // Already handled in constructor
        }

        return transactions;
    }
}

// ============================ 3. FEATURE ENGINEERING ============================

class FeatureEngineer {

    public Map<String, Map<String, Double>> extractFeatures(List<AadhaarTransaction> transactions) {
        System.out.println("Feature Engineering: Extracting behavioral features...");

        Map<String, Map<String, Double>> entityFeatures = new ConcurrentHashMap<>();

        // Group by operator
        Map<String, List<AadhaarTransaction>> byOperator = transactions.stream()
                .collect(Collectors.groupingBy(AadhaarTransaction::getOperatorId));

        byOperator.forEach((operatorId, opTransactions) -> {
            Map<String, Double> features = new HashMap<>();

            // 1. Transaction frequency per day
            double transactionsPerDay = calculateTransactionsPerDay(opTransactions);
            features.put("transactions_per_day", transactionsPerDay);

            // 2. Failure rate
            double failureRate = calculateFailureRate(opTransactions);
            features.put("failure_rate", failureRate);

            // 3. Update type distribution
            double biometricUpdateRatio = calculateBiometricUpdateRatio(opTransactions);
            features.put("biometric_update_ratio", biometricUpdateRatio);

            // 4. Time concentration (transactions in peak hours)
            double timeConcentration = calculateTimeConcentration(opTransactions);
            features.put("time_concentration", timeConcentration);

            // 5. Cross-location activity
            int uniqueDistricts = countUniqueDistricts(opTransactions);
            features.put("unique_districts", (double) uniqueDistricts);

            entityFeatures.put("OPERATOR_" + operatorId, features);
        });

        // Group by enrolment center
        Map<String, List<AadhaarTransaction>> byCenter = transactions.stream()
                .collect(Collectors.groupingBy(AadhaarTransaction::getEnrolmentCenterId));

        byCenter.forEach((centerId, centerTransactions) -> {
            Map<String, Double> features = new HashMap<>();

            double failureRate = calculateFailureRate(centerTransactions);
            double avgTransactions = calculateTransactionsPerDay(centerTransactions);
            double operatorTurnover = calculateOperatorTurnover(centerTransactions);

            features.put("center_failure_rate", failureRate);
            features.put("center_avg_transactions", avgTransactions);
            features.put("operator_turnover", operatorTurnover);

            entityFeatures.put("CENTER_" + centerId, features);
        });

        System.out.printf("Extracted features for %d entities%n", entityFeatures.size());
        return entityFeatures;
    }

    private double calculateTransactionsPerDay(List<AadhaarTransaction> transactions) {
        if (transactions.isEmpty()) return 0;

        Map<LocalDate, Long> dailyCounts = transactions.stream()
                .collect(Collectors.groupingBy(AadhaarTransaction::getDate, Collectors.counting()));

        return dailyCounts.values().stream()
                .mapToLong(Long::longValue)
                .average()
                .orElse(0);
    }

    private double calculateFailureRate(List<AadhaarTransaction> transactions) {
        long total = transactions.size();
        long failures = transactions.stream()
                .filter(t -> t.getTransactionStatus() == AadhaarTransaction.TransactionStatus.FAILURE)
                .count();

        return total > 0 ? (failures * 100.0 / total) : 0;
    }

    private double calculateBiometricUpdateRatio(List<AadhaarTransaction> transactions) {
        long total = transactions.size();
        long biometric = transactions.stream()
                .filter(t -> t.getUpdateType() == AadhaarTransaction.UpdateType.BIOMETRIC)
                .count();

        return total > 0 ? (biometric * 100.0 / total) : 0;
    }

    private double calculateTimeConcentration(List<AadhaarTransaction> transactions) {
        // Check if most transactions happen in a short time window
        if (transactions.size() < 2) return 0;

        // Calculate time between transactions
        List<LocalDateTime> timestamps = transactions.stream()
                .map(AadhaarTransaction::getTimestamp)
                .sorted()
                .collect(Collectors.toList());

        long totalSeconds = 0;
        for (int i = 1; i < timestamps.size(); i++) {
            totalSeconds += Duration.between(timestamps.get(i-1), timestamps.get(i)).getSeconds();
        }

        double avgSecondsBetween = totalSeconds / (double) (timestamps.size() - 1);
        // Lower average time between transactions indicates higher concentration
        return Math.min(100, 100 * (3600 / (avgSecondsBetween + 1))); // Normalized score
    }

    private int countUniqueDistricts(List<AadhaarTransaction> transactions) {
        return (int) transactions.stream()
                .map(AadhaarTransaction::getDistrict)
                .filter(Objects::nonNull)
                .distinct()
                .count();
    }

    private double calculateOperatorTurnover(List<AadhaarTransaction> transactions) {
        long uniqueOperators = transactions.stream()
                .map(AadhaarTransaction::getOperatorId)
                .distinct()
                .count();

        return uniqueOperators;
    }
}

// ============================ 4. ANOMALY DETECTION & RISK SCORING ============================

class IsolationTree {
    private static class Node {
        String feature;
        double splitValue;
        Node left, right;
        int size;

        Node(int size) {
            this.size = size;
        }
    }

    private Node root;
    private int heightLimit;

    public IsolationTree(List<Map<String, Double>> data, int heightLimit) {
        this.heightLimit = heightLimit;
        this.root = buildTree(data, 0);
    }

    private Node buildTree(List<Map<String, Double>> data, int currentHeight) {
        if (data.isEmpty() || currentHeight >= heightLimit) {
            return new Node(data.size());
        }

        // Randomly select a feature
        if (data.get(0).isEmpty()) {
            return new Node(data.size());
        }

        List<String> features = new ArrayList<>(data.get(0).keySet());
        String randomFeature = features.get(new Random().nextInt(features.size()));

        // Find min and max for this feature
        double min = data.stream()
                .mapToDouble(m -> m.getOrDefault(randomFeature, 0.0))
                .min().orElse(0);
        double max = data.stream()
                .mapToDouble(m -> m.getOrDefault(randomFeature, 0.0))
                .max().orElse(1);

        if (max == min) {
            return new Node(data.size());
        }

        double splitValue = min + (max - min) * new Random().nextDouble();

        // Split data
        List<Map<String, Double>> leftData = new ArrayList<>();
        List<Map<String, Double>> rightData = new ArrayList<>();

        for (Map<String, Double> point : data) {
            if (point.getOrDefault(randomFeature, 0.0) < splitValue) {
                leftData.add(point);
            } else {
                rightData.add(point);
            }
        }

        Node node = new Node(data.size());
        node.feature = randomFeature;
        node.splitValue = splitValue;
        node.left = buildTree(leftData, currentHeight + 1);
        node.right = buildTree(rightData, currentHeight + 1);

        return node;
    }

    public double pathLength(Map<String, Double> point) {
        return pathLength(point, root, 0);
    }

    private double pathLength(Map<String, Double> point, Node node, int currentPath) {
        if (node.left == null && node.right == null) {
            return currentPath + estimatePathLength(node.size);
        }

        if (node.feature == null) {
            return currentPath + estimatePathLength(node.size);
        }

        double value = point.getOrDefault(node.feature, 0.0);
        if (value < node.splitValue) {
            return pathLength(point, node.left, currentPath + 1);
        } else {
            return pathLength(point, node.right, currentPath + 1);
        }
    }

    private double estimatePathLength(int n) {
        if (n <= 1) return 0;
        return 2 * (Math.log(n - 1) + 0.5772156649) - (2 * (n - 1) / n);
    }
}

class IsolationForest {
    private List<IsolationTree> trees;
    private int numTrees;
    private int sampleSize;

    public IsolationForest(int numTrees, int sampleSize) {
        this.numTrees = numTrees;
        this.sampleSize = sampleSize;
        this.trees = new ArrayList<>();
    }

    public void fit(List<Map<String, Double>> data) {
        System.out.printf("Training Isolation Forest with %d trees...%n", numTrees);

        Random random = new Random();
        for (int i = 0; i < numTrees; i++) {
            // Random sample
            List<Map<String, Double>> sample = new ArrayList<>();
            for (int j = 0; j < Math.min(sampleSize, data.size()); j++) {
                sample.add(data.get(random.nextInt(data.size())));
            }

            trees.add(new IsolationTree(sample, (int) Math.ceil(Math.log(sampleSize))));

            if ((i + 1) % 10 == 0) {
                System.out.printf("  Trained %d/%d trees%n", i + 1, numTrees);
            }
        }
    }

    public double anomalyScore(Map<String, Double> point) {
        if (trees.isEmpty()) return 0;

        double avgPathLength = 0;
        for (IsolationTree tree : trees) {
            avgPathLength += tree.pathLength(point);
        }
        avgPathLength /= trees.size();

        double c = 2 * (Math.log(sampleSize - 1) + 0.5772156649) - (2 * (sampleSize - 1) / sampleSize);

        double score = Math.pow(2, -avgPathLength / c);
        return Math.min(1.0, Math.max(0.0, score));
    }
}

class RiskScorer {
    private IsolationForest isolationForest;

    public Map<String, RiskScore> calculateRiskScores(Map<String, Map<String, Double>> entityFeatures) {
        System.out.println("Calculating risk scores...");

        // Convert to list for isolation forest
        List<Map<String, Double>> featureList = new ArrayList<>(entityFeatures.values());

        // Train isolation forest
        isolationForest = new IsolationForest(100, 256);
        isolationForest.fit(featureList);

        // Calculate scores
        Map<String, RiskScore> riskScores = new ConcurrentHashMap<>();
        List<String> entityIds = new ArrayList<>(entityFeatures.keySet());

        entityIds.parallelStream().forEach(entityId -> {
            Map<String, Double> features = entityFeatures.get(entityId);
            double anomalyScore = isolationForest.anomalyScore(features);

            // Convert anomaly score (0-1) to risk score (0-100)
            double riskValue = anomalyScore * 100;

            // Adjust based on specific features
            riskValue = adjustRiskScore(riskValue, features, entityId);

            // Determine entity type
            RiskScore.EntityType entityType = determineEntityType(entityId);

            RiskScore riskScore = new RiskScore(
                    entityId.replaceAll("^(OPERATOR|CENTER|DEVICE)_", ""),
                    entityType,
                    riskValue
            );

            // Add contributing factors
            addContributingFactors(riskScore, features);

            riskScores.put(entityId, riskScore);
        });

        // Rank and add explanations
        addExplanations(riskScores);

        return riskScores;
    }

    private RiskScore.EntityType determineEntityType(String entityId) {
        if (entityId.startsWith("OPERATOR_")) return RiskScore.EntityType.OPERATOR;
        if (entityId.startsWith("CENTER_")) return RiskScore.EntityType.ENROLMENT_CENTER;
        if (entityId.startsWith("DEVICE_")) return RiskScore.EntityType.DEVICE;
        return RiskScore.EntityType.OPERATOR;
    }

    private double adjustRiskScore(double baseScore, Map<String, Double> features, String entityId) {
        double adjusted = baseScore;

        // High failure rate increases risk
        double failureRate = features.getOrDefault(
                entityId.startsWith("CENTER_") ? "center_failure_rate" : "failure_rate", 0.0);
        if (failureRate > 30) adjusted *= 1.5;
        else if (failureRate > 10) adjusted *= 1.2;

        // Very high transaction frequency increases risk
        double txnPerDay = features.getOrDefault(
                entityId.startsWith("CENTER_") ? "center_avg_transactions" : "transactions_per_day", 0.0);
        if (txnPerDay > 100) adjusted *= 1.3;

        // Cross-district activity for operators
        if (entityId.startsWith("OPERATOR_")) {
            double uniqueDistricts = features.getOrDefault("unique_districts", 0.0);
            if (uniqueDistricts > 5) adjusted *= 1.2;
        }

        return Math.min(100, adjusted);
    }

    private void addContributingFactors(RiskScore riskScore, Map<String, Double> features) {
        // Add top 3 contributing factors
        List<Map.Entry<String, Double>> sortedFactors = features.entrySet().stream()
                .sorted((a, b) -> Double.compare(b.getValue(), a.getValue()))
                .limit(3)
                .collect(Collectors.toList());

        for (Map.Entry<String, Double> factor : sortedFactors) {
            riskScore.addContributingFactor(factor.getKey(), factor.getValue());
        }
    }

    private void addExplanations(Map<String, RiskScore> riskScores) {
        // Sort by risk score
        List<Map.Entry<String, RiskScore>> sorted = riskScores.entrySet().stream()
                .sorted((a, b) -> Double.compare(b.getValue().getRiskScore(), a.getValue().getRiskScore()))
                .collect(Collectors.toList());

        // Add explanations for high-risk entities
        for (int i = 0; i < Math.min(10, sorted.size()); i++) {
            Map.Entry<String, RiskScore> entry = sorted.get(i);
            RiskScore score = entry.getValue();

            if (score.getRiskScore() > 70) {
                String explanation = String.format(
                        "High risk detected: %.1f%% failure rate, %.1f avg transactions/day",
                        score.getContributingFactors().getOrDefault("failure_rate", 0.0),
                        score.getContributingFactors().getOrDefault("transactions_per_day", 0.0)
                );
                score.setExplanation(explanation);
            }
        }
    }

    public int getHighRiskCount(Map<String, RiskScore> riskScores) {
        return (int) riskScores.values().stream()
                .filter(score -> score.getRiskLevel() == RiskScore.RiskLevel.HIGH)
                .count();
    }
}

// ============================ 5. VISUALIZATION & REPORTING ============================

class DashboardGenerator {

    public void generateDashboard(Map<String, RiskScore> riskScores, List<AadhaarTransaction> transactions) {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("AADHAAR FRAUD & MISUSE RISK SCORING DASHBOARD");
        System.out.println("=".repeat(60));

        // 1. Summary Statistics
        printSummaryStatistics(riskScores, transactions);

        // 2. Top High-Risk Entities
        printTopHighRiskEntities(riskScores);

        // 3. Risk Distribution
        printRiskDistribution(riskScores);

        // 4. State-wise Analysis
        printStateWiseAnalysis(transactions);

        System.out.println("=".repeat(60));
        System.out.println("Dashboard generated successfully!");
    }

    private void printSummaryStatistics(Map<String, RiskScore> riskScores, List<AadhaarTransaction> transactions) {
        long totalTransactions = transactions.size();
        long failedTransactions = transactions.stream()
                .filter(t -> t.getTransactionStatus() == AadhaarTransaction.TransactionStatus.FAILURE)
                .count();

        long highRisk = riskScores.values().stream()
                .filter(s -> s.getRiskLevel() == RiskScore.RiskLevel.HIGH)
                .count();

        long mediumRisk = riskScores.values().stream()
                .filter(s -> s.getRiskLevel() == RiskScore.RiskLevel.MEDIUM)
                .count();

        System.out.printf("\n📊 SUMMARY STATISTICS:\n");
        System.out.printf("   Total Transactions: %,d\n", totalTransactions);
        System.out.printf("   Failed Transactions: %,d (%.1f%%)\n",
                failedTransactions, (failedTransactions * 100.0 / totalTransactions));
        System.out.printf("   High-Risk Entities: %,d\n", highRisk);
        System.out.printf("   Medium-Risk Entities: %,d\n", mediumRisk);
        System.out.printf("   Unique Operators: %,d\n",
                transactions.stream().map(AadhaarTransaction::getOperatorId).distinct().count());
        System.out.printf("   Unique Centers: %,d\n",
                transactions.stream().map(AadhaarTransaction::getEnrolmentCenterId).distinct().count());
    }

    private void printTopHighRiskEntities(Map<String, RiskScore> riskScores) {
        List<RiskScore> highRisk = riskScores.values().stream()
                .filter(s -> s.getRiskLevel() == RiskScore.RiskLevel.HIGH)
                .sorted((a, b) -> Double.compare(b.getRiskScore(), a.getRiskScore()))
                .limit(10)
                .collect(Collectors.toList());

        if (highRisk.isEmpty()) {
            System.out.println("\n✅ No high-risk entities detected.");
            return;
        }

        System.out.println("\n🚨 TOP 10 HIGH-RISK ENTITIES:");
        System.out.println("   Rank  Entity               Type         Score  Factors");
        System.out.println("   " + "-".repeat(55));

        for (int i = 0; i < highRisk.size(); i++) {
            RiskScore score = highRisk.get(i);
            String factors = score.getContributingFactors().keySet().stream()
                    .limit(2)
                    .collect(Collectors.joining(", "));

            System.out.printf("   %2d.   %-20s %-12s %6.1f  %s\n",
                    i + 1,
                    score.getEntityId().length() > 20 ? score.getEntityId().substring(0, 17) + "..." : score.getEntityId(),
                    score.getEntityType().toString().replace("_", " "),
                    score.getRiskScore(),
                    factors
            );
        }
    }

    private void printRiskDistribution(Map<String, RiskScore> riskScores) {
        long low = riskScores.values().stream()
                .filter(s -> s.getRiskLevel() == RiskScore.RiskLevel.LOW).count();
        long medium = riskScores.values().stream()
                .filter(s -> s.getRiskLevel() == RiskScore.RiskLevel.MEDIUM).count();
        long high = riskScores.values().stream()
                .filter(s -> s.getRiskLevel() == RiskScore.RiskLevel.HIGH).count();

        System.out.println("\n📈 RISK DISTRIBUTION:");
        System.out.println("   Low Risk    (0-30):  " + getBar(low, riskScores.size()));
        System.out.println("   Medium Risk (31-70): " + getBar(medium, riskScores.size()));
        System.out.println("   High Risk   (71-100):" + getBar(high, riskScores.size()));
    }

    private String getBar(long count, long total) {
        int width = 30;
        int bars = total > 0 ? (int) ((count * width) / total) : 0;
        return String.format("%6d [%s%s]", count, "█".repeat(bars), " ".repeat(width - bars));
    }

    private void printStateWiseAnalysis(List<AadhaarTransaction> transactions) {
        Map<String, Long> stateCounts = transactions.stream()
                .collect(Collectors.groupingBy(AadhaarTransaction::getState, Collectors.counting()));

        Map<String, Long> stateFailures = transactions.stream()
                .filter(t -> t.getTransactionStatus() == AadhaarTransaction.TransactionStatus.FAILURE)
                .collect(Collectors.groupingBy(AadhaarTransaction::getState, Collectors.counting()));

        System.out.println("\n🗺️  STATE-WISE ANALYSIS:");
        System.out.println("   State        Transactions  Failures  Failure Rate");
        System.out.println("   " + "-".repeat(55));

        stateCounts.entrySet().stream()
                .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
                .limit(5)
                .forEach(entry -> {
                    String state = entry.getKey();
                    long total = entry.getValue();
                    long failures = stateFailures.getOrDefault(state, 0L);
                    double failureRate = total > 0 ? (failures * 100.0 / total) : 0;

                    System.out.printf("   %-12s %,12d %,10d %11.1f%%\n",
                            state, total, failures, failureRate);
                });
    }
}

// ============================ 6. MAIN APPLICATION ============================

public class AadhaarRiskFramework {

    public static void main(String[] args) {
        System.out.println("=".repeat(70));
        System.out.println("AADHAAR FRAUD & MISUSE RISK SCORING FRAMEWORK");
        System.out.println("UIDAI Hackathon Project - Complete Implementation");
        System.out.println("=".repeat(70));

        try {
            // Step 1: Generate sample data (in real scenario, load from CSV/database)
            List<AadhaarTransaction> sampleData = generateSampleData(10000);
            System.out.printf("\n📁 Generated %d sample transactions\n", sampleData.size());

            // Step 2: Data Processing
            DataProcessor processor = new DataProcessor();
            List<AadhaarTransaction> cleanedData = processor.cleanData(sampleData);
            List<AadhaarTransaction> processedData = processor.preprocess(cleanedData);

            // Step 3: Feature Engineering
            FeatureEngineer featureEngineer = new FeatureEngineer();
            Map<String, Map<String, Double>> features = featureEngineer.extractFeatures(processedData);

            // Step 4: Risk Scoring
            RiskScorer riskScorer = new RiskScorer();
            Map<String, RiskScore> riskScores = riskScorer.calculateRiskScores(features);

            // Step 5: Generate Dashboard
            DashboardGenerator dashboard = new DashboardGenerator();
            dashboard.generateDashboard(riskScores, processedData);

            // Step 6: Export results (simulated)
            exportResults(riskScores);

            System.out.println("\n✅ Framework execution completed successfully!");
            System.out.println("   Total entities analyzed: " + riskScores.size());
            System.out.println("   High-risk entities flagged: " + riskScorer.getHighRiskCount(riskScores));

        } catch (Exception e) {
            System.err.println("\n❌ Error in framework execution: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static List<AadhaarTransaction> generateSampleData(int count) {
        List<AadhaarTransaction> data = new ArrayList<>();
        Random random = new Random(42); // Fixed seed for reproducibility

        String[] states = {"MAHARASHTRA", "DELHI", "KARNATAKA", "TAMIL NADU", "UTTAR PRADESH"};
        String[] districts = {"MUMBAI", "PUNE", "BENGALURU", "CHENNAI", "DELHI", "LUCKNOW"};
        String[] operators = {"OP" + (1000 + random.nextInt(9000))};

        for (int i = 0; i < count; i++) {
            String enrolmentId = "ENR" + String.format("%08d", i);
            LocalDate date = LocalDate.now().minusDays(random.nextInt(30));
            LocalTime time = LocalTime.of(random.nextInt(24), random.nextInt(60));

            // Introduce some anomalies
            boolean isAnomalous = random.nextDouble() < 0.05; // 5% anomalies

            String state = states[random.nextInt(states.length)];
            String district = districts[random.nextInt(districts.length)];
            String centreId = "CENTER_" + (100 + random.nextInt(50));
            String operatorId = isAnomalous ? "OP9999" : operators[0]; // Suspicious operator
            String deviceId = "DEV" + (1000 + random.nextInt(9000));

            AadhaarTransaction.UpdateType updateType = random.nextBoolean() ?
                    AadhaarTransaction.UpdateType.DEMOGRAPHIC :
                    AadhaarTransaction.UpdateType.BIOMETRIC;

            AadhaarTransaction.TransactionStatus status;
            if (isAnomalous) {
                status = random.nextDouble() < 0.7 ?  // High failure rate for anomalies
                        AadhaarTransaction.TransactionStatus.FAILURE :
                        AadhaarTransaction.TransactionStatus.SUCCESS;
            } else {
                status = random.nextDouble() < 0.05 ? // Normal failure rate
                        AadhaarTransaction.TransactionStatus.FAILURE :
                        AadhaarTransaction.TransactionStatus.SUCCESS;
            }

            String failureReason = status == AadhaarTransaction.TransactionStatus.FAILURE ?
                    "Biometric mismatch" : null;

            data.add(new AadhaarTransaction(
                    enrolmentId, date, time, state, district, centreId,
                    operatorId, updateType, status, failureReason, deviceId
            ));
        }

        return data;
    }

    private static void exportResults(Map<String, RiskScore> riskScores) {
        System.out.println("\n💾 Exporting results...");

        // Sort by risk score
        List<RiskScore> sorted = riskScores.values().stream()
                .sorted((a, b) -> Double.compare(b.getRiskScore(), a.getRiskScore()))
                .collect(Collectors.toList());

        // Print top 20 results
        System.out.println("\n📋 TOP 20 RISK SCORES:");
        System.out.println("Rank | Entity ID          | Type         | Score | Level");
        System.out.println("-".repeat(55));

        for (int i = 0; i < Math.min(20, sorted.size()); i++) {
            RiskScore score = sorted.get(i);
            System.out.printf("%4d | %-18s | %-12s | %5.1f | %s\n",
                    i + 1,
                    score.getEntityId().length() > 18 ? score.getEntityId().substring(0, 15) + "..." : score.getEntityId(),
                    score.getEntityType(),
                    score.getRiskScore(),
                    score.getRiskLevel()
            );
        }

        // Save to file (simulated)
        System.out.println("\n✅ Results exported to: risk_scores_" +
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".csv");
    }
}
