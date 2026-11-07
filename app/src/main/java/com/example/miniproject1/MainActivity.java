package com.example.miniproject1;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class MainActivity extends AppCompatActivity {

    private RadioGroup sensorTypes;
    private TextView statusInfo, maxRangeInfo, resolutionInfo, minDelayInfo;
    private Button startBtn;

    private SensorManager sensorManager;
    private Sensor selectedSensor;
    private int selectedType = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        sensorTypes = findViewById(R.id.sensorTypes);
        statusInfo = findViewById(R.id.statusInfo);
        maxRangeInfo = findViewById(R.id.maxRangeInfo);
        resolutionInfo = findViewById(R.id.resolutionInfo);
        minDelayInfo = findViewById(R.id.minDelayInfo);
        startBtn = findViewById(R.id.startBtn);

        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        sensorTypes.setOnCheckedChangeListener((group, checkedId) -> showSensorInfo(checkedId));

        startBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                startSession();
            }
        });
    }

    private void showSensorInfo(int checkedId) {
        String unit;

        if (checkedId == R.id.accelerometerRadioBtn) {
            selectedType = Sensor.TYPE_ACCELEROMETER;
            unit = " m/s²";
        } else {
            selectedType = Sensor.TYPE_GYROSCOPE;
            unit = " rad/s";
        }

        selectedSensor = sensorManager.getDefaultSensor(selectedType);

        if (selectedSensor == null) {
            statusInfo.setText("Sensor not available");
            statusInfo.setTextColor(Color.RED);
            maxRangeInfo.setText("--");
            resolutionInfo.setText("--");
            minDelayInfo.setText("--");
            startBtn.setEnabled(false);
            return;
        }

        statusInfo.setText("Available");
        statusInfo.setTextColor(Color.rgb(66, 168, 90));
        maxRangeInfo.setText(selectedSensor.getMaximumRange() + unit);
        resolutionInfo.setText(selectedSensor.getResolution() + unit);
        minDelayInfo.setText(selectedSensor.getMinDelay() + " µs");
        startBtn.setEnabled(true);
    }

    private void startSession() {
        if (selectedSensor == null) {
            return;
        }

        Intent intent = new Intent(this, DataActivity.class);
        intent.putExtra("sensorType", selectedType);
        startActivity(intent);
    }
}