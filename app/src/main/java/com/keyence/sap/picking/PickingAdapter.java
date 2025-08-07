package com.keyence.sap.picking;

import android.widget.ArrayAdapter;

import java.util.List;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.keyence.sap.R;

public class PickingAdapter extends ArrayAdapter<PickingModel> {
    private final Context context;
    private final List<PickingModel> items;
    private int highlightedPosition = -1;
    private String currentBoxNo;

    public PickingAdapter(Context context, List<PickingModel> items) {
        super(context, R.layout.item_order, items);
        this.context = context;
        this.items = items;
    }

    public void  setCurrentBoxNo(String boxNo) {
        this.currentBoxNo =boxNo;
        notifyDataSetChanged();
    }
    @NonNull
    @Override
    public View getView(int position, View convertView, @NonNull ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.item_order, parent, false);
        }

        TextView lbItem = convertView.findViewById(R.id.lbItem);
        TextView lbMat = convertView.findViewById(R.id.lbMat);
        TextView lbBatchNo = convertView.findViewById(R.id.lbBatchNo);
        TextView lbDes = convertView.findViewById(R.id.lbDes);
        TextView lbQty = convertView.findViewById(R.id.lbQty);
        TextView lbUnit = convertView.findViewById(R.id.lbUnit);
        TextView lbBoxNo = convertView.findViewById(R.id.lbBoxNo);

        PickingModel item = items.get(position);

        lbItem.setText(context.getString(R.string.label_item, position + 1));
        lbMat.setText(item.getMat());
        lbBatchNo.setText(item.getBatch());
        lbDes.setText(item.getDes());
        lbUnit.setText(getContext().getString(R.string.label_expected_qty, item.getExpectedQty()));
        lbBoxNo.setText(item.getBoxNo());

//        try {
//            int scannedQty = Integer.parseInt(item.getScan());
//            int expectedQty = Integer.parseInt(item.getExpectedQty());

//            if (position == highlightedPosition) {
//                convertView.setBackgroundResource(R.drawable.custom_lv_focus);
//            }
//            else if ("2".equals(item.getStatus())) {
//                // Completed items - GREEN (highest priority)
//                convertView.setBackgroundResource(R.drawable.custom_lv_done);
//            }
//            else if (scannedQty >= expectedQty) {
//                // Fully scanned but not marked complete - LIGHT GREEN
//                convertView.setBackgroundResource(R.drawable.custom_lv_scan_complete);
//            }
//            else if (!item.getBoxNo().isEmpty() && scannedQty > 0) {
//                // Items in box with some scans - BLUE
//                convertView.setBackgroundResource(R.drawable.custom_lv_box_assight);
//            }
//            else if (scannedQty > 0) {
//                // Partially scanned - YELLOW
//                convertView.setBackgroundResource(R.drawable.custom_lv_scan);
//            }
//            else {
//                // Not scanned - DEFAULT
//                convertView.setBackgroundResource(R.drawable.custom_lv);
//            }
//        } catch (NumberFormatException e) {
//            // Handle parse errors
//            convertView.setBackgroundResource(R.drawable.custom_lv);
//        }
//
//        return convertView;
//    }
        if (position == highlightedPosition) {
            convertView.setBackgroundResource(R.drawable.custom_lv_focus);
//        } else if ("2".equals(item.getStatus())) {
//            convertView.setBackgroundResource(R.drawable.custom_lv_done);
        } else if ("2".equals(item.getStatus()) && !item.getBoxNo().isEmpty()) {
            // Completed and assigned to a box -> Light BlueF
            convertView.setBackgroundResource(R.drawable.custom_lv_box_assight);
        } else if ("2".equals(item.getStatus())) {
            convertView.setBackgroundResource(R.drawable.custom_lv_done);
        } else if ("1".equals(item.getStatus())) {
            convertView.setBackgroundResource(R.drawable.custom_lv_scan);
        } else {
            convertView.setBackgroundResource(R.drawable.custom_lv);
        }
        return convertView;
    }

    public void setHighlightedPosition(int position) {
        this.highlightedPosition = position;
        notifyDataSetChanged();
    }
    public void updateData(List<PickingModel> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }
    public void clearHighlight() {
        this.highlightedPosition = -1;
        notifyDataSetChanged();
    }

}
