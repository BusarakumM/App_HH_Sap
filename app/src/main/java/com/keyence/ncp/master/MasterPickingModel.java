package com.keyence.ncp.master;

public class MasterPickingModel {
    private String mat;
    private String des;
    private double minWeight;
    private double maxWeight;

    public MasterPickingModel(String mat, String des, double minWeight, double maxWeight) {
        this.mat = mat;
        this.des = des;
        this.minWeight = minWeight;
        this.maxWeight = maxWeight;
    }
    @Override
    public String toString() {
        return mat + "," + des ;
    }
    public String getMat() {
        return mat;
    }

    public void setMat(String mat) {
        this.mat = mat;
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

}
