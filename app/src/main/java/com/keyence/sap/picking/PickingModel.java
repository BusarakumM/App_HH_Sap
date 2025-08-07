package com.keyence.sap.picking;

public class PickingModel {
    private String track;
    private String order;
    private String channel;
    private String mat;
    private String des;
    private String ean;
    private String batch;
    private String qty;
    private String unit;
    private String numeric;
    private String scan;
    private String status;
    private String expectedQty;
    private double totalMin;
    private double totalMax;
    private String boxNo;
    private String boxMat;
    private int rowId;
    private boolean updated = false;
    private String displayExpectedQty;




    public PickingModel(String track, String order, String channel, String mat, String ean, String batch, String des, String qty, String unit, String numeric, String scan, String expectedQty, double totalMin, double totalMax, String boxNo, String boxMat, String status) {
        this.track = track;
        this.order = order;
        this.channel = channel;
        this.mat = mat;
        this.des = des;
        this.ean = ean;
        this.batch = batch;
        this.qty = qty;
        this.unit = unit;
        this.numeric = numeric;
        this.scan = scan;
        this.status = status;
        this.expectedQty = expectedQty;
        this.totalMin = totalMin;
        this.totalMax = totalMax;
        this.boxNo = boxNo;
        this.boxMat = boxMat;
    }
    @Override
    public String toString() {
        return  "Item : " + mat + "\t" + "Batch : " + batch + "\n" +
                des + "\n" +
                "Qty : " + qty  + " Scanned : " + scan + " " + unit;
    }

    public String getTrack() {
        return track;
    }

    public void setTrack(String track) {
        this.track = track;
    }

    public String getOrder() {
        return order;
    }

    public void setOrder(String order) {
        this.order = order;
    }

    public String getChannel() {
        return channel;
    }

    public void setChannel(String channel) {
        this.channel = channel;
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

    public String getEan() {
        return ean;
    }

    public void setEan(String Ean) {
        this.ean = ean;
    }
    public String getBatch() {
        return batch;
    }

    public void setBatch(String batch) {
        this.batch = batch;
    }

    public String getQty() {
        return qty;
    }

    public void setQty(String qty) {
        this.qty = qty;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public String getNumerator() {
        return numeric;
    }

    public void setNumeric(String numeric) {
        this.numeric = numeric;
    }

    public String getScan() {
        return scan;
    }

    public void setScan(String scan) {
        this.scan = scan;
    }
    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public int getRowId() {
        return rowId;
    }

    public String getExpectedQty() {
        return expectedQty;
    }
    public void setExpectedQty(String expectedQty) {
        this.expectedQty = expectedQty;
    }

    public String getBoxMat() {
        return boxMat;
    }

    public void setBoxMat(String boxMat) {
        this.boxMat = boxMat;
    }

    public String getBoxNo() {
        return boxNo;
    }

    public void setBoxNo(String boxNo) {
        this.boxNo = boxNo;
    }

    public double getTotalMax() {
        return totalMax;
    }

    public void setTotalMax(double totalMax) {
        this.totalMax = totalMax;
    }
    public double getTotalMin() {
        return totalMin;
    }

    public void setTotalMin(double totalMin) {
        this.totalMin = totalMin;
    }

    public boolean isUpdated() {
        return updated;
    }

    public void setUpdated(boolean updated) {
        this.updated = updated;
    }

    public String getDisplayExpectedQty() {
        return displayExpectedQty;
    }

    public void setDisplayExpectedQty(String displayExpectedQty) {
        this.displayExpectedQty = displayExpectedQty;
    }
}