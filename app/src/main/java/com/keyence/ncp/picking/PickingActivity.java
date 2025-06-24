package com.keyence.ncp.picking;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.View;
import android.widget.EditText;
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
import com.keyence.ncp.weight.WeightActivity;
import com.keyence.ncp.weight.WeightScanActivity;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class PickingActivity  extends AppCompatActivity implements View.OnKeyListener {
    private String LOG_FILE = "";
    private Notification _notification;
    private Vibrator _vibrator;
    private String _user_data = "";
    TextView _lblUser;
    EditText _Track,_Invoice;
    TextView _resultView;
    String _Track_data,_Order_data,_Chanel_data;
    @Override
//    this make screen open
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_picking); // sets the screen layout

        Intent intent = getIntent();
        // Receives the username from the previous screen
        _user_data = intent.getStringExtra("USER");

        // Finds the view on screen and links them to variables
        _lblUser = findViewById(R.id.lblUser); // shows user
        _Track  = findViewById(R.id.tagTrack); // Track input field
        _Invoice  = findViewById(R.id.tagQR); // Invoice (QR code) input
        _resultView = findViewById(R.id.resultView); // To show OK/NG

        _lblUser.setText(_user_data);

        LOG_FILE = Settings.Global.getString(getContentResolver(), Settings.Global.DEVICE_NAME) + "_" + getDateName() + "_P.csv";

        _notification = Notification.createNotification(getApplicationContext());
        _vibrator  = (Vibrator) getSystemService(VIBRATOR_SERVICE);

        _resultView.setVisibility(View.INVISIBLE); // Hides the result message

        // sets up the screen to listen to keyboard input from the two fields
        _Track.setOnKeyListener(this);
        _Invoice.setOnKeyListener(this);

        // Focuses the cursor on the Track field
        _Track.requestFocus();

    }
    @Override
    public void onBackPressed()
    {
        Intent intent = new Intent();
        setResult(RESULT_OK,intent);
        finish();
    }
    @Override
    // This method handles key events (e.g., pressing Enter) for a view, part of the View.OnKeyListener interface
    public boolean onKey(View v, int keyCode, KeyEvent event) {
        // Checks if the key event is a key press (ACTION_DOWN) and not a key release (ACTION_UP).
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            // check if, _resultView (e.g., a TextView showing scan result) is visible, then OK
            if (_resultView.getVisibility() == View.VISIBLE && _resultView.getText().toString().equals("OK")) {
                _Track.setText(""); // Clears the text in _Track
                _Invoice.setText(""); // Clears the text in _Invoice
                _resultView.setText(""); // Clears the text in _resultView
                _resultView.setVisibility(View.INVISIBLE); // Hides the _resultView
                _Track.requestFocus(); // Sets focus back to _Track input field for user to start scanning a new track.
                // Prepares to start a new activity (PickingScanActivity).
                Intent intent = new Intent(this, PickingScanActivity.class);
                // Passes user-related data through the Intent using putExtra().
                intent.putExtra("USER", _user_data);
                intent.putExtra("TRACK", _Track_data);
                intent.putExtra("ORDER_DATA", _Order_data);
                intent.putExtra("CHANEL", _Chanel_data);
//                startActivityForResult(intent,2);
                startActivity(intent); // Starts the activity (PickingScanActivity).
                return true; // Returns true to indicate the key event was handled.
                // Checks if _resultView is visible and shows "NG" (meaning an error or invalid input).
            } else if (_resultView.getVisibility() == View.VISIBLE && _resultView.getText().toString().equals("NG")) {

                _resultView.setText(""); // Clears _resultView
                _resultView.setVisibility(View.INVISIBLE); // hides the _resultView.
                _Invoice.requestFocus(); // focus on _Invoice field
                _Invoice.selectAll(); // Selects all text in _Invoice, so the user can easily retype or scan again.
                return true; // Returns true to indicate the key event was handled.

            }
        }
        if(event.getKeyCode() == KeyEvent.KEYCODE_ENTER)         {

            if(event.getAction() == KeyEvent.ACTION_DOWN) return true;
            // this code run when user press enter
            if(v.equals(_Track) && _Track.length() > 0) {
                // check if the track has been used before
                if (ChkTrackDup(_Track.getText().toString())){ // if had been use show user to know
                    final Toast toast =   Toast.makeText(PickingActivity.this, "Already did this track", Toast.LENGTH_SHORT);
                    toast.show();
                    _Track.selectAll();
                }else {
                    // if new move focus on invoice (QR code)
                    _Invoice.requestFocus();
                }
            }
            // when user press enter in the Invoice field
            else if(v.equals(_Invoice) && _Invoice.length() > 0) {
                // Splits the QR text by | (pipe) into parts
                String[] split_inv = _Invoice.getText().toString().split("\\|");
                // check if it has at least 4 steps
                if (split_inv.length < 4){
                    // if not show error that it wrong code
                    final Toast toast =   Toast.makeText(PickingActivity.this, "Wrong QR Code format", Toast.LENGTH_SHORT);
                    toast.show();
                    _Invoice.requestFocus(); // move focus to invoice
                    _Invoice.selectAll(); // select all to be able to delete
                }else {
                    // get important info from QR
                    _Track_data = split_inv[0];
                    _Order_data = split_inv[1];
                    _Chanel_data = split_inv[2];
                    // then compares the QR's track to what the user typed
                    try {
                        // if match
                        if (_Track.getText().toString().equals(_Track_data)){
                            // call this function
                            loadPickingScanMaster();
                            // and show OK
                            notifyOK();
                        }else {
                            // if not show NG
                            notifyNG();
                        }
                    } catch (InterruptedException e) {
                        throw new RuntimeException(e);
                    }
                }
            }
            return true;
        }
        else return false;
    }
    private static String getDateName(){
        final Date date = new Date(System.currentTimeMillis());
        return new SimpleDateFormat("yyyyMMdd", Locale.US).format(date);
    }

    // this saves the order into a database
    private void loadPickingScanMaster() {
        // read _invoice  EditText filed, convert to string and splits it by |, results is an array split_inv
        String[] split_inv = _Invoice.getText().toString().split("\\|");
        // create an instance of PickingDB (custom class)
        PickingDB pickingDB = new PickingDB(this);
        // clear any existing picking data
        pickingDB.Clear();
        // Initializes MasterPickingDB to fetch master data
        MasterPickingDB masterPickingDB = new MasterPickingDB(this);

        // Initializes a list to hold master picking models
        List<MasterPickingModel> masterPickingModelList = new ArrayList<>();
        // declares a PickingModel object
        PickingModel pickingModel = null;
//                            track;order;channel;mat;des;qty;unit;scan;
        // Iterates through split_inv starting at index 3 (presumably because the first 3 are metadata like track, order, and channel).
        for (int i = 3;i<split_inv.length;i++ ) {
            try {
                if (split_inv[i].isEmpty()) continue;

                String[] parts = split_inv[i].split("#");
                String matCode = parts[0]; // Material code
                String qty = parts[1]; // Quantity
                String unit = parts[2]; // Unit

                masterPickingModelList = masterPickingDB.getMasterModelWithMat(matCode);
                String description;
                if (masterPickingModelList.size() != 0) {
                    description = masterPickingModelList.get(0).getDes();
                } else {
                    description = "Don't have in master file";
                }

                // Create picking model (no grouping)
                pickingModel = new PickingModel(
                        _Track_data,
                        _Order_data,
                        _Chanel_data,
                        matCode,
                        description,
                        qty,
                        unit,
                        "0",  // scan default
                        "0"   // status default
                );

                boolean success = pickingDB.addOne(pickingModel);

            } catch (Exception e) {
                Toast.makeText(PickingActivity.this, "Error adding picking master", Toast.LENGTH_SHORT).show();
            }
        }
        // Points to a log file stored in the app's external file directory
        File logfile = new File(getExternalFilesDir(null) ,LOG_FILE);
        // if the log file exists, proceed to read it
        if (logfile.exists()) {
            // prepares to read the log file using a BufferedReader
            try {
                BufferedReader bufferedReader = new BufferedReader(
                        new InputStreamReader(new FileInputStream(logfile),
                                StandardCharsets.UTF_8)
                );
                // Loop though each line in the file
                String ArrayData;
                while ((ArrayData = bufferedReader.readLine()) != null) {
                    // splits each line by comma into an array
                    String[] DataRead = ArrayData.split(",");
                    // proceeds only if the line has exactly 12 elements
                    if (DataRead.length == 12) {

                        List<PickingModel> returnList = new ArrayList<>();
//                      "Date,Time,HHName,Operator ID,Chanel,Track ID,Invoice,Material Code,Material Description,Batch,Quantity,Unit";
                        String data1 = DataRead[5]; // Track ID
                        String data2 = DataRead[6]; // invoice
                        String data3 = DataRead[4]; // channel
                        String data4 = DataRead[7]; // mat. code
                        String data5 = DataRead[10]; // Quantity
                        // Gets matching picking data from the DB based on the keys.
                        returnList = pickingDB.getPickingModelWithTrackOrderChannelMat(data1, data2,data3,data4);
                        // Adds the scanned quantity (data5) to the existing scan total
                        if (returnList.size() != 0){
                            String new_scan = returnList.get(0).getScan();
                            new_scan = String.valueOf(Integer.parseInt(new_scan) + Integer.parseInt(data5));
                            // If the total scan matches the required quantity, update with status "2" (complete).
                            if (new_scan.equals(returnList.get(0).getQty())){
                                returnList = pickingDB.updateScanQty(data1, data2,data3,data4,new_scan,"2");
                                // Otherwise, update with status "1" (partial)
                            }else {
                                returnList = pickingDB.updateScanQty(data1, data2,data3,data4,new_scan,"1");
                            }
                        }

                    }

                }
                bufferedReader.close(); // Closes the file reader
                // Catches and prints any exceptions during file read and processing
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

    }

    // This is a private method that checks if a specific track ID (data) already exists in a log file.
    // Returns true if a duplicate is found, false otherwise.
    private boolean ChkTrackDup(String data) {
        // Creates a reference to the log file located in the app's external storage directory.
        File file = new File(getExternalFilesDir(null),LOG_FILE);
        // If the file doesn't exist, there can't be any duplicate, so it returns false.
        if (file.exists() == false){
            return false;
        }
        // Opens the file using a BufferedReader to read its content line by line in UTF-8 encoding.
        try {
            BufferedReader bufferedReader  = new BufferedReader (
                    new InputStreamReader(new FileInputStream(file),
                            StandardCharsets.UTF_8)
            );
            // Reads each line from the file one at a time.
            String ArrayData ;
            while ((ArrayData = bufferedReader.readLine()) != null){
                // Splits the line into fields based on commas (,), assuming CSV format.
                String[] DataRead= ArrayData.split(",");
                // Compares the data input to the 6th column (index 5) of the current line, which represents the track ID.
                try {
                    // If it matches, it closes the reader and returns true — indicating a duplicate
                    if (data.equals(DataRead[5])){
                        bufferedReader.close();
                        return true;
                    }
                }
                // If something goes wrong while reading/parsing a line, it
                catch (Exception e){
                    bufferedReader.close(); // Closes the reader
                    // Shows a toast message with the error
                    Toast.makeText(PickingActivity.this, "Error reading log file", Toast.LENGTH_SHORT).show();
                    return true; // Returns true — assuming a duplicate or an unrecoverable issue.
                }
            }
            // If the entire file is read without finding a match.
            bufferedReader.close(); // the reader is closed
            return false; // false is returned (no duplicate found)
            // Catches any error that occurs while opening or reading the file.
        } catch (Exception e) {
            e.printStackTrace(); // Prints the error stack trace
            return false; // returns false.
        }
    }
    private void notifyOK() throws InterruptedException {

        _resultView.setBackgroundColor(Color.BLUE);
        _resultView.setVisibility(View.VISIBLE);
        _resultView.setText("OK");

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

        _resultView.setBackgroundColor(Color.RED);
        _resultView.setVisibility(View.VISIBLE);
        _resultView.setText("NG");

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