package com.keyence.ncp.picking;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.Settings;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.keyence.autoid.sdk.notification.Notification;
import com.keyence.ncp.MenuActivity;
import com.keyence.ncp.R;
import com.keyence.ncp.master.MasterPickingDB;
import com.keyence.ncp.master.MasterPickingModel;
import com.keyence.ncp.master.MasterWeightDB;
import com.keyence.ncp.master.MasterWeightModel;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class PickingScanActivity  extends AppCompatActivity implements View.OnKeyListener {

    private String LOG_FILE = "";
    private Notification _notification;
    private Vibrator _vibrator;
    private String _user_data = "";
    TextView _lblUser,_lblOrder,_lblChanel,_lblTrack,_lblDes; // UI components.
    EditText _Mat,_Batch,_Qty; // UI components.
    String _Track_data,_Order_data,_Chanel_data;
    ListView lv_itemList ;
    PickingDB pickingDB; // local database handler.
    List<PickingModel> PickingModelList = new ArrayList<>(); // holds the current items being scanned.

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_picking_scan);

        Intent intent = getIntent();
        _user_data = intent.getStringExtra("USER");
        _Track_data = intent.getStringExtra("TRACK");
        _Order_data = intent.getStringExtra("ORDER_DATA");
        _Chanel_data = intent.getStringExtra("CHANEL");

        _lblUser = findViewById(R.id.lblUser); // find element
        _lblUser.setText(_user_data); // receive to display
        _lblOrder = findViewById(R.id.lblOrder2); // find element
        _lblOrder.setText(_Order_data); // receive to display
        _lblChanel = findViewById(R.id.lblChannel2); // find element
        _lblChanel.setText(_Chanel_data); // receive to display
        _lblTrack  = findViewById(R.id.lblTrack2); // find element
        _lblTrack.setText(_Track_data); // receive to display
        _lblDes = findViewById(R.id.lblDes); // find element
        _lblDes.setText("");
        _Mat  = findViewById(R.id.tagMat); // find element
        _Batch  = findViewById(R.id.tagBatch); //  find element
        _Qty = findViewById(R.id.tagQty); // find element
        lv_itemList = findViewById(R.id.lv_itemList); // find element

        _notification = Notification.createNotification(getApplicationContext());
        _vibrator  = (Vibrator) getSystemService(VIBRATOR_SERVICE);
        // It loads the list of picking items from the local database (PickingDB)
        pickingDB = new PickingDB(this);
        PickingModelList = pickingDB.getEveryTrack();
        ShowItemList(PickingModelList); // then shows them in the ListView.

        LOG_FILE = Settings.Global.getString(getContentResolver(), Settings.Global.DEVICE_NAME) + "_" + getDateName() + "_P.csv";
        IniLogFile();

        _Mat.setOnKeyListener(this);
        _Batch.setOnKeyListener(this);
        _Qty.setOnKeyListener(this);

        _Mat.requestFocus();

    }
    @Override
    public void onBackPressed()
    {
        Intent intent = new Intent();
        setResult(RESULT_OK,intent);
        finish();
    }

    private void ShowItemList(List<PickingModel> everyItem) {
        lv_itemList.setAdapter(new ArrayAdapter<PickingModel>(this, android.R.layout.simple_list_item_1, everyItem) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View row = super.getView(position, convertView, parent);
                if(getItem(position).getStatus().equals("2"))
                {
                    // "2" = completed (green or other color),
                    row.setBackgroundResource(R.drawable.custom_lv_done); // color for done

                } else if(getItem(position).getStatus().equals("1")) // "1" = scanned but not done,
                {
                    row.setBackgroundResource(R.drawable.custom_lv_scan); // color for in progress
                } else // other = normal.
                {
                    row.setBackgroundResource(R.drawable.custom_lv); // default color
                }
                return row;
            }
        });

    }

    private void SetPositionItemList(List<PickingModel> everyItem,String Mat) {
        int latest_item = 0;
        for (PickingModel pickingModel : everyItem) {
            if (pickingModel.getMat().equals(Mat)) {
                lv_itemList.setSelection(latest_item);
                return;
            }
            latest_item++;
        }
    }

    @Override
    public boolean onKey(View v, int keyCode, KeyEvent event) {
        if(event.getKeyCode() == KeyEvent.KEYCODE_ENTER) {
            if(event.getAction() == KeyEvent.ACTION_DOWN) return true;
            if(v.equals(_Mat) && _Mat.length() > 0) {
                String[] Mat_Split = _Mat.getText().toString().split("#");
                if (Mat_Split.length > 3){
                    PickingModelList = pickingDB.getFirstNotDonePickingModel(_Track_data,_Order_data,_Chanel_data,Mat_Split[1].substring(1));
                    if (PickingModelList.size() != 0) {
                        if (PickingModelList.get(0).getQty().equals(PickingModelList.get(0).getScan())){
                            // Notify NG and show toast
                            try {
                                notifyNG();
                            } catch (InterruptedException e) {
                                throw new RuntimeException(e);
                            }
                            final Toast toast =   Toast.makeText(PickingScanActivity.this, "This Mat was completed", Toast.LENGTH_SHORT);
                            toast.show();
                            _Mat.selectAll();
                        }else {
                            _Mat.setText(Mat_Split[1].substring(1));
                            _Batch.setText(Mat_Split[2].substring(1));
                            _lblDes.setText(PickingModelList.get(0).getDes());
                            _Qty.requestFocus();
                            _Qty.selectAll();
                        }
                    }
                    else { // If material not found
                        try {
                            notifyNG();
                        } catch (InterruptedException e) {
                            throw new RuntimeException(e);
                        }
                        final Toast toast =   Toast.makeText(PickingScanActivity.this, "Cannot find this mat", Toast.LENGTH_SHORT);
                        toast.show();
                        _Mat.selectAll();
                    }
                }else { // If scan does not use # split
                    PickingModelList = pickingDB.getFirstNotDonePickingModel(_Track_data,_Order_data,_Chanel_data,_Mat.getText().toString());
                    if (PickingModelList.size() != 0){
                        if (PickingModelList.get(0).getQty().equals(PickingModelList.get(0).getScan())){
                            try {
                                notifyNG();
                            } catch (InterruptedException e) {
                                throw new RuntimeException(e);
                            }
                            final Toast toast =   Toast.makeText(PickingScanActivity.this, "This Mat was completed", Toast.LENGTH_SHORT);
                            toast.show();
                            _Mat.selectAll();
                        }else {
                            _lblDes.setText(PickingModelList.get(0).getDes());
                            _Batch.requestFocus();
                        }
                    }
                    else {
                        try {
                            notifyNG();
                        } catch (InterruptedException e) {
                            throw new RuntimeException(e);
                        }
                        final Toast toast =   Toast.makeText(PickingScanActivity.this, "Cannot find this mat", Toast.LENGTH_SHORT);
                        toast.show();
                        _Mat.selectAll();
                    }
                }

            }
            else if(v.equals(_Batch) && _Batch.length() > 0) {
                _Qty.requestFocus();
            }
            else if(v.equals(_Qty) && _Qty.length() > 0) {
                String new_scan = String.valueOf(Integer.parseInt(PickingModelList.get(0).getScan()) + Integer.parseInt(_Qty.getText().toString()));
                if (Integer.parseInt(new_scan) > Integer.parseInt(PickingModelList.get(0).getQty())) {
                    try {
                        notifyNG();
                    } catch (InterruptedException e) {
                        throw new RuntimeException(e);
                    }
                    Toast.makeText(PickingScanActivity.this, "Over Qty", Toast.LENGTH_SHORT).show();
                    _Qty.selectAll();
                } else {
                    TagToLogFile(PickingModelList.get(0).getUnit());

                    if (new_scan.equals(PickingModelList.get(0).getQty())) {
                        PickingModelList = pickingDB.updateScanQty(_Track_data, _Order_data, _Chanel_data, _Mat.getText().toString(), new_scan, "2");
                    } else {
                        PickingModelList = pickingDB.updateScanQty(_Track_data, _Order_data, _Chanel_data, _Mat.getText().toString(), new_scan, "1");
                    }

                    PickingModelList = pickingDB.getEveryTrack();
                    int ALL_MASTER = PickingModelList.size();
                    ShowItemList(PickingModelList);
                    SetPositionItemList(PickingModelList, _Mat.getText().toString());

                    try {
                        notifyOK();
                    } catch (InterruptedException e) {
                        throw new RuntimeException(e);
                    }

                    // Check finished
                    int Current_Done = 0;
                    for (PickingModel item : PickingModelList) {
                        if ("2".equals(item.getStatus())) {
                            Current_Done++;
                        }
                    }

                    if (ALL_MASTER == Current_Done) {
                        new AlertDialog.Builder(this)
                                .setMessage("Finished This Track")
                                .setPositiveButton("OK", (dialog, which) -> {
                                    Intent intent = new Intent();
                                    setResult(RESULT_OK, intent);
                                    finish();
                                }).show();
                    }

                    _Mat.setText("");
                    _Batch.setText("");
                    _Qty.setText("");
                    _Mat.requestFocus();
                }
            }
            return true;
        }
        else return false;
    }
    private static String getTimeStamp(){
        final Date date = new Date(System.currentTimeMillis());
        return new SimpleDateFormat("yyyy/MM/dd,HH:mm:ss", Locale.US).format(date);
    }
    private static String getDateName(){
        final Date date = new Date(System.currentTimeMillis());
        return new SimpleDateFormat("yyyyMMdd", Locale.US).format(date);
    }

    private void TagToLogFile(String _Unit_Data) {
        StringBuilder data = new StringBuilder();
        data.append(getTimeStamp()); // // Timestamp
        data.append(",").append(Settings.Global.getString(getContentResolver(), Settings.Global.DEVICE_NAME)); // Device name
        data.append(",").append(_lblUser.getText().toString()); // Operator/user
        data.append(",").append(_Chanel_data); // Channel
        data.append(",").append(_Track_data); // Track ID
        data.append(",").append(_Order_data); // Invoice/order
        data.append(",").append(_Mat.getText().toString()); // Material code
        data.append(",").append(_lblDes.getText().toString()); // Material description
        data.append(",").append(_Batch.getText().toString()); // Batch
        data.append(",").append(_Qty.getText().toString()); // Quantity
        data.append(",").append(_Unit_Data); // Unit (KG, G, etc.)
        writeToLogFile(data + "\n"); // Calls writeToLogFile() to actually save this string into the log file.
    }

    private void writeToLogFile(String data) {
        File file = new File(getExternalFilesDir(null),LOG_FILE);
        try {
            BufferedWriter bufferedWriter = new BufferedWriter(
                    new OutputStreamWriter(
                            new FileOutputStream(file,true),
                            StandardCharsets.UTF_8)
            );
            bufferedWriter.write(data);
            bufferedWriter.flush();
            bufferedWriter.close();
        }
        catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void IniLogFile() {

        File file = new File(getExternalFilesDir(null),LOG_FILE);
        if (!file.exists()){
            try {
                BufferedWriter bufferedWriter = new BufferedWriter(
                        new OutputStreamWriter(
                                new FileOutputStream(file,true),
                                StandardCharsets.UTF_8)
                );
                StringBuilder data = new StringBuilder();
                data.append("Date,Time,HHName,Operator ID,Chanel,Track ID,Invoice,Material Code,Material Description,Batch,Quantity,Unit");
                bufferedWriter.write(data + "\n");
                bufferedWriter.flush();
                bufferedWriter.close();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

    }
    private void notifyOK() throws InterruptedException {

        _notification.startLed(Notification.Led.GREEN,50,50,3);
        _notification.startBuzzer(8,100,100,1);
        _vibrator.vibrate(VibrationEffect.createWaveform(new long[]{0,100, 100},-1));
        Thread.sleep(100);
        _notification.startBuzzer(11,100,100,1);
        _vibrator.vibrate(VibrationEffect.createWaveform(new long[]{0,100, 100},-1));
        Thread.sleep(100);
        _notification.startBuzzer(15,100,100,1);
        _vibrator.vibrate(VibrationEffect.createWaveform(new long[]{0,100, 100},-1));
    }
    private void notifyNG() throws InterruptedException {

        for (int i = 1;i<=10;i++){

            _notification.startLed(Notification.Led.RED,60,60,1);
            _notification.startBuzzer(7,60,60,1);
            _vibrator.vibrate(VibrationEffect.createWaveform(new long[]{0, 60},-1));
            Thread.sleep(60);
            _notification.startLed(Notification.Led.RED,60,60,1);
            _notification.startBuzzer(5,60,60,1);
            _vibrator.vibrate(VibrationEffect.createWaveform(new long[]{0, 60},-1));
            Thread.sleep(60);

        }


    }
}