package com.keyence.ncp.picking;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.Settings;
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
    // This method is called when the activity starts.
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // This tells Android to use activity_picking_scan.xml as the layout for this screen.
        setContentView(R.layout.activity_picking_scan);
        // it receives data from the previous screen via Intent
        Intent intent = getIntent();
        _user_data = intent.getStringExtra("USER");
        _Track_data = intent.getStringExtra("TRACK");
        _Order_data = intent.getStringExtra("ORDER_DATA");
        _Chanel_data = intent.getStringExtra("CHANEL");
        // finds each UI element (like TextViews, EditTexts, ListView) in the layout file activity_picking_scan.xml.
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
        // creates a log file with a name based on the device name and date
        LOG_FILE = Settings.Global.getString(getContentResolver(), Settings.Global.DEVICE_NAME) + "_" + getDateName() + "_P.csv";
        IniLogFile(); // This file stores the scanned results.

        // This lets the activity respond when the user scans or presses Enter in the input fields.
        _Mat.setOnKeyListener(this);
        _Batch.setOnKeyListener(this);
        _Qty.setOnKeyListener(this);

        _Mat.requestFocus(); // move focus on _Mat field

    }
    @Override
    public void onBackPressed()
    {
        Intent intent = new Intent();
        setResult(RESULT_OK,intent);
        finish();
    }

    // show list with custom background color
    private void ShowItemList(List<PickingModel> everyItem) {
        // This sets a custom ArrayAdapter to the ListView. It uses the built-in layout simple_list_item_1.
        lv_itemList.setAdapter(new ArrayAdapter<PickingModel>(this, android.R.layout.simple_list_item_1, everyItem) {
            @Override
            // Overrides getView to customize how each row looks based on item status.
            public View getView(int position, View convertView, ViewGroup parent) {
                // Gets the default view (a TextView in this case).
                View row = super.getView(position, convertView, parent);
                // Changes the background of each row based on the status field:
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
                return row; // Returns the customized row for each list item.
            }
        });

    }

    // Scroll list to the item with matching Mat
    // Scrolls the ListView to the item whose material code (Mat) matches the one scanned.
    private void SetPositionItemList(List<PickingModel> everyItem,String Mat) {
        // Used to track the current index.
        int latest_item = 0;
        // Loops through the list.
        for (PickingModel pickingModel : everyItem) {
            // Gets the material code of the current item.
            String chk_item = pickingModel.getMat();
            // If it matches the scanned material, scroll the list to that item and return.
            if (chk_item.equals(Mat)){
                lv_itemList.setSelection(latest_item);
                return;
            }
            // If not matched yet, increase the index and continue.
            latest_item = latest_item+1;
        }
    }
    // This is an overridden method from the View.OnKeyListener interface.
    // It listens for key events on a view (like pressing ENTER on a field).
    // v is the view where the event happened.
    // keyCode is the code of the key that was pressed.
    // event is the actual key event.
    @Override
    public boolean onKey(View v, int keyCode, KeyEvent event) {

        if(event.getKeyCode() == KeyEvent.KEYCODE_ENTER) { // This checks if the ENTER key was pressed.

            if(event.getAction() == KeyEvent.ACTION_DOWN) return true; // Ignores the "key down" event and waits for "key up" (the release).
            // Confirms that the event came from _Mat (material input) and it has text.
            if(v.equals(_Mat) && _Mat.length() > 0) {
                // Splits input text into parts (e.g., #M123#B456 becomes ["", "M123", "B456"]).
                String[] Mat_Split = _Mat.getText().toString().split("#");
                // If it has 4 parts or more
                if (Mat_Split.length > 3){
                    // Fetches matching material from the DB using data from the scanned input.
                    PickingModelList = pickingDB.getPickingModelWithTrackOrderChannelMat(_Track_data,_Order_data,_Chanel_data,Mat_Split[1].substring(1));
                    // If find the material
                    if (PickingModelList.size() != 0){
                        // Compares total quantity to scanned quantity. If equal, it's completed.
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
                            // Sets values and moves focus to quantity field.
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
                    PickingModelList = pickingDB.getPickingModelWithTrackOrderChannelMat(_Track_data,_Order_data,_Chanel_data,_Mat.getText().toString());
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
            // If focus is on _Batch and it's not empty
            else if(v.equals(_Batch) && _Batch.length() > 0) {
                _Qty.requestFocus(); // Move focus to quantity field.
            }
            // If focus is on _Qty and it's not empty
            else if(v.equals(_Qty) && _Qty.length() > 0) {
                // Calculate new scan value
                String new_scan = PickingModelList.get(0).getScan();
                new_scan = String.valueOf(Integer.parseInt(new_scan) + Integer.parseInt(_Qty.getText().toString()));
                // Check if over scanned
                if (Integer.parseInt(new_scan) > Integer.parseInt(PickingModelList.get(0).getQty())){
                    try {
                        notifyNG();
                    } catch (InterruptedException e) {
                        throw new RuntimeException(e);
                    }
                    final Toast toast =   Toast.makeText(PickingScanActivity.this, "Over Qty", Toast.LENGTH_SHORT);
                    toast.show();
                    _Qty.selectAll();
                }else { // Else, log the scan and update database
                    TagToLogFile(PickingModelList.get(0).getUnit());
                    // Save to a log file.
                    if (new_scan.equals(PickingModelList.get(0).getQty())){
                        PickingModelList = pickingDB.updateScanQty(_Track_data,_Order_data,_Chanel_data,_Mat.getText().toString(),new_scan,"2");
                    }else {
                        PickingModelList = pickingDB.updateScanQty(_Track_data,_Order_data,_Chanel_data,_Mat.getText().toString(),new_scan,"1");
                    }
                    // Refresh the item list
                    PickingModelList = pickingDB.getEveryTrack();
                    int ALL_MASTER = PickingModelList.size();
                    ShowItemList(PickingModelList);
                    SetPositionItemList(PickingModelList,_Mat.getText().toString());

                    try {
                        notifyOK(); // Notify OK (green lights, buzzer, vibration)
                    }
                    catch (InterruptedException e) {
                        throw new RuntimeException(e);
                    }
                    // Check if all items are done
                    PickingModelList = pickingDB.getAllStatusDone();
                    int Current_Done = PickingModelList.size();
                    if(ALL_MASTER == Current_Done){
                        DialogInterface.OnClickListener dialogClickListener = new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                switch (which){
                                    case DialogInterface.BUTTON_POSITIVE:
                                        Intent intent = new Intent();
                                        setResult(RESULT_OK,intent);
                                        finish();
                                        break;

                                }
                            }
                        };
                        AlertDialog.Builder builder = new AlertDialog.Builder(this);
                        builder.setMessage("Finished This Track").setPositiveButton("OK", dialogClickListener).show();
                    }

                    // Clear fields and go back to _Mat
                    _Mat.setText("");
                    _Batch.setText("");
                    _Qty.setText("");
                    _Mat.requestFocus();
                }

            }
            return true; // End of ENTER key handling

        }

        else return false; // If another key (not ENTER)

    }
    private static String getTimeStamp(){
        final Date date = new Date(System.currentTimeMillis());
        return new SimpleDateFormat("yyyy/MM/dd,HH:mm:ss", Locale.US).format(date);
    }
    private static String getDateName(){
        final Date date = new Date(System.currentTimeMillis());
        return new SimpleDateFormat("yyyyMMdd", Locale.US).format(date);
    }

    // Create Log Entry
    // This method collects data from the screen and creates a CSV-style log line
    private void TagToLogFile(String _Unit_Data) {
        // Builds the log entry string.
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

    // Save to File
    private void writeToLogFile(String data) {
        File file = new File(getExternalFilesDir(null),LOG_FILE);
        try {
            // Opens the file in append mode.
            BufferedWriter bufferedWriter = new BufferedWriter(
                    new OutputStreamWriter(
                            new FileOutputStream(file,true), // `true` appends to the file
                            StandardCharsets.UTF_8)
            );
            bufferedWriter.write(data); // Writes the data.
            bufferedWriter.flush();
            bufferedWriter.close();
        }
        catch (Exception e) {
            e.printStackTrace();
        }
    }

    // Create Log File with Header
    private void IniLogFile() {

        File file = new File(getExternalFilesDir(null),LOG_FILE);
        // Checks if the log file already exists, If not, it creates one and writes the CSV header
        if (!file.exists()){
            try {
                // Writes column names as the first row (for Excel-friendly logs).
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
