package com.keyence.ncp.weight;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.Settings;
import android.text.Editable;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.keyence.autoid.sdk.notification.Notification;
import com.keyence.ncp.R;
import com.keyence.ncp.master.MasterPickingDB;
import com.keyence.ncp.master.MasterPickingModel;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class WeightActivity extends AppCompatActivity implements View.OnKeyListener {
    TextView _lblUser;
    EditText _Track, _no_box, _Invoice;
    TextView _resultView;
    String _Track_data;
    String _Order_data = "", _Chanel_data = "";
    private String LOG_FILE = "";
    private Notification _notification;
    private Vibrator _vibrator;
    private String _user_data = "";
    private double totalMinMatWeight = 0;
    private double totalMaxMatWeight = 0;


    private static String getDateName() {
        final Date date = new Date(System.currentTimeMillis());
        return new SimpleDateFormat("yyyyMMdd", Locale.US).format(date);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_weight);

        Intent intent = getIntent();
        _user_data = intent.getStringExtra("USER");

        _lblUser = findViewById(R.id.lblUser);
        _lblUser.setText(_user_data);

        // This thing hags UI
        LOG_FILE = Settings.Global.getString(getContentResolver(), Settings.Global.DEVICE_NAME) + "_" + getDateName() + "_W.csv";
        // This thing hags UI
        _notification = Notification.createNotification(getApplicationContext());
        _vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);

        _Track = findViewById(R.id.tagTrack);
        _Invoice = findViewById(R.id.tagQR);
        _no_box = findViewById(R.id.tagTrack2);
        _no_box.setText("1");

        _resultView = findViewById(R.id.resultView);
        _resultView.setVisibility(View.INVISIBLE);

        _Track.setOnKeyListener(this);
        _Invoice.setOnKeyListener(this);
        _no_box.setOnKeyListener((this));

        _Track.requestFocus();

    }

    @Override
    protected void onResume() {
        super.onResume();
        _Track.setText("");
        _Invoice.setText("");
        _no_box.setText("");
        _no_box.setText("1");
        _resultView.setText("");
        _resultView.setVisibility(View.INVISIBLE);
        _Track.requestFocus();
    }

    @Override
    public void onBackPressed() {
        Intent intent = new Intent();
        setResult(RESULT_OK, intent);
        finish();
    }

    @Override
    public boolean onKey(View v, int keyCode, KeyEvent event) {
        if (event.getKeyCode() == KeyEvent.KEYCODE_ENTER && event.getAction() == KeyEvent.ACTION_UP) {

            if (v.equals(_Track)) {
                if (_Track.length() == 0) return true;

                if (ChkTrackDup(_Track.getText().toString())) {
                    Toast.makeText(this, "Already did this track", Toast.LENGTH_SHORT).show();
                    _Track.selectAll();
                } else {
                    _Track_data = _Track.getText().toString();
                    _Invoice.requestFocus();
                }
                return true;
            }

            if (v.equals(_Invoice)) {
                String invoiceText = _Invoice.getText().toString();
                String[] split_inv = invoiceText.split("\\|");

                if (split_inv.length < 4) {
                    Toast.makeText(this, "Wrong QR Code format", Toast.LENGTH_SHORT).show();
                    _Invoice.requestFocus();
                    _Invoice.selectAll();
                    return true;
                }

                _Track_data = split_inv[0];
                _Order_data = split_inv[1];
                _Chanel_data = split_inv[2];

                if (!_Track.getText().toString().equals(_Track_data)) {
                    try {
                        notifyNG();
                    } catch (InterruptedException e) {
                        throw new RuntimeException(e);
                    }
                    return true;
                }

                totalMinMatWeight = 0;
                totalMaxMatWeight = 0;
                boolean valid = true;
                StringBuilder errorMaterials = new StringBuilder();

                MasterPickingDB masterPickingDB = new MasterPickingDB(this);

                for (int i = 3; i < split_inv.length; i++) {
                    String[] parts = split_inv[i].split("#");
                    if (parts.length < 2) continue;

                    String materialCode = parts[0].replaceAll("[^\\x20-\\x7E]", "").trim();
                    int quantity;
                    try {
                        quantity = Integer.parseInt(parts[1]);
                    } catch (NumberFormatException e) {
                        quantity = 1;
                    }

                    Log.d("MaterialCheck", "Looking up materialCode: '" + materialCode + "'");
                    List<MasterPickingModel> all = masterPickingDB.getEveryMat(); // create this method if needed
                    for (MasterPickingModel m : all) {
                        Log.d("DB_CONTENT", "mat: " + m.getMat() + ", min: " + m.getMinWeight() + ", max: " + m.getMaxWeight());
                    }
                    List<MasterPickingModel> pickingList = masterPickingDB.getMasterModelWithMat(materialCode);
                    if (pickingList.isEmpty()) {
                        Log.e("WeightActivity", "Material not found: " + materialCode);
                        valid = false;
                        errorMaterials.append(materialCode).append("\n");
                        continue;
                    }

                    MasterPickingModel matched = pickingList.get(0);
                    if (matched.getMinWeight() == 0.0 || matched.getMaxWeight() == 0.0) {
                        valid = false;
                        errorMaterials.append(materialCode).append("\n");
                    } else {
                        totalMinMatWeight += matched.getMinWeight() * quantity;
                        totalMaxMatWeight += matched.getMaxWeight() * quantity;
                    }
                }

                if (!valid) {
                    Toast.makeText(
                            this,
                            "Missing min/max weight for material(s):\n\n" +
                                    errorMaterials +
                                    "\n\n📂 Please re-check 'picking_master.csv'",
                            Toast.LENGTH_LONG
                    ).show();
                    return true;
                }

//                Toast.makeText(this, "Expected Total Weight:\nMin: " + totalMinMatWeight + "g\nMax: " + totalMaxMatWeight + "g", Toast.LENGTH_LONG).show();

                try {
                    notifyOK();
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }

                _no_box.requestFocus();

                return true;
            }

            if (v.equals(_no_box)) {
                if (_Track.length() == 0) {
                    Toast.makeText(this, "Please scan Track first.", Toast.LENGTH_SHORT).show();
                    return true;
                }

                if (_no_box.length() == 0) {
                    Toast.makeText(this, "Please enter number of boxes.", Toast.LENGTH_SHORT).show();
                    return true;
                }

                if (ChkTrackDup(_Track.getText().toString())) {
                    Toast.makeText(this, "Already did this track", Toast.LENGTH_SHORT).show();
                    _Track.selectAll();
                    return true;
                }

                _Track_data = _Track.getText().toString();

                try {
                    notifyOK();
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
                int numberOfBoxes = 1;
                try {
                    numberOfBoxes = Integer.parseInt(_no_box.getText().toString());
                } catch (NumberFormatException e) {
                    Log.e("WeightActivity", "Invalid box number", e);
                }

                Intent intent = new Intent(this, WeightScanActivity.class);
                intent.putExtra("USER", _user_data);
                intent.putExtra("TRACK", _Track_data);
                intent.putExtra("NO_BOX", numberOfBoxes);
                intent.putExtra("MIN_EXPECTED_WEIGHT", totalMinMatWeight);
                intent.putExtra("MAX_EXPECTED_WEIGHT", totalMaxMatWeight);
                startActivity(intent);
                return true;
            }
        }

        return false;
    }
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode == RESULT_OK) {
            // Reset the QR code field and other related fields
            _Invoice.setText("");
            _Track.setText("");
            _no_box.setText("1");
            _Track.requestFocus();  // Set focus back to Track input
            Toast.makeText(this, "Scan complete. Ready for next track.", Toast.LENGTH_SHORT).show();
        }
    }


    private boolean ChkTrackDup(String data) {
        File file = new File(getExternalFilesDir(null), LOG_FILE);
        if (!file.exists()) {
            return false;
        }

        try (BufferedReader bufferedReader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {

            String line;
            while ((line = bufferedReader.readLine()) != null) {
                String[] fields = line.split(",");
                if (fields.length > 4 && data.equals(fields[4])) {
                    return true;
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Error reading log file", Toast.LENGTH_SHORT).show();
            _Track.selectAll();
        }

        return false;
    }

    private void notifyOK() throws InterruptedException {
        _resultView.setBackgroundColor(Color.BLUE);
        _resultView.setVisibility(View.VISIBLE);
        _resultView.setText("OK");

        _notification.startLed(Notification.Led.GREEN, 50, 50, 3);
        _notification.startBuzzer(8, 100, 100, 1);
        _vibrator.vibrate(VibrationEffect.createWaveform(new long[]{0, 100, 100}, -1));
        Thread.sleep(100);
        _notification.startBuzzer(11, 100, 100, 1);
        _vibrator.vibrate(VibrationEffect.createWaveform(new long[]{0, 100, 100}, -1));
        Thread.sleep(100);
        _notification.startBuzzer(15, 100, 100, 1);
        _vibrator.vibrate(VibrationEffect.createWaveform(new long[]{0, 100, 100}, -1));
    }

    private void notifyNG() throws InterruptedException {
        _resultView.setBackgroundColor(Color.RED);
        _resultView.setVisibility(View.VISIBLE);
        _resultView.setText("NG");

        for (int i = 1; i <= 10; i++) {
            _notification.startLed(Notification.Led.RED, 60, 60, 1);
            _notification.startBuzzer(7, 60, 60, 1);
            _vibrator.vibrate(VibrationEffect.createWaveform(new long[]{0, 60}, -1));
            Thread.sleep(60);
            _notification.startLed(Notification.Led.RED, 60, 60, 1);
            _notification.startBuzzer(5, 60, 60, 1);
            _vibrator.vibrate(VibrationEffect.createWaveform(new long[]{0, 60}, -1));
            Thread.sleep(60);
        }
    }
}