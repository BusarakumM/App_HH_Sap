package com.keyence.sap.picking;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.Settings;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.keyence.autoid.sdk.notification.Notification;
import com.keyence.sap.R;
import com.keyence.sap.master.MasterPickingDB;
import com.keyence.sap.master.MasterPickingModel;
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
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
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_picking);

        initIntent();
        initView();
        initDeviceInfo();
    }

    private void initIntent() {
        Intent intent = getIntent();
        _user_data = intent.getStringExtra("USER");
    }

    private void initView() {
        _lblUser = findViewById(R.id.lblUser);
        _Track = findViewById(R.id.tagTrack);
        _Invoice = findViewById(R.id.tagQR);
        _resultView = findViewById(R.id.resultView);

        _lblUser.setText(_user_data);
        _resultView.setVisibility(View.INVISIBLE);

        _Track.setOnKeyListener(this);
        _Invoice.setOnKeyListener(this);
        _Track.requestFocus();

    }

    private void initDeviceInfo() {
        LOG_FILE = Settings.Global.getString(getContentResolver(), Settings.Global.DEVICE_NAME) + "_" + getDateName() + "_P.csv";
        _notification = Notification.createNotification(getApplicationContext());
        _vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);
    }

    @Override
    public void onBackPressed()
    {
        Intent intent = new Intent();
        setResult(RESULT_OK,intent);
        finish();
    }

    @Override
    public boolean onKey(View v, int keyCode, KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            if (handleResultViewNavigation()) return true;
        }
        if (keyCode == KeyEvent.KEYCODE_ENTER && event.getAction() == KeyEvent.ACTION_UP) {
            return handleEnterKey(v);
        }
        return false;
    }

    private boolean handleResultViewNavigation() {
        if (_resultView.getVisibility() != View.VISIBLE) return false;

        if ("OK".equals(_resultView.getText().toString())) {
            clearFields();
            launchScanActivity();
            return true;
        } else if ("NG".equals(_resultView.getText().toString())) {
            _resultView.setText("");
            _resultView.setVisibility(View.INVISIBLE);
            _Invoice.requestFocus();
            _Invoice.selectAll();
            return true;
        }
        return false;
    }

    private void clearFields() {
        _Track.setText("");
        _Invoice.setText("");
        _resultView.setText("");
        _resultView.setVisibility(View.INVISIBLE);
        _Track.requestFocus();
    }

    private void launchScanActivity() {
        Intent intent = new Intent(this, PickingScanActivity.class);
        intent.putExtra("USER", _user_data);
        intent.putExtra("TRACK", _Track_data);
        intent.putExtra("ORDER_DATA", _Order_data);
        intent.putExtra("CHANEL", _Chanel_data);
        startActivity(intent);
    }

    private boolean handleEnterKey(View v) {
        if (v.equals(_Track) && _Track.length() > 0) {
            if (ChkTrackDup(_Track.getText().toString())) {
                Toast.makeText(this, "Already did this track", Toast.LENGTH_SHORT).show();
                _Track.selectAll();
            } else {
                _Invoice.requestFocus();
            }
        } else if (v.equals(_Invoice) && _Invoice.length() > 0) {
            processQRCode();
        }
        return true;
    }
    private void processQRCode() {
        String[] split_inv = _Invoice.getText().toString().split("\\|");
        if (split_inv.length < 4) {
            Toast.makeText(this, "Wrong QR Code format", Toast.LENGTH_SHORT).show();
            _Invoice.requestFocus();
            _Invoice.selectAll();
            return;
        }
        // Validate item segments
        for (int i = 3; i < split_inv.length; i++) {
            String[] parts = split_inv[i].split("#");
            if (parts.length < 6) {
                Toast.makeText(this, "Invalid item format at position " + i, Toast.LENGTH_SHORT).show();
                _Invoice.requestFocus();
                _Invoice.selectAll();
                return;
            }
        }

        _Track_data = split_inv[0];
        _Order_data = split_inv[1];
        _Chanel_data = split_inv[2];

        try {
            if (_Track.getText().toString().equals(_Track_data)) {
                loadPickingScanMaster(split_inv);
                notifyOK();
            } else {
                notifyNG();
            }
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    private static String getDateName(){
        final Date date = new Date(System.currentTimeMillis());
        return new SimpleDateFormat("yyyyMMdd", Locale.US).format(date);
    }

    private void loadPickingScanMaster(String[] split_inv) throws InterruptedException {
        PickingDB pickingDB = new PickingDB(this);
        pickingDB.Clear();
        MasterPickingDB masterPickingDB = new MasterPickingDB(this);

        List<MasterPickingModel> masterPickingModelList = new ArrayList<>();
        PickingModel pickingModel = null;
        boolean hasMissingMinMax = false;
        for (int i = 3;i<split_inv.length;i++ ) {
            try {
                if (split_inv[i].isEmpty()) continue;

                String[] parts = split_inv[i].split("#");
                if (parts.length < 6) {
                    Toast.makeText(this, "Invalid item format: " + split_inv[i], Toast.LENGTH_SHORT).show();
                    continue;
                }
                String matCode = parts[0]; // Material code
                String ean = parts[1]; // ean code
                String batch = parts[2]; // batch
                String qty = parts[3]; // Quantity
                String unit = parts[4]; // Unit
                String numerator = parts[5]; // numerator

                // calculate expected quantity
                int expectedQty;
                try {
                    double quantity = Double.parseDouble(qty);
                    int num = Integer.parseInt(numerator);
                    expectedQty = (int) Math.round(quantity * num);
                } catch (NumberFormatException e) {
                    Log.e("PICKING_ERROR", "Number parsing error", e);
                    expectedQty = 1;
                }

                // Get min/max from master DB
                double min = 0;
                double max = 0;
                boolean isMissingMinMax = false;
                String description = "Don't have in master file";

                masterPickingModelList = masterPickingDB.getMasterModelWithEan(ean);
                if (!masterPickingModelList.isEmpty()) {
                    MasterPickingModel model = masterPickingModelList.get(0);
                    description = model.getDes();
                    try {
                        min = model.getMinWeight();
                        max = model.getMaxWeight();
                        if (min <= 0 || max <= 0 ){
                            isMissingMinMax = true;
                        }
                    } catch (Exception e) {
                        isMissingMinMax = true;
                    }
                } else {
                    isMissingMinMax = true;
                }
                if (isMissingMinMax) {
                    hasMissingMinMax = true;
                    Toast.makeText(PickingActivity.this,
                            "Miss Min/Max for EAN: " + ean + " (MAT: " + matCode + ")",
                            Toast.LENGTH_LONG
                    ).show();
                }

                double totalMin = min * expectedQty;
                double totalMax = max * expectedQty;

                pickingModel = new PickingModel(
                        _Track_data,
                        _Order_data,
                        _Chanel_data,
                        matCode,
                        ean,
                        batch,
                        description,
                        qty,
                        unit,
                        numerator,
                        "0",
                        String.valueOf(expectedQty),
                        totalMin,
                        totalMax,
                        "0",
                        "0",
                        "0"
                );

                Log.d("PICKING_DEBUG", "Inserting: " +
                        "mat=" + matCode +
                        ", batch=" + batch +
                        ", qty=" + qty +
                        ", unit=" + unit +
                        ", numerator=" + numerator +
                        ", expectedQty=" + expectedQty);

                boolean success = pickingDB.addOne(pickingModel);
                if (!success) {
                    Log.e("PICKING_ERROR", "Failed to insert item: " + matCode);
                }

            } catch (Exception e) {
                Log.e("PICKING_ERROR", "Failed to insert: " + e.getMessage(), e);
                Toast.makeText(PickingActivity.this, "Error adding picking master: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }

        int itemCount = pickingDB.getEveryTrack().size();
        Toast.makeText(PickingActivity.this, "Loaded" + itemCount + " item intoDB", Toast.LENGTH_SHORT).show();

        if (hasMissingMinMax) {
            notifyNG();
            return;
        }
        File logfile = new File(getExternalFilesDir(null) ,LOG_FILE);
        if (logfile.exists()) {
            try {
                BufferedReader bufferedReader = new BufferedReader(
                        new InputStreamReader(Files.newInputStream(logfile.toPath()),
                                StandardCharsets.UTF_8)
                );
                String ArrayData;
                while ((ArrayData = bufferedReader.readLine()) != null) {
                    String[] DataRead = ArrayData.split(",");
                    // proceeds only if the line has exactly 12 elements
                    if (DataRead.length == 17) {

                        List<PickingModel> returnList = new ArrayList<>();
//                      "Date,Time,HHName,Operator ID,Delivery,Track ID,Invoice,Box No., Box material ,EAN,Batch,Material Code,Material Description,Quantity,Unit,Numeric, Scan type (unit), TotalMin, TotalMax";
                        String data1 = DataRead[5]; // Track ID
                        String data2 = DataRead[6]; // invoice
                        String data3 = DataRead[4]; // channel
                        String data4 = DataRead[11]; // mat. code
                        String data5 = DataRead[13]; // Quantity
                        returnList = pickingDB.getPickingModelWithTrackOrderChannelMat(data1, data2,data3,data4);
                        // Adds the scanned quantity (data5) to the existing scan total
                        if (!returnList.isEmpty()){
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
                bufferedReader.close();
            } catch (Exception e) {
                Toast.makeText(PickingActivity.this, "Error updating scan data", Toast.LENGTH_SHORT).show();
            }
        }

    }

    // This is a private method that checks if a specific track ID (data) already exists in a log file.
    // Returns true if a duplicate is found, false otherwise.
    private boolean ChkTrackDup(String data) {
        File file = new File(getExternalFilesDir(null),LOG_FILE);
        if (!file.exists()){
            return false;
        }
        try {
            BufferedReader bufferedReader  = new BufferedReader (
                    new InputStreamReader(Files.newInputStream(file.toPath()),
                            StandardCharsets.UTF_8)
            );
            String ArrayData ;
            while ((ArrayData = bufferedReader.readLine()) != null){
                String[] DataRead= ArrayData.split(",");
                try {
                    if (data.equals(DataRead[5])){
                        bufferedReader.close();
                        return true;
                    }
                }
                catch (Exception e){
                    bufferedReader.close();
                    Toast.makeText(PickingActivity.this, "Error reading log file", Toast.LENGTH_SHORT).show();
                    return true;
                }
            }
            bufferedReader.close();
            return false;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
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