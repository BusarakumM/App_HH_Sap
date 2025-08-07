package com.keyence.sap.picking;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.View;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.keyence.autoid.sdk.notification.Notification;
import com.keyence.sap.R;
import com.keyence.sap.master.MasterPickingDB;
import com.keyence.sap.master.MasterPickingModel;
import android.util.Log;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import android.widget.Button;

public class PickingScanActivity  extends AppCompatActivity implements View.OnKeyListener {

    private String LOG_FILE = "";
    private Notification _notification;
    private Vibrator _vibrator;
    private String _user_data = "";
    private PickingAdapter adapter;
    TextView _lblUser, _lblTO, _lblOrder, _lblDelivery,_lblDes, _lblBoxNo; // UI components.
    EditText _Mat,_Batch,_Qty, _BoxNo, _BoxMat; // UI components.
    String _Track_data,_Order_data, _Delivery_data;
    ListView lv_itemList ;
    PickingDB pickingDB; // local database handler.
    List<PickingModel> PickingModelList = new ArrayList<>();
    MasterPickingDB masterPickingDB;
    int boxCounter = 1;
    boolean isBoxClosingTriggered = false;

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_picking_scan);


        Intent intent = getIntent();
        _user_data = intent.getStringExtra("USER");
        _Track_data = intent.getStringExtra("TRACK");
        _Order_data = intent.getStringExtra("ORDER_DATA");
        _Delivery_data = intent.getStringExtra("CHANEL"); // Channel == Delivery

        initView();
        initDB();
        initLog();

        _Mat.setOnKeyListener(this);
        _Batch.setOnKeyListener(this);
        _Qty.setOnKeyListener(this);
        _BoxNo.setOnKeyListener(this);
        _BoxMat.setOnKeyListener(this);

        _BoxNo.requestFocus();

        Button btnFinishBox = findViewById(R.id.buttonFinishBox);
        // Call the method you already created
        btnFinishBox.setOnClickListener(this::onCloseBox);

        lv_itemList.setOnItemClickListener((parent, view, position, id) -> {
            PickingModel selectedItem = PickingModelList.get(position);
            showEditBoxNoConfirmDialog(selectedItem);
        });

    }

    private void initView() {
        _lblUser = findViewById(R.id.lblUser);
        _lblTO = findViewById(R.id.lblTO2);
        _lblOrder = findViewById(R.id.lblInvoice2);
        _lblDelivery = findViewById(R.id.lblDelivery2);
        _lblDes = findViewById(R.id.lblDes);
        _Mat = findViewById(R.id.tagMat);
        _Batch = findViewById(R.id.tagBatch);
        _Qty = findViewById(R.id.tagQty);
        _BoxNo = findViewById(R.id.tagBoxNoPick1);
        _BoxMat = findViewById(R.id.tagBoxMatPick);
        lv_itemList = findViewById(R.id.lv_itemList);

        _lblUser.setText(_user_data);
        _lblTO.setText(_Track_data);
        _lblOrder.setText(_Order_data);
        _lblDelivery.setText(_Delivery_data);
        _lblDes.setText("");
    }

    private void initDB() {
        _notification = Notification.createNotification(getApplicationContext());
        _vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);
        pickingDB = new PickingDB(this);
        masterPickingDB = new MasterPickingDB(this);
        PickingModelList = pickingDB.getEveryTrack();
        ShowItemList(PickingModelList);
    }

    private void initLog() {
        LOG_FILE = Settings.Global.getString(getContentResolver(), Settings.Global.DEVICE_NAME) + "_" + getDateName() + "_P.csv";
        IniLogFile();
    }

    public void onCloseBox(View v) {
        finalizeBox();
    }

    private void finalizeBox() {
        // Check if all items in current box are complete
        boolean allComplete = true;
        String currentBoxNo = _BoxNo.getText().toString();

        for (PickingModel item : PickingModelList) {
            if (currentBoxNo.equals(item.getBoxNo())) {
                try {
                    int scannedQty = Integer.parseInt(item.getScan());
                    int expectedQty = Integer.parseInt(item.getExpectedQty());
                    if (scannedQty < expectedQty) {
                        allComplete = false;
                        break;
                    }
                } catch (NumberFormatException e) {
                    Log.e("PickingScan", "Error parsing quantities", e);
                    allComplete = false;
                    break;
                }
            }
        }

        if (!allComplete) {
            new AlertDialog.Builder(this)
                    .setTitle("Warning")
                    .setMessage("Not all items in this box are complete. Close anyway?")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Yes", (dialog, which) -> {
                        proceedWithBoxClosing();
                    })
                    .show();
        } else {
            proceedWithBoxClosing();
        }
    }

    private void proceedWithBoxClosing() {
        isBoxClosingTriggered = true;
        String currentBoxNo = _BoxNo.getText().toString();

        // Update all items in current box
        for (PickingModel item : PickingModelList) {
            if (currentBoxNo.equals(item.getBoxNo())) {
                try {
                    int scannedQty = Integer.parseInt(item.getScan());
                    int expectedQty = Integer.parseInt(item.getExpectedQty());
                    String status = (scannedQty >= expectedQty) ? "2" : item.getStatus();

                    pickingDB.updateItemStatus(
                            item.getTrack(),
                            item.getOrder(),
                            item.getChannel(),
                            item.getMat(),
                            item.getBatch(),
                            status
                    );
                    item.setStatus(status);
                } catch (NumberFormatException e) {
                    Log.e("PickingScan", "Error parsing quantities", e);
                    // Handle error or set default status
                    item.setStatus("1");
                }
            }
        }

        saveCurrentBoxLog();
        generateNextBoxNo();
        // Refresh data
        PickingModelList = pickingDB.getEveryTrack();
        ShowItemList(PickingModelList);
        if (isPickingComplete()) {
            new AlertDialog.Builder(this)
                    .setMessage("Finished this track")
                    .setPositiveButton("OK", (dialog, which) -> finish())
                    .show();
        }

        // Clear fields for next box
        _Mat.setText("");
        _Batch.setText("");
        _Qty.setText("");
        _BoxMat.setText("");
        _BoxMat.requestFocus();

        isBoxClosingTriggered = false;
    }

    @SuppressLint("SetTextI18n")
    private void generateNextBoxNo() {
        boxCounter++;
        String newBoxNo = String.format(Locale.US, "%03d", boxCounter);
        _BoxNo.setText(newBoxNo);
        if (adapter != null) {
            adapter.setCurrentBoxNo(newBoxNo);
        }
        if (_lblBoxNo != null) {
            _lblBoxNo.setText("Box No: " + newBoxNo);
        }// optional if you have _lblBoxNo in UI
    }

    private void saveCurrentBoxLog() {
        for (PickingModel item : PickingModelList) {
            if (item.isUpdated()) {
                TagToLogFile(item); // log only edited
                item.setUpdated(false); // reset flag after logging
            }
        }
    }

    @Override
    public boolean onKey(View v, int keyCode, KeyEvent event) {
        if (adapter != null) {
            adapter.clearHighlight();
        }
        if (keyCode == KeyEvent.KEYCODE_ENTER && event.getAction() == KeyEvent.ACTION_UP) {

            if (v.equals(_BoxNo)) {
                if (_BoxNo.length() > 0) {
                    _BoxMat.requestFocus();
                } else {
                    showToast("Please enter Box No");
                }
            } else if (v.equals(_BoxMat)) {
                if (_BoxMat.length() > 0) {
                    if (adapter != null) {
                        adapter.clearHighlight();
                    }

                    _Mat.requestFocus();
                } else {
                    showToast("Please enter Box Material Code");
                }
            } else if (v.equals(_Mat)) {
                handleMatInput(_Mat.getText().toString());
            } else if (v.equals(_Batch)) {
                validateBatchAndProceed();
            } else if (v.equals(_Qty)) {
                handleQtyInput();
            }
            return true;
        }
        return false;
    }

    private void validateBatchAndProceed() {
        String batchInput = _Batch.getText().toString().trim();
        String matInput = _Mat.getText().toString().trim();

        if (isBatchValid(matInput, batchInput)) {
            // Find and highlight the matching item
            for (int i = 0; i < PickingModelList.size(); i++) {
                PickingModel item = PickingModelList.get(i);
                String itemMat = item.getMat();
                String itemBatch = item.getBatch();

                // Handle case where matInput might be EAN code
                String actualMat = matInput;
                String matCodeFromEan = pickingDB.getMatCodeByEan(matInput);
                if (matCodeFromEan != null && !matCodeFromEan.isEmpty()) {
                    actualMat = matCodeFromEan;
                }

                if (itemMat.equals(actualMat) && itemBatch.equals(batchInput)) {
                    adapter.setHighlightedPosition(i);
                    adapter.notifyDataSetChanged();
                    lv_itemList.smoothScrollToPosition(i);
                    break;
                }
            }

            try {
                if (_Qty != null) {
                    _Qty.requestFocus();
                }
            } catch (Exception e) {
                Log.e("DEBUG", "Exception during _Qty.requestFocus()", e);
            }
        } else {
            showBatchWarningDialog();
        }
    }

