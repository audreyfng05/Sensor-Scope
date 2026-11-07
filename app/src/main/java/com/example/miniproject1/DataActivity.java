package com.example.miniproject1;

import android.content.Context;
import android.content.Intent;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import org.apache.commons.math3.complex.Complex;
import org.apache.commons.math3.transform.DftNormalization;
import org.apache.commons.math3.transform.FastFourierTransformer;
import org.apache.commons.math3.transform.TransformType;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class DataActivity extends AppCompatActivity implements SensorEventListener {

    private static final int N = 128;
    private static final float WINDOW_SECONDS = 5; // displays most recent 5 sec. of measurements
    private static final long PLOT_UPDATE_MS = 100; // updates every 100 ms
    private static final long FFT_UPDATE_MS = 500; // 5 seconds

    private TextView tvSensorName;

    private TextView tvTime;

    private TextView tvCount;

    private TextView tvMotionFeature;

    private TextView tvCurrentMotion;

    private EditText etT1;

    private EditText etT2;

    private Button btnApply;

    private Button btnStop;

    private GraphView timePlot;

    private GraphView fftPlot;

    private CircleView circleView;

    private SensorManager sensorManager;
    private Sensor sensor;
    private int sensorType;

    private BufferedWriter writer;
    private String fileName;
    private boolean recording = false;

    // session start time in ms
    private long startTime;
    private long lastPlotTime = 0;
    private long lastFftTime = 0;
    private int sampleCount = 0;

    // classification thresholds
    private double t1;
    private double t2;

    // last 5 seconds of samples
    private long firstTimestamp = -1;
    private ArrayList<Float> times = new ArrayList<>();
    private ArrayList<Float> xList = new ArrayList<>();
    private ArrayList<Float> yList = new ArrayList<>();
    private ArrayList<Float> zList = new ArrayList<>();

    private long[] tBuffer = new long[N];
    private double[] xBuffer = new double[N];
    private double[] yBuffer = new double[N];
    private double[] zBuffer = new double[N];
    private int bufferCount = 0;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_data);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        tvSensorName = findViewById(R.id.tvSensorName);
        tvTime = findViewById(R.id.tvTime);
        tvCount = findViewById(R.id.tvCount);
        tvMotionFeature = findViewById(R.id.tvMotionFeature);
        tvCurrentMotion = findViewById(R.id.tvCurrentMotion);

        etT1 = findViewById(R.id.etT1);
        etT2 = findViewById(R.id.etT2);

        btnApply = findViewById(R.id.btnApply);
        btnStop = findViewById(R.id.btnStop);

        timePlot = findViewById(R.id.timePlot);
        fftPlot = findViewById(R.id.fftPlot);
        circleView = findViewById(R.id.circleView);

        Intent intent = getIntent();
        sensorType = intent.getIntExtra("sensorType", Sensor.TYPE_ACCELEROMETER);

        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        sensor = sensorManager.getDefaultSensor(sensorType);

        if (sensor == null) {
            Toast.makeText(this, "Sensor not available", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        // default values
        if (sensorType == Sensor.TYPE_ACCELEROMETER) {
            tvSensorName.setText("Accelerometer");
            t1 = 0.20;
            t2 = 0.80;
            timePlot.setLabels("Time (s)", "Sensor Value (m/s²)");
        } else {
            tvSensorName.setText("Gyroscope");
            t1 = 0.05;
            t2 = 0.25;
            timePlot.setLabels("Time (s)", "Sensor Value (rad/s)");
        }
        fftPlot.setLabels("Frequency (Hz)", "FFT Magnitude");

        etT1.setText(String.valueOf(t1));
        etT2.setText(String.valueOf(t2));

        btnApply.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                applyThresholds();
            }
        });

        btnStop.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                stopSession();
            }
        });

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                stopSession();
            }
        });

        startSession();
    }


    private void startSession() {
        if (sensor == null || recording) {
            return;
        }

        // generates new CSV file
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        String baseName;
        if (sensorType == Sensor.TYPE_ACCELEROMETER) {
            baseName = "ACCEL_" + timeStamp;
        } else {
            baseName = "GYRO_" + timeStamp;
        }
        fileName = baseName + ".csv";

        // if file is overwritten
        int copy = 2;
        while (new File(getExternalFilesDir("sessions"), fileName).exists()) {
            fileName = baseName + "_" + copy + ".csv";
            copy++;
        }

        writer = createWriter(fileName);
        writeLine("timestamp_ns,x,y,z");

        // resets counter and timer
        sampleCount = 0;
        startTime = SystemClock.elapsedRealtime();

        // Register selected sensor only
        sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME);
        recording = true;

        circleView.start();

        Toast.makeText(this, "Session started", Toast.LENGTH_SHORT).show();
    }

    private void stopSession() {
        if (recording) {
            sensorManager.unregisterListener(this);
            recording = false;

            closeWriter();
            circleView.stop();

            Toast.makeText(this, "Session stopped: " + fileName, Toast.LENGTH_SHORT).show();
        }

        finish();
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == sensorType && recording) {

            long timeStamp = event.timestamp;
            float x = event.values[0];
            float y = event.values[1];
            float z = event.values[2];

            // saves data
            writeLine(timeStamp + "," + x + "," + y + "," + z);
            sampleCount++;

            // stores sample
            addToTimeWindow(timeStamp, x, y, z);
            addToBuffers(timeStamp, x, y, z);

            // screen is updated every 100 ms
            long now = SystemClock.elapsedRealtime();
            if (now - lastPlotTime >= PLOT_UPDATE_MS) {
                lastPlotTime = now;
                updateHeader();
                updateTimePlot();
                updateClassification();
            }

            // FFT is updated every 500 ms only when there are 128 samples
            if (bufferCount == N && now - lastFftTime >= FFT_UPDATE_MS) {
                lastFftTime = now;
                updateFftPlot();
            }
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {

    }

    private void addToTimeWindow(long timeStamp, float x, float y, float z) {
        if (firstTimestamp == -1) {
            firstTimestamp = timeStamp;
        }
        float t = (timeStamp - firstTimestamp) / 1000000000f;   // converts timestamp to seconds

        // store into ArrayLists

        times.add(t);
        xList.add(x);
        yList.add(y);
        zList.add(z);

        // removes older data in front, keep only last 5 seconds
        while (times.get(0) < t - WINDOW_SECONDS) {
            times.remove(0);
            xList.remove(0);
            yList.remove(0);
            zList.remove(0);
        }
    }

    private void addToBuffers(long timeStamp, float x, float y, float z) {
        if (bufferCount < N) {
            // add to index of bufferCount if not full yet
            tBuffer[bufferCount] = timeStamp;
            xBuffer[bufferCount] = x;
            yBuffer[bufferCount] = y;
            zBuffer[bufferCount] = z;
            bufferCount++;
        } else {
            // if buffers full, everything moves left 1 and the oldest sample is dropped
            for (int i = 0; i < N - 1; i++) {
                tBuffer[i] = tBuffer[i + 1];
                xBuffer[i] = xBuffer[i + 1];
                yBuffer[i] = yBuffer[i + 1];
                zBuffer[i] = zBuffer[i + 1];
            }
            // newest sample is at the end
            tBuffer[N - 1] = timeStamp;
            xBuffer[N - 1] = x;
            yBuffer[N - 1] = y;
            zBuffer[N - 1] = z;
        }
    }

    private void updateHeader() {
        long seconds = (SystemClock.elapsedRealtime() - startTime) / 1000;
        tvTime.setText(String.format(Locale.US, "Time: %02d:%02d", seconds / 60, seconds % 60));
        tvCount.setText("N = " + sampleCount);
    }

    private void updateTimePlot() {
        int size = times.size();
        if (size < 2) {
            return;
        }

        // copy to array
        float[] t = new float[size];
        float[] xs = new float[size];
        float[] ys = new float[size];
        float[] zs = new float[size];
        for (int i = 0; i < size; i++) {
            t[i] = times.get(i);
            xs[i] = xList.get(i);
            ys[i] = yList.get(i);
            zs[i] = zList.get(i);
        }

        // t[size - 1] is newest sample size
        float maxTime = Math.max(WINDOW_SECONDS, t[size - 1]);
        timePlot.setData(t, xs, ys, zs, maxTime - WINDOW_SECONDS, maxTime);
    }

    private void updateClassification() {
        if (bufferCount < N) {
            tvMotionFeature.setText("Motion Feature M: collecting " + bufferCount + "/" + N);
            return;
        }

        // use formula M = sqrt(σx² + σy² + σz²)
        double sx = standardDeviation(xBuffer);
        double sy = standardDeviation(yBuffer);
        double sz = standardDeviation(zBuffer);
        double m = Math.sqrt(sx * sx + sy * sy + sz * sz);

        tvMotionFeature.setText(String.format(Locale.US, "Motion Feature M: %.3f", m));

        CircleView.MotionState state;
        if (m < t1) {
            state = CircleView.MotionState.LOW;
        } else if (m < t2) {
            state = CircleView.MotionState.MEDIUM;
        } else {
            state = CircleView.MotionState.HIGH;
        }

        tvCurrentMotion.setText("Current Motion: " + state);
        circleView.setState(state);
    }

    private void updateFftPlot() {
        // uses formula Fs = (N - 1) / (tn-1 - t0)
        double seconds = (tBuffer[N - 1] - tBuffer[0]) / 1000000000.0;
        if (seconds <= 0) {
            return;
        }
        double fs = (N - 1) / seconds;

        double[] xMag = fftMagnitude(xBuffer);
        double[] yMag = fftMagnitude(yBuffer);
        double[] zMag = fftMagnitude(zBuffer);

        // bins k = 1, .., 63 plotted, DC component not plotted
        int bins = N / 2 - 1;
        float[] freq = new float[bins];
        float[] xs = new float[bins];
        float[] ys = new float[bins];
        float[] zs = new float[bins];
        for (int k = 1; k <= bins; k++) {
            freq[k - 1] = (float) (k * fs / N);   // fk = k * Fs / N
            xs[k - 1] = (float) xMag[k];
            ys[k - 1] = (float) yMag[k];
            zs[k - 1] = (float) zMag[k];
        }

        fftPlot.setData(freq, xs, ys, zs, 0, (float) (fs / 2));
    }

    private double mean(double[] values) {
        double sum = 0;
        for (int i = 0; i < values.length; i++) {
            sum += values[i];
        }
        return sum / values.length;
    }

    private double standardDeviation(double[] values) {
        double mean = mean(values);
        double sum = 0;
        for (int i = 0; i < values.length; i++) {
            sum += (values[i] - mean) * (values[i] - mean);
        }
        return Math.sqrt(sum / values.length);
    }

    private double[] fftMagnitude(double[] buffer) {
        // removes mean before computing FFT
        double mean = mean(buffer);
        double[] samples = new double[N];
        for (int i = 0; i < N; i++) {
            samples[i] = buffer[i] - mean;
        }

        FastFourierTransformer fft = new FastFourierTransformer(DftNormalization.STANDARD);
        Complex[] result = fft.transform(samples, TransformType.FORWARD);

        double[] magnitude = new double[samples.length / 2];

        for (int k = 0; k < magnitude.length; k++) {
            magnitude[k] = result[k].abs();
        }
        return magnitude;
    }

    private void applyThresholds() {
        double newT1;
        double newT2;

        try {
            newT1 = Double.parseDouble(etT1.getText().toString());
            newT2 = Double.parseDouble(etT2.getText().toString());
        } catch (NumberFormatException e) {
            etT1.setError("Enter a number");
            return;
        }

        if (newT1 >= newT2) {
            etT2.setError("T1 must be less than T2");
            return;
        }

        t1 = newT1;
        t2 = newT2;

        Toast.makeText(this, "Thresholds applied", Toast.LENGTH_SHORT).show();
        updateClassification();
    }

    private BufferedWriter createWriter(String fileName) {
        try {
            File file = new File(getExternalFilesDir("sessions"), fileName);
            FileOutputStream fileOutputStream = new FileOutputStream(file);
            return new BufferedWriter(new OutputStreamWriter(fileOutputStream));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private void writeLine(String line) {
        try {
            writer.write(line);
            writer.newLine();
            writer.flush();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private void closeWriter() {
        try {
            if (writer != null) {
                writer.close();
                writer = null;
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

}