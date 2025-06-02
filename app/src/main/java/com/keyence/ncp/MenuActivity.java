package com.keyence.ncp;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.keyence.ncp.master.MasterActivity;
import com.keyence.ncp.master.MasterPickingDB;
import com.keyence.ncp.master.MasterPickingModel;
import com.keyence.ncp.master.MasterWeightDB;
import com.keyence.ncp.master.MasterWeightModel;
import com.keyence.ncp.picking.PickingActivity;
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
import java.util.logging.Level;
import java.util.logging.Logger;

public class MenuActivity extends AppCompatActivity {
    private final static String PICKING_MASTER = "picking_master.csv";
    private final static String WEIGHT_MASTER = "weight_master.csv";
    private static final Logger LOGGER = Logger.getLogger(MenuActivity.class.getName());
    private String _user_data = "";
    TextView _lblUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_menu);

        Intent intent = getIntent();
        _user_data = intent.getStringExtra("USER");

        try {
            Files.createDirectories(Paths.get(getExternalFilesDir(null) + "/master"));
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "Thread interrupted", e);
        }

        _lblUser = findViewById(R.id.lblUser);
        _lblUser.setText(_user_data);

    }
    @Override
    public void onBackPressed()
    {
        Intent intent = new Intent();
        setResult(RESULT_OK,intent);
        finish();
    }
    public void GoToPicking(View view) {

        try {

            Thread t = new Thread(new Runnable() {
                @Override
                public void run() {
                    loadPickingMaster();
                }});

            t.start(); // spawn thread
            t.join();  // wait for thread to finish
        } catch (InterruptedException e) {
            LOGGER.log(Level.WARNING, "Thread interrupted", e);
        }

        runOnUiThread(new Runnable() {
            public void run() {
                final Toast toast =   Toast.makeText(MenuActivity.this, "Success", Toast.LENGTH_SHORT);
                toast.show();
            }
        });

        Intent intent = new Intent(this, PickingActivity.class);
        intent.putExtra("USER", _user_data);
//        startActivityForResult(intent,2);
        startActivity(intent);

    }

    public void GoToWeight(View view) {

        new Thread(() -> {
            loadPickingMaster();  // these stay on background thread
            loadWeightMaster();

            // move UI updates to main thread
            runOnUiThread(() -> {
                Toast.makeText(MenuActivity.this, "Success", Toast.LENGTH_SHORT).show();

                Intent intent = new Intent(MenuActivity.this, WeightActivity.class);
                intent.putExtra("USER", _user_data);
                startActivity(intent);
            });
        }).start();
    }


