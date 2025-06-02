package com.noptokai.stickers.provider;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import androidx.annotation.NonNull;


public class FileNameProvider {


    public FileNameProvider() {}

    public String getFileName(@NonNull Context context, @NonNull Uri uri) {
        String[] projection = new String[]{OpenableColumns.DISPLAY_NAME};
        Cursor cursor = context.getContentResolver().query(uri, projection, null, null, null);
        assert cursor != null;
        cursor.moveToFirst();
        String name = cursor.getString(0);
        cursor.close();
        return name;
    }

}
