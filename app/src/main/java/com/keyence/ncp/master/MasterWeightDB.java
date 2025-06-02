package com.keyence.ncp.master;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

public class MasterWeightDB extends SQLiteOpenHelper {
    public static final String MASTER_WEIGHT_TABLE = "MASTER_WEIGHT_TABLE";
    public static final String COLUMN_BOX_CODE = "BOX_CODE";
    public static final String COLUMN_DES = "DES";
    public static final String COLUMN_EXPECTED_WEIGHT = "EXPECTED_WEIGHT";
    public MasterWeightDB(@Nullable Context context) {
        super(context, "master_weight.db", null, 1);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String CreateTableStatement = "CREATE TABLE " + MASTER_WEIGHT_TABLE + " (" +
                COLUMN_BOX_CODE + " TEXT, " +
                COLUMN_DES + " TEXT, " +
                COLUMN_EXPECTED_WEIGHT + " REAL)";

        db.execSQL(CreateTableStatement);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {

    }
    public boolean addOne(MasterWeightModel masterWeightModel){

        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COLUMN_BOX_CODE, masterWeightModel.getBox_code());
        cv.put(COLUMN_DES, masterWeightModel.getDes());
        cv.put(COLUMN_EXPECTED_WEIGHT, masterWeightModel.getExpectedWeight());

        long insert = db.insert(MASTER_WEIGHT_TABLE,null,cv);
        if (insert == -1){
            return  false;
        }
        else {
            return  true;
        }

    }

    public boolean deleteOneBoxCode(MasterWeightModel masterWeightModel){

        SQLiteDatabase db = this.getWritableDatabase();
        int rows = db.delete(MASTER_WEIGHT_TABLE, COLUMN_BOX_CODE + " = ?", new String[]{masterWeightModel.getBox_code()});
        return rows > 0;


//        String queryString = "DELETE FROM " + MASTER_WEIGHT_TABLE + " WHERE " + COLUMN_BOX_CODE + " = " + masterWeightModel.getBox_code() ;
//        Cursor cursor = db.rawQuery(queryString, null);
//
//        if (cursor.moveToFirst()){
//            return true;
//        }else {
//            return false;
//        }

    }
    public boolean Clear(){
        SQLiteDatabase db = this.getWritableDatabase();
        try {
            db.execSQL("DELETE FROM " + MASTER_WEIGHT_TABLE);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

//        SQLiteDatabase db = this.getWritableDatabase();
//        String queryString = "DELETE FROM " + MASTER_WEIGHT_TABLE ;
//        Cursor cursor = db.rawQuery(queryString, null);
//
//        if (cursor.moveToFirst()){
//            return true;
//        }else {
//            return false;
//        }
//
//    }
    public List<MasterWeightModel> getEveryBoxCode() {
        List<MasterWeightModel> returnList = new ArrayList<>();

        String queryString = "SELECT * FROM " + MASTER_WEIGHT_TABLE;
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(queryString,null);
        if (cursor.moveToFirst()){
            do {
                String Box_Code = cursor.getString(0);
                String Des = cursor.getString(1);
                double expectedWeight = cursor.getDouble(2);

                MasterWeightModel NewMaster = new MasterWeightModel(Box_Code,Des,expectedWeight,false);
                returnList.add(NewMaster);

            }while (cursor.moveToNext());

        }
        else {

        }
        cursor.close();
        db.close();
        return  returnList;
    }

    public List<MasterWeightModel> getMasterModelWithBoxCode(String Input_Box_Code) {
        List<MasterWeightModel> returnList = new ArrayList<>();
        String queryString = "SELECT * FROM " + MASTER_WEIGHT_TABLE + " WHERE " + COLUMN_BOX_CODE + " = ?";

//        String queryString = "SELECT * FROM MASTER_WEIGHT_TABLE WHERE BOX_CODE = '" + Input_Box_Code + "'";
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(queryString, new String[]{Input_Box_Code});
//        Cursor cursor = db.rawQuery(queryString,null);
        if (cursor.moveToFirst()){
            do {
                String Box_Code = cursor.getString(0);
                String Des = cursor.getString(1);
                double expectedWeight = cursor.getDouble(2);

                MasterWeightModel NewMaster = new MasterWeightModel(Box_Code,Des,expectedWeight,false);
                returnList.add(NewMaster);

            }while (cursor.moveToNext());

        }
        else {

        }
        cursor.close();
        db.close();
        return  returnList;
    }
}
