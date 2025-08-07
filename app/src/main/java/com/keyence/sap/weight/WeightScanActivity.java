package com.keyence.sap.weight;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.Settings;
import android.text.InputType;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.keyence.autoid.sdk.notification.Notification;
import com.keyence.sap.R;
import com.keyence.sap.master.MasterWeightDB;
import com.keyence.sap.master.MasterWeightModel;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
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
    private boolean overrideConfirmed = false; // default false
    private boolean logAlreadySaved = false;
    private boolean isOverrideUsedInTrack = false;
    private final List<WeightBoxModel> boxModelList = new ArrayList<>();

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
        masterWeightModelList = new ArrayList<>();
        setContentView(R.layout.activity_weight_scan);

        Intent intent = getIntent();
        _user_data = intent.getStringExtra("USER");
        _Track_data = intent.getStringExtra("TRACK");
        Serializable serializable = intent.getSerializableExtra("BOX_ITEMS");
        List<WeightActivity.BoxItem> boxItems = new ArrayList<>();
        if (serializable instanceof List<?>) {
            for (Object obj : (List<?>) serializable) {
                if (obj instanceof WeightActivity.BoxItem) {
                    boxItems.add((WeightActivity.BoxItem) obj);
                }
            }
        }

        _lblUser = findViewById(R.id.lblUser);
        _lblUser.setText(_user_data);
        _lblTrack = findViewById(R.id.lblDelivery2);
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

        _Box_No.setEnabled(false);

        _notification = Notification.createNotification(getApplicationContext());
        _vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);

        int boxNo = 1;
        try (MasterWeightDB db = new MasterWeightDB(this)) {
            for (WeightActivity.BoxItem item : boxItems) {
                WeightBoxModel box = new WeightBoxModel(item);
                box.boxItem.boxNumber = String.valueOf(boxNo++); // Assign auto-incremented box number

                List<MasterWeightModel> mList = db.getMasterModelWithBoxCode(item.materialCode);
                if (!mList.isEmpty()) {
                    box.description = mList.get(0).getDes();
                }

                boxModelList.add(box);
            }
        } catch (Exception e) {
            Log.e("WeightScanActivity", "Failed to load master data", e);
        }

        boxListAdapter = new WeightAdapter(this, boxModelList);
        _listViewBoxes.setAdapter(boxListAdapter);

        _listViewBoxes.setOnItemClickListener((parent, view, position, id) -> {
            WeightBoxModel selectedModel = boxModelList.get(position);
            if ("2".equals(selectedModel.status)) {
                AlertDialog.Builder builder = new AlertDialog.Builder(WeightScanActivity.this);
                builder.setTitle("Edit Entry")
                        .setMessage("Do you want to edit this entry?\nBox No: " + selectedModel.boxItem.boxNumber)
                        .setPositiveButton("OK", (dialog, which) -> {
                            isEditing = true;
                            editingBoxIndex = position;

                            _Box_No.setText(String.valueOf(selectedModel.boxItem.boxNumber));
                            _Box_Code.setText(selectedModel.boxItem.materialCode);
                            _lblDes.setText(selectedModel.description);

                            if ("G".equals(selectedModel.unit)) {
                                _Weight_G.setText(selectedModel.weight);
                                _Weight_KG.setText("");
                            } else {
                                _Weight_KG.setText(selectedModel.weight);
                                _Weight_G.setText("");
                            }

                            _Box_Code.requestFocus();

                            try {
                                notifyOK();
                            } catch (InterruptedException e) {
                                Log.e("WeightScanActivity", "Notification interrupted", e);
                            }

                            Toast.makeText(WeightScanActivity.this, "Editing Box No " + selectedModel.boxItem.boxNumber, Toast.LENGTH_SHORT).show();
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
        logAlreadySaved = false;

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

            } else if ((v.equals(_Weight_G) && !_Weight_G.getText().toString().isEmpty()) ||
                    (v.equals(_Weight_KG) && !_Weight_KG.getText().toString().isEmpty())) {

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

                int currentBoxIndex = Integer.parseInt(_Box_No.getText().toString()) - 1;

                if (isEditing && editingBoxIndex != currentBoxIndex) {
                    Toast.makeText(this, "Box No cannot be changed during edit.", Toast.LENGTH_SHORT).show();
                    _Box_No.setText(String.valueOf(editingBoxIndex + 1));
                    _Box_Code.requestFocus();
                    return true;
                }

                try {
                    updateModelAndUI(currentBoxIndex, boxCodeText, weightText, v);

                    if (allBoxesCompleted()) {
                        String unit = v.equals(_Weight_G) ? "G" : "KG";
                        for (WeightBoxModel model : boxModelList) {
                            if (boxCodeText.equalsIgnoreCase(model.boxItem.materialCode)) {
                                validateSingleBoxWeight(model, weightText, unit);
                                break;
                            }
                        }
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

    private void validateSingleBoxWeight(WeightBoxModel model, String inputWeightStr, String unit) {
        try {
            double parsedWeight = Double.parseDouble(inputWeightStr);
            double normalizedWeight = "KG".equalsIgnoreCase(unit) ? parsedWeight * 1000 : parsedWeight;

            double baseWeight = model.boxItem.expectedWeight;
            double tolerance = baseWeight * 0.05;
            double totalLowerBound = baseWeight - tolerance;
            double totalUpperBound = baseWeight + tolerance;

            double minExpected = totalLowerBound + model.boxItem.totalMin;
            double maxExpected = totalUpperBound + model.boxItem.totalMax;

            boolean outOfRange = normalizedWeight < minExpected || normalizedWeight > maxExpected;

            if (outOfRange) {
                final double finalWeight = normalizedWeight;
                final String finalUnit = unit;
                final WeightBoxModel finalModel = model;

                int boxNum = Integer.parseInt(model.boxItem.boxNumber);
                String message = String.format(Locale.US,
                        "Weight out of range for box %d\nExpected: %.2f - %.2f g\nActual: %.2f g",
                        boxNum, minExpected, maxExpected, normalizedWeight);

                new AlertDialog.Builder(this)
                        .setTitle("Weight Warning")
                        .setMessage(message)
                        .setPositiveButton("Override", (dialog, which) -> {
                            showSupervisorPasswordDialog(finalModel, finalWeight, finalUnit);
                        })
                        .setNegativeButton("Edit", null)
                        .show();
            } else {
                markBoxAsComplete(model, String.valueOf(normalizedWeight), unit, false);
            }


        } catch (NumberFormatException e) {
            Toast.makeText(this, "Invalid weight", Toast.LENGTH_SHORT).show();
        }
    }
    private boolean validateSupervisorPassword(String password) {
        File file = new File(getExternalFilesDir(null), "README.txt");
        if (file.exists()) {
            try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
                String storedPassword = reader.readLine();
                return password.equals(storedPassword);
            } catch (IOException e) {
                    Log.e("WeightScanActivity", "Error reading password file", e);
                    Toast.makeText(this, "Error reading password file", Toast.LENGTH_SHORT).show();
                    return false;
                }
        } else {
            Toast.makeText(this, "Password file not found", Toast.LENGTH_SHORT).show();
            return false;
        }
    }


    @SuppressLint("SetTextI18n")
    private void showSupervisorPasswordDialog(WeightBoxModel model, double actualWeight, String unit) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Request Supervisor Password");

        // Layout for the dialog
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 40, 50, 10);

        // Password input
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        input.setHint("Enter supervisor password");
        layout.addView(input);

        // Show/Hide checkbox
        CheckBox checkBox = new CheckBox(this);
        checkBox.setText("Show Password");
        layout.addView(checkBox);

        checkBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
            } else {
                input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            }
            input.setSelection(input.getText().length()); // keep cursor at end
        });

        builder.setView(layout);

        builder.setPositiveButton("Confirm", (dialog, which) -> {
            String enteredPassword = input.getText().toString().trim();
            if (validateSupervisorPassword(enteredPassword)) {
                overrideConfirmed = true;
                isOverrideUsedInTrack = true;
                markBoxAsComplete(model, String.valueOf(actualWeight), unit, true);
            } else {
                Toast.makeText(this, "Incorrect supervisor password", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> {
            overrideConfirmed = false;
        });

        builder.show();
    }

    private void markBoxAsComplete(WeightBoxModel model, String weightStr, String unit, boolean isOverride) {
        model.weight = weightStr;
        model.unit = unit;
        model.status = "2"; // complete
        model.override = isOverride;

        try { notifyOK(); } catch (Exception ignored) {}

        boxListAdapter.notifyDataSetChanged();
        moveToNextIncompleteBox();

        if (allBoxesCompleted()) {
            showTrackCompletedDialog();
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

        try {
            notifyOK();
        } catch (InterruptedException e) {
            Log.e("WeightScanActivity", "Notification interrupted", e);
        }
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
                new InputStreamReader(Files.newInputStream(file.toPath()), StandardCharsets.UTF_8))) {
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
            Log.e("WeightScanActivity", "Relevant error message", e);
        }
        return false;
    }

    private void appendTrackToLogFile() {
        if (logAlreadySaved) return;
        File file = new File(getExternalFilesDir(null), LOG_FILE);
        boolean fileExists = file.exists();

        String overrideNote = isOverrideUsedInTrack ? "Override" : "";

        try (BufferedWriter bufferedWriter = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(file, true), StandardCharsets.UTF_8))) { // true = append

            // Write header only if file does not exist yet
            if (!fileExists) {
                bufferedWriter.write("Date,Time,HHName,Operator ID,Track ID,Box No,Box Code,Box Description,weightG,WeightKG,Remark\n");
            }

            WeightBoxModel lastCompletedModel = null;

            // Find the last completed model (status == "2")
            for (WeightBoxModel model : boxModelList) {
                if ("2".equals(model.status)) {
                    lastCompletedModel = model;
                }
            }

            // Write each completed box
            for (WeightBoxModel model : boxModelList) {
                if ("2".equals(model.status)) {
                    boolean isLast = model == lastCompletedModel;
                    String remark = (overrideConfirmed && isLast) ? "Override" : "";
                    String line = String.format(Locale.US, "%s,%s,%s,%s,%s,%s,%s,%s,%s,%s\n",
                            getTimeStamp(),
                            Settings.Global.getString(getContentResolver(), Settings.Global.DEVICE_NAME),
                            _user_data,
                            _Track_data,
                            model.boxItem.boxNumber,
                            model.boxItem.materialCode,
                            model.description,
                            "G".equals(model.unit) ? model.weight : "",
                            "KG".equals(model.unit) ? model.weight : "",
                            overrideNote);
                    bufferedWriter.write(line);
                }
            }

        } catch (IOException e) {
            Log.e("WeightScanActivity", "Relevant error message", e);
        }
        overrideConfirmed = false;
        isOverrideUsedInTrack = false;
        logAlreadySaved = true;
    }

    private void IniLogFile() {
//DATE 	TIME    HHName	Operator ID	Track ID	Box No	Box Code	Box Description	WeightG	WeighKG
        File file = new File(getExternalFilesDir(null), LOG_FILE);
        if (!file.exists()) {
            try (BufferedWriter bufferedWriter = new BufferedWriter(new OutputStreamWriter(
                    new FileOutputStream(file, true), StandardCharsets.UTF_8))) {
                bufferedWriter.write("Date,Time,HHName,Operator ID,Track ID,Box No,Box Code,Box Description,WeightG,WeighKG,Remark" + "\n");
                bufferedWriter.flush();
            } catch (Exception e) {
                Log.e("WeightScanActivity", "Relevant error message", e);
            }
        }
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