//    public void GoToWeight(View view) {
//
//        try {
//
//            Thread t = new Thread(new Runnable() {
//                @Override
//                public void run() {
//                    loadPickingMaster();
//                    loadWeightMaster();
//                }});
//
//            t.start(); // spawn thread
//            t.join();  // wait for thread to finish
//        } catch (InterruptedException e) {
//            LOGGER.log(Level.WARNING, "Thread interrupted", e);
//        }
//
//        runOnUiThread(new Runnable() {
//            public void run() {
//                final Toast toast =   Toast.makeText(MenuActivity.this, "Success", Toast.LENGTH_SHORT);
//                toast.show();
//            }
//        });
//
//        Intent intent = new Intent(this, WeightActivity.class);
//        intent.putExtra("USER", _user_data);
////        startActivityForResult(intent,2);
//        startActivity(intent);
//
//    }

    public void GoToMaster(View view) {
        try {
            Thread t = new Thread(() -> {
                loadWeightMaster();     // load weight_master.csv
                loadPickingMaster();   // also load picking_master.csv
            });

            t.start(); // spawn thread
            t.join();  // wait for thread to finish

        } catch (InterruptedException e) {
            LOGGER.log(Level.WARNING, "Thread interrupted", e);
        }

        runOnUiThread(() -> Toast.makeText(MenuActivity.this, "Success", Toast.LENGTH_SHORT).show());

        Intent intent = new Intent(this, MasterActivity.class);
        intent.putExtra("USER", _user_data);
        intent.putExtra("MODE", "Delivery");
//        startActivityForResult(intent,2);
        startActivity(intent);

    }
    private void loadPickingMaster() {
        File file = new File(getExternalFilesDir(null) + "/master", PICKING_MASTER);
        if (!file.exists()) {
            runOnUiThread(() -> Toast.makeText(this, "Picking master file not found", Toast.LENGTH_LONG).show());
            return;
        }
        try {
            BufferedReader bufferedReader = new BufferedReader(
                    new InputStreamReader(Files.newInputStream(file.toPath()),
                            StandardCharsets.UTF_8)
            );

            String ArrayData;
            MasterPickingDB masterPickingDB = new MasterPickingDB(MenuActivity.this);
            boolean clear_success = masterPickingDB.Clear();

            while ((ArrayData = bufferedReader.readLine()) != null) {
                String[] DataRead = ArrayData.split(",");
                if (DataRead.length == 4) {
                    MasterPickingModel masterPickingModel = null;
                    try {
                        String data1 = DataRead[0].trim().toUpperCase();
                        String data2 = DataRead[1];
                        double minWeight = Double.parseDouble(DataRead[2]);
                        double maxWeight = Double.parseDouble(DataRead[3]);

                        masterPickingModel = new MasterPickingModel(data1, data2, minWeight, maxWeight);

                    } catch (NumberFormatException e) {
                        Log.e("PickingMaster", "Invalid weight in line: " + ArrayData);

                    } catch (Exception e) {
                        bufferedReader.close();
                        runOnUiThread(() ->
                                Toast.makeText(MenuActivity.this, "Error adding picking master", Toast.LENGTH_SHORT).show()
                        );
                    }

                    if (masterPickingModel != null) {
                        boolean success = masterPickingDB.addOne(masterPickingModel);
                    }
                }


            }

            bufferedReader.close();
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Error loading picking master", e);
            runOnUiThread(() -> Toast.makeText(MenuActivity.this, "Error loading picking master file", Toast.LENGTH_SHORT).show());
        }

    }
    private void loadWeightMaster() {
        File file = new File(getExternalFilesDir(null) + "/master", WEIGHT_MASTER);
        if (!file.exists()) {
            runOnUiThread(() -> Toast.makeText(this, "File not found: " + file.getAbsolutePath(), Toast.LENGTH_LONG).show());
            return;
        }
        try {
            BufferedReader bufferedReader = new BufferedReader(
                    new InputStreamReader(Files.newInputStream(file.toPath()),
                            StandardCharsets.UTF_8)
            );


            MasterWeightDB masterWeightDB = new MasterWeightDB(MenuActivity.this);
            boolean clear_success = masterWeightDB.Clear();

            String ArrayData;
            while ((ArrayData = bufferedReader.readLine()) != null) {
                String[] DataRead = ArrayData.split(",");

                if (DataRead.length == 3) {
                    MasterWeightModel masterWeightModel = null;
                    try {

                        String data1 = DataRead[0];
                        String data2 = DataRead[1];
                        double expectedWeight = Double.parseDouble(DataRead[2]);

                        MasterWeightModel model = new MasterWeightModel(data1, data2, expectedWeight,false);
                        boolean success = masterWeightDB.addOne(model);

                    } catch (NumberFormatException e) {
                        Log.e("WeightMaster", "Invalid weight: " + DataRead[2]);
                    } catch (Exception e) {
                        LOGGER.log(Level.WARNING, "Thread interrupted", e);
                        runOnUiThread(() -> Toast.makeText(MenuActivity.this, "Error adding weight master", Toast.LENGTH_SHORT).show());
                    }
                }
            }
            bufferedReader.close();
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Thread interrupted", e);
            runOnUiThread(() -> Toast.makeText(MenuActivity.this, "Error loading file", Toast.LENGTH_SHORT).show());
        }
    }
}
