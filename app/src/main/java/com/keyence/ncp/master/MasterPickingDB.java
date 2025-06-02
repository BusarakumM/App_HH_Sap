package com.keyence.ncp.master;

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
    public static final String COLUMN_MAT = "MAT";
    public static final String COLUMN_DES = "DES";
    public static final String COLUMN_MIN_WEIGHT = "MIN_WEIGHT";
    public static final String COLUMN_MAX_WEIGHT = "MAX_WEIGHT";


    public MasterPickingDB(@Nullable Context context) {
        super(context, "master_picking.db", null, 1);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String CreateTableStatement = "CREATE TABLE " + MASTER_PICKING_TABLE + " (" +
                COLUMN_MAT + " TEXT, " +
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
        if (masterPickingModel.getMat() == null || masterPickingModel.getMat().isEmpty()) return false;

        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COLUMN_MAT, masterPickingModel.getMat());
        cv.put(COLUMN_DES, masterPickingModel.getDes());
        cv.put(COLUMN_MIN_WEIGHT, masterPickingModel.getMinWeight());
        cv.put(COLUMN_MAX_WEIGHT,masterPickingModel.getMaxWeight());

        long insert = db.insertWithOnConflict(MASTER_PICKING_TABLE, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
        db.close();
        return insert != -1;

    }

    public boolean deleteOneMat(MasterPickingModel model) {
        if (model.getMat() == null || model.getMat().isEmpty()) return false;

        SQLiteDatabase db = this.getWritableDatabase();
        int rowsDeleted = db.delete(MASTER_PICKING_TABLE, COLUMN_MAT + " = ?", new String[]{model.getMat().trim()});
        db.close();
        return rowsDeleted > 0;
    }


    //    public boolean deleteOneMat(MasterPickingModel masterPickingModel){
//
//        SQLiteDatabase db = this.getWritableDatabase();
//        String queryString = "DELETE FROM " + MASTER_PICKING_TABLE + " WHERE " + COLUMN_MAT + " = " + masterPickingModel.getMat() ;
//        Cursor cursor = db.rawQuery(queryString, null);
//
//        if (cursor.moveToFirst()){
//            return true;
//        }else {
//            return false;
//        }
//
//    }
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
    public List<MasterPickingModel> getEveryMat() {
        List<MasterPickingModel> returnList = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = null;

        try {
            cursor = db.rawQuery("SELECT * FROM " + MASTER_PICKING_TABLE, null);
            if (cursor.moveToFirst()) {
                do {
                    String mat = cursor.getString(0);
                    String des = cursor.getString(1);
                    double minWeight = cursor.getDouble(2);
                    double maxWeight = cursor.getDouble(3);
                    returnList.add(new MasterPickingModel(mat, des, minWeight, maxWeight));
                } while (cursor.moveToNext());
            }
        } finally {
            if (cursor != null) cursor.close();
            db.close();
        }

        return returnList;
    }

    public List<MasterPickingModel> getMasterModelWithMat(String inputMat) {
        List<MasterPickingModel> returnList = new ArrayList<>();
        if (inputMat == null || inputMat.trim().isEmpty()) return returnList;

        try (SQLiteDatabase db = this.getReadableDatabase(); Cursor cursor = db.rawQuery(
                "SELECT * FROM " + MASTER_PICKING_TABLE + " WHERE UPPER(TRIM(" + COLUMN_MAT + ")) = ?",
                new String[]{inputMat.trim().toUpperCase()}
        )) {

            if (cursor.moveToFirst()) {
                do {
                    String mat = cursor.getString(0);
                    String des = cursor.getString(1);
                    double minWeight = cursor.getDouble(2);
                    double maxWeight = cursor.getDouble(3);
                    returnList.add(new MasterPickingModel(mat, des, minWeight, maxWeight));
                } while (cursor.moveToNext());
            }
        }

        return returnList;
    }
}