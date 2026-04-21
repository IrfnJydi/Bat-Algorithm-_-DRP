package algorithm;

import model.Bat;
import model.Node;
import model.NodeType;
import model.RouteEvaluation;

import java.util.*;

public class BatAlgorithmDRP {

    private final List<Node> nodes;
    private final double[][] dist;

    private final int numberOfBats;
    private final int maxIterations;
    private final double alpha;
    private final double gamma;
    private final double initialA;
    private final double initialR;
    private final long seed;

    private final double batteryCapacity;
    private final double energyPerUnitDistance;

    private final boolean useInverseFitness;
    private final int maxCandidateTriesMultiplier;
    private final int topBestCount;

    private final Random random;

    private final List<Integer> customerIds;
    private final List<Integer> chargingStationIds;
    private final int depotId;

    private final List<Bat> bats = new ArrayList<>();
    private Bat globalBest;
    private final List<ConvergenceRecord> convergenceHistory = new ArrayList<>();

    public BatAlgorithmDRP(List<Node> nodes,
                           double[][] dist,
                           int numberOfBats,
                           int maxIterations,
                           double alpha,
                           double gamma,
                           double initialA,
                           double initialR,
                           long seed,
                           double batteryCapacity,
                           double energyPerUnitDistance,
                           boolean useInverseFitness,
                           int maxCandidateTriesMultiplier,
                           int topBestCount) {

        this.nodes = nodes;
        this.dist = dist;
        this.numberOfBats = numberOfBats;
        this.maxIterations = maxIterations;
        this.alpha = alpha;
        this.gamma = gamma;
        this.initialA = initialA;
        this.initialR = initialR;
        this.seed = seed;
        this.batteryCapacity = batteryCapacity;
        this.energyPerUnitDistance = energyPerUnitDistance;
        this.useInverseFitness = useInverseFitness;
        this.maxCandidateTriesMultiplier = maxCandidateTriesMultiplier;
        this.topBestCount = topBestCount;
        this.random = new Random(seed);

        this.customerIds = new ArrayList<>();
        this.chargingStationIds = new ArrayList<>();

        int foundDepot = -1;
        for (Node node : nodes) {
            if (node.getType() == NodeType.DEPOT) {
                foundDepot = node.getId();
            } else if (node.getType() == NodeType.CUSTOMER) {
                customerIds.add(node.getId());
            } else if (node.getType() == NodeType.CHARGING_STATION) {
                chargingStationIds.add(node.getId());
            }
        }

        if (foundDepot == -1) {
            throw new IllegalArgumentException("Depot tidak ditemukan.");
        }

        this.depotId = foundDepot;
    }

