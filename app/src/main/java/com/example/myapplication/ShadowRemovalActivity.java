package com.example.myapplication;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import org.opencv.android.OpenCVLoader;

public class ShadowRemovalActivity extends AppCompatActivity {

    private static final int IMAGE_REQUEST = 1;
    private ImageView imageOriginal, imageResult;
    private Button btnLoad, btnRemoveShadow;
    private Bitmap originalBitmap;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        OpenCVLoader.initLocal();

        setContentView(R.layout.activity_shadow_removal);

        imageOriginal = findViewById(R.id.imageOriginal);
        imageResult = findViewById(R.id.imageResult);
        btnLoad = findViewById(R.id.btnLoad);
        btnRemoveShadow = findViewById(R.id.btnRemoveShadow);

        // Xin quyền đọc ảnh
        requestStoragePermission();

        // Nút chọn ảnh từ gallery
        btnLoad.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("image/*");
            startActivityForResult(intent, IMAGE_REQUEST);
        });

        // Nút xử lý shadow removal
        btnRemoveShadow.setOnClickListener(v -> {
            if (originalBitmap == null) {
                Toast.makeText(this, "Hãy chọn ảnh trước!", Toast.LENGTH_SHORT).show();
                return;
            }
            Toast.makeText(this, "Đang xử lý...", Toast.LENGTH_SHORT).show();

            ShadowRemovalFilter.removeShadow(originalBitmap, result -> {
                imageResult.setImageBitmap(result);
            });
        });
    }

    private void requestStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Android 13+
            if (ContextCompat.checkSelfPermission(this,
                    Manifest.permission.READ_MEDIA_IMAGES) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.READ_MEDIA_IMAGES}, 2);
            }
        } else {
            if (ContextCompat.checkSelfPermission(this,
                    Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.READ_EXTERNAL_STORAGE}, 2);
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == IMAGE_REQUEST && resultCode == RESULT_OK && data != null) {
            Uri uri = data.getData();
            try {
                // Lấy Bitmap từ URI ảnh đã chọn
                originalBitmap = MediaStore.Images.Media.getBitmap(
                        this.getContentResolver(), uri);
                imageOriginal.setImageBitmap(originalBitmap);
                imageResult.setImageBitmap(null); // reset ảnh kết quả cũ
            } catch (Exception e) {
                Toast.makeText(this, "Lỗi đọc ảnh!", Toast.LENGTH_SHORT).show();
            }
        }
    }
}