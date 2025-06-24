package com.keyence.ncp.picking;

public class PickingModel {
    private String track;
    private String order;
    private String channel;
    private String mat;
    private String des;
    private String qty;
    private String unit;
    private String scan;
    private String status;
    private int rowId;



    public PickingModel(String track, String order, String channel, String mat, String des, String qty, String unit, String scan, String status) {
        this.track = track;
        this.order = order;
        this.channel = channel;
        this.mat = mat;
        this.des = des;
        this.qty = qty;
        this.unit = unit;
        this.scan = scan;
        this.status = status;
    }
    @Override
    public String toString() {
        return  "Item : " + mat + "\n" +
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
}