    public void run() {
        convergenceHistory.clear();
        initializePopulation();

        System.out.println("=== POPULASI AWAL DRP ===");
        printPopulation();


        for (int t = 1; t <= maxIterations; t++) {
            System.out.println("\n=================================================");
            System.out.println("ITERASI " + t);
            System.out.println("=================================================");

            updateGlobalBest();
            printBatSummary("Global best awal iterasi", globalBest);

            for (int i = 0; i < bats.size(); i++) {
                Bat bat = bats.get(i);

                System.out.println("\n--- BAT " + (i + 1) + " ---");
                System.out.println("Customer route lama : " + formatRoute(bat.getCustomerRoute()));
                System.out.println("Full route lama     : " + formatRoute(bat.getFullRoute()));
                System.out.println("Distance lama       : " + bat.getTotalDistance());
                System.out.println("Energy lama         : " + bat.getTotalEnergy());
                System.out.println("Recharge lama       : " + bat.getRechargeCount());
                System.out.println("Feasible lama       : " + bat.isFeasible());
                System.out.println("Fitness lama        : " + bat.getFitness());
                System.out.println("A                   : " + bat.getLoudness());
                System.out.println("r                   : " + bat.getPulseRate());

                int hammingDistance = calculateHammingDistance(
                        bat.getCustomerRoute(),
                        globalBest.getCustomerRoute()
                );

                int velocity = determineVelocity(hammingDistance);

                System.out.println("Hamming Dist        : " + hammingDistance);
                System.out.println("Velocity            : " + velocity);

                if (velocity == 0) {
                    System.out.println("v = 0, tetap diproses (velocity = 1)");
                    velocity = 1;
                }

                int halfN = Math.max(1, customerIds.size() / 2);
                boolean use2Opt = velocity < halfN;

                CandidateResult candidate = use2Opt
                        ? generateBest2OptCandidate(bat.getCustomerRoute(), velocity)
                        : generateBest3OptCandidate(bat.getCustomerRoute(), velocity);

                System.out.println("Candidate customer route : " + formatRoute(candidate.customerRoute));
                System.out.println("Candidate full route     : " + formatRoute(candidate.evaluation.getFullRoute()));
                System.out.println("Candidate distance       : " + candidate.evaluation.getTotalDistance());
                System.out.println("Candidate energy         : " + candidate.evaluation.getTotalEnergy());
                System.out.println("Candidate recharge       : " + candidate.evaluation.getRechargeCount());
                System.out.println("Candidate feasible       : " + candidate.evaluation.isFeasible());
                System.out.println("Candidate fitness        : " + candidate.evaluation.getFitness());

                double randForLocalSearch = random.nextDouble();
                System.out.println("rand local search        : " + randForLocalSearch);

                if (randForLocalSearch > bat.getPulseRate()) {
                    CandidateResult localSearch = localSearchFromBestBats(velocity);
                    System.out.println("Local search candidate   : " + formatRoute(localSearch.customerRoute));
                    System.out.println("Local search full route  : " + formatRoute(localSearch.evaluation.getFullRoute()));
                    System.out.println("Local search fitness     : " + localSearch.evaluation.getFitness());

                    if (isBetterFitness(localSearch.evaluation.getFitness(), candidate.evaluation.getFitness())) {
                        candidate = localSearch;
                        System.out.println("Local search dipakai");
                    } else {
                        System.out.println("Local search ditolak");
                    }
                }

                double randForAcceptance = random.nextDouble();
                boolean accepted = randForAcceptance < bat.getLoudness()
                        && isBetterFitness(candidate.evaluation.getFitness(), bat.getFitness());

                System.out.println("rand acceptance          : " + randForAcceptance);
                System.out.println("Keputusan                : " + (accepted ? "TERIMA" : "TOLAK"));

                if (accepted) {
                    applyEvaluationToBat(bat, candidate.customerRoute, candidate.evaluation);

                    bat.setLoudness(bat.getLoudness() * alpha);
                    bat.setPulseRate(initialR * (1.0 - Math.exp(-gamma * t)));

                    printBatSummary("Bat diterima", bat);
                } else {
                    System.out.println("Bat tetap memakai solusi lama");
                }
            }

            updateGlobalBest();
            recordConvergence(t);

            System.out.println("\n=== HASIL AKHIR ITERASI " + t + " ===");
            printPopulation();
            printBatSummary("Global best saat ini", globalBest);
        }

        System.out.println("\n=================================================");
        System.out.println("HASIL AKHIR");
        System.out.println("=================================================");
        printBatSummary("Best solution", globalBest);
    }

    private void initializePopulation() {
        for (int i = 0; i < numberOfBats; i++) {
            List<Integer> route = new ArrayList<>(customerIds);
            Collections.shuffle(route, random);

            RouteEvaluation evaluation = evaluateRoute(route);

            Bat bat = new Bat(
                    route,
                    evaluation.getFullRoute(),
                    evaluation.getTotalDistance(),
                    evaluation.getTotalEnergy(),
                    evaluation.getRechargeCount(),
                    evaluation.isFeasible(),
                    evaluation.getFitness(),
                    initialA,
                    initialR
            );

            bats.add(bat);
        }

        updateGlobalBest();
    }

    private void updateGlobalBest() {
        Bat best = bats.get(0);
        for (Bat bat : bats) {
            if (isBetterFitness(bat.getFitness(), best.getFitness())) {
                best = bat;
            }
        }
        globalBest = best.copy();
    }

