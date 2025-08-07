package com.keyence.sap.weight;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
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
import com.keyence.sap.R;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class WeightActivity extends AppCompatActivity implements View.OnKeyListener {
    TextView _lblUser;
    EditText _Track, _Invoice;
    TextView _resultView;
    String _Track_data;
    String _Order_data = "", _Chanel_data = "";
    private String LOG_FILE = "";
    private Notification _notification;
    private Vibrator _vibrator;
    private String _user_data = "";


    public static class BoxItem implements Serializable {
        public double expectedWeight;
        String boxNumber;
        String materialCode;
        double totalMin;
        double totalMax;
        int itemNoItem;

        BoxItem(String boxNumber, String materialCode, double totalMin, double totalMax, int itemNoItem) {
            this.boxNumber = boxNumber;
            this.materialCode = materialCode;
            this.totalMin = totalMin;
            this.totalMax = totalMax;
            this.itemNoItem = itemNoItem;
        }
    }


    private static String getDateName() {
        final Date date = new Date(System.currentTimeMillis());
        return new SimpleDateFormat("yyyyMMdd", Locale.US).format(date);
    }

    private List<BoxItem> parsePickingLogForTrack(String trackId) {
        List<BoxItem> result = new ArrayList<>();
        File file = new File(getExternalFilesDir(null), getDeviceName() + "-" + getDateName() + "_P.csv");
        if (!file.exists()) return result;

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(Files.newInputStream(file.toPath()), StandardCharsets.UTF_8))) {
            String line;
            reader.readLine();

            Map<String, BoxItem> boxMaterialMap = new HashMap<>();
            while ((line = reader.readLine()) != null) {
                String[] tokens = line.split(",");
                if (tokens.length < 20) continue;
                if (!tokens[5].equals(trackId)) continue;

                String boxNumber = tokens[18].trim();
                String material = tokens[6].trim();
                double min = Double.parseDouble(tokens[16]);
                double max = Double.parseDouble(tokens[17]);

                String key = boxNumber + "-" + material;
                BoxItem item =boxMaterialMap.getOrDefault(key, new BoxItem(boxNumber, material, 0, 0, 0));
                item.totalMin += min;
                item.totalMax += max;
                boxMaterialMap.put(key, item);
            }

            Map<String, List<BoxItem>> groupedByBox = new HashMap<>();
            for (BoxItem item : boxMaterialMap.values()) {
                groupedByBox.computeIfAbsent(item.boxNumber, k -> new ArrayList<>()). add(item);
            }

            for (String boxNumber : groupedByBox.keySet()) {
                List<BoxItem> boxItems = groupedByBox.get(boxNumber);
                int index = 1;
                assert boxItems != null;
                for (BoxItem item : boxItems) {
                    item.itemNoItem = index++;
                    result.add(item);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Error reading Picking log", Toast.LENGTH_SHORT).show();
        }
        return result;
    }

    private String getDeviceName() {
        return Settings.Global.getString(getContentResolver(), Settings.Global.DEVICE_NAME);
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
        LOG_FILE = getDeviceName() + "_" + getDateName() + "_W.csv";
        // This thing hags UI
        _notification = Notification.createNotification(getApplicationContext());
        _vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);

        _Track = findViewById(R.id.tagTrack);
        _Invoice = findViewById(R.id.tagQR);

        _resultView = findViewById(R.id.resultView);
        _resultView.setVisibility(View.INVISIBLE);

        _Track.setOnKeyListener(this);
        _Invoice.setOnKeyListener(this);
        _Track.requestFocus();

    }

    @Override
    protected void onResume() {
        super.onResume();
        _Track.setText("");
        _Invoice.setText("");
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
                try {
                    notifyOK();
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }
            if (ChkTrackDup(_Track.getText().toString())) {
                Toast.makeText(this, "Already did this track", Toast.LENGTH_SHORT).show();
                _Track.selectAll();
                return true;
            }

            List<BoxItem> boxItems = parsePickingLogForTrack(_Track.getText().toString());

            Intent intent = new Intent(this, WeightScanActivity.class);
            intent.putExtra("USER", _user_data);
            intent.putExtra("TRACK", _Track_data);
            intent.putExtra("BOX_ITEMS", new ArrayList<>(boxItems));
            startActivity(intent);
            return true;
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
                new InputStreamReader(Files.newInputStream(file.toPath()), StandardCharsets.UTF_8))) {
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

    @SuppressLint("SetTextI18n")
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

    @SuppressLint("SetTextI18n")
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