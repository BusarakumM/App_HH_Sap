package com.keyence.ncp.weight;

import android.content.Context;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.keyence.ncp.R;
import com.keyence.ncp.master.MasterWeightModel;

import java.util.List;
import java.util.Locale;

public class WeightAdapter extends ArrayAdapter<MasterWeightModel> {

    private final Context context;
    private final List<MasterWeightModel> items;

    public WeightAdapter(Context context, List<MasterWeightModel> items) {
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

        MasterWeightModel model = items.get(position);

        TextView tvBoxNumber = row.findViewById(R.id.textViewBoxNumber);
        TextView tvBoxCode = row.findViewById(R.id.textViewBoxCode);
        TextView tvBoxDescription = row.findViewById(R.id.textViewBoxDescription);
        TextView tvBoxWeight = row.findViewById(R.id.textViewBoxWeight);

        tvBoxNumber.setText(String.format(Locale.getDefault(), "Box No %d", position + 1));
        tvBoxCode.setText(model.getBox_code());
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

        row.setBackgroundResource(backgroundResId);

        return row;
    }
}