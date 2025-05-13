package com.noptokai.stickers.provider;

import static com.noptokai.stickers.ui.component.StickerPackCardFragment.RAW_RESOURCES_PATH;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import androidx.annotation.NonNull;

import com.noptokai.stickers.R;
import com.noptokai.stickers.util.Constants;


public class FileNameProvider {


    public FileNameProvider(){
    }

    public String getFileName(@NonNull Context context, @NonNull Uri uri) {
        if(uri.toString().startsWith(RAW_RESOURCES_PATH)){
            return context.getResources().getResourceEntryName(R.raw.default_tray_image) + Constants.PNG_EXTENSION;
        }
        return queryFileName(context, uri);
    }

    private String queryFileName(@NonNull Context context, @NonNull Uri uri) {
        String[] projection = new String[]{OpenableColumns.DISPLAY_NAME};
        Cursor cursor = context.getContentResolver().query(uri, projection, null, null, null);
        assert cursor != null;
        cursor.moveToFirst();
        String name = cursor.getString(0);
        cursor.close();
        return name;
    }

}
