package com.keyence.sap.master;

public class MasterPickingModel {
    private String des;
    private String ean;
    private double minWeight;
    private double maxWeight;

    public MasterPickingModel(String ean, String des, double minWeight, double maxWeight) {
        this.ean = ean;
        this.des = des;
        this.minWeight = minWeight;
        this.maxWeight = maxWeight;
    }

    public String getEan() {
        return ean;
    }

    public void setEan(String ean) {
        this.ean = ean;
    }

    public String getDes() {
        return des;
    }

    public void setDes(String des) {
        this.des = des;
    }

    public double getMinWeight() {
        return minWeight;
    }

    public void setMinWeight(double minWeight) {
        this.minWeight = minWeight;
    }

    public double getMaxWeight() {
        return maxWeight;
    }

    public void setMaxWeight(double maxWeight) {
        this.maxWeight = maxWeight;
    }

    @Override
    public String toString() {
        return ean + "," + des;
    }
}