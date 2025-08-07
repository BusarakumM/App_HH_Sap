package com.keyence.sap;

import androidx.appcompat.app.AppCompatActivity;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.widget.EditText;

public class MainActivity extends AppCompatActivity implements View.OnKeyListener {
    private String _user_data = "";
    EditText _txtUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        _txtUser = findViewById(R.id.operatorTextInput);


        _txtUser.setOnKeyListener(this);
//        _txtUser.setText(Settings.Global.getString(getContentResolver(), Settings.Global.DEVICE_NAME));

        _txtUser.setText("");
        _txtUser.requestFocus();

    }
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == 2 && resultCode == RESULT_OK ) {
            _txtUser.setText("");
            _txtUser.requestFocus();
        }

    }
    @Override
    public boolean onKey(View v, int keyCode, KeyEvent event) {


        if(event.getKeyCode() == KeyEvent.KEYCODE_ENTER)         {

            if(event.getAction() == KeyEvent.ACTION_DOWN) return true;

            if (v.equals(_txtUser) && _txtUser.length() > 0){
                if (_txtUser.length() > 0){
                    _user_data = _txtUser.getText().toString();
                    GoToMenu(null);
                }
                else {
                    AlertDialog.Builder dlgAlert = new AlertDialog.Builder(this);
                    dlgAlert.setMessage("Please input USER");
                    dlgAlert.setTitle("Error");
                    dlgAlert.setPositiveButton("OK", null);
                    dlgAlert.setCancelable(true);
                    dlgAlert.create().show();
                }

            }

            return true;

        }

        else return false;

    }

    public void GoToMenu(View view) {
        if (_txtUser.length() > 0){
            _user_data = _txtUser.getText().toString();
            Intent intent = new Intent(this, MenuActivity.class);
            intent.putExtra("USER", _user_data);
//            startActivityForResult(intent,2);
            startActivity(intent);
        }
        else {
            AlertDialog.Builder dlgAlert = new AlertDialog.Builder(this);
            dlgAlert.setMessage("Please input USER");
            dlgAlert.setTitle("Error");
            dlgAlert.setPositiveButton("OK", null);
            dlgAlert.setCancelable(true);
            dlgAlert.create().show();
        }
    }
}