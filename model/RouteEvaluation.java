package model;

import java.util.ArrayList;
import java.util.List;

public class RouteEvaluation {

    // =========================================
    // ATRIBUT HASIL EVALUASI
    // =========================================

    // Rute customer (tanpa charging station)
    // Contoh: [1, 3, 2, 5]
    // Ini adalah solusi utama yang dioptimasi oleh Bat Algorithm
    private final List<Integer> customerRoute;

    // Rute lengkap yang benar-benar dilalui drone
    // Sudah termasuk:
    // - depot di awal dan akhir
    // - charging station jika diperlukan
    // Contoh: [0, 1, 7, 3, 8, 2, 5, 0]
    private final List<Integer> fullRoute;

    // Menandakan apakah solusi ini feasible atau tidak
    // false jika:
    // - tidak bisa mencapai customer
    // - tidak bisa kembali ke depot
    // - tidak ada jalur charging yang valid
    private final boolean feasible;

    // Total jarak seluruh perjalanan drone
    private final double totalDistance;

    // Total energi yang digunakan
    // Biasanya = alpha * totalDistance
    private final double totalEnergy;

    // Jumlah berapa kali drone melakukan pengisian ulang
    private final int rechargeCount;

    // Nilai fitness dari solusi ini
    // Bisa berupa:
    // - totalDistance (minimization)
    // - 1 / totalDistance (maximization)
    private final double fitness;

    // =========================================
    // CONSTRUCTOR
    // =========================================

    public RouteEvaluation(List<Integer> customerRoute,
                           List<Integer> fullRoute,
                           boolean feasible,
                           double totalDistance,
                           double totalEnergy,
                           int rechargeCount,
                           double fitness) {

        // Copy list untuk menghindari perubahan dari luar (defensive programming)
        // Ini penting agar object tetap aman (immutable)
        this.customerRoute = new ArrayList<>(customerRoute);
        this.fullRoute = new ArrayList<>(fullRoute);

        this.feasible = feasible;
        this.totalDistance = totalDistance;
        this.totalEnergy = totalEnergy;
        this.rechargeCount = rechargeCount;
        this.fitness = fitness;
    }

    // =========================================
    // GETTER (READ-ONLY)
    // =========================================

    // Mengembalikan rute customer (copy, bukan reference asli)
    public List<Integer> getCustomerRoute() {
        return new ArrayList<>(customerRoute);
    }

    // Mengembalikan rute lengkap (copy)
    public List<Integer> getFullRoute() {
        return new ArrayList<>(fullRoute);
    }

    // Status feasible
    public boolean isFeasible() {
        return feasible;
    }

    // Total jarak perjalanan
    public double getTotalDistance() {
        return totalDistance;
    }

    // Total energi yang digunakan
    public double getTotalEnergy() {
        return totalEnergy;
    }

    // Jumlah pengisian ulang baterai
    public int getRechargeCount() {
        return rechargeCount;
    }

    // Nilai fitness solusi
    public double getFitness() {
        return fitness;
    }
}