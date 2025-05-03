package com.noptokai.stickers.util;

import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;


public class Util {


    public static final String WEBP = ".webp";
    public static final String PNG = ".png";
    public static final String MIME_TYPE_WEBP = "image/webp";
    public static final String MIME_TYPE_PNG = "image/png";


    public static String getFileName(ContentResolver contentResolver, Uri uri) {
        String[] projection = new String[] { OpenableColumns.DISPLAY_NAME };
        Cursor cursor = contentResolver.query(uri, projection, null, null, null);
        assert cursor != null;
        cursor.moveToFirst();
        String name = cursor.getString(0);
        cursor.close();
        return name;
    }

}
