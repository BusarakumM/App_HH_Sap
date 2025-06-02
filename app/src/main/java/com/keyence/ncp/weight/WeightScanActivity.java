package com.keyence.ncp.weight;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.Settings;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.keyence.autoid.sdk.notification.Notification;
import com.keyence.ncp.R;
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
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class WeightScanActivity extends AppCompatActivity implements View.OnKeyListener {

    TextView _lblUser, _lblTrack, _lblDes;
    EditText _Box_No, _Box_Code, _Weight_G, _Weight_KG;
    String _Track_data;
    ListView _listViewBoxes;
    MasterWeightDB masterWeightDB;
    List<MasterWeightModel> masterWeightModelList = new ArrayList<>();
    private String LOG_FILE = "";
    private Notification _notification;
    private Vibrator _vibrator;
    private String _user_data = "";
    private int _no_box;
    private WeightAdapter boxListAdapter;
    private boolean isEditing = false;
    private int editingBoxIndex = -1;
    private double currentBoxWeight;
    private double minMatWeight;
    private double maxMatWeight;

    private List<MasterWeightModel> weightList = new ArrayList<>();



    private static String getTimeStamp() {
        final Date date = new Date(System.currentTimeMillis());
        return new SimpleDateFormat("yyyy/MM/dd,HH:mm:ss", Locale.US).format(date);
    }

    private static String getDateName() {
        final Date date = new Date(System.currentTimeMillis());
        return new SimpleDateFormat("yyyyMMdd", Locale.US).format(date);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_weight_scan);

        Intent intent = getIntent();
        _user_data = intent.getStringExtra("USER");
        _Track_data = intent.getStringExtra("TRACK");
        _no_box = intent.getIntExtra("NO_BOX", 1);
        minMatWeight = getIntent().getDoubleExtra("MIN_EXPECTED_WEIGHT",0);
        maxMatWeight = getIntent().getDoubleExtra("MAX_EXPECTED_WEIGHT",0);

        _lblUser = findViewById(R.id.lblUser);
        _lblUser.setText(_user_data);
        _lblTrack = findViewById(R.id.lblTrack2);
        _lblTrack.setText(_Track_data);
        _lblDes = findViewById(R.id.lblDes);
        _lblDes.setText("");
        _listViewBoxes = findViewById(R.id.listBoxes);

        _Box_No = findViewById(R.id.tagBoxNo);
        _Box_Code = findViewById(R.id.tagBoxCode);
        _Weight_G = findViewById(R.id.tagWeight);
        _Weight_KG = findViewById(R.id.tagWeight2);

//        _Box_No.setShowSoftInputOnFocus(false);
        _Weight_G.setShowSoftInputOnFocus(false);
        _Weight_KG.setShowSoftInputOnFocus(false);

        _Box_No.setText("1");

        _notification = Notification.createNotification(getApplicationContext());
        _vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);

        masterWeightDB = new MasterWeightDB(this);

        for (int i = 0; i < _no_box; i++) {
            MasterWeightModel model = new MasterWeightModel(String.valueOf(i + 1), null, 0.0,false);
            model.setStatus("0");
            model.setBoxNo(i + 1);
            masterWeightModelList.add(model);
        }

        boxListAdapter = new WeightAdapter(this, masterWeightModelList);
        _listViewBoxes.setAdapter(boxListAdapter);

        _listViewBoxes.setOnItemClickListener((parent, view, position, id) -> {
            MasterWeightModel selectedModel = masterWeightModelList.get(position);

            if ("2".equals(selectedModel.getStatus())) {
                AlertDialog.Builder builder = new AlertDialog.Builder(WeightScanActivity.this);
                builder.setTitle("Edit Entry")
                        .setMessage("Do you want to edit this entry?\nBox No: " + selectedModel.getBoxNo())
                        .setPositiveButton("OK", (dialog, which) -> {
                            isEditing = true; // mark editing mode
                            editingBoxIndex = position;

                            _Box_No.setText(String.valueOf(selectedModel.getBoxNo()));
                            _Box_Code.setText(selectedModel.getBox_code());
                            _lblDes.setText(selectedModel.getDes());
                            if ("G".equals(selectedModel.getBoxWeightUnit())) {
                                _Weight_G.setText(selectedModel.getBoxWeight());
                                _Weight_KG.setText("");
                            } else {
                                _Weight_KG.setText(selectedModel.getBoxWeight());
                                _Weight_G.setText("");
                            }
                            _Box_Code.requestFocus();

                            try {
                                notifyOK();
                            } catch (InterruptedException e) {
                                e.printStackTrace();
                            }

                            Toast.makeText(WeightScanActivity.this, "Editing Box No " + selectedModel.getBoxNo(), Toast.LENGTH_SHORT).show();
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
            } else {
                Toast.makeText(WeightScanActivity.this, "This box is not yet completed.", Toast.LENGTH_SHORT).show();
            }
        });




        LOG_FILE = Settings.Global.getString(getContentResolver(), Settings.Global.DEVICE_NAME) + "_" + getDateName() + "_W.csv";
        IniLogFile();

        _Box_No.setOnKeyListener(this);
        _Box_Code.setOnKeyListener(this);
        _Weight_G.setOnKeyListener(this);
        _Weight_KG.setOnKeyListener(this);

        _Box_Code.requestFocus();

    }

    @Override
    protected void onResume() {
        super.onResume();
//        resetActivity(); // Reset everything to defaults
    }

    @Override
    public void onBackPressed() {
        Intent intent = new Intent();
        setResult(RESULT_OK, intent);
        finish();
    }

    @Override
    public boolean onKey(View v, int keyCode, KeyEvent event) {
        if (event.getKeyCode() == KeyEvent.KEYCODE_ENTER) {
            if (event.getAction() == KeyEvent.ACTION_DOWN) return true;

            if (v.equals(_Box_No) && _Box_No.length() > 0) {
                _Box_Code.requestFocus();

            } else if (v.equals(_Box_Code) && _Box_Code.length() > 0) {
                String inputBoxCode = _Box_Code.getText().toString().trim().toUpperCase();

                if (ChkBoxDup(_Box_No.getText().toString(), inputBoxCode)) {
                    Toast.makeText(WeightScanActivity.this, "Already scanned this box code", Toast.LENGTH_SHORT).show();
                    _Box_Code.selectAll();
                } else {
                    List<MasterWeightModel> searchResult = masterWeightDB.getMasterModelWithBoxCode(inputBoxCode);
                    if (!searchResult.isEmpty()) {
                        MasterWeightModel foundModel = searchResult.get(0);
                        _lblDes.setText(foundModel.getDes());
                        currentBoxWeight = foundModel.getExpectedWeight();
                        _Weight_G.requestFocus();
                    } else {
                        try {
                            notifyNG();
                        } catch (InterruptedException e) {
                            throw new RuntimeException(e);
                        }
                        Toast.makeText(WeightScanActivity.this, "Cannot find this box code", Toast.LENGTH_SHORT).show();

                        _Box_Code.setText("");
                        _lblDes.setText("");
                        _Box_Code.requestFocus();
                        return true;
                    }
                }

            } else if ((v.equals(_Weight_G) && _Weight_G.getText().toString().length() > 0) ||
                    (v.equals(_Weight_KG) && _Weight_KG.getText().toString().length() > 0)) {

                String boxCodeText = _Box_Code.getText().toString().trim().toUpperCase();
                String weightText = v.equals(_Weight_G) ? _Weight_G.getText().toString().trim() : _Weight_KG.getText().toString().trim();

                if (boxCodeText.isEmpty()) {
                    Toast.makeText(this, "Please enter or scan Box Code before entering weight.", Toast.LENGTH_SHORT).show();
                    _Box_Code.requestFocus();
                    return true;
                }

                if (weightText.isEmpty()) {
                    Toast.makeText(this, "Please enter weight.", Toast.LENGTH_SHORT).show();
                    if (v.equals(_Weight_G)) _Weight_G.requestFocus();
                    else _Weight_KG.requestFocus();
                    return true;
                }

                for (int i = 0; i < masterWeightModelList.size(); i++) {
                    if (i != editingBoxIndex) {
                        MasterWeightModel model = masterWeightModelList.get(i);
                        String existingBoxCode = model.getBox_code().trim().toUpperCase();
                        if ("2".equals(model.getStatus()) && boxCodeText.equals(existingBoxCode)) {
                            Toast.makeText(WeightScanActivity.this, "Box code already scanned in another entry", Toast.LENGTH_SHORT).show();
                            _Box_Code.requestFocus();
                            _Box_Code.selectAll();
                            return true;
                        }
                    }
                }

                int currentBoxIndex = Integer.parseInt(_Box_No.getText().toString()) - 1;

                if (isEditing && editingBoxIndex != currentBoxIndex) {
                    Toast.makeText(this, "Box No cannot be changed during edit.", Toast.LENGTH_SHORT).show();
                    _Box_No.setText(String.valueOf(editingBoxIndex + 1));
                    _Box_Code.requestFocus();
                    return true;
                }

                try {
//                    double actualWeight = Double.parseDouble(weightText);
//                    boolean outOfRange = false;
//
//                    if (currentBoxWeight > 0) {
//                        double tolerance = currentBoxWeight * 0.05;
//                        double lowerBound = currentBoxWeight - tolerance;
//                        double upperBound = currentBoxWeight + tolerance;
//
//                        outOfRange = actualWeight < lowerBound || actualWeight > upperBound;
//                    }

                    updateModelAndUI(currentBoxIndex, boxCodeText, weightText, v);

                    if (allBoxesCompleted()) {
                        checkAllWeightsAfterLastInput();
                    }

                    return true;

                } catch (NumberFormatException e) {
                    Toast.makeText(this, "Invalid weight format", Toast.LENGTH_SHORT).show();
                    return true;
                }
            }
        }

        return false;
    }

    private void checkAllWeightsAfterLastInput() {
        if (!allBoxesCompleted()) return;

        double totalActualWeight = 0;
        double totalLowerBound = 0;
        double totalUpperBound = 0;

        for (MasterWeightModel model : masterWeightModelList) {
            try {
                String boxWeightStr = model.getBoxWeight();
                if (boxWeightStr == null || boxWeightStr.isEmpty()) continue;

                double actualWeight = Double.parseDouble(boxWeightStr);
                String unit = model.getBoxWeightUnit(); // "G" or "KG"

                // Normalize to grams
                if ("KG".equalsIgnoreCase(unit)) {
                    actualWeight *= 1000;
                }
                double baseWeight = model.getBoxWeightBase();

                double tolerance = baseWeight * 0.05;
                double lowerBound = baseWeight - tolerance;
                double upperBound = baseWeight + tolerance;

                totalActualWeight += actualWeight;
                totalLowerBound += lowerBound;
                totalUpperBound += upperBound;

            } catch (Exception e) {
                Log.e("WeightCheck", "Error parsing box weight: " + e.getMessage(), e);
            }
        }
        // Include material-level expected weight range
        double minExpected = totalLowerBound + minMatWeight;
        double maxExpected = totalUpperBound + maxMatWeight;

        boolean outOfRange = totalActualWeight < minExpected || totalActualWeight > maxExpected;

        // 💡 Mark each model as in-range/out-of-range based on TOTAL result
        for (MasterWeightModel model : masterWeightModelList) {
            if ("2".equals(model.getStatus())) { // Only for completed boxes
                model.setOutOfRange(outOfRange);
            }
        }

        if (boxListAdapter != null) {
            boxListAdapter.notifyDataSetChanged();
        }

        if (outOfRange) {
            @SuppressLint("DefaultLocale")
            String message = String.format(
                    "Actual total weight is out of expected range.\n\nExpected: %.2f - %.2f\nActual: %.2f",
                    minExpected, maxExpected, totalActualWeight
            );

            new AlertDialog.Builder(this)
                    .setTitle("Total Weight Warning")
                    .setMessage(message)
                    .setPositiveButton("OK", null)
                    .show();
        } else {

            showTrackCompletedDialog(); // Proceed if OK
        }
    }


    /** Updated Helper method to update model and UI */
    private void updateModelAndUI(int currentBoxIndex, String boxCodeText, String weightText, View v) {
        MasterWeightModel model = masterWeightModelList.get(currentBoxIndex);
        model.setBox_code(boxCodeText);
        model.setDes(_lblDes.getText().toString());
        model.setBoxWeight(weightText);
        model.setBoxWeightUnit(v.equals(_Weight_G) ? "G" : "KG");
        model.setExpectedWeight(currentBoxWeight);
        model.setBoxWeightBase(currentBoxWeight);
        model.setStatus("2");

        // set flag for background color

        try {
            notifyOK();
        } catch (InterruptedException e) {
            e.printStackTrace();
        }

//        appendTrackToLogFile();

        boxListAdapter.notifyDataSetChanged();

        if (isEditing) {
            isEditing = false;
            editingBoxIndex = -1;
            Toast.makeText(this, "Edit saved", Toast.LENGTH_SHORT).show();
            moveToNextIncompleteBox();
        } else {
            _Box_Code.setText("");
            _Weight_G.setText("");
            _Weight_KG.setText("");
            if (currentBoxIndex + 1 < _no_box) {
                _Box_No.setText(String.valueOf(currentBoxIndex + 2));
                _Box_Code.requestFocus();
            }
        }
    }

    /** Helper method to show Track Completed dialog */
    private void showTrackCompletedDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Track Completed")
                .setMessage("All boxes have been entered.\nWhat would you like to do?")
                .setPositiveButton("Done", (dialog, which) -> {
                    // Don't resetActivity here to keep logs
                    appendTrackToLogFile();
                    finish();  // just close activity, keep log intact
                })
                .setNegativeButton("Edit", (dialog, which) -> {
                    _Box_No.setText(String.valueOf(_no_box));
                    _Box_Code.setText("");
                    _Weight_G.setText("");
                    _Weight_KG.setText("");
                    _lblDes.setText("");
                    _Box_Code.requestFocus();
                })
                .setCancelable(false)
                .show();
    }

    private void moveToNextIncompleteBox() {
        for (int i = 0; i < masterWeightModelList.size(); i++) {
            if (!"2".equals(masterWeightModelList.get(i).getStatus())) {
                _Box_No.setText(String.valueOf(i + 1));
                _Box_Code.setText("");
                _Weight_G.setText("");
                _Weight_KG.setText("");
                _lblDes.setText("");
                _Box_Code.requestFocus();
                return;
            }
        }
    }

