package com.keyence.ncp.master;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.Objects;
public class MasterWeightModel {
    @Nullable
    private String box_code;
    @Nullable
    private String des;
    @Nullable
    private String boxTrack;
    private int boxNo;
    @Nullable
    private String boxScan;
    @Nullable
    private String boxWeight;
    @Nullable
    private String boxWeightUnit;
    @Nullable
    private String status;
    private Boolean isCompleted;
    private double expectedWeight;
    private boolean isOutOfRange = false;
    private double boxWeightBase;



    public MasterWeightModel(@Nullable String box_code, @Nullable String des, double expectedWeight,boolean isCompleted) {
        this.box_code = box_code;
        this.des = des;
        this.expectedWeight = expectedWeight;
        this.isCompleted = isCompleted;
    }

//    public MasterWeightModel(@NonNull String box_code, @NonNull String des, String boxTrack, int boxNo, String boxScan, String boxWeight, String boxWeightUnit, String status) {
//        this.box_code = box_code;
//        this.des = des;
//        this.boxTrack = boxTrack;
//        this.boxNo = boxNo;
//        this.boxScan = boxScan;
//        this.boxWeight = boxWeight;
//        this.boxWeightUnit = boxWeightUnit;
//        this.status = status;
//
//    }
    public double getBoxWeightBase() {
        return boxWeightBase;
}

    public void setBoxWeightBase(double boxWeightBase) {
        this.boxWeightBase = boxWeightBase;
    }

    public boolean isOutOfRange() {
        return isOutOfRange;
    }

    public void setOutOfRange(boolean outOfRange) {
        isOutOfRange = outOfRange;
    }

    public double getExpectedWeight() {
        return expectedWeight;
    }

    public void setExpectedWeight(double expectedWeight) {
        this.expectedWeight = expectedWeight;
    }

    public Boolean getIsCompleted() {
        return isCompleted;
    }
    public void setIsCompleted(boolean completed) {
        isCompleted = completed;
    }
    @Nullable
    public String getBoxTrack() {
        return boxTrack;
    }

    public void setBoxTrack(@Nullable String boxTrack) {
        this.boxTrack = boxTrack;
    }

    public int getBoxNo() {
        return boxNo;
    }

    public void setBoxNo(int boxNo) {
        this.boxNo = boxNo;
    }

    @Nullable
    public String getBoxScan() {
        return boxScan;
    }

    public void setBoxScan(@Nullable String boxScan) {
        this.boxScan = boxScan;
    }

    @Nullable
    public String getBoxWeight() {
        return boxWeight;
    }

    public void setBoxWeight(@Nullable String boxWeight) {
        this.boxWeight = boxWeight;
    }

    @Nullable
    public String getBoxWeightUnit() {
        return boxWeightUnit;
    }

    public void setBoxWeightUnit(@Nullable String boxWeightUnit) {
        this.boxWeightUnit = boxWeightUnit;
    }

    @Nullable
    public String getStatus() {
        return status;
    }

    public void setStatus(@Nullable String status) {
        this.status = status;
    }

    @Nullable
    public String getBox_code() {
        return box_code;
    }

    public void setBox_code(@Nullable String box_code) {
        this.box_code = box_code;
    }

    @Nullable
    public String getDes() {
        return des;
    }

    public void setDes(@Nullable String des) {
        this.des = des;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        MasterWeightModel that = (MasterWeightModel) o;
        return boxNo == that.boxNo && Objects.equals(box_code, that.box_code) && Objects.equals(des, that.des) && Objects.equals(boxTrack, that.boxTrack) && Objects.equals(boxScan, that.boxScan) && Objects.equals(boxWeight, that.boxWeight) && Objects.equals(boxWeightUnit, that.boxWeightUnit) && Objects.equals(status, that.status);
    }

    @Override
    public int hashCode() {
        return Objects.hash(box_code, des, boxTrack, boxNo, boxScan, boxWeight, boxWeightUnit, status);
    }

    @NonNull
    @Override
    public String toString() {
        return box_code + "," + des;
    }
}
