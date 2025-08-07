package com.keyence.sap.picking;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

public class PickingDB extends SQLiteOpenHelper {

    public static final String PICKING_TABLE = "PICKING_TABLE";
    public static final String COLUMN_TRACK = "TRACK";
    public static final String COLUMN_ORDER = "CORDER";
    public static final String COLUMN_CHANNEL = "CHANNEL";
    public static final String COLUMN_MAT = "MAT";
    public static final String COLUMN_EAN = "EAN";
    public static final String COLUMN_BATCH = "BATCH";
    public static final String COLUMN_DES = "DES";
    public static final String COLUMN_QTY = "QTY";
    public static final String COLUMN_UNIT = "UNIT";
    public static final String COLUMN_NUMERATOR = "NUMERATOR";
    public static final String COLUMN_SCAN = "SCAN";
    public static final String COLUMN_STATUS = "STATUS";
    public static final String COLUMN_EXPECTED_QTY = "EXPECTED_QYT";
    public static final String COLUMN_TOTAL_MAX = "TOTAL_MAX";
    public static final String COLUMN_TOTAL_MIN = "TOTAL_MIN";
    public static final String COLUMN_BOX_NO = "BOX_NO";
    public static final String COLUMN_BOX_MATERIAL = "BOX_MATERIAL";

    public PickingDB(@Nullable Context context) {
        super(context, "picking.db", null, 1);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String CreateTableStatement = "CREATE TABLE " + PICKING_TABLE + " (" + COLUMN_TRACK + " TEXT," +
                COLUMN_ORDER + " TEXT," +
                COLUMN_CHANNEL + " TEXT," +
                COLUMN_MAT + " TEXT," +
                COLUMN_EAN + " TEXT," +
                COLUMN_BATCH + " TEXT," +
                COLUMN_DES + " TEXT," +
                COLUMN_QTY + " TEXT," +
                COLUMN_UNIT + " TEXT," +
                COLUMN_NUMERATOR + " TEXT," +
                COLUMN_SCAN + " TEXT," +
                COLUMN_EXPECTED_QTY + " TEXT," +
                COLUMN_TOTAL_MIN + " TEXT," +
                COLUMN_TOTAL_MAX + " TEXT," +
                COLUMN_BOX_NO + " TEXT," +
                COLUMN_BOX_MATERIAL + " TEXT," +
                COLUMN_STATUS + " TEXT)";
        db.execSQL(CreateTableStatement);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {

    }

    public boolean addOne(PickingModel pickingModel){
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();

        cv.put(COLUMN_TRACK,pickingModel.getTrack());
        cv.put(COLUMN_ORDER, pickingModel.getOrder());
        cv.put(COLUMN_CHANNEL,pickingModel.getChannel());
        cv.put(COLUMN_MAT,pickingModel.getMat());
        cv.put(COLUMN_EAN, pickingModel.getEan());
        cv.put(COLUMN_BATCH, pickingModel.getBatch());
        cv.put(COLUMN_DES, pickingModel.getDes());
        cv.put(COLUMN_QTY,pickingModel.getQty());
        cv.put(COLUMN_UNIT, pickingModel.getUnit());
        cv.put(COLUMN_NUMERATOR, pickingModel.getNumerator());
        cv.put(COLUMN_SCAN,pickingModel.getScan());
        cv.put(COLUMN_EXPECTED_QTY, pickingModel.getExpectedQty());
        cv.put(COLUMN_TOTAL_MIN, pickingModel.getTotalMin());
        cv.put(COLUMN_TOTAL_MAX, pickingModel.getTotalMax());
        cv.put(COLUMN_BOX_NO, pickingModel.getBoxNo());
        cv.put(COLUMN_BOX_MATERIAL, pickingModel.getBoxMat());
        cv.put(COLUMN_STATUS,pickingModel.getStatus());

        long insert = db.insert(PICKING_TABLE,null,cv);
        return insert != -1;

    }

    public boolean deleteOneTrack(PickingModel pickingModel){

        SQLiteDatabase db = this.getWritableDatabase();
        String queryString = "DELETE FROM " + PICKING_TABLE + " WHERE " + COLUMN_TRACK + " = '" + pickingModel.getTrack() + "'";
        db.execSQL(queryString);
        return true;

    }
    public boolean Clear() {
        SQLiteDatabase db = this.getWritableDatabase();
        String queryString = "DELETE FROM " + PICKING_TABLE ;
        db.execSQL(queryString);
        return true;

    }
    public List<PickingModel> getFirstNotDonePickingModel(String track, String order, String channel, String mat, String ean) {
        List<PickingModel> returnList = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        String query = "SELECT * FROM " + PICKING_TABLE +
                " WHERE " + COLUMN_TRACK + " = ?" +
                " AND " + COLUMN_ORDER + " = ?" +
                " AND " + COLUMN_CHANNEL + " = ?" +
                " AND " + COLUMN_MAT + " = ?" +
                " AND " + COLUMN_EAN + " = ?" +
                " AND CAST(" + COLUMN_SCAN + " AS INTEGER) < CAST(" + COLUMN_QTY + " AS INTEGER)" +
                " LIMIT 1";

        Cursor cursor = db.rawQuery(query, new String[]{track, order, channel, mat, ean});
        if (cursor.moveToFirst()) {
            returnList.add(cursorToModel(cursor));
        }

        cursor.close();
        db.close();
        return returnList;
    }

    public void updateItemStatus(String track, String order, String channel,
                                 String mat, String batch, String status) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_STATUS, status);

