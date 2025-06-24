package com.keyence.ncp.picking;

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
    public static final String COLUMN_DES = "DES";
    public static final String COLUMN_QTY = "QTY";
    public static final String COLUMN_UNIT = "UNIT";
    public static final String COLUMN_SCAN = "SCAN";
    public static final String COLUMN_STATUS = "STATUS";

    public PickingDB(@Nullable Context context) {
        super(context, "picking.db", null, 1);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String CreateTableStatement = "CREATE TABLE " + PICKING_TABLE + " (" + COLUMN_TRACK + " TEXT," +
                COLUMN_ORDER + " TEXT," +
                COLUMN_CHANNEL + " TEXT," +
                COLUMN_MAT + " TEXT," +
                COLUMN_DES + " TEXT," +
                COLUMN_QTY + " TEXT," +
                COLUMN_UNIT + " TEXT," +
                COLUMN_SCAN + " TEXT," +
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
        cv.put(COLUMN_DES, pickingModel.getDes());
        cv.put(COLUMN_QTY,pickingModel.getQty());
        cv.put(COLUMN_UNIT, pickingModel.getUnit());
        cv.put(COLUMN_SCAN,pickingModel.getScan());
        cv.put(COLUMN_STATUS,pickingModel.getStatus());

        long insert = db.insert(PICKING_TABLE,null,cv);
        if (insert == -1){
            return  false;
        }
        else {
            return  true;
        }

    }

    public boolean deleteOneTrack(PickingModel pickingModel){

        SQLiteDatabase db = this.getWritableDatabase();
        String queryString = "DELETE FROM " + PICKING_TABLE + " WHERE " + COLUMN_TRACK + " = " + pickingModel.getTrack() ;
        Cursor cursor = db.rawQuery(queryString, null);

        if (cursor.moveToFirst()){
            return true;
        }else {
            return false;
        }

    }
    public boolean Clear(){

        SQLiteDatabase db = this.getWritableDatabase();
        String queryString = "DELETE FROM " + PICKING_TABLE ;
        Cursor cursor = db.rawQuery(queryString, null);

        if (cursor.moveToFirst()){
            return true;
        }else {
            return false;
        }

    }
    public List<PickingModel> getFirstNotDonePickingModel(String track, String order, String channel, String mat) {
        List<PickingModel> returnList = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        String query = "SELECT * FROM " + PICKING_TABLE +
                " WHERE " + COLUMN_TRACK + " = ?" +
                " AND " + COLUMN_ORDER + " = ?" +
                " AND " + COLUMN_CHANNEL + " = ?" +
                " AND " + COLUMN_MAT + " = ?" +
                " AND CAST(" + COLUMN_SCAN + " AS INTEGER) < CAST(" + COLUMN_QTY + " AS INTEGER)" +
                " LIMIT 1";

        Cursor cursor = db.rawQuery(query, new String[]{track, order, channel, mat});
        if (cursor.moveToFirst()) {
            String Track = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TRACK));
            String Order = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_ORDER));
            String Channel = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CHANNEL));
            String Mat = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_MAT));
            String Des = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_DES));
            String Qty = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_QTY));
            String Unit = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_UNIT));
            String Scan = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_SCAN));
            String Status = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STATUS));

            PickingModel NewPicking = new PickingModel(Track, Order, Channel, Mat, Des, Qty, Unit, Scan, Status);
            returnList.add(NewPicking);
        }

        cursor.close();
        db.close();
        return returnList;
    }


    public List<PickingModel> getEveryTrack() {
        List<PickingModel> returnList = new ArrayList<>();

        String queryString = "SELECT * FROM " + PICKING_TABLE;
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(queryString,null);
        if (cursor.moveToFirst()){
            do {
                String Track = cursor.getString(0);
                String Order = cursor.getString(1);
                String Channel = cursor.getString(2);
                String Mat = cursor.getString(3);
                String Des = cursor.getString(4);
                String Qty = cursor.getString(5);
                String Unit = cursor.getString(6);
                String Scan = cursor.getString(7);
                String Status = cursor.getString(8);

                PickingModel NewPicking = new PickingModel(Track,Order,Channel,Mat,Des,Qty,Unit,Scan,Status);
                returnList.add(NewPicking);

            }while (cursor.moveToNext());

        }
        else {

        }
        cursor.close();
        db.close();
        return  returnList;
    }

    public List<PickingModel> getPickingModelWithTrackOrderChannel(String Input_Track,String Input_Order,String Input_Channel) {
        List<PickingModel> returnList = new ArrayList<>();

        String queryString = "SELECT * FROM " + PICKING_TABLE + " WHERE " + COLUMN_TRACK + " = '" + Input_Track + "' " +
                "AND " + COLUMN_ORDER + " ='" + Input_Order + "' " +
                "AND " + COLUMN_CHANNEL + " ='" + Input_Channel + "'";
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(queryString,null);
        if (cursor.moveToFirst()){
            do {
                String Track = cursor.getString(0);
                String Order = cursor.getString(1);
                String Channel = cursor.getString(2);
                String Mat = cursor.getString(3);
                String Des = cursor.getString(4);
                String Qty = cursor.getString(5);
                String Unit = cursor.getString(6);
                String Scan = cursor.getString(7);
                String Status = cursor.getString(8);

                PickingModel NewPicking = new PickingModel(Track,Order,Channel,Mat,Des,Qty,Unit,Scan,Status);
                returnList.add(NewPicking);

            }while (cursor.moveToNext());

        }
        else {

        }
        cursor.close();
        db.close();
        return  returnList;
    }

    public List<PickingModel> getPickingModelWithTrackOrderChannelMat(String Input_Track,String Input_Order,String Input_Channel,String Input_Mat) {
        List<PickingModel> returnList = new ArrayList<>();

        String queryString = "SELECT * FROM " + PICKING_TABLE + " WHERE " + COLUMN_TRACK + " = '" + Input_Track + "' " +
                "AND " + COLUMN_ORDER + " ='" + Input_Order + "' " +
                "AND " + COLUMN_CHANNEL + " ='" + Input_Channel + "'" +
                "AND " + COLUMN_MAT + " ='" + Input_Mat + "'";
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(queryString,null);
        if (cursor.moveToFirst()){
            do {
                String Track = cursor.getString(0);
                String Order = cursor.getString(1);
                String Channel = cursor.getString(2);
                String Mat = cursor.getString(3);
                String Des = cursor.getString(4);
                String Qty = cursor.getString(5);
                String Unit = cursor.getString(6);
                String Scan = cursor.getString(7);
                String Status = cursor.getString(8);

                PickingModel NewPicking = new PickingModel(Track,Order,Channel,Mat,Des,Qty,Unit,Scan,Status);
                returnList.add(NewPicking);

            }while (cursor.moveToNext());

        }
        else {

        }
        cursor.close();
        db.close();
        return  returnList;
    }
    public List<PickingModel> getAllStatusDone() {
        List<PickingModel> returnList = new ArrayList<>();

        String queryString = "SELECT * FROM " + PICKING_TABLE + " WHERE " + COLUMN_STATUS + " = '2'";
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(queryString,null);
        if (cursor.moveToFirst()){
            do {
                String Track = cursor.getString(0);
                String Order = cursor.getString(1);
                String Channel = cursor.getString(2);
                String Mat = cursor.getString(3);
                String Des = cursor.getString(4);
                String Qty = cursor.getString(5);
                String Unit = cursor.getString(6);
                String Scan = cursor.getString(7);
                String Status = cursor.getString(8);

                PickingModel NewPicking = new PickingModel(Track,Order,Channel,Mat,Des,Qty,Unit,Scan,Status);
                returnList.add(NewPicking);

            }while (cursor.moveToNext());

        }
        else {

        }
        cursor.close();
        db.close();
        return  returnList;
    }
    public List<PickingModel> updateScanQty(String Input_Track, String Input_Order, String Input_Channel, String Input_Mat, String Input_Scan, String Input_Status) {
        SQLiteDatabase db = this.getWritableDatabase();
        // Find the first row with this mat that is not yet complete
        String selectQuery = "SELECT ROWID FROM " + PICKING_TABLE +
                " WHERE " + COLUMN_TRACK + " = ?" +
                " AND " + COLUMN_ORDER + " = ?" +
                " AND " + COLUMN_CHANNEL + " = ?" +
                " AND " + COLUMN_MAT + " = ?" +
                " AND " + COLUMN_STATUS + " != '2' " +
                " ORDER BY ROWID ASC LIMIT 1";

        Cursor cursor = db.rawQuery(selectQuery, new String[]{Input_Track, Input_Order, Input_Channel, Input_Mat});
        if (cursor.moveToFirst()) {
            int rowId = cursor.getInt(0);

            ContentValues values = new ContentValues();
            values.put("scan", Input_Scan);
            values.put("status", Input_Status);
            db.update(PICKING_TABLE, values, "ROWID = ?", new String[]{String.valueOf(rowId)});
        }
        cursor.close();

        // Return updated list
        List<PickingModel> returnList = new ArrayList<>();
        Cursor newCursor = db.rawQuery("SELECT * FROM " + PICKING_TABLE +
                " WHERE " + COLUMN_TRACK + " = ?" +
                " AND " + COLUMN_ORDER + " = ?" +
                " AND " + COLUMN_CHANNEL + " = ?", new String[]{Input_Track, Input_Order, Input_Channel});

        if (newCursor.moveToFirst()) {
            do {
                String Track = newCursor.getString(0);
                String Order = newCursor.getString(1);
                String Channel = newCursor.getString(2);
                String Mat = newCursor.getString(3);
                String Des = newCursor.getString(4);
                String Qty = newCursor.getString(5);
                String Unit = newCursor.getString(6);
                String Scan = newCursor.getString(7);
                String Status = newCursor.getString(8);

                returnList.add(new PickingModel(Track, Order, Channel, Mat, Des, Qty, Unit, Scan, Status));
            } while (newCursor.moveToNext());
        }

        newCursor.close();
        db.close();
        return returnList;
    }

    public int getTotalExpectedQty(String track, String order, String channel, String mat) {
        int total = 0;
        for (PickingModel item : getEveryTrack()) {
            if (item.getTrack().equals(track) &&
                    item.getOrder().equals(order) &&
                    item.getChannel().equals(channel) &&
                    item.getMat().equals(mat)) {
                total += Integer.parseInt(item.getQty());
            }
        }
        return total;
    }

    public int getTotalScannedQty(String track, String order, String channel, String mat) {
        int total = 0;
        for (PickingModel item : getEveryTrack()) {
            if (item.getTrack().equals(track) &&
                    item.getOrder().equals(order) &&
                    item.getChannel().equals(channel) &&
                    item.getMat().equals(mat)) {
                total += Integer.parseInt(item.getScan());
            }
        }
        return total;
    }

    public void updateScanQtyByRowId(int rowId, String newScan, String status) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("scan", newScan);
        values.put("status", status);
        db.update("picking_table", values, "ROWID = ?", new String[]{String.valueOf(rowId)});
    }

    public void markAllRowsOfMatDone(String track, String order, String channel, String mat) {
        for (PickingModel item : getEveryTrack()) {
            if (item.getTrack().equals(track) &&
                    item.getOrder().equals(order) &&
                    item.getChannel().equals(channel) &&
                    item.getMat().equals(mat)) {
                updateScanQtyByRowId(item.getRowId(), item.getQty(), "2");
            }
        }
    }



}