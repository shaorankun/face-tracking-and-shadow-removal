package com.example.myapplication;

import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;

import org.opencv.android.Utils;
import org.opencv.core.Core;
import org.opencv.core.CvType;
import org.opencv.core.Mat;
import org.opencv.imgproc.Imgproc;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class ShadowRemovalFilter {

    // Interface callback — khi xử lý xong sẽ gọi hàm này trả ảnh về UI
    public interface OnCompleteListener {
        void onComplete(Bitmap result);
    }

    public static void removeShadow(final Bitmap bitmap, final OnCompleteListener listener) {

        // Chạy trên thread riêng vì xử lý ảnh nặng, không được chạy trên UI thread
        Executor executor = Executors.newSingleThreadExecutor();
        final Handler handler = new Handler(Looper.getMainLooper());

        executor.execute(new Runnable() {
            @Override
            public void run() {

                // ① Bitmap → Mat
                Mat srcMat = new Mat(bitmap.getHeight(), bitmap.getWidth(), CvType.CV_8UC1);
                Utils.bitmapToMat(bitmap, srcMat);

                // ② RGB → HSV (để tách kênh độ sáng V)
                Imgproc.cvtColor(srcMat, srcMat, Imgproc.COLOR_BGR2HSV);

                // ③ Tách 3 kênh H, S, V
                List<Mat> hsvPlanes = new ArrayList<>();
                Core.split(srcMat, hsvPlanes);
                // hsvPlanes.get(0) = H, get(1) = S, get(2) = V

                // ④ Xử lý kênh V để loại bỏ bóng
                List<Mat> processedV = new ArrayList<>();
                Mat vChannel = hsvPlanes.get(2);

                Mat dilatedImg = new Mat();
                Mat kernel = Mat.ones(7, 7, CvType.CV_32F);

                // Dilate: làm phồng vùng sáng → ước lượng nền không có bóng
                Imgproc.dilate(vChannel, dilatedImg, kernel);

                // MedianBlur: làm mịn để tránh nhiễu
                Imgproc.medianBlur(dilatedImg, dilatedImg, 21);

                // AbsDiff: lấy hiệu → vùng bóng sẽ nổi bật lên
                Mat diff = new Mat();
                Core.absdiff(vChannel, dilatedImg, diff);

                // Bitwise NOT: đảo ngược (bóng → sáng)
                Core.bitwise_not(diff, diff);

                // Normalize: chuẩn hóa về dải 0-255
                Mat norm = diff.clone();
                Core.normalize(diff, norm, 0, 255, Core.NORM_MINMAX, CvType.CV_8UC1);

                // ⑤ Ghép lại: H và S giữ nguyên, V dùng bản đã xử lý
                List<Mat> result = new ArrayList<>();
                result.add(hsvPlanes.get(0)); // H giữ nguyên
                result.add(hsvPlanes.get(1)); // S giữ nguyên
                result.add(norm);             // V đã xử lý

                Mat resultMat = new Mat();
                Core.merge(result, resultMat);

                // ⑥ HSV → BGR (về màu bình thường)
                Imgproc.cvtColor(resultMat, resultMat, Imgproc.COLOR_HSV2BGR);

                // ⑦ Mat → Bitmap để hiển thị
                final Bitmap resultBitmap = Bitmap.createBitmap(
                        srcMat.cols(), srcMat.rows(), Bitmap.Config.ARGB_8888);
                Utils.matToBitmap(resultMat, resultBitmap);

                // ⑧ Trả kết quả về UI thread
                handler.post(new Runnable() {
                    @Override
                    public void run() {
                        listener.onComplete(resultBitmap);
                    }
                });
            }
        });
    }
}