    private void printPopulation() {
        for (int i = 0; i < bats.size(); i++) {
            System.out.println("Bat " + (i + 1)
                    + " | customerRoute=" + formatRoute(bats.get(i).getCustomerRoute())
                    + " | fullRoute=" + formatRoute(bats.get(i).getFullRoute())
                    + " | distance=" + bats.get(i).getTotalDistance()
                    + " | energy=" + bats.get(i).getTotalEnergy()
                    + " | recharge=" + bats.get(i).getRechargeCount()
                    + " | feasible=" + bats.get(i).isFeasible()
                    + " | fitness=" + bats.get(i).getFitness()
                    + " | A=" + bats.get(i).getLoudness()
                    + " | r=" + bats.get(i).getPulseRate());
        }
    }

    private void printBatSummary(String label, Bat bat) {
        System.out.println(label + " : ");
        System.out.println("  Customer route = " + formatRoute(bat.getCustomerRoute()));
        System.out.println("  Full route     = " + formatRoute(bat.getFullRoute()));
        System.out.println("  Distance       = " + bat.getTotalDistance());
        System.out.println("  Energy         = " + bat.getTotalEnergy());
        System.out.println("  Recharge       = " + bat.getRechargeCount());
        System.out.println("  Feasible       = " + bat.isFeasible());
        System.out.println("  Fitness        = " + bat.getFitness());
    }

    private void applyEvaluationToBat(Bat bat, List<Integer> customerRoute, RouteEvaluation evaluation) {
        bat.setCustomerRoute(customerRoute);
        bat.setFullRoute(evaluation.getFullRoute());
        bat.setTotalDistance(evaluation.getTotalDistance());
        bat.setTotalEnergy(evaluation.getTotalEnergy());
        bat.setRechargeCount(evaluation.getRechargeCount());
        bat.setFeasible(evaluation.isFeasible());
        bat.setFitness(evaluation.getFitness());
    }

    private RouteEvaluation evaluateRoute(List<Integer> customerRoute) {
        List<Integer> fullRoute = new ArrayList<>();
        fullRoute.add(depotId);

        double batteryRemaining = batteryCapacity;
        double totalDistance = 0.0;
        double totalEnergy = 0.0;
        int rechargeCount = 0;
        boolean feasible = true;

        for (int customer : customerRoute) {
            int current = fullRoute.get(fullRoute.size() - 1);

            MoveResult directMove = tryMove(current, customer, batteryRemaining);
            if (directMove.reachable && isSafeAfterArrive(customer, directMove.batteryAfterMove)) {
                fullRoute.add(customer);
                totalDistance += directMove.distance;
                totalEnergy += directMove.energy;
                batteryRemaining = directMove.batteryAfterMove;
            } else {
                List<Integer> chargingPath = findChargingPath(current, customer, batteryRemaining);

                if (chargingPath.isEmpty()) {
                    feasible = false;
                    break;
                }

                int origin = current;
                for (int station : chargingPath) {
                    MoveResult moveToStation = tryMove(origin, station, batteryRemaining);
                    if (!moveToStation.reachable) {
                        feasible = false;
                        break;
                    }

                    fullRoute.add(station);
                    totalDistance += moveToStation.distance;
                    totalEnergy += moveToStation.energy;

                    batteryRemaining = batteryCapacity;
                    rechargeCount++;
                    origin = station;
                }

                if (!feasible) {
                    break;
                }

                MoveResult moveToCustomer = tryMove(origin, customer, batteryRemaining);
                if (!moveToCustomer.reachable) {
                    feasible = false;
                    break;
                }

                if (!isSafeAfterArrive(customer, moveToCustomer.batteryAfterMove)) {
                    feasible = false;
                    break;
                }

                fullRoute.add(customer);
                totalDistance += moveToCustomer.distance;
                totalEnergy += moveToCustomer.energy;
                batteryRemaining = moveToCustomer.batteryAfterMove;
            }
        }

        if (feasible) {
            int current = fullRoute.get(fullRoute.size() - 1);

            if (current != depotId) {
                MoveResult moveHome = tryMove(current, depotId, batteryRemaining);

                if (moveHome.reachable) {
                    fullRoute.add(depotId);
                    totalDistance += moveHome.distance;
                    totalEnergy += moveHome.energy;
                    batteryRemaining = moveHome.batteryAfterMove;
                } else {
                    List<Integer> chargingPath = findChargingPath(current, depotId, batteryRemaining);

                    if (chargingPath.isEmpty()) {
                        feasible = false;
                    } else {
                        int origin = current;

                        for (int station : chargingPath) {
                            MoveResult moveToStation = tryMove(origin, station, batteryRemaining);
                            if (!moveToStation.reachable) {
                                feasible = false;
                                break;
                            }

                            fullRoute.add(station);
                            totalDistance += moveToStation.distance;
                            totalEnergy += moveToStation.energy;

                            batteryRemaining = batteryCapacity;
                            rechargeCount++;
                            origin = station;
                        }

                        if (feasible) {
                            MoveResult finalHome = tryMove(origin, depotId, batteryRemaining);
                            if (finalHome.reachable) {
                                fullRoute.add(depotId);
                                totalDistance += finalHome.distance;
                                totalEnergy += finalHome.energy;
                            } else {
                                feasible = false;
                            }
                        }
                    }
                }
            }
        }

        double fitness;
        if (!feasible) {
            fitness = 0.0;
        } else {
            fitness = useInverseFitness
                    ? (totalDistance == 0.0 ? Double.POSITIVE_INFINITY : 1.0 / totalDistance)
                    : totalDistance;
        }

        return new RouteEvaluation(
                customerRoute,
                fullRoute,
                feasible,
                totalDistance,
                totalEnergy,
                rechargeCount,
                fitness
        );
    }

