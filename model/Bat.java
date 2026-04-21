package model;

import java.util.ArrayList;
import java.util.List;

public class Bat {
    private List<Integer> customerRoute;
    private List<Integer> fullRoute;

    private double totalDistance;
    private double totalEnergy;
    private int rechargeCount;
    private boolean feasible;
    private double fitness;

    private double loudness;
    private double pulseRate;

    public Bat(List<Integer> customerRoute,
               List<Integer> fullRoute,
               double totalDistance,
               double totalEnergy,
               int rechargeCount,
               boolean feasible,
               double fitness,
               double loudness,
               double pulseRate) {
        this.customerRoute = new ArrayList<>(customerRoute);
        this.fullRoute = new ArrayList<>(fullRoute);
        this.totalDistance = totalDistance;
        this.totalEnergy = totalEnergy;
        this.rechargeCount = rechargeCount;
        this.feasible = feasible;
        this.fitness = fitness;
        this.loudness = loudness;
        this.pulseRate = pulseRate;
    }

    public Bat copy() {
        return new Bat(
                customerRoute,
                fullRoute,
                totalDistance,
                totalEnergy,
                rechargeCount,
                feasible,
                fitness,
                loudness,
                pulseRate
        );
    }

    public List<Integer> getCustomerRoute() {
        return new ArrayList<>(customerRoute);
    }

    public void setCustomerRoute(List<Integer> customerRoute) {
        this.customerRoute = new ArrayList<>(customerRoute);
    }

    public List<Integer> getFullRoute() {
        return new ArrayList<>(fullRoute);
    }

    public void setFullRoute(List<Integer> fullRoute) {
        this.fullRoute = new ArrayList<>(fullRoute);
    }

    public double getTotalDistance() {
        return totalDistance;
    }

    public void setTotalDistance(double totalDistance) {
        this.totalDistance = totalDistance;
    }

    public double getTotalEnergy() {
        return totalEnergy;
    }

    public void setTotalEnergy(double totalEnergy) {
        this.totalEnergy = totalEnergy;
    }

    public int getRechargeCount() {
        return rechargeCount;
    }

    public void setRechargeCount(int rechargeCount) {
        this.rechargeCount = rechargeCount;
    }

    public boolean isFeasible() {
        return feasible;
    }

    public void setFeasible(boolean feasible) {
        this.feasible = feasible;
    }

    public double getFitness() {
        return fitness;
    }

    public void setFitness(double fitness) {
        this.fitness = fitness;
    }

    public double getLoudness() {
        return loudness;
    }

    public void setLoudness(double loudness) {
        this.loudness = loudness;
    }

    public double getPulseRate() {
        return pulseRate;
    }

    public void setPulseRate(double pulseRate) {
        this.pulseRate = pulseRate;
    }
}