//    private void resetActivity() {
//        for (MasterWeightModel model : masterWeightModelList) {
//            model.setBox_code(null);
//            model.setDes(null);
//            model.setBoxWeight(null);
//            model.setBoxWeightUnit(null);
//            model.setStatus("0");
//            model.setOutOfRange(false);
//        }
//        boxListAdapter.notifyDataSetChanged();
//        _Box_No.setText("1");
//        _Box_Code.setText("");
//        _Weight_G.setText("");
//        _Weight_KG.setText("");
//        _lblDes.setText("");
//
//        _Box_Code.requestFocus();
//
//        isEditing = false;
//        editingBoxIndex = -1;
//
//        // Clear log file on reset
//        rewriteLogFile();
//    }


    private boolean allBoxesCompleted() {
        for (MasterWeightModel model : masterWeightModelList) {
            if (!"2".equals(model.getStatus())) {
                return false;
            }
        }
        return true;
    }

    private boolean ChkBoxDup(String data1, String data2) {
        File file = new File(getExternalFilesDir(null), LOG_FILE);
        if (!file.exists()) return false;
        try (BufferedReader bufferedReader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String ArrayData;
            while ((ArrayData = bufferedReader.readLine()) != null) {
                String[] DataRead = ArrayData.split(",");
                try {
                    if (data1.equals(DataRead[5]) && data2.equals(DataRead[6])) {
                        return true;
                    }
                } catch (Exception e) {
                    Toast.makeText(this, "Error reading log file", Toast.LENGTH_SHORT).show();
                    return true;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

    private void TagToLogFile() {
        StringBuilder data = new StringBuilder();
        data.append(getTimeStamp());
        data.append(",").append(Settings.Global.getString(getContentResolver(), Settings.Global.DEVICE_NAME));
        data.append(",").append(_lblUser.getText().toString());
        data.append(",").append(_Track_data);
        data.append(",").append(_Box_No.getText().toString());
        data.append(",").append(_Box_Code.getText().toString());
        data.append(",").append(_lblDes.getText().toString());
        data.append(",").append(_Weight_G.getText().toString());
        data.append(",").append(_Weight_KG.getText().toString());
        writeToLogFile(data + "\n");

    }

    private void appendTrackToLogFile() {
        File file = new File(getExternalFilesDir(null), LOG_FILE);
        boolean fileExists = file.exists();

        try (BufferedWriter bufferedWriter = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(file, true), StandardCharsets.UTF_8))) { // true = append

            // Write header only if file does not exist yet
            if (!fileExists) {
                bufferedWriter.write("Date,Time,HHName,Operator ID,Track ID,Box No,Box Code,Box Description,WeightG,WeightKG\n");
            }

            for (MasterWeightModel model : masterWeightModelList) {
                if ("2".equals(model.getStatus())) {
                    String line = String.format(Locale.US, "%s,%s,%s,%s,%s,%s,%s,%s,%s\n",
                            getTimeStamp(),
                            Settings.Global.getString(getContentResolver(), Settings.Global.DEVICE_NAME),
                            _user_data,
                            _Track_data,
                            model.getBoxNo(),
                            model.getBox_code(),
                            model.getDes(),
                            "G".equals(model.getBoxWeightUnit()) ? model.getBoxWeight() : "",
                            "KG".equals(model.getBoxWeightUnit()) ? model.getBoxWeight() : "");
                    bufferedWriter.write(line);
                }
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
    }




//    private void rewriteLogFile() {
//        File file = new File(getExternalFilesDir(null), LOG_FILE);
//        try (BufferedWriter bufferedWriter = new BufferedWriter(
//                new OutputStreamWriter(new FileOutputStream(file, false), StandardCharsets.UTF_8))) {
//
//            // Write header first
//            bufferedWriter.write("Date,Time,HHName,Operator ID,Track ID,Box No,Box Code,Box Description,WeightG,WeightKG\n");
//
//            // Write each completed box entry
//            for (MasterWeightModel model : masterWeightModelList) {
//                if ("2".equals(model.getStatus())) {
//                    String[] dateTime = getTimeStamp().split(",");
//                    String date = dateTime[0];
//                    String time = dateTime[1];
//                    String deviceName = Settings.Global.getString(getContentResolver(), Settings.Global.DEVICE_NAME);
//
//                    String weightG = "G".equals(model.getBoxWeightUnit()) ? model.getBoxWeight() : "";
//                    String weightKG = "KG".equals(model.getBoxWeightUnit()) ? model.getBoxWeight() : "";
//
//                    String line = String.format(Locale.US, "%s,%s,%s,%s,%s,%d,%s,%s,%s,%s\n",
//                            date, time, deviceName, _user_data, _Track_data,
//                            model.getBoxNo(), model.getBox_code(), model.getDes(),
//                            weightG, weightKG);
//
//                    bufferedWriter.write(line);
//                }
//            }
//            bufferedWriter.flush();
//
//        } catch (Exception e) {
//            e.printStackTrace();
//            Toast.makeText(this, "Error rewriting log file", Toast.LENGTH_SHORT).show();
//        }
//    }

    private void writeToLogFile(String data) {
        File file = new File(getExternalFilesDir(null), LOG_FILE);
        try {
            BufferedWriter bufferedWriter = new BufferedWriter(
                    new OutputStreamWriter(
                            new FileOutputStream(file, true),
                            StandardCharsets.UTF_8)
            );
            bufferedWriter.write(data);
            bufferedWriter.flush();
            bufferedWriter.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void IniLogFile() {
//DATE 	TIME    HHName	Operator ID	Track ID	Box No	Box Code	Box Description	WeightG	WeighKG
        File file = new File(getExternalFilesDir(null), LOG_FILE);
        if (!file.exists()) {
            try (BufferedWriter bufferedWriter = new BufferedWriter(new OutputStreamWriter(
                    new FileOutputStream(file, true), StandardCharsets.UTF_8))) {
                bufferedWriter.write("Date,Time,HHName,Operator ID,Track ID,Box No,Box Code,Box Description,WeightG,WeighKG" + "\n");
                bufferedWriter.flush();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }
    public void NextBox(View view) {
        int next_box_no = Integer.parseInt(_Box_No.getText().toString()) + 1;
        String set_next_box_no = String.valueOf(next_box_no);
        _Box_No.setText(String.valueOf(next_box_no));
        _Box_Code.setText("");
        _Weight_G.setText("");
        _Weight_KG.setText("");
        _Box_Code.requestFocus();

    }

    public void SaveBox(View view) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setMessage("Finished This Track")
                .setPositiveButton("OK", (dialog, which) -> {
                    Intent intent = new Intent(WeightScanActivity.this, WeightActivity.class);
                    intent.putExtra("USER", _user_data);
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(intent);
                    finish();
//                    Intent intent = new Intent();
//                    setResult(RESULT_OK, intent);
//                    finish();
                }).setCancelable(false)
                .show();

    }


    private void notifyOK() throws InterruptedException {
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