//    private void validateBatchAndProceed() {
//        String batchInput = _Batch.getText().toString().trim();
//        String matInput = _Mat.getText().toString().trim();
//
//        if (isBatchValid(matInput, batchInput)) {
//            try {
//                if (_Qty != null) {
//                    _Qty.requestFocus();
//                } else {
//                    Log.e("DEBUG", "_Qty is NULL!");
//                }
//            } catch (Exception e) {
//                Log.e("DEBUG", "Exception during _Qty.requestFocus()", e);
//            }
//        } else {
//            showBatchWarningDialog();
//        }
//    }

    private void handleMatInput(String input) {
        if (input.startsWith(("885"))) {
            handleEAN(input);
        } else if (input.contains("-")) {
            handleDashCode(input);
        } else if (input.length() > 13 ) {
            handleCarterCode(input);
        } else {
            showToast("Unknown material code format");
            notifyNG();
        }
    }

    @SuppressLint("SetTextI18n")
    private void handleEAN(String ean) {
        MasterPickingModel master = masterPickingDB.getByEanCode(ean); // have to be able to read EAN in master file
        if (master == null) {
            _lblDes.setText("Not found this Material in Master file");
//            notifyNG();
            return;
        }

        if (master.getEan() == null || master.getEan().isEmpty()) {
            showToast("Invalid EAN in master");
            return;
        }
        List<PickingModel> list = pickingDB.getMatchingItemByEanCode(_Track_data, _Order_data, _Delivery_data, ean); // have to set this query in masterPickingDB
        if (list == null || list.isEmpty()) {
            _lblDes.setText("EAN not found in picking list");
//            showToast("EAN not matched in picking DB");
            notifyNG();
            return;
        }
        PickingModel model = list.get(0);
        PickingModelList.clear();
        PickingModelList.add(model);

        try {
            String expectedQtyStr = model.getExpectedQty();
            if (expectedQtyStr == null || expectedQtyStr.isEmpty()) {
                showToast("Expected Qty is missing");
                return;
            }
            int expectedScanQty = Integer.parseInt(expectedQtyStr);
            model.setDisplayExpectedQty(String.valueOf(expectedScanQty));
        } catch (NumberFormatException e) {
            _lblDes.setText("Invalid expected qty");
            showToast("Expected Qty not a number");
            Log.e("PickingScanActivity", "Invalid ExpectedQty: " + model.getExpectedQty(), e);
            return;
        }
        _lblDes.setText(master.getDes());
        _Mat.setText(master.getEan());
        _Batch.requestFocus();
    }

    @SuppressLint("SetTextI18n")
    private void handleDashCode(String dashCode) { // for this one i'm not sue how to find description in master file
        String[] parts = dashCode.split("-");
        if (parts.length < 2) return;

        String matCode = parts[0];
        int packQty;
        try {
            packQty = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            showToast("Invalid pack quantity");
            notifyNG();
            return;
        }

        String ean = pickingDB.getEanByMatCode(matCode);
        if (ean == null || ean.isEmpty()) {
            _lblDes.setText("EAN not found for matCode in PickingDB");
            notifyNG();
            return;
        }

        MasterPickingModel master = masterPickingDB.getByEanCode(ean);
        if (master == null) {
            _lblDes.setText("Not found in master DB");
            notifyNG();
            return;
        }

        _lblDes.setText((master.getDes()));
        List<PickingModel> list = pickingDB.getMatchingItemByMatCode(_Track_data, _Order_data, _Delivery_data, matCode);
        if (list.isEmpty()) {
            showToast("Material not matched");
            notifyNG();
            return;
        }

        int expectedScanQty = Integer.parseInt(list.get(0).getExpectedQty()) / packQty;
        PickingModel model = list.get(0);
        PickingModelList.clear();
        PickingModelList.add(model);
        model.setDisplayExpectedQty(String.valueOf(expectedScanQty));
        _Mat.setText(matCode);
        _Qty.setText(model.getQty());
        _Qty.requestFocus();
        _Qty.selectAll();
    }

    @SuppressLint("SetTextI18n")
    private void handleCarterCode(String qr) {
        String[] split = qr.split("#");
        if (split.length < 3) return;

        String mat = split[0], batch = split[1]; // keep only number
        int qty = Integer.parseInt(split[2].replaceAll("[^0-9]", "")); // keep only number

        String ean = pickingDB.getEanByMatCode(mat);
        if (ean == null) {
            _lblDes.setText("EAN not found for material " + mat);
            notifyNG();
            return;
        }

        MasterPickingModel master = masterPickingDB.getByEanCode(ean);
        if (master == null) {
            _lblDes.setText("Not found in Master DB for EAN: " + ean);
            notifyNG();
            return;
        }

        _lblDes.setText(master.getDes());
        List<PickingModel> list = pickingDB.getItemByMatAndBatch(_Track_data, _Order_data, _Delivery_data, mat, batch); // create query for this one
        if (list.isEmpty()) {
            showToast("Material not matched");
            notifyNG();
            return;
        }

        int expectedScanQty = Integer.parseInt(list.get(0).getExpectedQty())/ qty;
        PickingModel model = list.get(0);
        PickingModelList.clear();
        PickingModelList.add(model);
        model.setDisplayExpectedQty(String.valueOf(expectedScanQty));
        _Mat.setText(mat);
        _Batch.setText(batch);
        _Qty.setText(model.getQty());
        _Qty.requestFocus();
        _Qty.selectAll();
    }

    private boolean isBatchValid(String matCodeOrEan, String batch) {
        if (matCodeOrEan == null || matCodeOrEan.isEmpty() || batch == null || batch.isEmpty()) {
            return false;
        }

        // Normalize EAN to matCode if needed
        String matCode = matCodeOrEan;
        if (matCodeOrEan.length() >= 12) { // Assuming EAN is 12-13+ digits
            String possibleMat = pickingDB.getMatCodeByEan(matCodeOrEan);
            if (possibleMat != null && !possibleMat.isEmpty()) {
                matCode = possibleMat;
            }
        }

        List<PickingModel> batchList = pickingDB.getItemByMatAndBatch(
                _Track_data, _Order_data, _Delivery_data, matCode, batch
        );

        return !batchList.isEmpty();
    }


    private void handleQtyInput() {
        if (PickingModelList.isEmpty()) return;
        String input = _Mat.getText().toString().trim();
        String inputBatch = _Batch.getText().toString().trim(); // if batch is required
        String inputBoxNo = _BoxNo.getText().toString().trim();
        String inputBoxMat = _BoxMat.getText().toString().trim();

        String inputMat = input;
        String matCodeFromEan = pickingDB.getMatCodeByEan(input);
        if (matCodeFromEan != null && !matCodeFromEan.isEmpty()) {
            inputMat = matCodeFromEan;
        }

        // Find the correct model
        PickingModel model = null;
        for (PickingModel item : PickingModelList) {
            if (item.getMat().equals(inputMat) && item.getBatch().equals(inputBatch)) {
                model = item;
                break;
            }
        }

        if (model == null) {
            showToast("No matching item found");
            notifyNG();
            return;
        }

        int scannedQty = Integer.parseInt(model.getScan());
        int enteredQty = Integer.parseInt(_Qty.getText().toString());
        int expectedScanQty = Integer.parseInt(model.getExpectedQty());

        int newScan = scannedQty + enteredQty;
        if (newScan > expectedScanQty) {
            notifyNG();
            showToast("Over Qty");
            _Qty.selectAll();
        } else {

            String status = (newScan >= expectedScanQty && !inputBoxNo.isEmpty()) ? "2" : "1";
            pickingDB.updateItemCompleted(
                    model.getTrack(),
                    model.getOrder(),
                    model.getChannel(),
                    model.getMat(),
                    model.getBatch(),
                    inputBoxNo,
                    inputBoxMat,
                    String.valueOf(newScan),
                    status
            );
            model.setScan(String.valueOf(newScan));
            model.setStatus(status);
            model.setBoxNo(inputBoxNo);
            PickingModelList = pickingDB.getEveryTrack();
            for (PickingModel item : PickingModelList) {
                if (item.getMat().equals(model.getMat()) && item.getBatch().equals(model.getBatch())) {
                    item.setScan(String.valueOf(newScan));
                    item.setStatus(status);
                    break;
                }
            }

            // Refresh view
//            ShowItemList(PickingModelList);
//            highlightScannedItem(inputMat);
//            notifyOK();
            adapter.notifyDataSetChanged();

            // Update in-memory list item only
            ShowItemList(PickingModelList);
//            highlightScannedItem(inputMat);
            notifyOK();
            TagToLogFile(model);

            if (adapter != null) {
                adapter.clearHighlight();
            }


//            PickingModelList = pickingDB.getEveryTrack();
//            ShowItemList(PickingModelList);
//            highlightScannedItem(inputMat);
//            notifyOK();


            _Mat.setText("");
            _Batch.setText("");
            _Qty.setText("");
            _Mat.requestFocus();

            if (isPickingComplete()) {
                new AlertDialog.Builder(this)
                        .setMessage("Finished this Task")
                        .setPositiveButton("OK", (dialog, which) -> finish())
                        .show();
            }

        }
    }

    private boolean isPickingComplete() {
        for (PickingModel item : PickingModelList) {
            try {
                int scanned = Integer.parseInt(item.getScan());
                int expected = Integer.parseInt(item.getExpectedQty());
                if (scanned < expected || item.getBoxNo().isEmpty() || !"2".equals(item.getStatus())) {
                    return false;
                }
            } catch (NumberFormatException e) {
                return false;
            }
        }
        return true;
    }

    private void showEditBoxNoInputDialog(PickingModel item) {
        final EditText input = new EditText(this);
        input.setText(item.getBoxNo()); // current box no.
        input.setSelection(input.getText().length()); // cursor at end

        new AlertDialog.Builder(this)
                .setTitle("Enter new Box No")
                .setView(input)
                .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                .setPositiveButton("OK", (dialog, which) -> {
                    String newBoxNo = input.getText().toString().trim();
                    if (!newBoxNo.isEmpty() && !newBoxNo.equals(item.getBoxNo())) {
                        updateBoxNoForItem(item, newBoxNo);
                    } else {
                        showToast("Box no unchanged or empty");
                    }
                })
                .show();
    }

    private void updateBoxNoForItem(PickingModel item, String newBoxNo) {
        pickingDB.updateBoxNo(
                item.getTrack(),
                item.getOrder(),
                item.getChannel(),
                item.getMat(),
                item.getBatch(),
                newBoxNo
        );

        item.setBoxNo(newBoxNo);
        item.setUpdated(true);
        adapter.notifyDataSetChanged();
        showToast("Box No updated to " + newBoxNo);
    }

    public void onBackPressed()
    {
        Intent intent = new Intent();
        setResult(RESULT_OK,intent);
        finish();
    }

    private static String getTimeStamp(){
        final Date date = new Date(System.currentTimeMillis());
        return new SimpleDateFormat("yyyy/MM/dd,HH:mm:ss", Locale.US).format(date);
    }
    private static String getDateName(){
        final Date date = new Date(System.currentTimeMillis());
        return new SimpleDateFormat("yyyyMMdd", Locale.US).format(date);
    }

    private void TagToLogFile(PickingModel model) { //save more detail
        if (PickingModelList.isEmpty()) return;
        StringBuilder data = new StringBuilder();
        data.append(getTimeStamp()); // // Timestamp
        data.append(",").append(Settings.Global.getString(getContentResolver(), Settings.Global.DEVICE_NAME)); // Device name
        data.append(",").append(_lblUser.getText().toString()); // Operator/user
        data.append(",").append(_Delivery_data); // Channel
        data.append(",").append(_Track_data); // Track ID
        data.append(",").append(_Order_data); // Invoice/order

        data.append(",").append(model.getMat()); // Material Code
        data.append(",").append(model.getEan()); // EAN
        data.append(",").append(model.getBatch()); // Batch
        data.append(",").append(_lblDes.getText().toString()); // Material Description
        data.append(",").append(_Qty.getText().toString()); // Quantity
        data.append(",").append(model.getUnit()); // Unit

        data.append(",").append(model.getNumerator()); // Numerator
        data.append(",").append(model.getScan()); // Scan (total scanned so far)
        data.append(",").append(model.getExpectedQty()); // Expected Qty
        data.append(",").append(model.getTotalMin()); // Total Min
        data.append(",").append(model.getTotalMax()); // Total Max
        data.append(",").append(_BoxNo.getText().toString()); // Box No
        data.append(",").append(_BoxMat.getText().toString()); // Box Material
        data.append(",").append(model.getStatus()); // Status

        writeToLogFile(data + "\n"); // Calls writeToLogFile() to actually save this string into the log file.
    }

    private void writeToLogFile(String data) {
        File file = new File(getExternalFilesDir(null), LOG_FILE);
        try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(file, true), StandardCharsets.UTF_8))) {
            writer.write(data);
        } catch (Exception e) {
            Log.e("PickingScanActivity", "Failed to write log file", e);
        }
    }

    private void IniLogFile() {
        File file = new File(getExternalFilesDir(null), LOG_FILE);
        if (!file.exists()) {
            try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(file, true), StandardCharsets.UTF_8))) {
                String header = "Date,Time,HHName,Operator ID,Delivery,Track ID,Invoice," +
                        "Material Code,EAN,Batch,Material Description,Quantity,Unit," +
                        "Numerator,Scan,ExpectedQty,Total Min,Total Max,Box No,Box Material,Status";
                writer.write(header + "\n");
            } catch (Exception e) {
                Log.e("PickingScanActivity", "Failed to initialize log file", e);
            }
        }
    }
    private void notifyOK() {
        try {
            _notification.startLed(Notification.Led.GREEN, 50, 50, 3);
            _notification.startBuzzer(8, 100, 100, 1);
            _vibrator.vibrate(VibrationEffect.createWaveform(new long[]{0, 100, 100}, -1));
            Thread.sleep(100);
            _notification.startBuzzer(11, 100, 100, 1);
            _vibrator.vibrate(VibrationEffect.createWaveform(new long[]{0, 100, 100}, -1));
            Thread.sleep(100);
            _notification.startBuzzer(15, 100, 100, 1);
            _vibrator.vibrate(VibrationEffect.createWaveform(new long[]{0, 100, 100}, -1));
        } catch (InterruptedException e) {
            Log.e("PickingScanActivity", "notifyOK interrupted", e);
            Thread.currentThread().interrupt();
        }
    }

    private void notifyNG() {
        try {
            for (int i = 0; i < 5; i++) {
                _notification.startLed(Notification.Led.RED, 60, 60, 1);
                _notification.startBuzzer(7, 60, 60, 1);
                _vibrator.vibrate(VibrationEffect.createWaveform(new long[]{0, 60}, -1));
                Thread.sleep(60);
                _notification.startLed(Notification.Led.RED, 60, 60, 1);
                _notification.startBuzzer(5, 60, 60, 1);
                _vibrator.vibrate(VibrationEffect.createWaveform(new long[]{0, 60}, -1));
                Thread.sleep(60);
            }
        } catch (InterruptedException e) {
            Log.e("PickingScanActivity", "notifyNG interrupted", e);
            Thread.currentThread().interrupt();
        }
    }

    private void showToast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    private void showBatchWarningDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Warning")
                .setMessage("The batch you entered doesn't match this material. Please check and try again.")
                .setCancelable(false)
                .setPositiveButton("OK", (dialog, which) -> {
                    dialog.dismiss();
                    _Batch.setText("");
                    _Batch.requestFocus();
                })
                .show();
    }

    private void showEditBoxNoConfirmDialog(PickingModel item) {
        new AlertDialog.Builder(this)
                .setTitle("Edit Box No.")
                .setMessage("Edit box no. for this item?")
                .setNegativeButton("No", (dialog, which) -> dialog.dismiss())
                .setPositiveButton("Yes", (dialog, which) -> {
                    dialog.dismiss();
                    showEditBoxNoInputDialog(item);
                })
                .show();
    }

    private void ShowItemList(List<PickingModel> everyItem) {
        if (adapter == null) {
            adapter = new PickingAdapter(this, everyItem);
            lv_itemList.setAdapter(adapter);
        } else {
            adapter.updateData(everyItem);
        }
    }
    private void highlightScannedItem(String matCode) {
        for (int i = 0; i < PickingModelList.size(); i++) {
            if (PickingModelList.get(i).getMat().equals(matCode)) {
                if (adapter != null) {
                    adapter.setHighlightedPosition(i);
                    adapter.notifyDataSetChanged();
                }
                lv_itemList.smoothScrollToPosition(i);
                break;
            }
        }
    }

}