    private boolean isSafeAfterArrive(int destination, double batteryAfterMove) {
        double energyToDepot = energyNeeded(destination, depotId);
        if (batteryAfterMove >= energyToDepot) {
            return true;
        }

        for (int stationId : chargingStationIds) {
            if (batteryAfterMove >= energyNeeded(destination, stationId)) {
                return true;
            }
        }

        return false;
    }

    private List<Integer> findChargingPath(int origin, int destination, double remainingBattery) {
        List<Integer> options = new ArrayList<>();
        options.add(depotId);
        options.addAll(chargingStationIds);

        Queue<List<Integer>> queue = new LinkedList<>();
        for (int option : options) {
            List<Integer> path = new ArrayList<>();
            path.add(option);
            queue.add(path);
        }

        List<Integer> bestPath = new ArrayList<>();
        double bestTotalEnergy = Double.MAX_VALUE;

        while (!queue.isEmpty()) {
            List<Integer> path = queue.poll();

            double energySum = 0.0;
            double battery = remainingBattery;
            int current = origin;
            boolean reachable = true;

            for (int node : path) {
                double energy = energyNeeded(current, node);

                if (energy <= battery) {
                    energySum += energy;
                    battery = batteryCapacity;
                    current = node;
                } else {
                    reachable = false;
                    break;
                }
            }

            if (reachable) {
                double energyToDestination = energyNeeded(current, destination);
                if (energyToDestination <= battery) {
                    energySum += energyToDestination;
                    if (energySum < bestTotalEnergy) {
                        bestTotalEnergy = energySum;
                        bestPath = new ArrayList<>(path);
                    }
                }
            }

            for (int option : options) {
                if (!path.contains(option)) {
                    List<Integer> extended = new ArrayList<>(path);
                    extended.add(option);
                    queue.add(extended);
                }
            }
        }

        return bestPath;
    }

    private MoveResult tryMove(int from, int to, double batteryRemaining) {
        double distance = dist[from][to];
        double energy = distance * energyPerUnitDistance;
        boolean reachable = batteryRemaining >= energy;
        double batteryAfterMove = reachable ? batteryRemaining - energy : batteryRemaining;

        return new MoveResult(distance, energy, reachable, batteryAfterMove);
    }

    private double energyNeeded(int from, int to) {
        return dist[from][to] * energyPerUnitDistance;
    }

    private boolean isBetterFitness(double newFitness, double oldFitness) {
        return useInverseFitness ? newFitness > oldFitness : newFitness < oldFitness;
    }

    private int calculateHammingDistance(List<Integer> route1, List<Integer> route2) {
        int count = 0;
        for (int i = 0; i < route1.size(); i++) {
            if (!route1.get(i).equals(route2.get(i))) {
                count++;
            }
        }
        return count;
    }

