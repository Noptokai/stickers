package com.noptokai.stickers.ui.image;

import static com.noptokai.stickers.util.Constants.COMPRESSION_QUALITY;

import android.content.ContentResolver;
import android.content.res.Resources;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.util.Log;

import androidx.annotation.NonNull;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.UnknownFormatConversionException;


public interface ImageResizer {


    default byte[] resize(ContentResolver contentResolver, Uri uri, ImageFormat format) {
        byte[] imageBytes = getExternalImageBytes(contentResolver, uri);
        Bitmap bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.length);

        Bitmap scaledBitmap = scalePreserveRatio(bitmap, format);

        return getCompressedBytes(scaledBitmap, format);
    }

    default byte[] getRawResourceBytes(Resources resources, int rawResourceId) {
        try (final InputStream inputStream = resources.openRawResource(rawResourceId);
             final ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
            return readBytes(inputStream, buffer);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    default String getFileName(@NonNull ContentResolver resolver, @NonNull Uri uri) {
        String[] projection = new String[]{OpenableColumns.DISPLAY_NAME};
        Cursor cursor = resolver.query(uri, projection, null, null, null);
        assert cursor != null;
        cursor.moveToFirst();
        String name = cursor.getString(0);
        cursor.close();
        return name;
    }

    default Bitmap scalePreserveRatio(Bitmap imageToScale, ImageFormat format) {
        float destinationWidth, destinationHeight;
        destinationWidth = destinationHeight = format.getSizeInPixels();
        if (destinationHeight > 0 && destinationWidth > 0 && imageToScale != null) {
            int width = imageToScale.getWidth();
            int height = imageToScale.getHeight();
            Log.d("ImageResizer", "Original dimensions: " + width + "x" + height);

            //Calculate the max changing amount and decide which dimension to use
            float widthRatio = destinationWidth / (float) width;
            float heightRatio = destinationHeight / (float) height;

            //Use the ratio that will fit the image into the desired sizes
            int finalWidth = (int) Math.floor(width * widthRatio);
            int finalHeight = (int) Math.floor(height * widthRatio);
            if (finalWidth > destinationWidth || finalHeight > destinationHeight) {
                finalWidth = (int) Math.floor(width * heightRatio);
                finalHeight = (int) Math.floor(height * heightRatio);
            }

            //Scale given bitmap to fit into the desired area
            imageToScale = Bitmap.createScaledBitmap(imageToScale, finalWidth, finalHeight, true);
            Log.d("ImageResizer", "Scaled dimensions: " + finalWidth + "x" + finalHeight);
            //Create a bitmap with desired sizes
            Bitmap scaledImage = Bitmap.createBitmap((int) destinationWidth, (int) destinationHeight, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(scaledImage);

            //Draw background color
            Paint paint = new Paint();
            paint.setColor(Color.TRANSPARENT);
            paint.setStyle(Paint.Style.FILL);
            canvas.drawRect(0, 0, canvas.getWidth(), canvas.getHeight(), paint);

            //Calculate the ratios and decide which part will have empty areas (width or height)
            float ratioBitmap = (float) finalWidth / (float) finalHeight;
            float destinationRatio = destinationWidth / destinationHeight;
            float left = ratioBitmap >= destinationRatio ? 0 : (destinationWidth - finalWidth) / 2;
            float top = ratioBitmap < destinationRatio ? 0 : (destinationHeight - finalHeight) / 2;
            canvas.drawBitmap(imageToScale, left, top, null);

            return scaledImage;
        } else {
            return imageToScale;
        }
    }

    private byte[] getCompressedBytes(Bitmap bitmap, ImageFormat format) {
        // First, try to compress with the original ARGB_8888 bitmap. This preserves the highest quality if possible.
        byte[] compressedBytes = compressBitmap(bitmap, format);

        // If it's within the size limit, we're done. Return the high-quality result.
        if (compressedBytes.length <= format.getMaxSizeInKb() * 1024) {
            return compressedBytes;
        }

        // If the file is still too big, convert the bitmap to ALPHA_8 to reduce its color depth.
        Bitmap rgb565Bitmap = bitmap.copy(Bitmap.Config.ALPHA_8, false);
        // Recycle the original high-quality bitmap if it's not the same object, to free up memory.
        if (rgb565Bitmap != bitmap) {
            bitmap.recycle();
        }

        return compressBitmap(rgb565Bitmap, format);
    }

    private byte[] compressBitmap(Bitmap bitmap, ImageFormat format) {
        int quality = COMPRESSION_QUALITY; // Start with the highest quality (100)
        ByteArrayOutputStream byteStream = new ByteArrayOutputStream();

        bitmap.compress(getCompressionFormat(format), quality, byteStream);

        // Iteratively reduce quality until the file size is acceptable.
        while (byteStream.size() > format.getMaxSizeInKb() * 1024 && quality > 15) {
            byteStream.reset(); // Clear the previous compression data
            quality -= 5;       // Reduce quality
            bitmap.compress(getCompressionFormat(format), quality, byteStream);
        }
        Log.d("ImageResizer", "Compression quality: " + quality);
        return byteStream.toByteArray();
    }

    private byte[] getExternalImageBytes(ContentResolver contentResolver, Uri uri) {
        try (final InputStream inputStream = contentResolver.openInputStream(uri);
             final ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
            assert inputStream != null;
            return readBytes(inputStream, buffer);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private byte[] readBytes(InputStream in, ByteArrayOutputStream out) throws IOException {
        int read;
        byte[] data = new byte[16384];
        while ((read = in.read(data, 0, data.length)) != -1) {
            out.write(data, 0, read);
        }
        return out.toByteArray();
    }

    private Bitmap.CompressFormat getCompressionFormat(ImageFormat imageFormat) {
        switch (imageFormat) {
            case PNG -> {
                return Bitmap.CompressFormat.PNG;
            }
            case WEBP -> {
                return Bitmap.CompressFormat.WEBP_LOSSY;
            }
            default -> throw new UnknownFormatConversionException("Unknown ImageFormat");
        }
    }

}