        db.update(PICKING_TABLE, values,
                COLUMN_TRACK + " = ? AND " +
                        COLUMN_ORDER + " = ? AND " +
                        COLUMN_CHANNEL + " = ? AND " +
                        COLUMN_MAT + " = ? AND " +
                        COLUMN_BATCH + " = ?",
                new String[]{track, order, channel, mat, batch});

        db.close();
    }


    public List<PickingModel> getEveryTrack() {
        List<PickingModel> returnList = new ArrayList<>();

        String queryString = "SELECT * FROM " + PICKING_TABLE;
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(queryString,null);

        if (cursor.moveToFirst()) {
            do {
                returnList.add(cursorToModel(cursor));
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();
        return returnList;
    }




    public List<PickingModel> getPickingModelWithTrackOrderChannelMat(String Input_Track,String Input_Order,String Input_Channel,String Input_Mat) {
        List<PickingModel> returnList = new ArrayList<>();

        String queryString = "SELECT * FROM " + PICKING_TABLE + " WHERE " + COLUMN_TRACK + " = '" + Input_Track + "' " +
                "AND " + COLUMN_ORDER + " ='" + Input_Order + "' " +
                "AND " + COLUMN_CHANNEL + " ='" + Input_Channel + "'" +
                "AND " + COLUMN_MAT + " ='" + Input_Mat + "'";
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(queryString, new String[]{Input_Track, Input_Order, Input_Channel, Input_Mat});

        if (cursor.moveToFirst()) {
            do {
                returnList.add(cursorToModel(cursor));
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();
        return returnList;
    }

    public List<PickingModel> getMatchingItemByEanCode(String track, String order, String channel, String eanCode) {
        List<PickingModel> result = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        String query = "SELECT * FROM " + PICKING_TABLE +
                " WHERE " + COLUMN_TRACK + " = ?" +
                " AND " + COLUMN_ORDER + " = ?" +
                " AND " + COLUMN_CHANNEL + " = ?" +
                " AND " + COLUMN_EAN + " = ?" +
                " AND " + COLUMN_STATUS + " != '2'";

        Cursor cursor = db.rawQuery(query, new String[]{track, order, channel, eanCode});
        if (cursor.moveToFirst()) {
            do {
                result.add(cursorToModel(cursor));
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();
        return result;
    }




    public List<PickingModel> getMatchingItemByMatCode(String track, String order, String channel, String matCode) {
        List<PickingModel> result = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        String query = "SELECT * FROM " + PICKING_TABLE +
                " WHERE " + COLUMN_TRACK + " = ?" +
                " AND " + COLUMN_ORDER + " = ?" +
                " AND " + COLUMN_CHANNEL + " = ?" +
                " AND " + COLUMN_MAT + " = ?" +
                " AND " + COLUMN_STATUS + " != '2'";

        Cursor cursor = db.rawQuery(query, new String[]{track, order, channel, matCode});
        if (cursor.moveToFirst()) {
            do {
                result.add(cursorToModel(cursor));
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();
        return result;
    }
    public String getMatCodeByEan(String ean) {
        String mat = null;
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = null;
        try {
            cursor = db.rawQuery("SELECT " + COLUMN_MAT + " FROM " + PICKING_TABLE +
                    " WHERE " + COLUMN_EAN + " = ? LIMIT 1", new String[]{ean});
            if (cursor != null && cursor.moveToFirst()) {
                mat = cursor.getString(0);
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (cursor != null) cursor.close();
            db.close();
        }
        return mat;
    }


    public List<PickingModel> getItemByMatAndBatch(String track, String order, String channel, String mat, String batch) {
        List<PickingModel> result = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        String query = "SELECT * FROM " + PICKING_TABLE +
                " WHERE " + COLUMN_TRACK + " = ?" +
                " AND " + COLUMN_ORDER + " = ?" +
                " AND " + COLUMN_CHANNEL + " = ?" +
                " AND " + COLUMN_MAT + " = ?" +
                " AND " + COLUMN_BATCH + " = ?" +
                " AND " + COLUMN_STATUS + " != '2'";

        Cursor cursor = db.rawQuery(query, new String[]{track, order, channel, mat, batch});
        if (cursor.moveToFirst()) {
            do {
                result.add(cursorToModel(cursor));
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();
        return result;
    }

    private PickingModel cursorToModel(Cursor cursor) {
        return new PickingModel(
                cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TRACK)),
                cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_ORDER)),
                cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CHANNEL)),
                cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_MAT)),
                cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_EAN)),
                cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_BATCH)),
                cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_DES)),
                cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_QTY)),
                cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_UNIT)),
                cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_NUMERATOR)),
                cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_SCAN)),
                cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_EXPECTED_QTY)),
                cursor.getDouble(cursor.getColumnIndexOrThrow(COLUMN_TOTAL_MIN)),
                cursor.getDouble(cursor.getColumnIndexOrThrow(COLUMN_TOTAL_MAX)),
                cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_BOX_NO)),
                cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_BOX_MATERIAL)),
                cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STATUS))
        );
    }

    public void updateItemCompleted(String track, String order, String channel, String mat, String batch,
                                    String boxNo, String boxMat, String scanQty, String status) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_BOX_NO, boxNo);
        values.put(COLUMN_BOX_MATERIAL, boxMat);
        values.put(COLUMN_SCAN, scanQty);
        values.put(COLUMN_STATUS, status);

        db.update(PICKING_TABLE, values,
                COLUMN_TRACK + " = ? AND " +
                        COLUMN_ORDER + " = ? AND " +
                        COLUMN_CHANNEL + " = ? AND " +
                        COLUMN_MAT + " = ? AND " +
                        COLUMN_BATCH + " = ?",
                new String[]{track, order, channel, mat, batch});

        db.close();
    }

    public String getEanByMatCode(String matCode) {
        String ean = "";
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = null;
        try {
            cursor = db.rawQuery("SELECT " + COLUMN_EAN + " FROM " + PICKING_TABLE + " WHERE " + COLUMN_MAT + " = ? LIMIT 1", new String[]{matCode});
            if (cursor != null && cursor.moveToFirst()) {
                ean = cursor.getString(0);
            }
        } finally {
            if (cursor != null) cursor.close();
            db.close();
        }
        return ean;
    }

    public void updateBoxNo(String track, String order, String channel, String mat, String batch, String newBoxNo) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COLUMN_BOX_NO, newBoxNo);  // use constant

        String whereClause = COLUMN_TRACK + "=? AND " +
                COLUMN_ORDER + "=? AND " +
                COLUMN_CHANNEL + "=? AND " +
                COLUMN_MAT + "=? AND " +
                COLUMN_BATCH + "=?";

        String[] whereArgs = { track, order, channel, mat, batch };

        db.update(PICKING_TABLE, cv, whereClause, whereArgs);
        db.close();
    }

    public List<PickingModel> updateScanQty(String track, String order, String channel, String mat, String scanQty, String status) {
        SQLiteDatabase db = this.getWritableDatabase();

        String selectQuery = "SELECT ROWID FROM " + PICKING_TABLE +
                " WHERE " + COLUMN_TRACK + " = ?" +
                " AND " + COLUMN_ORDER + " = ?" +
                " AND " + COLUMN_CHANNEL + " = ?" +
                " AND " + COLUMN_MAT + " = ?" +
                " AND " + COLUMN_STATUS + " != '2' " +
                " ORDER BY ROWID ASC LIMIT 1";

        Cursor cursor = db.rawQuery(selectQuery, new String[]{track, order, channel, mat});
        if (cursor.moveToFirst()) {
            int rowId = cursor.getInt(0);
            ContentValues values = new ContentValues();
            values.put(COLUMN_SCAN, scanQty);
            values.put(COLUMN_STATUS, status);
            db.update(PICKING_TABLE, values, "ROWID = ?", new String[]{String.valueOf(rowId)});
        }
        cursor.close();

        // Return updated list
        return getPickingModelWithTrackOrderChannelMat(track, order, channel, mat);
    }
}