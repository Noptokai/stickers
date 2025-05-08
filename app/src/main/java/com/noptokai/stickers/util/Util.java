package com.noptokai.stickers.util;

import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import androidx.annotation.NonNull;


public class Util {


    private Util() {
    }


    public static String getFileName(@NonNull ContentResolver contentResolver, @NonNull Uri uri) {
        String[] projection = new String[]{OpenableColumns.DISPLAY_NAME};
        Cursor cursor = contentResolver.query(uri, projection, null, null, null);
        assert cursor != null;
        cursor.moveToFirst();
        String name = cursor.getString(0);
        cursor.close();
        return name;
    }

}
