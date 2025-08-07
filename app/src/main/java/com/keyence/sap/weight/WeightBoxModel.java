package com.keyence.sap.weight;

import java.io.Serializable;

public class WeightBoxModel implements Serializable {
    public WeightActivity.BoxItem boxItem;
    public String description = "";
    public String weight = "";
    public String unit = "KG";
    public String status = "0"; // 0 = default, 1 = in progress, 2 = done
    public boolean outOfRange = false;
    public boolean override;

    public WeightBoxModel(WeightActivity.BoxItem boxItem) {
        this.boxItem = boxItem;
    }
    public String getDes() {
        return description;
    }

    public String getBoxWeight() {
        return weight;
    }

    public String getBoxWeightUnit() {
        return unit;
    }

    public String getStatus() {
        return status;
    }

    public boolean isOutOfRange() {
        return outOfRange;
    }

}
