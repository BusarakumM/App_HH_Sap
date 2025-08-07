package com.keyence.sap;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import com.keyence.sap.master.MasterPickingModel;

import java.util.ArrayList;

public class listviewAdapter extends BaseAdapter {

    public ArrayList<MasterPickingModel> itemList;
    Activity activity;

    public listviewAdapter(Activity activity, ArrayList<MasterPickingModel> itemList) {
        super();
        this.activity = activity;
        this.itemList = itemList;
    }

    @Override
    public int getCount() {
        return itemList.size();
    }

    @Override
    public Object getItem(int position) {
        return itemList.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    private class ViewHolder {
        TextView mMat;
        TextView mDes;
        TextView mUnit;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {

        ViewHolder holder;
        LayoutInflater inflater = activity.getLayoutInflater();

        if (convertView == null) {
            convertView = inflater.inflate(R.layout.listview_row, null);
            holder = new ViewHolder();
            holder.mMat = (TextView) convertView.findViewById(R.id.mat);
            holder.mDes = (TextView) convertView.findViewById(R.id.des);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        MasterPickingModel masterPickingModel = itemList.get(position);
        holder.mMat.setText(masterPickingModel.getEan().toString());
        holder.mDes.setText(masterPickingModel.getDes().toString());

        return convertView;
    }
}