    private int determineVelocity(int hammingDistance) {
        if (hammingDistance == 0) {
            return 0;
        }
        return random.nextInt(hammingDistance) + 1;
    }

    private CandidateResult generateBest2OptCandidate(List<Integer> route, int velocity) {
        return generateCandidates(route, velocity, true);
    }

    private CandidateResult generateBest3OptCandidate(List<Integer> route, int velocity) {
        return generateCandidates(route, velocity, false);
    }

    private CandidateResult generateCandidates(List<Integer> route, int velocity, boolean use2Opt) {
        CandidateResult best = null;
        Set<String> seen = new HashSet<>();
        String originalKey = routeKey(route);

        int targetUniqueCandidates = velocity;
        int maxTries = Math.max(targetUniqueCandidates * maxCandidateTriesMultiplier, 10);
        int generated = 0;
        int tries = 0;

        while (generated < targetUniqueCandidates && tries < maxTries) {
            tries++;

            List<Integer> candidateRoute = use2Opt ? random2Opt(route) : random3Opt(route);
            String key = routeKey(candidateRoute);

            if (key.equals(originalKey)) {
                continue;
            }
            if (!seen.add(key)) {
                continue;
            }

            generated++;
            RouteEvaluation evaluation = evaluateRoute(candidateRoute);

            CandidateResult current = new CandidateResult(candidateRoute, evaluation);
            if (best == null || isBetterFitness(current.evaluation.getFitness(), best.evaluation.getFitness())) {
                best = current;
            }
        }

        if (best == null) {
            best = new CandidateResult(route, evaluateRoute(route));
        }

        return best;
    }

    private CandidateResult localSearchFromBestBats(int velocity) {
        List<Bat> sorted = new ArrayList<>();
        for (Bat bat : bats) {
            sorted.add(bat.copy());
        }

        sorted.sort((a, b) -> useInverseFitness
                ? Double.compare(b.getFitness(), a.getFitness())
                : Double.compare(a.getFitness(), b.getFitness()));

        int limit = Math.min(topBestCount, sorted.size());
        Bat selectedBat = sorted.get(random.nextInt(limit));

        CandidateResult best = new CandidateResult(
                selectedBat.getCustomerRoute(),
                evaluateRoute(selectedBat.getCustomerRoute())
        );

        Set<String> seen = new HashSet<>();
        String baseKey = routeKey(selectedBat.getCustomerRoute());
        seen.add(baseKey);

        int targetUniqueNeighbors = velocity;
        int maxTries = Math.max(targetUniqueNeighbors * maxCandidateTriesMultiplier, 10);
        int generated = 0;
        int tries = 0;

        while (generated < targetUniqueNeighbors && tries < maxTries) {
            tries++;

            List<Integer> neighbor = random.nextBoolean()
                    ? random2Opt(selectedBat.getCustomerRoute())
                    : random3Opt(selectedBat.getCustomerRoute());

            String key = routeKey(neighbor);
            if (key.equals(baseKey)) {
                continue;
            }
            if (!seen.add(key)) {
                continue;
            }

            generated++;
            RouteEvaluation evaluation = evaluateRoute(neighbor);

            if (isBetterFitness(evaluation.getFitness(), best.evaluation.getFitness())) {
                best = new CandidateResult(neighbor, evaluation);
            }
        }

        return best;
    }

    private List<Integer> random2Opt(List<Integer> route) {
        List<Integer> candidate = new ArrayList<>(route);
        int n = candidate.size();

        int i = random.nextInt(n);
        int j = random.nextInt(n);

        while (i == j) {
            j = random.nextInt(n);
        }

        if (i > j) {
            int temp = i;
            i = j;
            j = temp;
        }

        reverseSubList(candidate, i, j);
        return candidate;
    }

