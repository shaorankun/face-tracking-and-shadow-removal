package com.example.myapplication;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import org.opencv.android.CameraActivity;
import org.opencv.android.CameraBridgeViewBase;
import org.opencv.android.OpenCVLoader;
import org.opencv.core.Mat;
import org.opencv.core.MatOfRect;
import org.opencv.core.Point;
import org.opencv.core.Rect;
import org.opencv.core.Scalar;
import org.opencv.imgproc.Imgproc;
import org.opencv.objdetect.CascadeClassifier;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Collections;
import java.util.List;

public class MainActivity extends CameraActivity
        implements CameraBridgeViewBase.CvCameraViewListener2 {

    private static final String TAG = "FaceDetection";
    private CameraBridgeViewBase mOpenCvCameraView;
    private CascadeClassifier faceDetector;
    private Mat mGray;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);


        // Khởi tạo OpenCV
        if (!OpenCVLoader.initLocal()) {
            Log.e(TAG, "OpenCV init failed!");
            return;
        }

        setContentView(R.layout.activity_main);

        // Xin quyền camera
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CAMERA}, 1);
        }

        // Gắn camera view
        mOpenCvCameraView = findViewById(R.id.camera_view);
        mOpenCvCameraView.setVisibility(CameraBridgeViewBase.VISIBLE);
        mOpenCvCameraView.setCvCameraViewListener(this);

        // Load cascade file (model nhận diện mặt)
        loadCascade();

        Button btnGoToShadow = findViewById(R.id.btnGoToShadow);
        btnGoToShadow.setOnClickListener(v -> {
            Intent intent = new Intent(this, com.example.myapplication.ShadowRemovalActivity.class);
            startActivity(intent);
        });
    }

    private void loadCascade() {
        try {
            // Copy file model từ assets vào bộ nhớ trong để dùng
            InputStream is = getResources().openRawResource(R.raw.haarcascade_frontalface_default);
            File cascadeDir = getDir("cascade", MODE_PRIVATE);
            File cascadeFile = new File(cascadeDir, "haarcascade_frontalface_default.xml");
            FileOutputStream os = new FileOutputStream(cascadeFile);
            byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = is.read(buffer)) != -1) {
                os.write(buffer, 0, bytesRead);
            }
            is.close();
            os.close();

            faceDetector = new CascadeClassifier(cascadeFile.getAbsolutePath());
            if (faceDetector.empty()) {
                Log.e(TAG, "Cascade load failed!");
                faceDetector = null;
            }
        } catch (Exception e) {
            Log.e(TAG, "Error loading cascade: " + e.getMessage());
        }
    }

    @Override
    protected List<? extends CameraBridgeViewBase> getCameraViewList() {
        return Collections.singletonList(mOpenCvCameraView);
    }

    @Override
    public void onCameraViewStarted(int width, int height) {
        mGray = new Mat(); // khởi tạo Mat để chứa ảnh grayscale
    }

    @Override
    public void onCameraViewStopped() {
        mGray.release(); // giải phóng bộ nhớ
    }

    @Override
    public Mat onCameraFrame(CameraBridgeViewBase.CvCameraViewFrame inputFrame) {
        // Lấy frame màu và frame xám
        Mat rgba = inputFrame.rgba();
        mGray = inputFrame.gray();

        if (faceDetector != null) {
            MatOfRect faces = new MatOfRect();

            // Phát hiện khuôn mặt trên ảnh xám
            faceDetector.detectMultiScale(mGray, faces);

            // Vẽ hình chữ nhật quanh mỗi khuôn mặt
            for (Rect rect : faces.toArray()) {
                Imgproc.rectangle(
                        rgba,
                        new Point(rect.x, rect.y),
                        new Point(rect.x + rect.width, rect.y + rect.height),
                        new Scalar(0, 255, 0, 255), // màu xanh lá
                        3
                );
            }
        }

        return rgba; // trả về frame đã vẽ để hiển thị
    }

    @Override
    public void onResume() {
        super.onResume();
        mOpenCvCameraView.enableView();
    }

    @Override
    public void onPause() {
        super.onPause();
        if (mOpenCvCameraView != null)
            mOpenCvCameraView.disableView();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (mOpenCvCameraView != null)
            mOpenCvCameraView.disableView();
    }
}