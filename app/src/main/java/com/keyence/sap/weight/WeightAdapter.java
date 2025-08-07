package com.keyence.sap.weight;

import android.content.Context;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.keyence.sap.R;

import java.util.List;
import java.util.Locale;

public class WeightAdapter extends ArrayAdapter<WeightBoxModel> {

    private final Context context;
    private final List<WeightBoxModel> items;
    public WeightAdapter(Context context, List<WeightBoxModel> items) {
        super(context, R.layout.item_box, items);
        this.context = context;
        this.items = items;
    }

    @NonNull
    @Override
    public View getView(int position, View convertView, @NonNull ViewGroup parent) {
        View row = convertView;

        if (row == null) {
            LayoutInflater inflater = LayoutInflater.from(context);
            row = inflater.inflate(R.layout.item_box, parent, false);
        }

        WeightBoxModel model = items.get(position);
        WeightActivity.BoxItem box = model.boxItem;

        TextView tvBoxNumber = row.findViewById(R.id.textViewBoxNumber);
        TextView tvBoxCode = row.findViewById(R.id.textViewBoxCode);
        TextView tvBoxDescription = row.findViewById(R.id.textViewBoxDescription);
        TextView tvBoxWeight = row.findViewById(R.id.textViewBoxWeight);
        TextView tvOrderItem = row.findViewById(R.id.tagProItem);

        tvBoxNumber.setText(String.format(Locale.getDefault(), "Box %s", box.boxNumber));
        tvBoxCode.setText(box.materialCode);
        tvOrderItem.setText(box.itemNoItem);

        tvBoxDescription.setText(model.getDes());
        String boxWeight = model.getBoxWeight();
        if (boxWeight == null) {
            boxWeight = "";
        }
        String boxWeightUnit = model.getBoxWeightUnit();
        if (boxWeightUnit == null) {
            boxWeightUnit = "KG";
        }

        tvBoxWeight.setText(String.format("%s %s", boxWeight, boxWeightUnit));

        int backgroundResId = getBackgroundResId(model);

        row.setBackgroundResource(backgroundResId);

        return row;
    }

    private static int getBackgroundResId(WeightBoxModel model) {
        String status = model.getStatus();
        if (status == null) {
            status = "";
        }
        // Set background based on status and weight range
        int backgroundResId = R.drawable.custom_lv;

        if ("2".equals(status)) {
            if (model.isOutOfRange()) {
                backgroundResId = R.drawable.custom_lv_warning;  // weight out of range: warning bg
            } else {
                backgroundResId = R.drawable.custom_lv_done;     // weight OK: done green bg
            }
        } else if ("1".equals(status)) {
            backgroundResId = R.drawable.custom_lv_scan;
        }
        return backgroundResId;
    }
}