    private List<Integer> random3Opt(List<Integer> route) {
        int n = route.size();
        if (n < 6) {
            return random2Opt(route);
        }

        TreeSet<Integer> cuts = new TreeSet<>();
        while (cuts.size() < 3) {
            cuts.add(random.nextInt(n - 1) + 1);
        }

        Integer[] idx = cuts.toArray(new Integer[0]);
        int a = idx[0];
        int b = idx[1];
        int c = idx[2];

        List<Integer> s1 = new ArrayList<>(route.subList(0, a));
        List<Integer> s2 = new ArrayList<>(route.subList(a, b));
        List<Integer> s3 = new ArrayList<>(route.subList(b, c));
        List<Integer> s4 = new ArrayList<>(route.subList(c, n));

        List<List<Integer>> patterns = new ArrayList<>();
        patterns.add(concat(copy(s1), reversed(s2), copy(s3), copy(s4)));
        patterns.add(concat(copy(s1), copy(s2), reversed(s3), copy(s4)));
        patterns.add(concat(copy(s1), reversed(s2), reversed(s3), copy(s4)));
        patterns.add(concat(copy(s1), copy(s3), copy(s2), copy(s4)));
        patterns.add(concat(copy(s1), reversed(s3), copy(s2), copy(s4)));
        patterns.add(concat(copy(s1), copy(s3), reversed(s2), copy(s4)));
        patterns.add(concat(copy(s1), reversed(s3), reversed(s2), copy(s4)));

        return patterns.get(random.nextInt(patterns.size()));
    }

    private void reverseSubList(List<Integer> route, int left, int right) {
        while (left < right) {
            int temp = route.get(left);
            route.set(left, route.get(right));
            route.set(right, temp);
            left++;
            right--;
        }
    }

    private String routeKey(List<Integer> route) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < route.size(); i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append(route.get(i));
        }
        return sb.toString();
    }

    private String formatRoute(List<Integer> route) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < route.size(); i++) {
            if (i > 0) {
                sb.append("-");
            }
            sb.append(route.get(i));
        }
        return sb.toString();
    }

    private List<Integer> reversed(List<Integer> list) {
        List<Integer> copy = new ArrayList<>(list);
        Collections.reverse(copy);
        return copy;
    }

    private List<Integer> copy(List<Integer> list) {
        return new ArrayList<>(list);
    }

    @SafeVarargs
    private final List<Integer> concat(List<Integer>... parts) {
        List<Integer> result = new ArrayList<>();
        for (List<Integer> part : parts) {
            result.addAll(part);
        }
        return result;
    }

    private void recordConvergence(int generation) {
        double totalFitness = 0.0;
        for (Bat bat : bats) {
            totalFitness += bat.getFitness();
        }

        double averageFitness = bats.isEmpty() ? 0.0 : totalFitness / bats.size();
        double bestFitness = globalBest == null ? 0.0 : globalBest.getFitness();

        convergenceHistory.add(new ConvergenceRecord(generation, averageFitness, bestFitness));
    }

    public List<ConvergenceRecord> getConvergenceHistory() {
        return new ArrayList<>(convergenceHistory);
    }

    private static class MoveResult {
        final double distance;
        final double energy;
        final boolean reachable;
        final double batteryAfterMove;

        MoveResult(double distance, double energy, boolean reachable, double batteryAfterMove) {
            this.distance = distance;
            this.energy = energy;
            this.reachable = reachable;
            this.batteryAfterMove = batteryAfterMove;
        }
    }

    private static class CandidateResult {
        final List<Integer> customerRoute;
        final RouteEvaluation evaluation;

        CandidateResult(List<Integer> customerRoute, RouteEvaluation evaluation) {
            this.customerRoute = new ArrayList<>(customerRoute);
            this.evaluation = evaluation;
        }
    }

    public static class ConvergenceRecord {
        private final int generation;
        private final double averageFitness;
        private final double bestFitness;

        public ConvergenceRecord(int generation, double averageFitness, double bestFitness) {
            this.generation = generation;
            this.averageFitness = averageFitness;
            this.bestFitness = bestFitness;
        }

        public int getGeneration() {
            return generation;
        }

        public double getAverageFitness() {
            return averageFitness;
        }

        public double getBestFitness() {
            return bestFitness;
        }

        public String toCsvRow() {
            return generation + ","
                    + String.format(Locale.US, "%.10f", averageFitness) + ","
                    + String.format(Locale.US, "%.10f", bestFitness);
        }
    }

    // =========================
    // GETTER UNTUK HASIL AKHIR
    // =========================
    public Bat getGlobalBest() {
        return globalBest == null ? null : globalBest.copy();
    }
}