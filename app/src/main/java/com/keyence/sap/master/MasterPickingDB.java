package com.keyence.sap.master;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

public class MasterPickingDB extends SQLiteOpenHelper {
    public static final String MASTER_PICKING_TABLE = "MASTER_PICKING_TABLE";
    public static final String COLUMN_EAN = "EAN";
    public static final String COLUMN_DES = "DES";
    public static final String COLUMN_MIN_WEIGHT = "MIN_WEIGHT";
    public static final String COLUMN_MAX_WEIGHT = "MAX_WEIGHT";


    public MasterPickingDB(@Nullable Context context) {
        super(context, "master_picking.db", null, 1);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String CreateTableStatement = "CREATE TABLE " + MASTER_PICKING_TABLE + " (" +
                COLUMN_EAN + " TEXT, " +
                COLUMN_DES + " TEXT, " +
                COLUMN_MIN_WEIGHT + " REAL," +
                COLUMN_MAX_WEIGHT + " REAL)";

        db.execSQL(CreateTableStatement);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + MASTER_PICKING_TABLE);
        onCreate(db);

    }

    public boolean addOne(MasterPickingModel masterPickingModel){
        if (masterPickingModel.getEan() == null || masterPickingModel.getEan().isEmpty()) return false;

        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COLUMN_EAN, masterPickingModel.getEan());
        cv.put(COLUMN_DES, masterPickingModel.getDes());
        cv.put(COLUMN_MIN_WEIGHT, masterPickingModel.getMinWeight());
        cv.put(COLUMN_MAX_WEIGHT,masterPickingModel.getMaxWeight());

        long insert = db.insertWithOnConflict(MASTER_PICKING_TABLE, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
        db.close();
        return insert != -1;

    }

    public boolean Clear() {
        SQLiteDatabase db = this.getWritableDatabase();
        try {
            db.execSQL("DELETE FROM " + MASTER_PICKING_TABLE);
            db.close();
            return true;
        } catch (Exception e) {
            db.close();
            return false;
        }
    }
    public List<MasterPickingModel> getEveryEAN() {
        List<MasterPickingModel> returnList = new ArrayList<>();

        try (SQLiteDatabase db = this.getReadableDatabase(); Cursor cursor = db.rawQuery("SELECT * FROM " + MASTER_PICKING_TABLE, null)) {
            if (cursor.moveToFirst()) {
                do {
                    String ean = cursor.getString(0);
                    String des = cursor.getString(1);
                    double minWeight = cursor.getDouble(2);
                    double maxWeight = cursor.getDouble(3);
                    returnList.add(new MasterPickingModel(ean, des, minWeight, maxWeight));
                } while (cursor.moveToNext());
            }
        }

        return returnList;
    }

    public MasterPickingModel getByEanCode(String ean) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT " +
                COLUMN_EAN + ", " +
                COLUMN_DES + ", " +
                COLUMN_MIN_WEIGHT + ", " +
                COLUMN_MAX_WEIGHT +
                " FROM " + MASTER_PICKING_TABLE + " WHERE " + COLUMN_EAN + " = ?", new String[]{ean});

        if (cursor.moveToFirst()) {
            MasterPickingModel model = new MasterPickingModel(
                    cursor.getString(0),  // ean
                    cursor.getString(1),  // des
                    cursor.getDouble(2),  // minWeight
                    cursor.getDouble(3)   // maxWeight
            );
            cursor.close();
            return model;
        }
        cursor.close();
        return null;
    }

    public List<MasterPickingModel> getMasterModelWithEan(String inputEan) {
        List<MasterPickingModel> returnList = new ArrayList<>();
        if (inputEan == null || inputEan.trim().isEmpty()) return returnList;

        try (SQLiteDatabase db = this.getReadableDatabase(); Cursor cursor = db.rawQuery(
                "SELECT * FROM " + MASTER_PICKING_TABLE + " WHERE UPPER(TRIM(" + COLUMN_EAN + ")) = ?",
                new String[]{inputEan.trim().toUpperCase()}
        )) {

            if (cursor.moveToFirst()) {
                do {
                    String ean = cursor.getString(0);
                    String des = cursor.getString(1);
                    double minWeight = cursor.getDouble(2);
                    double maxWeight = cursor.getDouble(3);
                    returnList.add(new MasterPickingModel(ean, des, minWeight, maxWeight));
                } while (cursor.moveToNext());
            }
        }

        return returnList;
    }
}